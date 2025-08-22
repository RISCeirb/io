/*
 * File: resize12.scala                                                        *
 * Created Date: 2023-09-12 12:03:05 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2025-08-21 10:11:45 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2025 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.display.vdma

import chisel3._
import chisel3.util._

import herd.common.gen._


class Resize12 (p: VdmaParams) extends Module {  
  val io = IO(new Bundle {
    val b_in = Flipped(new GenRVIO(p.pGen, new VdmaCtrlBus(), UInt(p.nDataBit.W)))

    val i_config = Input(new VdmaConfigBus(p))  
    val o_cpx = Output(UInt(log2Ceil(p.nPxMax + 1).W))

    val b_out = new GenRVIO(p.pGen, new PxCtrlBus(p.nPxDataCeil), Vec(p.nPxDataCeil, UInt(12.W)))
  })

  val m_out = Module(new GenBack(p.pGen, new PxCtrlBus(p.nPxDataCeil), Vec(p.nPxDataCeil, UInt(12.W)), false, false, true, false))

  val r_config = Reg(new VdmaConfigBus(p))
  val r_cpx = RegInit(0.U(log2Ceil(p.nPxMax + 1).W))
  val r_cnt = RegInit(0.U(4.W))
  val r_data = RegInit(0.U(12.W))

  val w_data = Wire(UInt((p.nDataBit + 12).W))
  val w_en = Wire(Vec(p.nPxDataCeil, Bool()))
  val w_px = Wire(Vec(p.nPxDataCeil, UInt(12.W)))
  val w_epx = Wire(UInt(log2Ceil(p.nPxDataCeil + 1).W))
  val w_sync = Wire(Bool())
  val w_last = Wire(Bool())
  val w_init = Wire(Bool())

  // ******************************
  //            CONVERT
  // ****************************** 
  w_data := io.b_in.data.get
  when (r_cnt =/= 0.U) {
    for (c <- 1 until 12) {
      when (c.U === r_cnt) {
        w_data := Cat(io.b_in.data.get, r_data(c - 1, 0))
      }
    }
  }

  w_en := 0.U.asTypeOf(w_en)
  w_px := DontCare
  w_epx := PopCount(w_en)
  w_sync := io.b_in.ctrl.get.sync
  w_last := io.b_in.ctrl.get.last
  w_init := ~io.i_config.en | ~r_config.en | (io.b_out.ready & (w_sync | w_last))

  io.b_in.ready := m_out.io.b_in.ready

  when (m_out.io.b_in.ready) {
    // ------------------------------
    //             ALIGN
    // ------------------------------
    when (r_config.align) {
      r_cnt := 0.U
      for (d16 <- 0 until p.n16Data) {
        w_en(d16) := io.b_in.valid & ((r_cpx + d16.U) < r_config.npx)
        w_px(d16) := io.b_in.data.get(((d16 + 1) * 16 - 4) - 1, d16 * 16)
      }

    // ------------------------------
    //            RESIZE
    // ------------------------------
    }.otherwise {
      when (io.b_in.valid) {
        for (dc <- 0 until p.nPxDataCeil) {
          if (dc < p.nPxDataFull) {
            w_en(dc) := ((r_cpx + dc.U) < r_config.npx)
          } else {
            w_en(dc) := ((r_cpx + dc.U) < r_config.npx) & (r_cnt >= (12 - (p.nDataBit % 12)).U)
          }          
          w_px(dc) := w_data(((dc + 1) * 12) - 1, dc * 12)
        }
        
        when (w_epx === p.nPxDataCeil.U) {
          r_cnt := p.nDataBit.U(8.W) + r_cnt - (p.nPxDataCeil * 12).U
          r_data := (w_data >> (p.nPxDataCeil * 12).U)
        }.otherwise {
          r_cnt := p.nDataBit.U(8.W) + r_cnt - (p.nPxDataFull * 12).U
          r_data := (w_data >> (p.nPxDataFull * 12).U)
        }
      }
    }
  }

  // ******************************
  //             OUTPUT
  // ******************************  
  m_out.io.i_flush(0) := false.B

  m_out.io.b_in.valid := w_en.asUInt.orR
  m_out.io.b_in.exec := io.b_in.exec
  m_out.io.b_in.ctrl.get.sync := io.b_in.ctrl.get.sync
  m_out.io.b_in.ctrl.get.last := io.b_in.ctrl.get.last
  m_out.io.b_in.ctrl.get.en := w_en
  m_out.io.b_in.data.get := w_px

  io.b_out <> m_out.io.b_out

  // ******************************
  //           REGISTERS
  // ******************************
  when (w_init) {
    r_config := io.i_config
    r_cpx := 0.U
    r_cnt := 0.U
  }.elsewhen (m_out.io.b_in.ready) {
    r_cpx := r_cpx + PopCount(w_en.asUInt)  
  }

  io.o_cpx := r_cpx

  // ******************************
  //          SIMULATION
  // ******************************  
  if (p.isSim) {
    dontTouch(io.i_config)
    dontTouch(r_cpx)
    dontTouch(r_cnt)
    dontTouch(r_data)
  }
}

object Resize12 extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Resize12(VdmaConfig.Default),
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