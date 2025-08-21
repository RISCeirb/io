/*
 * File: ctrl.scala                                                            *
 * Created Date: 2023-09-12 08:26:45 am
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2025-08-20 03:35:44 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2025 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.display.vga

import chisel3._
import chisel3.util._

import herd.common.gen._


class Ctrl (p: VgaParams) extends Module {  
  val io = IO(new Bundle {
    val i_config = Input(new VgaConfigBus())

    val o_sync = Output(Bool())
    val o_last = Output(Bool())
    val i_timing = Input(new VgaTimingBus(p))

    val b_in = Flipped(new GenRVIO(p.pGen, new VgaCtrlBus(), UInt(12.W)))

    val b_vga = new VgaIO()
  })

  val init_vga = Wire(new VgaBus())

  init_vga.hsync := 1.B
  init_vga.vsync := 1.B
  init_vga.red := 0.U
  init_vga.green := 0.U
  init_vga.blue := 0.U

  val r_vga = Reg(new VgaBus())

  // ******************************
  //          SYNCHRONIZE
  // ******************************
  io.b_in.ready := io.i_timing.de

  io.o_sync := io.b_in.valid & io.b_in.ctrl.get.sync
  io.o_last := io.b_in.valid & io.b_in.ctrl.get.last

  // ******************************
  //            REGISTER
  // ******************************
  r_vga.hsync := io.i_timing.hsync
  r_vga.vsync := io.i_timing.vsync
  when (io.i_timing.de) {
    r_vga.red := io.b_in.data.get(3, 0)
    r_vga.green := io.b_in.data.get(7, 4)
    r_vga.blue := io.b_in.data.get(11, 8)
  }.otherwise {
    r_vga.red := 0.U
    r_vga.green := 0.U
    r_vga.blue := 0.U
  }

  // ******************************
  //            OUTPUT
  // ******************************
  io.b_vga.hsync := r_vga.hsync
  io.b_vga.vsync := r_vga.vsync
  io.b_vga.red := r_vga.red
  io.b_vga.green := r_vga.green
  io.b_vga.blue := r_vga.blue

  // ******************************
  //           SIMULATION
  // ******************************  
  if (p.isSim) {

  }
}

object Ctrl extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Ctrl(VgaConfig.Default),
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