/*
 * File: px.scala                                                              *
 * Created Date: 2023-09-12 08:30:39 am
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2025-08-21 10:14:00 am                                       *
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


class Px (p: VgaParams) extends Module {  
  val io = IO(new Bundle {
    val b_in = Flipped(new GenRVIO(p.pGen, new PxCtrlBus(p.nInPx), Vec(p.nInPx, UInt(12.W))))

    val b_out = new GenRVIO(p.pGen, new VgaCtrlBus(), UInt(12.W))
  })

  val m_pack = Module(new GenBack(p.pGen, new PxCtrlBus(p.nInPx), Vec(p.nInPx, UInt(12.W)), false, false, true, false))
  val m_px = Module(new GenBack(p.pGen, new VgaCtrlBus(), UInt(12.W), false, false, true, false))

  val r_en = RegInit(VecInit(Seq.fill(p.nInPx)(0.B)))
  val r_ctrl = Reg(new VgaCtrlBus())
  val r_data = Reg(Vec(p.nInPx, UInt(12.W)))

  val w_slct = Wire(UInt(log2Ceil(p.nInPx).W))
  val w_av = Wire(Bool())
  val w_en = Wire(Vec(p.nInPx, Bool()))

  m_pack.io.i_flush(0) := false.B
  m_px.io.i_flush(0) := false.B

  m_pack.io.b_in <> io.b_in

  m_pack.io.b_out.ready := ~w_av | (~w_en.asUInt.orR & m_px.io.b_in.ready)

  w_slct := PriorityEncoder(r_en)
  w_av := r_en.asUInt.orR
  w_en := r_en
  w_en(w_slct) := ~m_px.io.b_in.ready

  when (~w_av | (~w_en.asUInt.orR & m_px.io.b_in.ready)) {
    for (ip <- 0 until p.nInPx) {
      r_en(ip) := m_pack.io.b_out.valid & m_pack.io.b_out.ctrl.get.en(ip)
      r_ctrl.sync := m_pack.io.b_out.ctrl.get.sync
      r_ctrl.last := m_pack.io.b_out.ctrl.get.last
      r_data(ip) := m_pack.io.b_out.data.get(ip)
    }    
  }.otherwise {
    r_en := w_en
  }

  m_px.io.b_in.valid := w_av
  m_px.io.b_in.exec := DontCare
  m_px.io.b_in.exec.hart := 0.U
  m_px.io.b_in.ctrl.get.sync := r_ctrl.sync & ~w_en.asUInt.orR
  m_px.io.b_in.ctrl.get.last := r_ctrl.last & ~w_en.asUInt.orR
  m_px.io.b_in.data.get := r_data(w_slct)

  io.b_out <> m_px.io.b_out

  // ******************************
  //           SIMULATION
  // ******************************  
  if (p.isSim) {

  }
}

object Px extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Px(VgaConfig.Default),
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