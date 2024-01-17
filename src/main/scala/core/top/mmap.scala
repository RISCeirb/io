/*
 * File: mmap.scala                                                            *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-17 05:06:21 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core

import chisel3._
import chisel3.util._

import herd.common.bus._
import herd.common.core.{HpcBus}
import herd.common.gen._
import herd.common.field._
import herd.common.mem.milk._
import herd.io.periph.uart._
import herd.io.periph.timer._


class MMap (p: IOCoreParams) extends Module {
  require((p.pPort.size == 1), "Only one port is available for MMap.")
  require(((p.nDataBit == 32) || (p.nDataBit == 64)), "MMap must have 32 or 64 data bits.")
  require((p.nCTimer <= CST.MAXCTIMER), "Only " + CST.MAXCTIMER + " core timers are possible.")
  require((p.nScratch <= CST.MAXSCRATCH), "Only " + CST.MAXSCRATCH + " scratch registers are possible.")

  val io = IO(new Bundle {       
    val b_field = if (p.useField) Some(Vec(p.nField, new FieldIO(p.nAddrBit, p.nDataBit))) else None
    val b_hw = if (p.useHw) Some(Vec(p.nHart, new GenHwIO(p))) else None
     
    val i_slct = if (p.useFieldSlct) Some(Input(new SlctBus(p.nField, p.nPart, 1))) else None  
    val b_port  = Flipped(new MilkIO(p.pPort(0)))
    
    val b_mtimer = if (!p.useChamp) Some(Flipped(new TimerMMapIO())) else None
    val b_ltimer = if (p.useChamp) Some(Vec(p.nChampTrapLvl, Flipped(new TimerMMapIO()))) else None
    val b_ctimer = if (p.nCTimer > 0) Some(Vec(p.nCTimer, Flipped(new TimerMMapIO()))) else None

    val o_rdcycle = Output(Vec(p.nHart, Bool()))
    val i_hpc = Input(new HpcBus())
  })

  def isReqAddr(off: UInt): Bool = {
    val w_addr = Wire(UInt(p.nAddrBit.W))
    w_addr := BigInt(p.nAddrBase, 16).U + off
    return (w_req.ctrl.get.addr(COMMON.NBIT, 0) === w_addr(COMMON.NBIT, 0))
  }
  
  def isAckAddr(off: UInt): Bool = {
    val w_addr = Wire(UInt(p.nAddrBit.W))
    w_addr := BigInt(p.nAddrBase, 16).U + off
    return (w_ack.ctrl.get.addr(COMMON.NBIT, 0) === w_addr(COMMON.NBIT, 0))
  }

  val m_req = Module(new MilkReqSReg(p.pPort(0), true, p.useReqReg))
  val m_ack = Module(new GenSReg(p, new MilkReqBus(p.pPort(0)), UInt(p.nDataBit.W), true, false, false, true))
    
  val r_scratch = Reg(Vec(p.nScratch, UInt(32.W)))
  
  val w_wdata = Wire(UInt(p.nDataBit.W))
  
  // ******************************
  //        FIELD INTERFACE
  // ******************************
  val r_slct_req = Reg(new SlctBus(p.nField, p.nPart, 1))
  val r_slct_ack = Reg(new SlctBus(p.nField, p.nPart, 1))

  val w_slct_req = Wire(new SlctBus(p.nField, p.nPart, 1))
  val w_slct_ack = Wire(new SlctBus(p.nField, p.nPart, 1))

  if (p.useFieldSlct) {
    if (p.useReqReg) {
      w_slct_req := r_slct_req
    } else {
      w_slct_req := io.i_slct.get
    }    

    r_slct_ack := w_slct_req
    w_slct_ack := r_slct_ack
  } else {    
    w_slct_req := SLCT.ZERO
    w_slct_ack := SLCT.ZERO
  }

  // ******************************
  //         DEFAULT I/Os
  // ******************************
  if (p.useChamp) {
    for (tl <- 0 until p.nChampTrapLvl) {
      for (w <- 0 until 6) {
        io.b_ltimer.get(tl).wen(w) := false.B
      }
      io.b_ltimer.get(tl).wdata := w_wdata
    }
  } else {
    for (w <- 0 until 6) {
      io.b_mtimer.get.wen(w) := false.B
    }
    io.b_mtimer.get.wdata := w_wdata  
  }

  for (ct <- 0 until p.nCTimer) {
    for (w <- 0 until 6) {
      io.b_ctimer.get(ct).wen(w) := false.B
    }
    io.b_ctimer.get(ct).wdata := w_wdata
  }

  for (h <- 0 until p.nHart) {
    io.o_rdcycle(h) := false.B
  }

  // ******************************
  //              REQ
  // ******************************  
  val w_req = Wire(new GenSVBus(p, new MilkReqBus(p.pPort(0)), UInt(0.W)))

  val w_req_wait = Wire(Bool())  

  val w_req_wwait = Wire(Bool())
  val w_req_await = Wire(Bool())

  // ------------------------------
  //             PORT
  // ------------------------------
  if (p.useHw) m_req.io.b_hw.get <> io.b_hw.get
  m_req.io.b_port <> io.b_port.req
  if (p.useFieldSlct) m_req.io.i_slct.get := w_slct_req
  m_req.io.b_sout.ready := ~w_req_wait & ~w_req_await

  w_req.valid := m_req.io.b_sout.valid
  if (p.useField) w_req.field.get := m_req.io.b_sout.field.get
  w_req.hart := m_req.io.b_sout.hart
  w_req.ctrl.get := m_req.io.b_sout.ctrl.get
  if (p.readOnly) w_req.ctrl.get.op := OP.R

  // ------------------------------
  //             WAIT
  // ------------------------------  
  if (p.readOnly) {
    w_req_wwait := false.B
  } else {
    w_req_wwait := m_ack.io.o_val.valid(w_slct_req.field) & m_ack.io.o_val.ctrl.get(w_slct_req.field).wa & w_req.ctrl.get.ra
  }  

  w_req_wait := w_req_wwait

  // ------------------------------
  //             READ
  // ------------------------------
  val w_rdata = Wire(UInt(32.W))

  w_rdata := DontCare
  when (w_req.valid & w_req.ctrl.get.ra) {
    // ''''''''''''''''''''''''''''''
    //            32 BITS
    // ''''''''''''''''''''''''''''''
    if (p.useChamp) {
      // Level 0 Timer
      if (p.nChampTrapLvl > 0) {
        when (isReqAddr(CHAMP.L0TIMER_STATUS.U)) {
          w_rdata := io.b_ltimer.get(0).status
        }
        when (isReqAddr(CHAMP.L0TIMER_CONFIG.U)) {
          w_rdata := io.b_ltimer.get(0).config
        }
        when (isReqAddr(CHAMP.L0TIMER_CNT.U)) {
          w_rdata := io.b_ltimer.get(0).cnt(31, 0)
        }
        when (isReqAddr(CHAMP.L0TIMER_CNTH.U)) {
          w_rdata := io.b_ltimer.get(0).cnt(63, 32)
        }
        when (isReqAddr(CHAMP.L0TIMER_CMP.U)) {
          w_rdata := io.b_ltimer.get(0).cmp(31, 0)
        }
        when (isReqAddr(CHAMP.L0TIMER_CMPH.U)) {
          w_rdata := io.b_ltimer.get(0).cmp(63, 32)
        }
      }

      // Level 1 Timer
      if (p.nChampTrapLvl > 1) {
        when (isReqAddr(CHAMP.L0TIMER_STATUS.U)) {
          w_rdata := io.b_ltimer.get(1).status
        }
        when (isReqAddr(CHAMP.L0TIMER_CONFIG.U)) {
          w_rdata := io.b_ltimer.get(1).config
        }
        when (isReqAddr(CHAMP.L1TIMER_CNT.U)) {
          w_rdata := io.b_ltimer.get(1).cnt(31, 0)
        }
        when (isReqAddr(CHAMP.L1TIMER_CNTH.U)) {
          w_rdata := io.b_ltimer.get(1).cnt(63, 32)
        }
        when (isReqAddr(CHAMP.L1TIMER_CMP.U)) {
          w_rdata := io.b_ltimer.get(1).cmp(31, 0)
        }
        when (isReqAddr(CHAMP.L1TIMER_CMPH.U)) {
          w_rdata := io.b_ltimer.get(1).cmp(63, 32)
        }
      }
    } else {
      // Machine Timer
      when (isReqAddr(PRIV.MTIMER_STATUS.U)) {
        w_rdata := io.b_mtimer.get.status
      }
      when (isReqAddr(PRIV.MTIMER_CONFIG.U)) {
        w_rdata := io.b_mtimer.get.config
      }
      when (isReqAddr(PRIV.MTIMER_CNT.U)) {
        w_rdata := io.b_mtimer.get.cnt(31, 0)
      }
      when (isReqAddr(PRIV.MTIMER_CNTH.U)) {
        w_rdata := io.b_mtimer.get.cnt(63, 32)
      }
      when (isReqAddr(PRIV.MTIMER_CMP.U)) {
        w_rdata := io.b_mtimer.get.cmp(31, 0)
      }
      when (isReqAddr(PRIV.MTIMER_CMPH.U)) {
        w_rdata := io.b_mtimer.get.cmp(63, 32)
      } 
    }

    // CTimer
    for (ct <- 0 until p.nCTimer) {
      when (isReqAddr(COMMON.CTIMER_STATUS.U + (ct * COMMON.CTIMER_NBYTE).U)) {
        w_rdata := io.b_ctimer.get(ct).status
      }
      when (isReqAddr(COMMON.CTIMER_CONFIG.U + (ct * COMMON.CTIMER_NBYTE).U)) {
        w_rdata := io.b_ctimer.get(ct).config
      }
      when (isReqAddr(COMMON.CTIMER_CNT.U + (ct * COMMON.CTIMER_NBYTE).U)) {
        w_rdata := io.b_ctimer.get(ct).cnt(31, 0)
      }
      when (isReqAddr(COMMON.CTIMER_CNTH.U + (ct * COMMON.CTIMER_NBYTE).U)) {
        w_rdata := io.b_ctimer.get(ct).cnt(63, 32)
      }
      when (isReqAddr(COMMON.CTIMER_CMP.U + (ct * COMMON.CTIMER_NBYTE).U)) {
        w_rdata := io.b_ctimer.get(ct).cmp(31, 0)
      }
      when (isReqAddr(COMMON.CTIMER_CMPH.U + (ct * COMMON.CTIMER_NBYTE).U)) {
        w_rdata := io.b_ctimer.get(ct).cmp(63, 32)
      }
    }

    // Scratch
    for (s <- 0 until p.nScratch) {
      when (isReqAddr(COMMON.SCRATCH.U + (s * 4).U)) {
        w_rdata := r_scratch(s)
      }
    }

    // HPM

    // HPC Base counter
    when (isReqAddr(COMMON.HPC_CYCLE.U)) {
      w_rdata := io.i_hpc.cycle
    } 
    when (isReqAddr(COMMON.HPC_CYCLEH.U)) {
      w_rdata := io.i_hpc.cycle(63, 32)
    } 
    when (isReqAddr(COMMON.HPC_TIME.U)) {
      w_rdata := io.i_hpc.time
    } 
    when (isReqAddr(COMMON.HPC_TIMEH.U)) {
      w_rdata := io.i_hpc.time(63, 32)
    } 
    when (isReqAddr(COMMON.HPC_INSTRET.U)) {
      io.o_rdcycle(w_req.hart) := true.B
      w_rdata := io.i_hpc.instret
    } 
    when (isReqAddr(COMMON.HPC_INSTRETH.U)) {
      w_rdata := io.i_hpc.instret(63, 32)
    } 

    // HPC Instruction: type
    for (str <- p.hasHpmList) {
      if (List("ALU", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_ALU.U)) {
          w_rdata := io.i_hpc.alu
        } 
        when (isReqAddr(COMMON.HPC_ALUH.U)) {
          w_rdata := io.i_hpc.alu(63, 32)
        } 
      }
      if (List("BRU", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_BRU.U)) {
          w_rdata := io.i_hpc.bru
        } 
        when (isReqAddr(COMMON.HPC_BRUH.U)) {
          w_rdata := io.i_hpc.bru(63, 32)
        } 
      }
      if (List("MUL", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_MUL.U)) {
          w_rdata := io.i_hpc.mul
        } 
        when (isReqAddr(COMMON.HPC_MULH.U)) {
          w_rdata := io.i_hpc.mul(63, 32)
        } 
      }
      if (List("DIV", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_DIV.U)) {
          w_rdata := io.i_hpc.div
        } 
        when (isReqAddr(COMMON.HPC_DIVH.U)) {
          w_rdata := io.i_hpc.div(63, 32)
        } 
      }
      if (List("LD", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_LD.U)) {
          w_rdata := io.i_hpc.ld
        } 
        when (isReqAddr(COMMON.HPC_LDH.U)) {
          w_rdata := io.i_hpc.ld(63, 32)
        } 
      }
      if (List("ST", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_ST.U)) {
          w_rdata := io.i_hpc.st
        } 
        when (isReqAddr(COMMON.HPC_STH.U)) {
          w_rdata := io.i_hpc.st(63, 32)
        } 
      }
      if (List("BR", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_BR.U)) {
          w_rdata := io.i_hpc.br
        } 
        when (isReqAddr(COMMON.HPC_BRH.U)) {
          w_rdata := io.i_hpc.br(63, 32)
        } 
      }
      if (List("BRFOR", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_BRFOR.U)) {
          w_rdata := io.i_hpc.brfor
        } 
        when (isReqAddr(COMMON.HPC_BRFORH.U)) {
          w_rdata := io.i_hpc.brfor(63, 32)
        } 
      }
      if (List("BRBACK", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_BRBACK.U)) {
          w_rdata := io.i_hpc.brback
        } 
        when (isReqAddr(COMMON.HPC_BRBACKH.U)) {
          w_rdata := io.i_hpc.brback(63, 32)
        } 
      }
      if (List("JAL", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_JAL.U)) {
          w_rdata := io.i_hpc.jal
        } 
        when (isReqAddr(COMMON.HPC_JALH.U)) {
          w_rdata := io.i_hpc.jal(63, 32)
        } 
      }
      if (List("JALR", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_JALR.U)) {
          w_rdata := io.i_hpc.jalr
        } 
        when (isReqAddr(COMMON.HPC_JALRH.U)) {
          w_rdata := io.i_hpc.jalr(63, 32)
        } 
      }
      if (List("CALL", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_CALL.U)) {
          w_rdata := io.i_hpc.call
        } 
        when (isReqAddr(COMMON.HPC_CALLH.U)) {
          w_rdata := io.i_hpc.call(63, 32)
        } 
      }
      if (List("RET", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_RET.U)) {
          w_rdata := io.i_hpc.ret
        } 
        when (isReqAddr(COMMON.HPC_RETH.U)) {
          w_rdata := io.i_hpc.ret(63, 32)
        } 
      }
      if (List("RDCYCLE", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_RDCYCLE.U)) {
          w_rdata := io.i_hpc.rdcycle
        } 
        when (isReqAddr(COMMON.HPC_RDCYCLEH.U)) {
          w_rdata := io.i_hpc.rdcycle(63, 32)
        } 
      }
      if (List("CFLUSH", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_CFLUSH.U)) {
          w_rdata := io.i_hpc.cflush
        } 
        when (isReqAddr(COMMON.HPC_CFLUSHH.U)) {
          w_rdata := io.i_hpc.cflush(63, 32)
        } 
      }
    }

    // HPC Instruction: extension
    for (str <- p.hasHpmList) {
    }
    
    // HPC Instruction: information
    for (str <- p.hasHpmList) {
      if (List("I16", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_I16.U)) {
          w_rdata := io.i_hpc.i16
        } 
        when (isReqAddr(COMMON.HPC_I16H.U)) {
          w_rdata := io.i_hpc.i16(63, 32)
        } 
      }
      if (List("I32", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_I32.U)) {
          w_rdata := io.i_hpc.i32
        } 
        when (isReqAddr(COMMON.HPC_I32H.U)) {
          w_rdata := io.i_hpc.i32(63, 32)
        } 
      }
      if (List("RPORT0", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_RPORT0.U)) {
          w_rdata := io.i_hpc.rport0
        } 
        when (isReqAddr(COMMON.HPC_RPORT0H.U)) {
          w_rdata := io.i_hpc.rport0(63, 32)
        } 
      }
      if (List("RPORT1", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_RPORT1.U)) {
          w_rdata := io.i_hpc.rport1
        } 
        when (isReqAddr(COMMON.HPC_RPORT1H.U)) {
          w_rdata := io.i_hpc.rport1(63, 32)
        } 
      }
      if (List("RPORT2", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_RPORT2.U)) {
          w_rdata := io.i_hpc.rport2
        } 
        when (isReqAddr(COMMON.HPC_RPORT2H.U)) {
          w_rdata := io.i_hpc.rport2(63, 32)
        } 
      }
    }
    
    // HPC Pipeline: event
    for (str <- p.hasHpmList) {
      if (List("BRTAKEN", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_BRTAKEN.U)) {
          w_rdata := io.i_hpc.brtaken
        } 
        when (isReqAddr(COMMON.HPC_BRTAKENH.U)) {
          w_rdata := io.i_hpc.brtaken(63, 32)
        } 
      }
      if (List("BRFORTAKEN", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_BRFORTAKEN.U)) {
          w_rdata := io.i_hpc.brfortaken
        } 
        when (isReqAddr(COMMON.HPC_BRFORTAKENH.U)) {
          w_rdata := io.i_hpc.brfortaken(63, 32)
        } 
      }
      if (List("BRBACKTAKEN", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_BRBACKTAKEN.U)) {
          w_rdata := io.i_hpc.brbacktaken
        } 
        when (isReqAddr(COMMON.HPC_BRBACKTAKENH.U)) {
          w_rdata := io.i_hpc.brbacktaken(63, 32)
        } 
      }
      if (List("BRNOT", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_BRNOT.U)) {
          w_rdata := io.i_hpc.brnot
        } 
        when (isReqAddr(COMMON.HPC_BRNOTH.U)) {
          w_rdata := io.i_hpc.brnot(63, 32)
        } 
      }
      if (List("BRFORNOT", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_BRFORNOT.U)) {
          w_rdata := io.i_hpc.brfornot
        } 
        when (isReqAddr(COMMON.HPC_BRFORNOTH.U)) {
          w_rdata := io.i_hpc.brfornot(63, 32)
        } 
      }
      if (List("BRBACKNOT", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_BRBACKNOT.U)) {
          w_rdata := io.i_hpc.brbacknot
        } 
        when (isReqAddr(COMMON.HPC_BRBACKNOTH.U)) {
          w_rdata := io.i_hpc.brbacknot(63, 32)
        } 
      }
      if (List("MISPRED", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_MISPRED.U)) {
          w_rdata := io.i_hpc.mispred
        } 
        when (isReqAddr(COMMON.HPC_MISPREDH.U)) {
          w_rdata := io.i_hpc.mispred(63, 32)
        } 
      }
      if (List("MISBR", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_MISBR.U)) {
          w_rdata := io.i_hpc.misbr
        } 
        when (isReqAddr(COMMON.HPC_MISBRH.U)) {
          w_rdata := io.i_hpc.misbr(63, 32)
        } 
      }
      if (List("MISBRTAKEN", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_MISBRTAKEN.U)) {
          w_rdata := io.i_hpc.misbrtaken
        } 
        when (isReqAddr(COMMON.HPC_MISBRTAKENH.U)) {
          w_rdata := io.i_hpc.misbrtaken(63, 32)
        } 
      }
      if (List("MISBRFORTAKEN", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_MISBRFORTAKEN.U)) {
          w_rdata := io.i_hpc.misbrfortaken
        } 
        when (isReqAddr(COMMON.HPC_MISBRFORTAKENH.U)) {
          w_rdata := io.i_hpc.misbrfortaken(63, 32)
        } 
      }
      if (List("MISBRBACKTAKEN", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_MISBRBACKTAKEN.U)) {
          w_rdata := io.i_hpc.misbrbacktaken
        } 
        when (isReqAddr(COMMON.HPC_MISBRBACKTAKENH.U)) {
          w_rdata := io.i_hpc.misbrbacktaken(63, 32)
        } 
      }
      if (List("MISBRNOT", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_MISBRNOT.U)) {
          w_rdata := io.i_hpc.misbrnot
        } 
        when (isReqAddr(COMMON.HPC_MISBRNOTH.U)) {
          w_rdata := io.i_hpc.misbrnot(63, 32)
        } 
      }
      if (List("MISBRFORNOT", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_MISBRFORNOT.U)) {
          w_rdata := io.i_hpc.misbrfornot
        } 
        when (isReqAddr(COMMON.HPC_MISBRFORNOTH.U)) {
          w_rdata := io.i_hpc.misbrfornot(63, 32)
        } 
      }
      if (List("MISBRBACKNOT", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_MISBRBACKNOT.U)) {
          w_rdata := io.i_hpc.misbrbacknot
        } 
        when (isReqAddr(COMMON.HPC_MISBRBACKNOTH.U)) {
          w_rdata := io.i_hpc.misbrbacknot(63, 32)
        } 
      }
      if (List("MISJALR", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_MISJALR.U)) {
          w_rdata := io.i_hpc.misjalr
        } 
        when (isReqAddr(COMMON.HPC_MISJALRH.U)) {
          w_rdata := io.i_hpc.misjalr(63, 32)
        } 
      }
      if (List("MISCALL", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_MISCALL.U)) {
          w_rdata := io.i_hpc.miscall
        } 
        when (isReqAddr(COMMON.HPC_MISCALLH.U)) {
          w_rdata := io.i_hpc.miscall(63, 32)
        } 
      }
      if (List("MISRET", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_MISRET.U)) {
          w_rdata := io.i_hpc.misret
        } 
        when (isReqAddr(COMMON.HPC_MISRETH.U)) {
          w_rdata := io.i_hpc.misret(63, 32)
        } 
      }
      if (List("IPART", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_IPART.U)) {
          w_rdata := io.i_hpc.ipart
        } 
        when (isReqAddr(COMMON.HPC_IPARTH.U)) {
          w_rdata := io.i_hpc.ipart(63, 32)
        } 
      }
      if (List("IFULL", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_IFULL.U)) {
          w_rdata := io.i_hpc.ifull
        } 
        when (isReqAddr(COMMON.HPC_IFULLH.U)) {
          w_rdata := io.i_hpc.ifull(63, 32)
        } 
      }
      if (List("IDEAD", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_IDEAD.U)) {
          w_rdata := io.i_hpc.idead
        } 
        when (isReqAddr(COMMON.HPC_IDEADH.U)) {
          w_rdata := io.i_hpc.idead(63, 32)
        } 
      }
    }
    
    // HPC Pipeline: wait
    for (str <- p.hasHpmList) {
      if (List("WAITSRC", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_WAITSRC.U)) {
          w_rdata := io.i_hpc.waitsrc
        } 
        when (isReqAddr(COMMON.HPC_WAITSRCH.U)) {
          w_rdata := io.i_hpc.waitsrc(63, 32)
        } 
      }
    }
    for (str <- p.hasHpmList) {
      if (List("WAITMUL", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_WAITMUL.U)) {
          w_rdata := io.i_hpc.waitmul
        } 
        when (isReqAddr(COMMON.HPC_WAITMULH.U)) {
          w_rdata := io.i_hpc.waitmul(63, 32)
        } 
      }
    }
    for (str <- p.hasHpmList) {
      if (List("WAITDIV", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_WAITDIV.U)) {
          w_rdata := io.i_hpc.waitdiv
        } 
        when (isReqAddr(COMMON.HPC_WAITDIVH.U)) {
          w_rdata := io.i_hpc.waitdiv(63, 32)
        } 
      }
    }
    for (str <- p.hasHpmList) {
      if (List("WAITDREQ", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_WAITDREQ.U)) {
          w_rdata := io.i_hpc.waitdreq
        } 
        when (isReqAddr(COMMON.HPC_WAITDREQH.U)) {
          w_rdata := io.i_hpc.waitdreq(63, 32)
        } 
      }
    }
    for (str <- p.hasHpmList) {
      if (List("WAITDACK", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_WAITDACK.U)) {
          w_rdata := io.i_hpc.waitdack
        } 
        when (isReqAddr(COMMON.HPC_WAITDACKH.U)) {
          w_rdata := io.i_hpc.waitdack(63, 32)
        } 
      }
    }
    
    // HPC Pipeline: empty
    for (str <- p.hasHpmList) {
      if (List("EIMISALIGN", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_EIMISALIGN.U)) {
          w_rdata := io.i_hpc.eimisalign
        } 
        when (isReqAddr(COMMON.HPC_EIMISALIGNH.U)) {
          w_rdata := io.i_hpc.eimisalign(63, 32)
        } 
      }
      if (List("EFETCH", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_EFETCH.U)) {
          w_rdata := io.i_hpc.efetch
        } 
        when (isReqAddr(COMMON.HPC_EFETCHH.U)) {
          w_rdata := io.i_hpc.efetch(63, 32)
        } 
      }
      if (List("ECOMMIT", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_ECOMMIT.U)) {
          w_rdata := io.i_hpc.ecommit
        } 
        when (isReqAddr(COMMON.HPC_ECOMMITH.U)) {
          w_rdata := io.i_hpc.ecommit(63, 32)
        } 
      }
    }
    
    // HPC Memory: cache
    for (str <- p.hasHpmList) {
      if (List("L1IHIT", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_L1IHIT.U)) {
          w_rdata := io.i_hpc.l1ihit
        } 
        when (isReqAddr(COMMON.HPC_L1IHITH.U)) {
          w_rdata := io.i_hpc.l1ihit(63, 32)
        } 
      }
      if (List("L1IMISS", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_L1IMISS.U)) {
          w_rdata := io.i_hpc.l1imiss
        } 
        when (isReqAddr(COMMON.HPC_L1IMISSH.U)) {
          w_rdata := io.i_hpc.l1imiss(63, 32)
        } 
      }
      if (List("L1IPFTCH", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_L1IPFTCH.U)) {
          w_rdata := io.i_hpc.l1ipftch
        } 
        when (isReqAddr(COMMON.HPC_L1IPFTCHH.U)) {
          w_rdata := io.i_hpc.l1ipftch(63, 32)
        } 
      }
      if (List("L1DHIT", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_L1DHIT.U)) {
          w_rdata := io.i_hpc.l1dhit
        } 
        when (isReqAddr(COMMON.HPC_L1DHITH.U)) {
          w_rdata := io.i_hpc.l1dhit(63, 32)
        } 
      }
      if (List("L1DMISS", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_L1DMISS.U)) {
          w_rdata := io.i_hpc.l1dmiss
        } 
        when (isReqAddr(COMMON.HPC_L1DMISSH.U)) {
          w_rdata := io.i_hpc.l1dmiss(63, 32)
        } 
      }
      if (List("L1DPFTCH", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_L1DPFTCH.U)) {
          w_rdata := io.i_hpc.l1dpftch
        } 
        when (isReqAddr(COMMON.HPC_L1DPFTCHH.U)) {
          w_rdata := io.i_hpc.l1dpftch(63, 32)
        } 
      }
      if (List("L2HIT", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_L2HIT.U)) {
          w_rdata := io.i_hpc.l2hit
        } 
        when (isReqAddr(COMMON.HPC_L2HITH.U)) {
          w_rdata := io.i_hpc.l2hit(63, 32)
        } 
      }
      if (List("L2MISS", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_L2MISS.U)) {
          w_rdata := io.i_hpc.l2miss
        } 
        when (isReqAddr(COMMON.HPC_L2MISSH.U)) {
          w_rdata := io.i_hpc.l2miss(63, 32)
        } 
      }
      if (List("L2PFTCH", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_L2PFTCH.U)) {
          w_rdata := io.i_hpc.l2pftch
        } 
        when (isReqAddr(COMMON.HPC_L2PFTCHH.U)) {
          w_rdata := io.i_hpc.l2pftch(63, 32)
        } 
      }
    }
    
    // HPC Time window
    for (str <- p.hasHpmList) {
      if (List("W100INSTRET", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_W100INSTRET.U)) {
          w_rdata := io.i_hpc.w100instret
        } 
        when (isReqAddr(COMMON.HPC_W100INSTRETH.U)) {
          w_rdata := io.i_hpc.w100instret(63, 32)
        } 
      }
      if (List("W100RDCYCLE", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_W100RDCYCLE.U)) {
          w_rdata := io.i_hpc.w100rdcycle
        } 
        when (isReqAddr(COMMON.HPC_W100RDCYCLEH.U)) {
          w_rdata := io.i_hpc.w100rdcycle(63, 32)
        } 
      }
      if (List("W100CFLUSH", "ALL").contains(str)) {
        when (isReqAddr(COMMON.HPC_W100CFLUSH.U)) {
          w_rdata := io.i_hpc.w100cflush
        } 
        when (isReqAddr(COMMON.HPC_W100CFLUSHH.U)) {
          w_rdata := io.i_hpc.w100cflush(63, 32)
        } 
      }
    }
    
    // HPC Others
    for (str <- p.hasHpmList) {
    }

    // ''''''''''''''''''''''''''''''
    //            64 BITS
    // ''''''''''''''''''''''''''''''
    if (p.nDataBit == 64) {
      when (w_req.ctrl.get.size === SIZE.B8.U) {
        if (p.useChamp) {
          // Level 0 Timer
          if (p.nChampTrapLvl > 0) {
            when (isReqAddr(CHAMP.L0TIMER_CNT.U)) {
              w_rdata := io.b_ltimer.get(0).cnt
            }
            when (isReqAddr(CHAMP.L0TIMER_CMP.U)) {
              w_rdata := io.b_ltimer.get(0).cmp
            }
          }

          // Level 1 Timer
          if (p.nChampTrapLvl > 1) {
            when (isReqAddr(CHAMP.L1TIMER_CNT.U)) {
              w_rdata := io.b_ltimer.get(1).cnt
            }
            when (isReqAddr(CHAMP.L1TIMER_CMP.U)) {
              w_rdata := io.b_ltimer.get(1).cmp
            }
          }
        } else {
          // Machine Timer
          when (isReqAddr(PRIV.MTIMER_CNT.U)) {
            w_rdata := io.b_mtimer.get.cnt
          }
          when (isReqAddr(PRIV.MTIMER_CMP.U)) {
            w_rdata := io.b_mtimer.get.cmp
          }      
        }

        // CTimer
        for (ct <- 0 until p.nCTimer) {
          when (isReqAddr(COMMON.CTIMER_CNT.U + (ct * COMMON.CTIMER_NBYTE).U)) {
            w_rdata := io.b_ctimer.get(ct).cnt
          }
          when (isReqAddr(COMMON.CTIMER_CMP.U + (ct * COMMON.CTIMER_NBYTE).U)) {
            w_rdata := io.b_ctimer.get(ct).cmp
          }          
        }

        // Scratch
        for (s <- 0 until (p.nScratch / 2)) {
          when (isReqAddr(COMMON.SCRATCH.U + (s * 8).U)) {
            w_rdata := Cat(r_scratch(s * 2 + 1), r_scratch(s * 2))
          }
        }
      }
    }
  }

  // ******************************
  //             ACK
  // ******************************  
  val w_ack = Wire(new GenSVBus(p, new MilkReqBus(p.pPort(0)), UInt(p.nDataBit.W)))  

  val w_ack_pwait = Wire(Bool())
  val w_milk_wwait = Wire(Bool())
  val w_milk_rwait = Wire(Bool())
  
  // ------------------------------
  //           REGISTER
  // ------------------------------  
  if (p.useHw) m_ack.io.b_hw.get <> io.b_hw.get

  w_req_await := ~m_ack.io.b_sin.ready
  if (p.useFieldSlct) m_ack.io.i_slct_in.get := w_slct_req
  m_ack.io.b_sin.valid := w_req.valid & ~w_req_wait
  if (p.useField) m_ack.io.b_sin.field.get := w_req.field.get
  m_ack.io.b_sin.hart := w_req.hart
  m_ack.io.b_sin.ctrl.get := w_req.ctrl.get
  m_ack.io.b_sin.data.get := w_rdata

  m_ack.io.b_sout.ready := ~w_ack_pwait
  if (p.useFieldSlct) m_ack.io.i_slct_out.get := w_slct_ack
  w_ack.valid := m_ack.io.b_sout.valid
  if (p.useField) w_ack.field.get := m_ack.io.b_sout.field.get
  w_ack.hart := m_ack.io.b_sout.hart
  w_ack.ctrl.get := m_ack.io.b_sout.ctrl.get
  w_ack.data.get := m_ack.io.b_sout.data.get

  // ------------------------------
  //             PORT
  // ------------------------------
  val m_wmilk = if (!p.readOnly) Some(Module(new MilkDataSReg(p.pPort(0), true))) else None

  // Write
  if (!p.readOnly) {
    if (p.useHw) m_wmilk.get.io.b_hw.get <> io.b_hw.get

    m_wmilk.get.io.b_port <> io.b_port.write

    if (p.useFieldSlct) m_wmilk.get.io.i_slct.get := w_slct_ack
    m_wmilk.get.io.b_sout.ready := w_ack.valid & w_ack.ctrl.get.wa

    w_wdata := m_wmilk.get.io.b_sout.data.get

  } else {
    for (fs <- 0 until p.nFieldSlct) {
      io.b_port.write.ready(fs) := false.B
    }
    w_wdata := DontCare
  }

  // Read
  io.b_port.read.valid := w_ack.valid & w_ack.ctrl.get.ra
  if (p.useFieldSlct) io.b_port.read.field.get := w_slct_ack.field else if (p.useField) io.b_port.read.field.get := w_ack.field.get
  io.b_port.read.hart := w_ack.hart 
  io.b_port.read.data := w_ack.data.get 

  // ------------------------------
  //            WRITE
  // ------------------------------
  if (!p.readOnly) {
    when (w_ack.valid & w_ack.ctrl.get.wo & ~w_ack_pwait) {
      // ''''''''''''''''''''''''''''''
      //            32 BITS
      // ''''''''''''''''''''''''''''''
      if (p.useChamp) {
        // Level 0 Timer
        if (p.nChampTrapLvl > 0) {
          when (io.b_field.get(w_ack.field.get).tl(0)) {
            io.b_ltimer.get(0).wen(1) := (isAckAddr(CHAMP.L0TIMER_CONFIG.U))
            io.b_ltimer.get(0).wen(2) := (isAckAddr(CHAMP.L0TIMER_CNT.U))
            io.b_ltimer.get(0).wen(3) := (isAckAddr(CHAMP.L0TIMER_CNTH.U))
            io.b_ltimer.get(0).wen(4) := (isAckAddr(CHAMP.L0TIMER_CMP.U))
            io.b_ltimer.get(0).wen(5) := (isAckAddr(CHAMP.L0TIMER_CMPH.U))
          }
        }

        // Level 1 Timer
        if (p.nChampTrapLvl > 1) {
          when (io.b_field.get(w_ack.field.get).tl(1)) {
            io.b_ltimer.get(1).wen(1) := (isAckAddr(CHAMP.L1TIMER_CONFIG.U))
            io.b_ltimer.get(1).wen(2) := (isAckAddr(CHAMP.L1TIMER_CNT.U))
            io.b_ltimer.get(1).wen(3) := (isAckAddr(CHAMP.L1TIMER_CNTH.U))
            io.b_ltimer.get(1).wen(4) := (isAckAddr(CHAMP.L1TIMER_CMP.U))
            io.b_ltimer.get(1).wen(5) := (isAckAddr(CHAMP.L1TIMER_CMPH.U))
          }
        }  
      } else {
        // Machine Timer
        io.b_mtimer.get.wen(1) := (isAckAddr(PRIV.MTIMER_CONFIG.U))
        io.b_mtimer.get.wen(2) := (isAckAddr(PRIV.MTIMER_CNT.U))
        io.b_mtimer.get.wen(3) := (isAckAddr(PRIV.MTIMER_CNTH.U))
        io.b_mtimer.get.wen(4) := (isAckAddr(PRIV.MTIMER_CMP.U))
        io.b_mtimer.get.wen(5) := (isAckAddr(PRIV.MTIMER_CMPH.U)) 
      }

      // CTimer
      for (ct <- 0 until p.nCTimer) {
        io.b_ctimer.get(ct).wen(1) := (isAckAddr(COMMON.CTIMER_CONFIG.U + (ct * COMMON.CTIMER_NBYTE).U))
        io.b_ctimer.get(ct).wen(2) := (isAckAddr(COMMON.CTIMER_CNT.U + (ct * COMMON.CTIMER_NBYTE).U))
        io.b_ctimer.get(ct).wen(3) := (isAckAddr(COMMON.CTIMER_CNTH.U + (ct * COMMON.CTIMER_NBYTE).U))
        io.b_ctimer.get(ct).wen(4) := (isAckAddr(COMMON.CTIMER_CMP.U + (ct * COMMON.CTIMER_NBYTE).U))
        io.b_ctimer.get(ct).wen(5) := (isAckAddr(COMMON.CTIMER_CMPH.U + (ct * COMMON.CTIMER_NBYTE).U))
      }

      // Scratch
      for (s <- 0 until p.nScratch) {
        when (isAckAddr(COMMON.SCRATCH.U + (s * 4).U)) {
          r_scratch(s) := w_wdata(31, 0)
        }
      }

      // ''''''''''''''''''''''''''''''
      //            64 BITS
      // ''''''''''''''''''''''''''''''
      if (p.nDataBit == 64) {
        when (w_ack.ctrl.get.size === SIZE.B8.U) {
          if (p.useChamp) {
            // Level 0 Timer
            if (p.nChampTrapLvl > 0) {
              when (io.b_field.get(w_ack.field.get).tl(0)) {
                io.b_ltimer.get(0).wen(2) := (isAckAddr(CHAMP.L0TIMER_CNT.U))
                io.b_ltimer.get(0).wen(4) := (isAckAddr(CHAMP.L0TIMER_CMP.U))
              }
            }

            // Level 1 Timer
            if (p.nChampTrapLvl > 0) {
              when (io.b_field.get(w_ack.field.get).tl(1)) {
                io.b_ltimer.get(1).wen(2) := (isAckAddr(CHAMP.L1TIMER_CNT.U))
                io.b_ltimer.get(1).wen(4) := (isAckAddr(CHAMP.L1TIMER_CMP.U))
              }
            }
          } else {
            // Machine Timer
            io.b_mtimer.get.wen(2) := (isAckAddr(PRIV.MTIMER_CNT.U))
            io.b_mtimer.get.wen(4) := (isAckAddr(PRIV.MTIMER_CMP.U)) 
          }

          // CTimer
          for (ct <- 0 until p.nCTimer) {
            io.b_ctimer.get(ct).wen(2) := (isAckAddr(COMMON.CTIMER_CNT.U + (ct * COMMON.CTIMER_NBYTE).U))
            io.b_ctimer.get(ct).wen(4) := (isAckAddr(COMMON.CTIMER_CMP.U + (ct * COMMON.CTIMER_NBYTE).U))
          }

          // Scratch
          for (s <- 0 until (p.nScratch / 2)) {
            when (isAckAddr(COMMON.SCRATCH.U + (s * 8).U)) {
              r_scratch(s * 2 + 1) := w_wdata(63, 32)
            }
          }
        }
      }

    }
  }

  // ------------------------------
  //             WAIT
  // ------------------------------
  if (!p.readOnly) w_milk_wwait := w_ack.ctrl.get.wa & ~m_wmilk.get.io.b_sout.valid else w_milk_wwait := false.B
  w_milk_rwait := w_ack.ctrl.get.ra & ~io.b_port.read.ready(w_slct_ack.field) 

  w_ack_pwait := w_ack.valid & (w_milk_wwait | w_milk_rwait)

  // ******************************
  //              I/Os
  // ******************************

  // ******************************
  //               HW
  // ******************************
  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      if (!p.readOnly)  {
        io.b_hw.get(h).free := m_req.io.b_hw.get(h).free & m_ack.io.b_hw.get(h).free & m_wmilk.get.io.b_hw.get(h).free
      } else {
        io.b_hw.get(h).free := m_req.io.b_hw.get(h).free & m_ack.io.b_hw.get(h).free      
      }
    }
  }

  // ******************************
  //             FIELD
  // ******************************
  if (p.useField) {
    for (f <- 0 until p.nField) {
      io.b_field.get(f).free := (~m_req.io.b_sout.valid | (f.U =/= m_req.io.b_sout.field.get)) & (~m_req.io.b_sout.valid | (f.U =/= m_req.io.b_sout.field.get))
    }
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    dontTouch(io.b_port)
  } 
}

object MMap extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new MMap(IOCoreConfigBase),
    firtoolOpts = Array.concat(
      Array(
        "--disable-all-randomization",
        "--strip-debug-info",
        "--split-verilog"
      ),
      args
    )      
  )
}