/*
 * File: vga.scala                                                             *
 * Created Date: 2023-09-12 08:30:39 am
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2025-08-20 03:35:51 pm                                       *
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
import herd.io.display.vdma.{PxCtrlBus}


class Vga (p: VgaParams) extends Module {  
  val io = IO(new Bundle {
    val clk_in = Input(Clock())
    val rst_in = Input(Bool())
    val b_in = Flipped(new GenRVIO(p.pGen, new PxCtrlBus(p.nInPx), Vec(p.nInPx, UInt(12.W))))

    val i_config = Input(new VgaConfigBus())

    val clk_vga = Input(Clock())
    val rst_vga = Input(Bool())
    val b_vga = new VgaIO()
  })

  // ******************************
  //      INPUT/VGA CLOCK DOMAIN
  // ******************************  
//  val m_abuf = Module(new GenAFifo(p.pGen, new PxCtrlBus(p.nInPx), Vec(p.nInPx, UInt(12.W)), p.nBufferDepth, p.nBufferSync))
  val m_abuf = Module(new GenAFifoRam(p.pGen, new PxCtrlBus(p.nInPx), Vec(p.nInPx, UInt(12.W)), p.nBufferDepth, p.nBufferSync, false))

  m_abuf.io.clk_in := io.clk_in
  m_abuf.io.rst_in := io.rst_in
  m_abuf.io.b_in <> io.b_in

  m_abuf.io.clk_out := io.clk_vga
  m_abuf.io.rst_out := io.rst_vga

  // ******************************
  //        VGA CLOCK DOMAIN
  // ******************************
  withClockAndReset(io.clk_vga, io.rst_vga) {    
    val m_px = Module(new Px(p))
    val m_timing = Module(new Timing(p))
    val m_ctrl =  Module(new Ctrl(p))

    m_px.io.b_in <> m_abuf.io.b_out  

    m_timing.io.i_config := io.i_config
    m_timing.io.i_sync := m_ctrl.io.o_sync
    m_timing.io.i_last := m_ctrl.io.o_last

    m_ctrl.io.b_in <> m_px.io.b_out
    m_ctrl.io.i_config := io.i_config
    m_ctrl.io.i_timing <> m_timing.io.o_out
    m_ctrl.io.b_vga <> io.b_vga   
  }  

  // ******************************
  //           SIMULATION
  // ******************************  
  if (p.isSim) {

  }
}

object Vga extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Vga(VgaConfig.Default),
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