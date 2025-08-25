/*
 * File: hpm.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-20 03:34:17 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.hpm

import chisel3._
import chisel3.util._
import Array._

import herd.common.core.{HpcBus,HpcPipelineBus,HpcMemoryBus}
import herd.io.periph._


class Hpm(p: HpmParams) extends Module {  
  val io = IO( new Bundle {
    val b_mmap = new PeriphMMapIO(p)

    val i_pipe = Input(Vec(p.nHart, new HpcPipelineBus(p.nBackPort, p.nRrWait, p.nMul, p.nDiv, p.nLsuPort, p.nCommit)))
    val i_mem = Input(Vec(p.nHart, new HpcMemoryBus(p.nL1IPort, p.nL1DPort, p.nL2Port)))

    val o_csr = Output(Vec(p.nHart, Vec(32, UInt(64.W))))    

    val o_sim = if (p.isSim) Some(Output(Vec(p.nHart, new HpcBus()))) else None
  })

  val init_hpc = Wire(Vec(p.nHart, new HpcBus()))

  init_hpc := 0.U.asTypeOf(init_hpc)

  val r_hpc = RegInit(init_hpc)
  val r_rdata = Reg(UInt(p.nMMapDataBit.W))

  val w_rdcycle = Wire(Vec(p.nHart, Bool()))

  // ******************************
  //              READ
  // ******************************
  io.b_mmap.read.data := r_rdata

  r_rdata := 0.U
  w_rdcycle := 0.U.asTypeOf(w_rdcycle)
  switch (io.b_mmap.read.addr) {
    is (ADDR.HPC_CYCLE.U) {
      r_rdata := r_hpc(0).cycle
    }
    is (ADDR.HPC_CYCLEH.U) {
      r_rdata := r_hpc(0).cycle(63, 32)
    }
    is (ADDR.HPC_TIME.U) {
      r_rdata := r_hpc(0).time
    }
    is (ADDR.HPC_TIMEH.U) {
      r_rdata := r_hpc(0).time(63, 32)
    }
    is (ADDR.HPC_INSTRET.U) {
      r_rdata := r_hpc(0).instret
    }
    is (ADDR.HPC_INSTRETH.U) {
      r_rdata := r_hpc(0).instret(63, 32)
    }
    is (ADDR.HPC_ALU.U) {
      r_rdata := r_hpc(0).alu
    }
    is (ADDR.HPC_ALUH.U) {
      r_rdata := r_hpc(0).alu(63, 32)
    }
    is (ADDR.HPC_BRU.U) {
      r_rdata := r_hpc(0).bru
    }
    is (ADDR.HPC_BRUH.U) {
      r_rdata := r_hpc(0).bru(63, 32)
    }
    is (ADDR.HPC_MUL.U) {
      r_rdata := r_hpc(0).mul
    }
    is (ADDR.HPC_MULH.U) {
      r_rdata := r_hpc(0).mul(63, 32)
    }
    is (ADDR.HPC_DIV.U) {
      r_rdata := r_hpc(0).div
    }
    is (ADDR.HPC_DIVH.U) {
      r_rdata := r_hpc(0).div(63, 32)
    }
    is (ADDR.HPC_LD.U) {
      r_rdata := r_hpc(0).ld
    }
    is (ADDR.HPC_LDH.U) {
      r_rdata := r_hpc(0).ld(63, 32)
    }
    is (ADDR.HPC_ST.U) {
      r_rdata := r_hpc(0).st
    }
    is (ADDR.HPC_STH.U) {
      r_rdata := r_hpc(0).st(63, 32)
    }
    is (ADDR.HPC_BR.U) {
      r_rdata := r_hpc(0).br
    }
    is (ADDR.HPC_BRH.U) {
      r_rdata := r_hpc(0).br(63, 32)
    }
    is (ADDR.HPC_BRFOR.U) {
      r_rdata := r_hpc(0).brfor
    }
    is (ADDR.HPC_BRFORH.U) {
      r_rdata := r_hpc(0).brfor(63, 32)
    }
    is (ADDR.HPC_BRBACK.U) {
      r_rdata := r_hpc(0).brback
    }
    is (ADDR.HPC_BRBACKH.U) {
      r_rdata := r_hpc(0).brback(63, 32)
    }
    is (ADDR.HPC_JAL.U) {
      r_rdata := r_hpc(0).jal
    }
    is (ADDR.HPC_JALH.U) {
      r_rdata := r_hpc(0).jal(63, 32)
    }
    is (ADDR.HPC_JALR.U) {
      r_rdata := r_hpc(0).jalr
    }
    is (ADDR.HPC_JALRH.U) {
      r_rdata := r_hpc(0).jalr(63, 32)
    }
    is (ADDR.HPC_CALL.U) {
      r_rdata := r_hpc(0).call
    }
    is (ADDR.HPC_CALLH.U) {
      r_rdata := r_hpc(0).call(63, 32)
    }
    is (ADDR.HPC_RET.U) {
      r_rdata := r_hpc(0).ret
    }
    is (ADDR.HPC_RETH.U) {
      r_rdata := r_hpc(0).ret(63, 32)
    }
    is (ADDR.HPC_RDCYCLE.U) {
      r_rdata := r_hpc(0).rdcycle
      w_rdcycle(io.b_mmap.read.exec.hart) := io.b_mmap.read.en.orR
    }
    is (ADDR.HPC_RDCYCLEH.U) {
      r_rdata := r_hpc(0).rdcycle(63, 32)
      w_rdcycle(io.b_mmap.read.exec.hart) := io.b_mmap.read.en.orR
    }
    is (ADDR.HPC_CFLUSH.U) {
      r_rdata := r_hpc(0).cflush
    }
    is (ADDR.HPC_CFLUSHH.U) {
      r_rdata := r_hpc(0).cflush(63, 32)
    }
    is (ADDR.HPC_I16.U) {
      r_rdata := r_hpc(0).i16
    }
    is (ADDR.HPC_I16H.U) {
      r_rdata := r_hpc(0).i16(63, 32)
    }
    is (ADDR.HPC_I32.U) {
      r_rdata := r_hpc(0).i32
    }
    is (ADDR.HPC_I32H.U) {
      r_rdata := r_hpc(0).i32(63, 32)
    }
    is (ADDR.HPC_RPORT0.U) {
      r_rdata := r_hpc(0).rport0
    }
    is (ADDR.HPC_RPORT0H.U) {
      r_rdata := r_hpc(0).rport0(63, 32)
    }
    is (ADDR.HPC_RPORT1.U) {
      r_rdata := r_hpc(0).rport1
    }
    is (ADDR.HPC_RPORT1H.U) {
      r_rdata := r_hpc(0).rport1(63, 32)
    }
    is (ADDR.HPC_RPORT2.U) {
      r_rdata := r_hpc(0).rport2
    }
    is (ADDR.HPC_RPORT2H.U) {
      r_rdata := r_hpc(0).rport2(63, 32)
    }
    is (ADDR.HPC_BRTAKEN.U) {
      r_rdata := r_hpc(0).brtaken
    }
    is (ADDR.HPC_BRTAKENH.U) {
      r_rdata := r_hpc(0).brtaken(63, 32)
    }
    is (ADDR.HPC_BRFORTAKEN.U) {
      r_rdata := r_hpc(0).brfortaken
    }
    is (ADDR.HPC_BRFORTAKENH.U) {
      r_rdata := r_hpc(0).brfortaken(63, 32)
    }
    is (ADDR.HPC_BRBACKTAKEN.U) {
      r_rdata := r_hpc(0).brbacktaken
    }
    is (ADDR.HPC_BRBACKTAKENH.U) {
      r_rdata := r_hpc(0).brbacktaken(63, 32)
    }
    is (ADDR.HPC_BRNOT.U) {
      r_rdata := r_hpc(0).brnot
    }
    is (ADDR.HPC_BRNOTH.U) {
      r_rdata := r_hpc(0).brnot(63, 32)
    }
    is (ADDR.HPC_BRFORNOT.U) {
      r_rdata := r_hpc(0).brfornot
    }
    is (ADDR.HPC_BRFORNOTH.U) {
      r_rdata := r_hpc(0).brfornot(63, 32)
    }
    is (ADDR.HPC_BRBACKNOT.U) {
      r_rdata := r_hpc(0).brbacknot
    }
    is (ADDR.HPC_BRBACKNOTH.U) {
      r_rdata := r_hpc(0).brbacknot(63, 32)
    }
    is (ADDR.HPC_MISPRED.U) {
      r_rdata := r_hpc(0).mispred
    }
    is (ADDR.HPC_MISPREDH.U) {
      r_rdata := r_hpc(0).mispred(63, 32)
    }
    is (ADDR.HPC_MISBR.U) {
      r_rdata := r_hpc(0).misbr
    }
    is (ADDR.HPC_MISBRH.U) {
      r_rdata := r_hpc(0).misbr(63, 32)
    }
    is (ADDR.HPC_MISBRTAKEN.U) {
      r_rdata := r_hpc(0).misbrtaken
    }
    is (ADDR.HPC_MISBRTAKENH.U) {
      r_rdata := r_hpc(0).misbrtaken(63, 32)
    }
    is (ADDR.HPC_MISBRFORTAKEN.U) {
      r_rdata := r_hpc(0).misbrfortaken
    }
    is (ADDR.HPC_MISBRFORTAKENH.U) {
      r_rdata := r_hpc(0).misbrfortaken(63, 32)
    }
    is (ADDR.HPC_MISBRBACKTAKEN.U) {
      r_rdata := r_hpc(0).misbrbacktaken
    }
    is (ADDR.HPC_MISBRBACKTAKENH.U) {
      r_rdata := r_hpc(0).misbrbacktaken(63, 32)
    }
    is (ADDR.HPC_MISBRNOT.U) {
      r_rdata := r_hpc(0).misbrnot
    }
    is (ADDR.HPC_MISBRNOTH.U) {
      r_rdata := r_hpc(0).misbrnot(63, 32)
    }
    is (ADDR.HPC_MISBRFORNOT.U) {
      r_rdata := r_hpc(0).misbrfornot
    }
    is (ADDR.HPC_MISBRFORNOTH.U) {
      r_rdata := r_hpc(0).misbrfornot(63, 32)
    }
    is (ADDR.HPC_MISBRBACKNOT.U) {
      r_rdata := r_hpc(0).misbrbacknot
    }
    is (ADDR.HPC_MISBRBACKNOTH.U) {
      r_rdata := r_hpc(0).misbrbacknot(63, 32)
    }
    is (ADDR.HPC_MISJALR.U) {
      r_rdata := r_hpc(0).misjalr
    }
    is (ADDR.HPC_MISJALRH.U) {
      r_rdata := r_hpc(0).misjalr(63, 32)
    }
    is (ADDR.HPC_MISCALL.U) {
      r_rdata := r_hpc(0).miscall
    }
    is (ADDR.HPC_MISCALLH.U) {
      r_rdata := r_hpc(0).miscall(63, 32)
    }
    is (ADDR.HPC_MISRET.U) {
      r_rdata := r_hpc(0).misret
    }
    is (ADDR.HPC_MISRETH.U) {
      r_rdata := r_hpc(0).misret(63, 32)
    }
    is (ADDR.HPC_IPART.U) {
      r_rdata := r_hpc(0).ipart
    }
    is (ADDR.HPC_IPARTH.U) {
      r_rdata := r_hpc(0).ipart(63, 32)
    }
    is (ADDR.HPC_IFULL.U) {
      r_rdata := r_hpc(0).ifull
    }
    is (ADDR.HPC_IFULLH.U) {
      r_rdata := r_hpc(0).ifull(63, 32)
    }
    is (ADDR.HPC_IDEAD.U) {
      r_rdata := r_hpc(0).idead
    }
    is (ADDR.HPC_IDEADH.U) {
      r_rdata := r_hpc(0).idead(63, 32)
    }
    is (ADDR.HPC_WAITSRC.U) {
      r_rdata := r_hpc(0).waitsrc
    }
    is (ADDR.HPC_WAITSRCH.U) {
      r_rdata := r_hpc(0).waitsrc(63, 32)
    }
    is (ADDR.HPC_WAITMUL.U) {
      r_rdata := r_hpc(0).waitmul
    }
    is (ADDR.HPC_WAITMULH.U) {
      r_rdata := r_hpc(0).waitmul(63, 32)
    }
    is (ADDR.HPC_WAITDIV.U) {
      r_rdata := r_hpc(0).waitdiv
    }
    is (ADDR.HPC_WAITDIVH.U) {
      r_rdata := r_hpc(0).waitdiv(63, 32)
    }
    is (ADDR.HPC_WAITDREQ.U) {
      r_rdata := r_hpc(0).waitdreq
    }
    is (ADDR.HPC_WAITDREQH.U) {
      r_rdata := r_hpc(0).waitdreq(63, 32)
    }
    is (ADDR.HPC_WAITDACK.U) {
      r_rdata := r_hpc(0).waitdack
    }
    is (ADDR.HPC_WAITDACKH.U) {
      r_rdata := r_hpc(0).waitdack(63, 32)
    }
    is (ADDR.HPC_EIMISALIGN.U) {
      r_rdata := r_hpc(0).eimisalign
    }
    is (ADDR.HPC_EIMISALIGNH.U) {
      r_rdata := r_hpc(0).eimisalign(63, 32)
    }
    is (ADDR.HPC_EFETCH.U) {
      r_rdata := r_hpc(0).efetch
    }
    is (ADDR.HPC_EFETCHH.U) {
      r_rdata := r_hpc(0).efetch(63, 32)
    }
    is (ADDR.HPC_ECOMMIT.U) {
      r_rdata := r_hpc(0).ecommit
    }
    is (ADDR.HPC_ECOMMITH.U) {
      r_rdata := r_hpc(0).ecommit(63, 32)
    }
    is (ADDR.HPC_L1IHIT.U) {
      r_rdata := r_hpc(0).l1ihit
    }
    is (ADDR.HPC_L1IHITH.U) {
      r_rdata := r_hpc(0).l1ihit(63, 32)
    }
    is (ADDR.HPC_L1IMISS.U) {
      r_rdata := r_hpc(0).l1imiss
    }
    is (ADDR.HPC_L1IMISSH.U) {
      r_rdata := r_hpc(0).l1imiss(63, 32)
    }
    is (ADDR.HPC_L1IPFTCH.U) {
      r_rdata := r_hpc(0).l1ipftch
    }
    is (ADDR.HPC_L1IPFTCHH.U) {
      r_rdata := r_hpc(0).l1ipftch(63, 32)
    }
    is (ADDR.HPC_L1DHIT.U) {
      r_rdata := r_hpc(0).l1dhit
    }
    is (ADDR.HPC_L1DHITH.U) {
      r_rdata := r_hpc(0).l1dhit(63, 32)
    }
    is (ADDR.HPC_L1DMISS.U) {
      r_rdata := r_hpc(0).l1dmiss
    }
    is (ADDR.HPC_L1DMISSH.U) {
      r_rdata := r_hpc(0).l1dmiss(63, 32)
    }
    is (ADDR.HPC_L1DPFTCH.U) {
      r_rdata := r_hpc(0).l1dpftch
    }
    is (ADDR.HPC_L1DPFTCHH.U) {
      r_rdata := r_hpc(0).l1dpftch(63, 32)
    }
    is (ADDR.HPC_L2HIT.U) {
      r_rdata := r_hpc(0).l2hit
    }
    is (ADDR.HPC_L2HITH.U) {
      r_rdata := r_hpc(0).l2hit(63, 32)
    }
    is (ADDR.HPC_L2MISS.U) {
      r_rdata := r_hpc(0).l2miss
    }
    is (ADDR.HPC_L2MISSH.U) {
      r_rdata := r_hpc(0).l2miss(63, 32)
    }
    is (ADDR.HPC_L2PFTCH.U) {
      r_rdata := r_hpc(0).l2pftch
    }
    is (ADDR.HPC_L2PFTCHH.U) {
      r_rdata := r_hpc(0).l2pftch(63, 32)
    }
    is (ADDR.HPC_W100INSTRET.U) {
      r_rdata := r_hpc(0).w100instret
    }
    is (ADDR.HPC_W100INSTRETH.U) {
      r_rdata := r_hpc(0).w100instret(63, 32)
    }
    is (ADDR.HPC_W100RDCYCLE.U) {
      r_rdata := r_hpc(0).w100rdcycle
    }
    is (ADDR.HPC_W100RDCYCLEH.U) {
      r_rdata := r_hpc(0).w100rdcycle(63, 32)
    }
    is (ADDR.HPC_W100CFLUSH.U) {
      r_rdata := r_hpc(0).w100cflush
    }
    is (ADDR.HPC_W100CFLUSHH.U) {
      r_rdata := r_hpc(0).w100cflush(63, 32)
    }
  }

  // ******************************
  //            COUNTERS
  // ******************************
  // ------------------------------
  //         WINDOW COUNTERS
  // ------------------------------
  val m_instret = Seq.fill(p.nHart){Module(new WCounter(p, p.nCommit, Array(10, 100, 1000)))}
  val m_rdcycle = Seq.fill(p.nHart){Module(new WCounter(p, (p.nCommit + 1), Array(10, 100, 1000)))}
  val m_cflush = Seq.fill(p.nHart){Module(new WCounter(p, p.nCommit, Array(10, 100, 1000)))}

  for (h <- 0 until p.nHart) {
    m_instret(h).io.i_event := io.i_pipe(h).instret.asUInt
    m_rdcycle(h).io.i_event := Cat(w_rdcycle(h), io.i_pipe(h).rdcycle.asUInt)
    m_cflush(h).io.i_event := io.i_pipe(h).cflush.asUInt
  }

  // ------------------------------
  //           REGISTERS
  // ------------------------------
  r_hpc(0).cycle := r_hpc(0).cycle + 1.U
  r_hpc(0).time := r_hpc(0).time + 1.U
  for (h <- 0 until p.nHart) {
    r_hpc(h).instret := r_hpc(h).instret + PopCount(io.i_pipe(h).instret.asUInt)
    
    for (str <- p.hasHpmList) {
      if (List("ALU", "ALL").contains(str)) {
        r_hpc(h).alu := r_hpc(h).alu + PopCount(io.i_pipe(h).alu.asUInt)
      }
      if (List("BRU", "ALL").contains(str)) {
        r_hpc(h).bru := r_hpc(h).bru + PopCount(io.i_pipe(h).bru.asUInt)
      }
      if (List("MUL", "ALL").contains(str)) {
        r_hpc(h).mul := r_hpc(h).mul + PopCount(io.i_pipe(h).mul.asUInt)
      }
      if (List("DIV", "ALL").contains(str)) {
        r_hpc(h).div := r_hpc(h).div + PopCount(io.i_pipe(h).div.asUInt)
      }
      if (List("LD", "ALL").contains(str)) {
        r_hpc(h).ld := r_hpc(h).ld + PopCount(io.i_pipe(h).ld.asUInt)
      }
      if (List("ST", "ALL").contains(str)) {
        r_hpc(h).st := r_hpc(h).st + PopCount(io.i_pipe(h).st.asUInt)
      }
      if (List("BR", "ALL").contains(str)) {
        r_hpc(h).br := r_hpc(h).br + PopCount(io.i_pipe(h).br.asUInt)
      }
      if (List("BRFOR", "ALL").contains(str)) {
        r_hpc(h).brfor := r_hpc(h).brfor + PopCount(io.i_pipe(h).brfor.asUInt)
      }
      if (List("BRBACK", "ALL").contains(str)) {
        r_hpc(h).brback := r_hpc(h).brback + PopCount(io.i_pipe(h).brback.asUInt)
      }
      if (List("JAL", "ALL").contains(str)) {
        r_hpc(h).jal := r_hpc(h).jal + PopCount(io.i_pipe(h).jal.asUInt)
      }
      if (List("JALR", "ALL").contains(str)) {
        r_hpc(h).jalr := r_hpc(h).jalr + PopCount(io.i_pipe(h).jalr.asUInt)
      }
      if (List("CALL", "ALL").contains(str)) {
        r_hpc(h).call := r_hpc(h).call + PopCount(io.i_pipe(h).call.asUInt)
      }
      if (List("RET", "ALL").contains(str)) {
        r_hpc(h).ret := r_hpc(h).ret + PopCount(io.i_pipe(h).ret.asUInt)
      }
      if (List("RDCYCLE", "ALL").contains(str)) {
        r_hpc(h).rdcycle := r_hpc(h).rdcycle + PopCount(Cat(w_rdcycle(h), io.i_pipe(h).rdcycle.asUInt))
      }
      if (List("CFLUSH", "ALL").contains(str)) {
        r_hpc(h).cflush := r_hpc(h).cflush + PopCount(io.i_pipe(h).cflush.asUInt)
      }
      if (List("I16", "ALL").contains(str)) {
        r_hpc(h).i16 := r_hpc(h).i16 + PopCount(io.i_pipe(h).i16.asUInt)
      }
      if (List("I32", "ALL").contains(str)) {
        r_hpc(h).i32 := r_hpc(h).i32 + PopCount(io.i_pipe(h).i32.asUInt)
      }
      if (List("RPORT0", "ALL").contains(str)) {
        r_hpc(h).rport0 := r_hpc(h).rport0 + PopCount(io.i_pipe(h).rport0.asUInt)
      }
      if (List("RPORT1", "ALL").contains(str)) {
        r_hpc(h).rport1 := r_hpc(h).rport1 + PopCount(io.i_pipe(h).rport1.asUInt)
      }
      if (List("RPORT2", "ALL").contains(str)) {
        r_hpc(h).rport2 := r_hpc(h).rport2 + PopCount(io.i_pipe(h).rport2.asUInt)
      }
      if (List("BRTAKEN", "ALL").contains(str)) {
        r_hpc(h).brtaken := r_hpc(h).brtaken + PopCount(io.i_pipe(h).brtaken.asUInt)
      }
      if (List("BRFORTAKEN", "ALL").contains(str)) {
        r_hpc(h).brfortaken := r_hpc(h).brfortaken + PopCount(io.i_pipe(h).brfor.asUInt & io.i_pipe(h).brtaken.asUInt)
      }
      if (List("BRBACKTAKEN", "ALL").contains(str)) {
        r_hpc(h).brbacktaken := r_hpc(h).brbacktaken + PopCount(io.i_pipe(h).brback.asUInt & io.i_pipe(h).brtaken.asUInt)
      }
      if (List("BRNOT", "ALL").contains(str)) {
        r_hpc(h).brnot := r_hpc(h).brnot + PopCount(io.i_pipe(h).br.asUInt & ~io.i_pipe(h).brtaken.asUInt)
      }
      if (List("BRFORNOT", "ALL").contains(str)) {
        r_hpc(h).brfornot := r_hpc(h).brfornot + PopCount(io.i_pipe(h).brfor.asUInt & ~io.i_pipe(h).brtaken.asUInt)
      }
      if (List("BRBACKNOT", "ALL").contains(str)) {
        r_hpc(h).brbacknot := r_hpc(h).brbacknot + PopCount(io.i_pipe(h).brback.asUInt & ~io.i_pipe(h).brtaken.asUInt)
      }
      if (List("MISPRED", "ALL").contains(str)) {
        r_hpc(h).mispred := r_hpc(h).mispred + PopCount(io.i_pipe(h).mispred.asUInt)
      }
      if (List("MISBR", "ALL").contains(str)) {
        r_hpc(h).misbr := r_hpc(h).misbr + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).br.asUInt)
      }
      if (List("MISBRTAKEN", "ALL").contains(str)) {
        r_hpc(h).misbrtaken := r_hpc(h).misbrtaken + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).brtaken.asUInt)
      }
      if (List("MISBRFORTAKEN", "ALL").contains(str)) {
        r_hpc(h).misbrfortaken := r_hpc(h).misbrfortaken + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).brfor.asUInt & io.i_pipe(h).brtaken.asUInt)
      }
      if (List("MISBRBACKTAKEN", "ALL").contains(str)) {
        r_hpc(h).misbrbacktaken := r_hpc(h).misbrbacktaken + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).brback.asUInt & io.i_pipe(h).brtaken.asUInt)
      }
      if (List("MISBRNOT", "ALL").contains(str)) {
        r_hpc(h).misbrnot := r_hpc(h).misbrnot + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).br.asUInt & ~io.i_pipe(h).brtaken.asUInt)
      }
      if (List("MISBRFORNOT", "ALL").contains(str)) {
        r_hpc(h).misbrfornot := r_hpc(h).misbrfornot + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).brfor.asUInt & ~io.i_pipe(h).brtaken.asUInt)
      }
      if (List("MISBRBACKNOT", "ALL").contains(str)) {
        r_hpc(h).misbrbacknot := r_hpc(h).misbrbacknot + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).brback.asUInt & ~io.i_pipe(h).brtaken.asUInt)
      }
      if (List("MISJALR", "ALL").contains(str)) {
        r_hpc(h).misjalr := r_hpc(h).misjalr + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).jalr.asUInt)
      }
      if (List("MISCALL", "ALL").contains(str)) {
        r_hpc(h).miscall := r_hpc(h).miscall + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).call.asUInt)
      }
      if (List("MISRET", "ALL").contains(str)) {
        r_hpc(h).misret := r_hpc(h).misret + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).ret.asUInt)
      }
      if (List("IPART", "ALL").contains(str)) {
        r_hpc(h).ipart := r_hpc(h).ipart + PopCount(io.i_pipe(h).ipart.asUInt)
      }
      if (List("IFULL", "ALL").contains(str)) {
        r_hpc(h).ifull := r_hpc(h).ifull + PopCount(io.i_pipe(h).ifull.asUInt)
      }
      if (List("IDEAD", "ALL").contains(str)) {
        r_hpc(h).idead := r_hpc(h).idead + PopCount(io.i_pipe(h).idead.asUInt)
      }
      if (List("WAITSRC", "ALL").contains(str)) {
        r_hpc(h).waitsrc := r_hpc(h).waitsrc + PopCount(io.i_pipe(h).waitsrc.asUInt)
      }
      if (List("WAITMUL", "ALL").contains(str)) {
        r_hpc(h).waitmul := r_hpc(h).waitmul + PopCount(io.i_pipe(h).waitmul.asUInt)
      }
      if (List("WAITDIV", "ALL").contains(str)) {
        r_hpc(h).waitdiv := r_hpc(h).waitdiv + PopCount(io.i_pipe(h).waitdiv.asUInt)
      }
      if (List("WAITDREQ", "ALL").contains(str)) {
        r_hpc(h).waitdreq := r_hpc(h).waitdreq + PopCount(io.i_pipe(h).waitdreq.asUInt)
      }
      if (List("WAITDACK", "ALL").contains(str)) {
        r_hpc(h).waitdack := r_hpc(h).waitdack + PopCount(io.i_pipe(h).waitdack.asUInt)
      }
      if (List("EIMISALIGN", "ALL").contains(str)) {
        r_hpc(h).eimisalign := r_hpc(h).eimisalign + PopCount(io.i_pipe(h).eimisalign.asUInt)
      }
      if (List("EFETCH", "ALL").contains(str)) {
        r_hpc(h).efetch := r_hpc(h).efetch + PopCount(io.i_pipe(h).efetch.asUInt)
      }
      if (List("ECOMMIT", "ALL").contains(str)) {
        r_hpc(h).ecommit := r_hpc(h).ecommit + PopCount(io.i_pipe(h).ecommit.asUInt)
      }
      if (List("L1IHIT", "ALL").contains(str)) {
        r_hpc(h).l1ihit := r_hpc(h).l1ihit + PopCount(io.i_mem(h).l1ihit.asUInt)
      }
      if (List("L1IPFTCH", "ALL").contains(str)) {
        r_hpc(h).l1ipftch := r_hpc(h).l1ipftch + PopCount(io.i_mem(h).l1ipftch.asUInt)
      }
      if (List("L1IMISS", "ALL").contains(str)) {
        r_hpc(h).l1imiss := r_hpc(h).l1imiss + PopCount(io.i_mem(h).l1imiss.asUInt)
      }
      if (List("L1DHIT", "ALL").contains(str)) {
        r_hpc(h).l1dhit := r_hpc(h).l1dhit + PopCount(io.i_mem(h).l1dhit.asUInt)
      }
      if (List("L1DPFTCH", "ALL").contains(str)) {
        r_hpc(h).l1dpftch := r_hpc(h).l1dpftch + PopCount(io.i_mem(h).l1dpftch.asUInt)
      }
      if (List("L1DMISS", "ALL").contains(str)) {
        r_hpc(h).l1dmiss := r_hpc(h).l1dmiss + PopCount(io.i_mem(h).l1dmiss.asUInt)
      }
      if (List("L2HIT", "ALL").contains(str)) {
        r_hpc(h).l2hit := r_hpc(h).l2hit + PopCount(io.i_mem(h).l2hit.asUInt)
      }
      if (List("L2PFTCH", "ALL").contains(str)) {
        r_hpc(h).l2pftch := r_hpc(h).l2pftch + PopCount(io.i_mem(h).l2pftch.asUInt)
      }
      if (List("L2MISS", "ALL").contains(str)) {
        r_hpc(h).l2miss := r_hpc(h).l2miss + PopCount(io.i_mem(h).l2miss.asUInt)
      }
      if (List("W100INSTRET", "ALL").contains(str)) {
        r_hpc(h).w100instret := m_instret(h).io.o_cnt(1)
      }
      if (List("W100RDCYCLE", "ALL").contains(str)) {
        r_hpc(h).w100rdcycle := m_rdcycle(h).io.o_cnt(1)
      }
      if (List("W100CFLUSH", "ALL").contains(str)) {
        r_hpc(h).w100cflush := m_cflush(h).io.o_cnt(1)
      }
    }    
  }  

  // ******************************
  //              CSR
  // ******************************
  // ------------------------------
  //          FIXED MAPPING
  // ------------------------------
  io.o_csr := 0.U.asTypeOf(io.o_csr)
  for (h <- 0 until p.nHart) {
    io.o_csr(h)(0) := r_hpc(0).cycle
    io.o_csr(h)(1) := r_hpc(0).time
    io.o_csr(h)(2) := r_hpc(h).instret

    for (nm <- 0 until p.nHpmMap) {
      (p.hasHpmMap(nm).toUpperCase()) match {
        case "CYCLE"            => {io.o_csr(h)(3 + nm) := r_hpc(h).cycle}
        case "TIME"             => {io.o_csr(h)(3 + nm) := r_hpc(h).time}
        case "INSTRET"          => {io.o_csr(h)(3 + nm) := r_hpc(h).instret}
        case "ALU"              => {io.o_csr(h)(3 + nm) := r_hpc(h).alu}
        case "BRU"              => {io.o_csr(h)(3 + nm) := r_hpc(h).bru}
        case "MUL"              => {io.o_csr(h)(3 + nm) := r_hpc(h).mul}
        case "DIV"              => {io.o_csr(h)(3 + nm) := r_hpc(h).div}
        case "LD"               => {io.o_csr(h)(3 + nm) := r_hpc(h).ld}
        case "ST"               => {io.o_csr(h)(3 + nm) := r_hpc(h).st}
        case "BR"               => {io.o_csr(h)(3 + nm) := r_hpc(h).br}
        case "BRFOR"            => {io.o_csr(h)(3 + nm) := r_hpc(h).brfor}
        case "BRBACK"           => {io.o_csr(h)(3 + nm) := r_hpc(h).brback}
        case "JAL"              => {io.o_csr(h)(3 + nm) := r_hpc(h).jal}
        case "JALR"             => {io.o_csr(h)(3 + nm) := r_hpc(h).jalr}
        case "CALL"             => {io.o_csr(h)(3 + nm) := r_hpc(h).call}
        case "RET"              => {io.o_csr(h)(3 + nm) := r_hpc(h).ret}
        case "RDCYCLE"          => {io.o_csr(h)(3 + nm) := r_hpc(h).rdcycle}
        case "CFLUSH"           => {io.o_csr(h)(3 + nm) := r_hpc(h).cflush}
        case "I16"              => {io.o_csr(h)(3 + nm) := r_hpc(h).i16}
        case "I32"              => {io.o_csr(h)(3 + nm) := r_hpc(h).i32}
        case "RPORT0"           => {io.o_csr(h)(3 + nm) := r_hpc(h).rport0}
        case "RPORT1"           => {io.o_csr(h)(3 + nm) := r_hpc(h).rport1}
        case "RPORT2"           => {io.o_csr(h)(3 + nm) := r_hpc(h).rport2}
        case "BRTAKEN"          => {io.o_csr(h)(3 + nm) := r_hpc(h).brtaken}
        case "BRFORTAKEN"       => {io.o_csr(h)(3 + nm) := r_hpc(h).brfortaken}
        case "BRBACKTAKEN"      => {io.o_csr(h)(3 + nm) := r_hpc(h).brbacktaken}
        case "BRNOT"            => {io.o_csr(h)(3 + nm) := r_hpc(h).brnot}
        case "BRFORNOT"         => {io.o_csr(h)(3 + nm) := r_hpc(h).brfornot}
        case "BRBACKNOT"        => {io.o_csr(h)(3 + nm) := r_hpc(h).brbacknot}
        case "MISPRED"          => {io.o_csr(h)(3 + nm) := r_hpc(h).mispred}
        case "MISBR"            => {io.o_csr(h)(3 + nm) := r_hpc(h).misbr}
        case "MISBRTAKEN"       => {io.o_csr(h)(3 + nm) := r_hpc(h).misbrtaken}
        case "MISBRFORTAKEN"    => {io.o_csr(h)(3 + nm) := r_hpc(h).misbrfortaken}
        case "MISBRBACKTAKEN"   => {io.o_csr(h)(3 + nm) := r_hpc(h).misbrbacktaken}
        case "MISBRNOT"         => {io.o_csr(h)(3 + nm) := r_hpc(h).misbrnot}
        case "MISBRFORNOT"      => {io.o_csr(h)(3 + nm) := r_hpc(h).misbrfornot}
        case "MISBRBACKNOT"     => {io.o_csr(h)(3 + nm) := r_hpc(h).misbrbacknot}
        case "MISJALR"          => {io.o_csr(h)(3 + nm) := r_hpc(h).misjalr}
        case "MISCALL"          => {io.o_csr(h)(3 + nm) := r_hpc(h).miscall}
        case "MISRET"           => {io.o_csr(h)(3 + nm) := r_hpc(h).misret}
        case "IPART"            => {io.o_csr(h)(3 + nm) := r_hpc(h).ipart}
        case "IFULL"            => {io.o_csr(h)(3 + nm) := r_hpc(h).ifull}
        case "IDEAD"            => {io.o_csr(h)(3 + nm) := r_hpc(h).idead}
        case "WAITSRC"          => {io.o_csr(h)(3 + nm) := r_hpc(h).waitsrc}
        case "WAITMUL"          => {io.o_csr(h)(3 + nm) := r_hpc(h).waitmul}
        case "WAITDIV"          => {io.o_csr(h)(3 + nm) := r_hpc(h).waitdiv}
        case "WAITDREQ"         => {io.o_csr(h)(3 + nm) := r_hpc(h).waitdreq}
        case "WAITDACK"         => {io.o_csr(h)(3 + nm) := r_hpc(h).waitdack}
        case "EIMISALIGN"       => {io.o_csr(h)(3 + nm) := r_hpc(h).eimisalign}
        case "EFETCH"           => {io.o_csr(h)(3 + nm) := r_hpc(h).efetch}
        case "ECOMMIT"          => {io.o_csr(h)(3 + nm) := r_hpc(h).ecommit}
        case "L1IHIT"           => {io.o_csr(h)(3 + nm) := r_hpc(h).l1ihit}
        case "L1IMISS"          => {io.o_csr(h)(3 + nm) := r_hpc(h).l1imiss}
        case "L1IPFTCH"         => {io.o_csr(h)(3 + nm) := r_hpc(h).l1ipftch}
        case "L1DHIT"           => {io.o_csr(h)(3 + nm) := r_hpc(h).l1dhit}
        case "L1DMISS"          => {io.o_csr(h)(3 + nm) := r_hpc(h).l1dmiss}
        case "L1DPFTCH"         => {io.o_csr(h)(3 + nm) := r_hpc(h).l1dpftch}
        case "L2HIT"            => {io.o_csr(h)(3 + nm) := r_hpc(h).l2hit}
        case "L2MISS"           => {io.o_csr(h)(3 + nm) := r_hpc(h).l2miss}
        case "L2PFTCH"          => {io.o_csr(h)(3 + nm) := r_hpc(h).l2pftch}
        case "W100INSTRET"      => {io.o_csr(h)(3 + nm) := r_hpc(h).w100instret}
        case "W100RDCYCLE"      => {io.o_csr(h)(3 + nm) := r_hpc(h).w100rdcycle}
        case "W100CFLUSH"       => {io.o_csr(h)(3 + nm) := r_hpc(h).w100cflush}
      }
    }
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    // ------------------------------
    //            SIGNALS
    // ------------------------------
    for (h <- 0 until p.nHart) {
      io.o_sim.get(h) := r_hpc(h)
      io.o_sim.get(h).cycle := r_hpc(0).cycle
      io.o_sim.get(h).time := r_hpc(0).time
    }    
  }
}

object Hpm extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Hpm(HpmConfig.Default),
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