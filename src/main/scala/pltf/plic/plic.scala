/*
 * File: plic.scala
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-07-22 08:15:30 am
 * Modified By: Mathieu Escouteloup
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.pltf.plic

import chisel3._
import chisel3.util._
import scala.math._

import herd.io.periph._


class PlicPriority (p: PlicParams) extends Module {  
  val io = IO( new Bundle {
    val i_irq = Input(UInt(p.nSource.W))

    val i_ie = Input(UInt(p.nSource.W))
    val i_prio = Input(Vec(p.nSource, UInt(log2Ceil(p.nPrio).W)))
    val i_thres = Input(UInt(log2Ceil(p.nPrio).W))

    val o_av = Output(Bool())
    val o_src = Output(UInt(log2Ceil(p.nSource).W))
  })

  val w_pirq = Wire(Vec(p.nPrio, Vec(p.nSource, Bool())))
  val w_pav = Wire(Vec(p.nPrio, Bool()))
  val w_psrc = Wire(Vec(p.nPrio, UInt(log2Ceil(p.nSource).W)))

  for (pr <- 0 until p.nPrio) {
    for (s <- 0 until p.nSource) {
      w_pirq(pr)(s) := io.i_ie(s) & io.i_irq(s) & (pr.U === io.i_prio(s)) 
    }

    w_pav(pr) := w_pirq(pr).asUInt.orR & (pr.U > io.i_thres) 
    w_psrc(pr) := PriorityEncoder(w_pirq(pr).asUInt)
  }

  io.o_av := w_pav.asUInt.orR
  io.o_src := (p.nPrio - 1).U(log2Ceil(p.nPrio).W) - w_psrc(PriorityEncoder(Reverse(w_pav.asUInt)))
  
  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {

  }
}

class Plic (p: PlicParams) extends Module {
  require(((p.nDataBit == 32) || (p.nDataBit == 64)), "PLIC must have 32 or 64 bits.")  
  
  val io = IO( new Bundle {
    val b_mmap = new PeriphMMapIO(p)

    val i_src = Input(Vec(p.nSource, Bool()))
    val o_eip = Output(UInt(p.nContext.W))
  })

  val init_ie = Wire(Vec(p.nContext, UInt(p.nSource.W)))

  init_ie := 0.U.asTypeOf(init_ie)

  val r_src = RegInit(0.U(p.nSource.W))
  val r_gate = RegInit(VecInit(Seq.fill(p.nSource)(0.B)))

  val r_prio = Reg(Vec(p.nSource, UInt(log2Ceil(p.nPrio).W)))
  val r_ip = RegInit(0.U(p.nSource.W))
  val r_trig = Reg(Vec(p.nSource, UInt(TRIG.NBIT.W)))
  val r_ie = RegInit(init_ie)
  val r_thres = Reg(Vec(p.nContext, UInt(log2Ceil(p.nPrio).W)))
  val r_claim = Reg(Vec(p.nContext, UInt(log2Ceil(p.nSource).W)))

  val r_eip = RegInit(VecInit(Seq.fill(p.nContext)(0.B)))

  val r_rdata = Reg(UInt(p.nDataBit.W))

  val w_rip = Wire(UInt(1024.W))
  val w_rtrig = Wire(Vec(1024, UInt(8.W)))
  val w_rie = Wire(Vec(15871, UInt(1024.W)))
  val w_rthres = Wire(Vec(p.nContext, UInt(32.W)))
  val w_rclaim = Wire(Vec(p.nContext, UInt(32.W)))
  val w_wip = Wire(Vec(p.nSource, Bool()))
  val w_wtrig = Wire(Vec(ceil(p.nSource / 4).toInt, UInt(32.W)))
  val w_wie = Wire(Vec(p.nContext, Vec(p.nSource32b, UInt(32.W))))
  val w_wthres = Wire(Vec(p.nContext, UInt(32.W)))
  val w_wclaim = Wire(Vec(p.nContext, UInt(32.W)))
  val w_wcomp = Wire(UInt(32.W))

  w_rip := r_ip
  w_rtrig := 0.U.asTypeOf(w_rtrig)
  for (s <- 0 until p.nSource) {
    w_rtrig(s) := r_trig(s)
  }
  w_rie := 0.U.asTypeOf(w_rie)
  for (x <- 0 until p.nContext) {
    w_rie(x) := r_ie(x)
    w_rthres(x) := r_thres(x)
    w_rclaim(x) := r_claim(x)
  }

  w_wip := r_ip.asTypeOf(w_wip)
  w_wtrig := w_rtrig.asTypeOf(w_wtrig)
  w_wie := w_rie.asTypeOf(w_wie)
  w_wthres := w_rthres
  w_wcomp := 0.U

  // ******************************
  //             READ
  // ******************************
  io.b_mmap.read.data := r_rdata

  for (s <- 1 until p.nSource) {
    when (io.b_mmap.read.en(0) & io.b_mmap.read.en(3) & (io.b_mmap.read.addr === (ADDR.PRIORITY.U(p.nMMapAddrBit.W) + (s * 4).U(p.nMMapAddrBit.W)))) {
      r_rdata := r_prio(s)
    }
  }

  for (s32 <- 0 until p.nSource32b) {
    when (io.b_mmap.read.en(0) & io.b_mmap.read.en(3) & (io.b_mmap.read.addr === (ADDR.PENDING.U(p.nMMapAddrBit.W) + (s32 * 4).U(p.nMMapAddrBit.W)))) {
      r_rdata := w_rip((s32 + 1) * 32 - 1, s32 * 32)
    }
  }

  for (s4 <- 0 until ceil(p.nSource / 4).toInt) {
    when (io.b_mmap.read.en(0) & io.b_mmap.read.en(3) & (io.b_mmap.read.addr === (ADDR.TRIGGER.U(p.nMMapAddrBit.W) + (s4 * 4).U(p.nMMapAddrBit.W)))) {
      r_rdata := (w_rtrig.asUInt)((s4 + 1) * 32 - 1, s4 * 32)
    }
  }
  
  for (x <- 0 until p.nContext) {
    for (s32 <- 0 until p.nSource32b) {
      when (io.b_mmap.read.en(0) & io.b_mmap.read.en(3) & (io.b_mmap.read.addr === (ADDR.ENABLE.U(p.nMMapAddrBit.W) + (x * BigInt(ADDR.XENABLE.substring(1), 16)).U(p.nMMapAddrBit.W) + (s32 * 4).U(p.nMMapAddrBit.W)))) {
        r_rdata := w_rie(x)((s32 + 1) * 32 - 1, s32 * 32)
      }
    }
  }
  
  for (x <- 0 until p.nContext) {
    when (io.b_mmap.read.en(0) & io.b_mmap.read.en(3) & (io.b_mmap.read.addr === (ADDR.THRESHOLD.U(p.nMMapAddrBit.W) + (x * BigInt(ADDR.XTHRESHOLD.substring(1), 16)).U(p.nMMapAddrBit.W)))) {
      r_rdata := w_rthres(x)
    }    
    when (io.b_mmap.read.en(0) & io.b_mmap.read.en(3) & (io.b_mmap.read.addr === (ADDR.CLAIM.U(p.nMMapAddrBit.W) + (x * BigInt(ADDR.XCLAIM.substring(1), 16)).U(p.nMMapAddrBit.W)))) {
      r_rdata := r_claim(x)
    }  
  }

  // ******************************
  //             WRITE
  // ******************************
  r_ip := w_wip.asUInt
  for (s <- 0 until p.nSource) {
    r_trig(s) := (w_wtrig.asUInt)((s + 1) * 8 - 1, s * 8)
  }
  for (x <- 0 until p.nContext) {
    r_ie(x) := w_wie(x).asUInt & Cat(Fill((p.nSource - 1), 1.B), 0.U(1.W))
  }
  for (x <- 0 until p.nContext) {
    r_thres(x) := w_wthres(x)
    r_claim(x) := w_wclaim(x)
  }

  for (s <- 1 until p.nSource) {
    when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3) & (io.b_mmap.write.addr === (ADDR.PRIORITY.U(p.nMMapAddrBit.W) + (s * 4).U(p.nMMapAddrBit.W)))) {
      r_prio(s) := io.b_mmap.write.data
    }
  }

  for (s4 <- 0 until ceil(p.nSource / 4).toInt) {
    when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3) & (io.b_mmap.write.addr === (ADDR.TRIGGER.U(p.nMMapAddrBit.W) + (s4 * 4).U(p.nMMapAddrBit.W)))) {
      w_wtrig(s4) := Cat(
        0.U((8 - TRIG.NBIT).W), io.b_mmap.write.data(24 + TRIG.NBIT - 1,  24),
        0.U((8 - TRIG.NBIT).W), io.b_mmap.write.data(16 + TRIG.NBIT - 1,  16),
        0.U((8 - TRIG.NBIT).W), io.b_mmap.write.data(8 + TRIG.NBIT - 1,   8),
        0.U((8 - TRIG.NBIT).W), io.b_mmap.write.data(0 + TRIG.NBIT - 1,   0)
      )
    }
  }

  for (x <- 0 until p.nContext) {
    for (s32 <- 0 until p.nSource32b) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3) & (io.b_mmap.write.addr === (ADDR.ENABLE.U(p.nMMapAddrBit.W) + (x * BigInt(ADDR.XENABLE.substring(1), 16)).U(p.nMMapAddrBit.W) + (s32 * 4).U(p.nMMapAddrBit.W)))) {
        w_wie(x)(s32) := io.b_mmap.write.data
      }
    }
  }
  
  for (x <- 0 until p.nContext) {
    when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3) & (io.b_mmap.write.addr === (ADDR.THRESHOLD.U(p.nMMapAddrBit.W) + (x * BigInt(ADDR.XTHRESHOLD.substring(1), 16)).U(p.nMMapAddrBit.W)))) {
      w_wthres(x) := io.b_mmap.write.data
    }    
    when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3) & r_ie(x)(io.b_mmap.write.data(log2Ceil(p.nSource) - 1, 0)) & (io.b_mmap.write.addr === (ADDR.CLAIM.U(p.nMMapAddrBit.W) + (x * BigInt(ADDR.XCLAIM.substring(1), 16)).U(p.nMMapAddrBit.W)))) {
      w_wcomp := io.b_mmap.write.data
    }  
  }

  // ******************************
  //        GATEWAY / PENDING
  // ******************************
  val w_irq = Wire(Vec(p.nSource, Bool()))

  r_src := io.i_src.asTypeOf(r_src)

  for (s <- 0 until p.nSource) {
    w_irq(s) := 0.B
    switch(r_trig(s)) {
      is (TRIG.RISE) {
        w_irq(s) := r_ip(s) | (~r_gate(s) & ~r_src(s) & io.i_src(s))
      }
      is (TRIG.FALL) {
        w_irq(s) := r_ip(s) | (~r_gate(s) & r_src(s) & ~io.i_src(s))
      }
      is (TRIG.HIGH) {
        w_irq(s) := r_ip(s) | (~r_gate(s) & io.i_src(s))
      }
      is (TRIG.LOW) {
        w_irq(s) := r_ip(s) | (~r_gate(s) & ~io.i_src(s))
      }
    }

    when (w_irq(s)) {
      r_gate(s) := true.B
      w_wip(s) := true.B
    }
  }

  r_gate(w_wcomp(log2Ceil(p.nSource) - 1, 0)) := false.B   

  for (x <- 0 until p.nContext) { 
    when (io.b_mmap.read.en(0) & io.b_mmap.read.en(3) & (io.b_mmap.read.addr === (ADDR.CLAIM.U(p.nMMapAddrBit.W) + (x * BigInt(ADDR.XCLAIM.substring(1), 16)).U(p.nMMapAddrBit.W)))) {
      when (r_ip(r_claim(x)) & r_ie(x)(r_claim(x))) {
        w_wip(r_claim(x)) := false.B
      }
    }  
  }

  // ******************************
  //            PRIORITY
  // ******************************
  val m_prio = Seq.fill(p.nContext){Module(new PlicPriority(p))}

  for (x <- 0 until p.nContext) {
    m_prio(x).io.i_irq := w_irq.asUInt

    m_prio(x).io.i_ie := r_ie(x)
    m_prio(x).io.i_prio := r_prio
    m_prio(x).io.i_thres := r_thres(x)
  }

  // Claim
  for (x <- 0 until p.nContext) {
    w_wclaim(x) := Mux(m_prio(x).io.o_av, m_prio(x).io.o_src, 0.U)
  }

  // ******************************
  //            EXTERNAL
  // ******************************
  for (x <- 0 until p.nContext) {
    r_eip(x) := m_prio(x).io.o_av
  }

  io.o_eip := r_eip.asUInt

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    dontTouch(r_ie)
    dontTouch(r_eip)
    dontTouch(r_claim)
    dontTouch(w_irq)
    dontTouch(w_wcomp)
  }
}

object PlicPriority extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new PlicPriority(PlicConfigBase),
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

object Plic extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Plic(PlicConfigBase),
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

