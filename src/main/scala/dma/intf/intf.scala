/*
 * File: intf.scala                                                            *
 * Created Date: 2023-04-23 05:03:17 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-22 08:38:21 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.dma

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.common.mem.milk._


class DmaIntf (p: DmaParams) extends Module {
  val io = IO(new Bundle {
    val b_hw = if (p.useHw) Some(Vec(p.nHart, new GenHwIO(p.pGen))) else None
    val i_prnd = if (p.usePRnd) Some(Input(UInt(p.nPRndBit.W))) else None
    
    val i_config = Input(new DmaConfigBus(p))
    val i_status = Input(new DmaStatusBus(p))
    val o_idle = Output(Bool())

    val b_rmilk = new MilkIO(p.pRMilk)
    val b_wmilk = new MilkIO(p.pWMilk)
  })

  val m_rmilk = Module(new DmaIntfRMilk(p))
  val m_wmilk = Module(new DmaIntfWMilk(p))
  val m_data = Module(new DmaIntfData(p))

  val m_req = Module(new GenFifo(p.pGen, UInt(0.W), UInt(0.W), 4, p.nReqDepth, 1, 1, false))
  val m_ack = Module(new GenFifo(p.pGen, UInt(0.W), UInt(p.nDataBit.W), 4, p.nAckDepth, 1, 1, false))

  val w_idle = Wire(Bool())
  val w_ridle = Wire(Bool())
  val w_widle = Wire(Bool())

  if (p.useHw) m_req.io.b_hw.get <> io.b_hw.get
  if (p.usePRnd) m_req.io.i_prnd.get := io.i_prnd.get
  m_req.io.i_flush := 0.U.asTypeOf(m_req.io.i_flush)

  if (p.useHw) m_ack.io.b_hw.get <> io.b_hw.get
  if (p.usePRnd) m_ack.io.i_prnd.get := io.i_prnd.get
  m_ack.io.i_flush := 0.U.asTypeOf(m_ack.io.i_flush)

  w_idle := w_ridle & w_widle
  io.o_idle := w_idle

  // ******************************
  //           INTERFACE
  // ******************************
  // ------------------------------
  //             RMILK
  // ------------------------------
  if (p.useHw) m_rmilk.io.b_hw.get <> io.b_hw.get
  if (p.usePRnd) m_rmilk.io.i_prnd.get := io.i_prnd.get

  m_rmilk.io.i_config := io.i_config
  m_rmilk.io.i_config.start := io.i_config.start & (io.i_config.rintf === INTF.MILK)
  m_rmilk.io.i_status := io.i_status
  m_rmilk.io.i_rw := false.B
  m_rmilk.io.i_idle := w_idle

  m_rmilk.io.b_port <> io.b_rmilk

  m_rmilk.io.b_out.req.ready := false.B
  m_rmilk.io.b_out.ack.ready := false.B

  // ------------------------------
  //             WMILK
  // ------------------------------
  if (p.useHw) m_wmilk.io.b_hw.get <> io.b_hw.get
  if (p.usePRnd) m_wmilk.io.i_prnd.get := io.i_prnd.get

  m_wmilk.io.i_config := io.i_config
  m_wmilk.io.i_config.start := io.i_config.start & (io.i_config.wintf === INTF.MILK)
  m_wmilk.io.i_status := io.i_status
  m_wmilk.io.i_rw := true.B
  m_wmilk.io.i_idle := w_idle

  m_wmilk.io.b_in.req := DontCare
  m_wmilk.io.b_in.req.valid := false.B
  m_wmilk.io.b_in.ack := DontCare
  m_wmilk.io.b_in.ack.valid := false.B

  m_wmilk.io.b_port <> io.b_wmilk

  // ------------------------------
  //              DATA
  // ------------------------------
  if (p.useHw) m_data.io.b_hw.get <> io.b_hw.get
  if (p.usePRnd) m_data.io.i_prnd.get := io.i_prnd.get

  m_data.io.i_config := io.i_config
  m_data.io.i_config.start := io.i_config.start & (io.i_config.rintf === INTF.DATA)
  m_data.io.i_status := io.i_status
  m_data.io.i_rw := false.B
  m_data.io.i_idle := w_idle

  m_data.io.b_out.req.ready := false.B
  m_data.io.b_out.ack.ready := false.B
  
  // ******************************
  //              READ
  // ******************************
  val r_rintf = Reg(UInt(INTF.NBIT.W))

  when (io.i_config.start & ~io.i_status.error) {
    r_rintf := io.i_config.rintf
  }

  w_ridle := false.B
  m_req.io.b_in(0) := DontCare
  m_req.io.b_in(0).valid := false.B
  m_ack.io.b_in(0) := DontCare
  m_ack.io.b_in(0).valid := false.B

  switch (r_rintf) {
    is (INTF.MILK) {
      w_ridle := m_rmilk.io.o_idle
      m_req.io.b_in(0) <> m_rmilk.io.b_out.req
      m_ack.io.b_in(0) <> m_rmilk.io.b_out.ack
    }
    is (INTF.DATA) {
      w_ridle := m_data.io.o_idle
      m_req.io.b_in(0) <> m_data.io.b_out.req
      m_ack.io.b_in(0) <> m_data.io.b_out.ack
    }
  }
  
  // ******************************
  //             WRITE
  // ******************************
  val r_wintf = Reg(UInt(INTF.NBIT.W))

  when (io.i_config.start & ~io.i_status.error) {
    r_wintf := io.i_config.wintf
  }

  w_widle := false.B
  m_req.io.b_out(0).ready := false.B
  m_ack.io.b_out(0).ready := false.B

  switch (r_wintf) {
    is (INTF.MILK) {
      w_widle := m_wmilk.io.o_idle
      m_req.io.b_out(0) <> m_wmilk.io.b_in.req
      m_ack.io.b_out(0) <> m_wmilk.io.b_in.ack
    }
  }

  // ******************************
  //               HW
  // ******************************
  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      io.b_hw.get(h).free := m_rmilk.io.b_hw.get(h).free & m_wmilk.io.b_hw.get(h).free & m_data.io.b_hw.get(h).free & m_req.io.b_hw.get(h).free & m_ack.io.b_hw.get(h).free
    }
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

object DmaIntf extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new DmaIntf(DmaConfig.Default),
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