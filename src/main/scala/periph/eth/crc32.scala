/*
 * File: crc32.scala                                                           *
 * Created Date: 2023-06-16 03:22:10 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2024-04-12 08:49:03 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2024 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._


class EthCrc32(nBit: Int) extends Module {
  val io = IO(new Bundle {
    val i_init = Input(UInt(32.W))
    val i_poly = Input(UInt(32.W))

    val i_en = Input(Bool())
    val i_first = Input(Bool())
    val i_bits = Input(UInt(nBit.W))
    
    val o_crc = Output(UInt(32.W))
  })  

  val r_crc = Reg(UInt(32.W))

  val w_crc = Wire(Vec(nBit + 1, UInt(36.W)))

  // ******************************
  //             FIRST
  // ******************************
  when (io.i_first) {
    w_crc(0) := io.i_init ^ io.i_bits
  }.otherwise {
    w_crc(0) := r_crc ^ io.i_bits
  }

  // ******************************
  //             LOOP
  // ******************************  
  for (b <- 0 until nBit) {
    when (w_crc(b)(0)) {
      w_crc(b + 1) := ((w_crc(b) >> 1.U) ^ io.i_poly)
    }.otherwise {
      w_crc(b + 1) := (w_crc(b) >> 1.U)
    }
  }
  
  when (io.i_en) {
    r_crc := w_crc(nBit)
    io.o_crc := (w_crc(nBit) ^ io.i_init)
  }.otherwise {
    io.o_crc := (r_crc ^ io.i_init)
  }
}

object EthCrc32 extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new EthCrc32(8),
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