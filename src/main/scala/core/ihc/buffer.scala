/*
 * File: buffer.scala                                                          *
 * Created Date: 2025-02-27 08:29:08 am                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-05 01:43:27 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * Email: mathieu.escouteloup@ims-bordeaux.com                                 *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.ihc

import chisel3._
import chisel3.util._

import herd.common.gen._ 
import herd.io.periph._


class IhcBuffer (p: GenParams, nDataByte: Int, depth: Int) extends Module {  
  val io = IO(new Bundle {
    val b_in = Flipped(new GenRVIO(p, UInt(0.W), UInt((nDataByte * 8).W)))
    val b_out = new GenRVIO(p, UInt(0.W), UInt((nDataByte * 8).W))
  })

  if (depth > 0) {
    val m_fifo = Module(new GenFifo(p, UInt(0.W), UInt((nDataByte * 8).W), 4, depth, 1, 1, false))

    m_fifo.io.i_flush(0) := false.B

    m_fifo.io.b_in(0) <> io.b_in
    m_fifo.io.b_out(0) <> io.b_out
  } else {
    io.b_out <> io.b_in
  }
}

object IhcBuffer extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new IhcBuffer(GenConfig.Default, 4, 4),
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