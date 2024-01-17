/*
 * File: gpio.scala                                                            *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-17 05:08:51 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.gpio

import chisel3._
import chisel3.util._

import herd.common.bus._


class Gpio (p: GpioParams) extends Module {
  val io = IO(new Bundle {
    val b_mmap = new GpioMMapIO(p.nGpio32b)    

    val b_gpio = Vec(p.nGpio32b, new BiDirectIO(UInt(32.W)))
  })

  val r_eno = RegInit(VecInit(Seq.fill(p.nGpio32b)(0.U(32.W))))
  val r_out = RegInit(VecInit(Seq.fill(p.nGpio32b)(0.U(32.W))))
  val r_in = RegInit(VecInit(Seq.fill(p.nGpio32b)(0.U(32.W))))

  val w_reg = Wire(Vec(p.nGpio32b, UInt(32.W)))

  // ******************************
  //            CONFIG
  // ******************************
  // ------------------------------
  //             READ
  // ------------------------------ 
  io.b_mmap.eno := r_eno

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  for (g32 <- 0 until p.nGpio32b) {
    when (io.b_mmap.wen(g32 * 2)) {
      r_eno(g32) := io.b_mmap.wdata
    }
  }

  // ******************************
  //           REGISTER
  // ******************************
  for (g32 <- 0 until p.nGpio32b) {
    w_reg(g32) := (r_eno(g32) & r_out(g32)) | (~r_eno(g32) & r_in(g32))

    io.b_gpio(g32).eno := r_eno(g32)
    io.b_gpio(g32).out := r_out(g32)
    r_in(g32) := io.b_gpio(g32).in
  } 

  // ------------------------------
  //             READ
  // ------------------------------ 
  io.b_mmap.reg := w_reg

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  for (g32 <- 0 until p.nGpio32b) {
    when (io.b_mmap.wen(g32 * 2 + 1)) {
      r_out(g32) := io.b_mmap.wdata
    }
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

object Gpio extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Gpio(GpioConfigBase),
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