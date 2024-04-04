/*
 * File: gpio.scala                                                            *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-04-02 07:27:30 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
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

    val b_gpio = Vec(p.nGpio32b, new GpioIO(32))
  })

  val init_mode = Wire(Vec(p.nGpio32b, Vec(32, UInt(MODE.NBIT.W))))

  for (g32 <- 0 until p.nGpio32b) {
    for (g <- 0 until 32) {
      init_mode(g32)(g) := MODE.IN
    }
  }

  val r_mode = RegInit(init_mode)
  val r_din = RegInit(VecInit(Seq.fill(p.nGpio32b)(0.U(32.W))))
  val r_dout = RegInit(VecInit(Seq.fill(p.nGpio32b)(0.U(32.W))))

  val w_mode = Wire(Vec(p.nGpio32b, Vec(2, Vec(16, UInt(MODE.NBIT.W)))))

  // ******************************
  //            CONFIG
  // ******************************
  for (g32 <- 0 until p.nGpio32b) {
    io.b_gpio(g32).mode := r_mode(g32)
  } 

  // ------------------------------
  //             READ
  // ------------------------------ 
  for (g32 <- 0 until p.nGpio32b) {
    for (g <- 0 until 16) {
      w_mode(g32)(0)(g) := r_mode(g32)(g)
      w_mode(g32)(1)(g) := r_mode(g32)(16 + g)
    }

    io.b_mmap.mode(g32)(0) := w_mode(g32)(0).asUInt
    io.b_mmap.mode(g32)(1) := w_mode(g32)(1).asUInt
  }

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  for (g32 <- 0 until p.nGpio32b) {
    for (g <- 0 until 16) {
      when (io.b_mmap.wen(g32 * 4 + 0)) {
        r_mode(g32)(g) := io.b_mmap.wdata((g + 1) * 2 - 1, g * 2)
      }
      when (io.b_mmap.wen(g32 * 4 + 1)) {
        r_mode(g32)(16 + g) := io.b_mmap.wdata((g + 1) * 2 - 1, g * 2)
      }
    }
  }

  // ******************************
  //             DATA
  // ******************************
  for (g32 <- 0 until p.nGpio32b) {
    io.b_gpio(g32).dout := r_dout(g32)
    r_din(g32) := io.b_gpio(g32).din
  } 

  // ------------------------------
  //             READ
  // ------------------------------ 
  for (g32 <- 0 until p.nGpio32b) {
    io.b_mmap.din(g32) := r_din(g32)
    io.b_mmap.dout(g32) := r_dout(g32)
  }

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  for (g32 <- 0 until p.nGpio32b) {
    when (io.b_mmap.wen(g32 * 4 + 3)) {
      r_dout(g32) := io.b_mmap.wdata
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