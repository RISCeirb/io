/*
 * File: swirq.scala                                                           *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-07-30 08:29:13 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.pltf.swirq

import chisel3._
import chisel3.util._

import herd.common.gen._ 
import herd.io.periph._


class SwIrq (p: SwIrqParams) extends Module {  
  val io = IO(new Bundle {
    val b_mmap = new PeriphMMapIO(p)

    val o_irq = Output(UInt(p.nContext.W))
  })

  val r_irq = RegInit(VecInit(Seq.fill(p.nContext)(0.B)))  
  val r_rdata = Reg(UInt(p.nDataBit.W))

  val w_rirq = Wire(UInt(15872.W))
  val w_wirq = Wire(Vec(15872, Bool()))

  io.o_irq := r_irq.asUInt

  w_rirq := r_irq.asUInt
  w_wirq := 0.U.asTypeOf(w_wirq)
  for (x <- 0 until p.nContext) {
    r_irq(x) := w_wirq(x)
  }

  // ******************************
  //              READ             
  // ******************************
  io.b_mmap.read.data := r_rdata

  r_rdata := 0.U

  for (c32 <- 0 until p.nContext32b) {
    when (io.b_mmap.read.addr === ADDR.IRQ.U + (c32 * 4).U) {
      r_rdata := w_rirq((c32 + 1) * 32 - 1, c32 * 32)
    }
  }

  // ******************************
  //             WRITE
  // ******************************
  for (c32 <- 0 until p.nContext32b) {
    when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3) & (io.b_mmap.write.addr === ADDR.IRQ.U + (c32 * 4).U)) {
      for (b <- 0 until 32) {
        w_wirq(c32 * 32 + b) := io.b_mmap.write.data(b)
      }
    }
  }
}

object SwIrq extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new SwIrq(SwIrqConfig.Default),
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

