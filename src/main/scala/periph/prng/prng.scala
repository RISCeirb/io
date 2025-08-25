/*
 * File: prng.scala                                                            *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-20 03:40:39 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.prng

import chisel3._
import chisel3.util._
import chisel3.util.random._

import herd.common.gen._ 
import herd.io.periph._


class PRng (p: PRngParams) extends Module {  
  val io = IO(new Bundle {
    val b_mmap = new PeriphMMapIO(p)

    val o_prnd = Output(UInt(512.W))
  })

  val init_config = Wire(new PRngConfigBus())

  init_config := DontCare
  init_config.en := false.B

  val r_config = RegInit(init_config)
  val r_lfsr = Reg(UInt(512.W))
  val r_rdata = Reg(UInt(p.nMMapDataBit.W))

  val w_config = Wire(new PRngConfigBus())
  val w_lfsr = Wire(UInt(512.W))

  w_config := r_config
  w_lfsr := r_lfsr

  r_config := w_config
  r_lfsr := w_lfsr

  io.o_prnd := r_lfsr

  // ******************************
  //              READ             
  // ******************************
  io.b_mmap.read.data := r_rdata

  r_rdata := 0.U
  
  switch (io.b_mmap.read.addr) {
    is (ADDR.CONFIG.U) {
      r_rdata := Cat( 0.U(8.W),
                      0.U(8.W),
                      0.U(8.W),
                      0.U(7.W), r_config.en)
    }
  }

  for (lw <- 0 until 16) {
    when (io.b_mmap.read.addr === ADDR.LFSR.U + (lw * 4).U) {
      r_rdata := r_lfsr((lw + 1) * 32 - 1, lw * 32)
    }
  }

  // ******************************
  //              LFSR
  // ******************************
  when (r_config.en) {
    w_lfsr := Cat(r_lfsr(510, 0), r_lfsr(511) ^ r_lfsr(509) ^ r_lfsr(506) ^ r_lfsr(503))
  }

  // ******************************
  //             WRITE
  // ******************************
  switch (io.b_mmap.write.addr) {
    is (ADDR.CONFIG.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_config.en := io.b_mmap.write.data(0)   
      }        
    }
  }

  for (lw <- 0 until 16) {
    when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3) & (io.b_mmap.write.addr === ADDR.LFSR.U + (lw * 4).U)) {
      if (lw == 0) {
        w_lfsr := Cat(r_lfsr(511, 32), io.b_mmap.write.data(31, 0))
      } else if (lw == 15) {
        w_lfsr := Cat(io.b_mmap.write.data(31, 0), r_lfsr(479, 0))
      } else {
        w_lfsr := Cat(r_lfsr(511, (lw + 1) * 32), io.b_mmap.write.data(31, 0), r_lfsr(lw * 32 - 1, 0))
      }
    }
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {

  }
}

object PRng extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new PRng(PRngConfig.Default),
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

