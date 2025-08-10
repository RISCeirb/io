/*
 * File: timing.scala                                                          *
 * Created Date: 2023-09-11 04:44:30 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2025-07-31 02:14:44 pm                                       *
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


class Timing(p: VgaParams) extends Module {  
  val io = IO(new Bundle {
    val i_config = Input(new VgaConfigBus())
    val i_sync = Input(Bool())
    val i_last = Input(Bool())
    
    val o_out = Output(new VgaTimingBus(p))
  })

  def setTimingRef(TREF: TimingRef): TimingRefBus = {
    val w_tref = Wire(new TimingRefBus(p))

    w_tref.hpx := (TREF.HPX - 1).U
    w_tref.hdmin := TREF.HBPORCH.U
    w_tref.hdmax := (TREF.HBPORCH + TREF.HAPX).U
    w_tref.hsmin := (TREF.HPX - TREF.HSYNC).U

    w_tref.vpx := (TREF.VPX - 1).U
    w_tref.vdmin := TREF.VBPORCH.U
    w_tref.vdmax := (TREF.VBPORCH + TREF.VAPX).U
    w_tref.vsmin := (TREF.VPX - TREF.VSYNC).U

    return w_tref
  }

  val r_run = RegInit(0.B)
  val r_last = RegInit(0.B)

  val r_res = Reg(UInt(RES.NBIT.W))
  val r_hsp = RegInit(0.U(p.nTimingBit.W))
  val r_vsp = RegInit(0.U(p.nTimingBit.W))

  val w_tref = Wire(new TimingRefBus(p))
  val w_hend = Wire(Bool())
  val w_vend = Wire(Bool())

  val w_de = Wire(Bool())
  val w_sync = Wire(Bool())

  // ******************************
  //           RESOLUTION
  // ******************************
  w_tref := setTimingRef(P480)
    
  switch (r_res) {
    is (RES.P480) {
      if (p.hasRes.contains("640x480p 60Hz")) {
        w_tref := setTimingRef(P480)
      }
    }

    is (RES.P600) {
      if (p.hasRes.contains("800x600p 60Hz")) {
        w_tref := setTimingRef(P600)
      }
    }

    is (RES.P720) {
      if (p.hasRes.contains("1280x720p 60Hz")) {
        w_tref := setTimingRef(P720)
      }
    }

    is (RES.P1080) {
      if (p.hasRes.contains("1920x1080p 60Hz")) {
        w_tref := setTimingRef(P1080)
      }
    }
  }

  w_hend := (r_hsp === w_tref.hpx)
  w_vend := (r_vsp === w_tref.vpx)

  // ******************************
  //         START & UPDATE
  // ******************************  
  w_sync := io.i_sync | (r_last & w_de)

  when (~r_run | w_sync) {
    r_run := io.i_config.en
    r_res := io.i_config.res
  }.elsewhen(w_hend & w_vend) {
    r_res := io.i_config.res
  }

  // ******************************
  //           POSITION
  // ******************************
  when (~r_run | w_sync) {
    r_hsp := 0.U
    r_vsp := 0.U
    r_last := 0.B
  }.otherwise {
    r_last := io.i_last & w_de

    when (r_hsp === w_tref.hpx) {
      r_hsp := 0.U
      when (r_vsp === w_tref.vpx) {
        r_vsp := 0.U
        r_last := 0.B
      }.otherwise {
        r_vsp := r_vsp + 1.U
      }
    }.otherwise {
      r_hsp := r_hsp + 1.U
    }
  }

  io.o_out.hsp := r_hsp
  io.o_out.vsp := r_vsp
  
  // ******************************
  //        SYNC & DATA ENABLE
  // ******************************
  w_de := r_run & (r_hsp >= w_tref.hdmin) & (r_hsp < w_tref.hdmax) & (r_vsp >= w_tref.vdmin) & (r_vsp < w_tref.vdmax)
  
  io.o_out.de := w_de & ~r_last
  io.o_out.hsync := r_run & ~(r_hsp >= w_tref.hsmin)
  io.o_out.vsync := r_run & ~(r_vsp >= w_tref.vsmin)
}

object Timing extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Timing(VgaConfig.Default),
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