/*
 * File: clint.scala                                                           *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-04 01:25:10 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.clint

import chisel3._
import chisel3.util._

import herd.common.isa.priv._


class Clint (p: ClintParams) extends Module {
  require(((p.nDataBit == 32) || (p.nDataBit == 64)), "Clint must have 32 or 64 bits.")
  
  val io = IO( new Bundle {
    val b_core = new ClintIO(p.nDataBit)
    val i_irq = Input(Vec(p.nDataBit, Bool()))
  })

  val r_ip = RegInit(VecInit(Seq.fill(p.nDataBit)(0.B)))

  val w_en = Wire(Bool())
  val w_ecause = Wire(UInt(log2Ceil(p.nDataBit).W))

  // ******************************
  //        INTERRUPT PRIORITY
  // ******************************
  val w_prio = Wire(Vec(p.nDataBit, UInt(log2Ceil(p.nClintPrio).W)))

  for (b <- 0 until p.nDataBit) {
    w_prio(b) := 1.U
  }

  // Fixed priority: MEI > MSI > MTI > SEI > SSI > STI
  w_prio(IRQ.MEI) := (p.nClintPrio - 1).U
  w_prio(IRQ.MSI) := (p.nClintPrio - 2).U
  w_prio(IRQ.MTI) := (p.nClintPrio - 3).U
  w_prio(IRQ.SEI) := (p.nClintPrio - 4).U
  w_prio(IRQ.SSI) := (p.nClintPrio - 5).U
  w_prio(IRQ.STI) := (p.nClintPrio - 6).U

  // ******************************
  //        SELECT INTERRUPT
  // ******************************
  // If interrupt set in r_ip, set the corresponding bit in the priority vector
  val w_pip = Wire(Vec(p.nClintPrio, Vec(p.nDataBit , Bool())))         

  for (pr <- 0 until p.nClintPrio) {
    for (b <- 0 until p.nDataBit) {
      w_pip(pr)(b) := io.b_core.ie(b) & r_ip(b) & (pr.U === w_prio(b))
    }
  }

  // Sorts interrupts by priority
  val w_pen = Wire(Vec(p.nClintPrio, Bool()))
  val w_pcause = Wire(Vec(p.nClintPrio, UInt(log2Ceil(p.nDataBit).W)))

  for (pr <- 0 until p.nClintPrio) {
    w_pen(pr) := w_pip(pr).asUInt.orR
    w_pcause(pr) := PriorityEncoder(w_pip(pr).asUInt)
  }
  w_pen(0) := false.B

  // Selects most important interrupt
  val w_pprio = Wire(UInt(log2Ceil(p.nClintPrio).W))
  // Reverse to have high priority in LSB
  w_pprio := PriorityEncoder(Reverse(w_pen.asUInt))

  // ******************************
  //        PENDING INTERRUPTS
  // ******************************
  w_en := w_pen.asUInt.orR
  w_ecause := w_pcause((p.nClintPrio - 1).U - w_pprio)

  for (b <- 0 until p.nDataBit) {
    r_ip(b) := (r_ip(b) & ~io.b_core.ir(b)) | (io.b_core.ie(b) & io.i_irq(b))
  }

  // ******************************
  //            OUTPUTS
  // ******************************
  io.b_core.en := w_en
  io.b_core.ecause := w_ecause // Consider previous reverse
  io.b_core.ip := r_ip.asUInt

  // ******************************
  //           SIMULATION
  // ******************************
  dontTouch(w_pip)
}

object Clint extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Clint(ClintConfig.Default),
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

