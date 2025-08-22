/*
 * File: mem.scala                                                             *
 * Created Date: 2023-09-14 08:00:18 am
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2025-08-21 10:11:31 am                                       *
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
import herd.common.mem.milk._


class VdmaMem (p: VdmaParams) extends Module {  
  val io = IO(new Bundle {
    val b_milk = new MilkIO(p.pMilk)

    val i_config = Input(new VdmaConfigBus(p))

    val b_out = new GenRVIO(p.pGen, new VdmaCtrlBus(), UInt(p.nDataBit.W))
  })

  val m_mem = Module(new GenFifo(p.pGen, new VdmaCtrlBus(), UInt(0.W), 4, p.nMemFifoDepth, 1, 1, false))
  val m_read = Module(new MilkDataInBack(p.pMilk, false, false))
  val m_out = Module(new GenBack(p.pGen, new VdmaCtrlBus(), UInt(p.nDataBit.W), false, false, true, false))

  val w_last = Wire(Bool())

  // ******************************
  //              REQ
  // ******************************
  val r_en = RegInit(false.B)
  val r_sync = RegInit(false.B)
  val r_addr = Reg(UInt(p.nAddrBit.W))
  val r_end = Reg(UInt(p.nAddrBit.W))

  // ------------------------------
  //            ADDRESS
  // ------------------------------
  r_sync := (r_sync & ~(io.b_milk.req.ready(0) & m_mem.io.b_in(0).ready)) | (~r_sync & r_en & (r_end =/= io.i_config.end))

  w_last := r_sync | ((r_addr + p.nDataByte.U) >= r_end)

  when (r_en) {
    when (io.b_milk.req.ready(0) & m_mem.io.b_in(0).ready) {
      when (w_last) {
        r_en := io.i_config.en
        r_addr := io.i_config.addr
        r_end := io.i_config.end
      }.otherwise {
        r_addr := r_addr + p.nDataByte.U
      }
    }
  }.otherwise {
    r_en := io.i_config.en
    r_addr := io.i_config.addr
    r_end := io.i_config.end
  }

  // ------------------------------
  //              MILK
  // ------------------------------
  io.b_milk.req.valid := r_en & m_mem.io.b_in(0).ready
  io.b_milk.req.exec := DontCare
  io.b_milk.req.exec.hart := 0.U
  io.b_milk.req.ctrl.op := 0.B
  io.b_milk.req.ctrl.size := SIZE.toSize(p.nDataBit).U
  io.b_milk.req.ctrl.addr := r_addr
  io.b_milk.req.ctrl.cache := true.B

  // ------------------------------
  //              FIFO
  // ------------------------------
  m_mem.io.i_flush(0) := false.B

  m_mem.io.b_in(0).valid := r_en & io.b_milk.req.ready(0)
  m_mem.io.b_in(0).exec := DontCare
  m_mem.io.b_in(0).exec.hart := 0.U
  m_mem.io.b_in(0).ctrl.get.sync := r_sync
  m_mem.io.b_in(0).ctrl.get.last := w_last

  // ******************************
  //              ACK
  // ******************************
  m_out.io.i_flush(0) := false.B

  io.b_milk.write.valid := false.B
  io.b_milk.write.exec := DontCare
  io.b_milk.write.exec.hart := 0.U
  io.b_milk.write.data := 0.U

  m_read.io.b_port <> io.b_milk.read

  m_read.io.b_out.ready := m_out.io.b_in.ready & m_mem.io.b_out(0).valid
  m_mem.io.b_out(0).ready := m_out.io.b_in.ready & m_read.io.b_out.valid
  m_out.io.b_in.valid := m_mem.io.b_out(0).valid & m_read.io.b_out.valid
  m_out.io.b_in.exec := m_mem.io.b_out(0).exec
  m_out.io.b_in.ctrl.get := m_mem.io.b_out(0).ctrl.get
  m_out.io.b_in.data.get := m_read.io.b_out.data.get

  io.b_out <> m_out.io.b_out

  // ******************************
  //           SIMULATION
  // ****************************** 
  if (p.isSim) {
    dontTouch(io.i_config)
  }
}

object VdmaMem extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new VdmaMem(VdmaConfig.Default),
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