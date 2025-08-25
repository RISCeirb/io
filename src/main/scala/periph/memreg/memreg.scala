/*
 * File: memreg.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-20 03:40:35 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.memreg

import chisel3._
import chisel3.util._

import herd.common.gen._ 
import herd.io.periph._


class MemReg (p: MemRegParams) extends Module {  
  val io = IO(new Bundle {
    val b_mmap = new PeriphMMapIO(p)

    val o_sim = if (p.isSim) Some(Output(Vec(p.nReg, UInt(32.W)))) else None
  })

  val r_reg = Reg(Vec(p.nReg, UInt(32.W)))
  val r_rdata = Reg(UInt(p.nMMapDataBit.W))

  // ******************************
  //              READ             
  // ******************************
  io.b_mmap.read.data := r_rdata

  r_rdata := 0.U

  for (r <- 0 until p.nReg) {
    when (io.b_mmap.read.addr === ADDR.REG.U + (r * 4).U) {
      r_rdata := r_reg(r)
    }
  }

  // ******************************
  //             WRITE
  // ******************************
  for (r <- 0 until p.nReg) {
    when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3) & (io.b_mmap.write.addr === ADDR.REG.U + (r * 4).U)) {
      r_reg(r) := io.b_mmap.write.data
    }
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    io.o_sim.get := r_reg
  }
}

object MemReg extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new MemReg(MemRegConfig.Default),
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

