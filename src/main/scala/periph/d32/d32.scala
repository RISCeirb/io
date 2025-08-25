/*
 * File: d32.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-22 08:30:06 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.d32

import chisel3._
import chisel3.util._

import herd.common.gen._ 
import herd.io.periph._


class D32 (p: D32Params) extends Module {  
  val io = IO(new Bundle {
    val b_mmap = new PeriphMMapIO(p)

    val b_d32 = new D32IO()
  })

  val m_in = Module(new GenFifo(p.pGen, UInt(0.W), UInt(32.W), 4, p.nBufferDepth, 1, 1, false))
  val m_out = Module(new GenFifo(p.pGen, UInt(0.W), UInt(32.W), 4, p.nBufferDepth, 1, 1, false))

  val r_rdata = Reg(UInt(p.nMMapDataBit.W))

  // ******************************
  //              READ             
  // ******************************
  io.b_mmap.read.data := r_rdata

  r_rdata := 0.U
  switch (io.b_mmap.read.addr) {
    is (ADDR.VALID.U) {
      r_rdata := m_in.io.b_out(0).valid
    }
    is (ADDR.DIN.U) {
      r_rdata := m_in.io.b_out(0).data.get
    }
    is (ADDR.READY.U) {
      r_rdata := m_out.io.b_in(0).ready
    }
  }

  // ******************************
  //            INPUT
  // ******************************
  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      m_in.io.b_hw.get(h).init("Input")
    }
  }
  if (p.usePRnd) m_in.io.i_prnd.get := 0.U
  m_in.io.i_flush := 0.U.asTypeOf(m_in.io.i_flush)

  io.b_d32.in.ready := m_in.io.b_in(0).ready
  m_in.io.b_in(0).valid := io.b_d32.in.valid
  m_in.io.b_in(0).exec := io.b_d32.in.exec
  m_in.io.b_in(0).data.get := io.b_d32.in.data.get

  m_in.io.b_out(0).ready := io.b_mmap.read.en.asUInt.orR & (io.b_mmap.read.addr === ADDR.DIN.U)

  // ******************************
  //            OUTPUT
  // ******************************
  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      m_out.io.b_hw.get(h).init("Input")
    }
  }
  if (p.usePRnd) m_out.io.i_prnd.get := 0.U
  m_out.io.i_flush := 0.U.asTypeOf(m_out.io.i_flush)

  m_out.io.b_in(0).valid := io.b_mmap.write.en.asUInt.orR & (io.b_mmap.write.addr === ADDR.DOUT.U)
  m_out.io.b_in(0).exec := 0.U.asTypeOf(m_out.io.b_in(0).exec)
  m_out.io.b_in(0).data.get := io.b_mmap.write.data

  m_out.io.b_out(0).ready := io.b_d32.out.ready
  io.b_d32.out.valid := m_out.io.b_out(0).valid
  io.b_d32.out.exec := m_out.io.b_out(0).exec
  io.b_d32.out.data.get := m_out.io.b_out(0).data.get
}

object D32 extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new D32(D32Config.Default),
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

