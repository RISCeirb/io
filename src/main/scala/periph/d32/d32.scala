/*
 * File: d32.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-15 08:53:50 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.d32

import chisel3._
import chisel3.util._

import herd.common.gen._ 


class D32 (p: D32Params) extends Module {  
  val io = IO(new Bundle {
    val b_mmap = new D32MMapIO()    

    val b_d32 = new D32IO()
  })

  val m_in = Module(new GenFifo(p, UInt(0.W), UInt(32.W), 4, p.nBufferDepth, 1, 1, false))
  val m_out = Module(new GenFifo(p, UInt(0.W), UInt(32.W), 4, p.nBufferDepth, 1, 1, false))

  val w_valid = Wire(Vec(32, Bool()))
  val w_ready = Wire(Vec(32, Bool()))

  // ******************************
  //            INPUT
  // ******************************
  m_in.io.i_flush(0) := false.B

  io.b_d32.in.ready := m_in.io.b_in(0).ready
  m_in.io.b_in(0).valid := io.b_d32.in.valid
  m_in.io.b_in(0).hart := 0.U
  m_in.io.b_in(0).data.get := io.b_d32.in.bits

  m_in.io.b_out(0).ready := io.b_mmap.in.ready
  io.b_mmap.in.valid := m_in.io.b_out(0).valid
  io.b_mmap.in.bits := m_in.io.b_out(0).data.get

  for (b <- 0 until 32) {
    if (b < p.nBufferDepth) {
      w_valid(b) := (m_in.io.o_pt > b.U)
    } else {
      w_valid(b) := false.B
    }
  }
  io.b_mmap.valid := w_valid.asUInt

  // ******************************
  //            OUTPUT
  // ******************************
  m_out.io.i_flush(0) := false.B

  io.b_mmap.out.ready := m_out.io.b_in(0).ready
  m_out.io.b_in(0).valid := io.b_mmap.out.valid
  m_out.io.b_in(0).hart := 0.U
  m_out.io.b_in(0).data.get := io.b_mmap.out.bits

  m_out.io.b_out(0).ready := io.b_d32.out.ready
  io.b_d32.out.valid := m_out.io.b_out(0).valid
  io.b_d32.out.bits := m_out.io.b_out(0).data.get

  for (b <- 0 until 32) {
    if (b < p.nBufferDepth) {
      w_ready(b) := (m_in.io.o_pt <= b.U)
    } else {
      w_ready(b) := false.B
    }
  }
  io.b_mmap.ready := w_ready.asUInt
}

object D32 extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new D32(D32ConfigBase),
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

