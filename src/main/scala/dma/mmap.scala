/*
 * File: mmap.scala                                                            *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-06-19 04:20:21 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.dma

import chisel3._
import chisel3.util._

import herd.common.bus._
import herd.common.gen._
import herd.common.mem.milk._
import herd.io.periph._


class MMap (p: DmaParams) extends Module {
  require((p.pPort.size == 1), "Only one port is available for MMap.")
  require(((p.nDataBit == 32) || (p.nDataBit == 64)), "MMap must have 32 or 64 data bits.")

  val io = IO(new Bundle {        
    val b_hw = if (p.useHw) Some(Vec(p.nHart, new GenHwIO(p))) else None

    val b_port  = Flipped(new MilkIO(p.pPort(0)))

    val b_dma = Flipped(new PeriphMMapIO(p))
  })

  val m_req = Module(new MilkReqReg(p.pPort(0), true, p.useReqReg))
  val m_ack = Module(new GenReg(p, new MilkReqBus(p.pPort(0)), UInt(p.nDataBit.W), true, false, false, true, false))

  val w_req = Wire(new GenVBus(p, new MilkReqBus(p.pPort(0)), UInt(0.W)))
  val w_ack = Wire(new GenVBus(p, new MilkReqBus(p.pPort(0)), UInt(p.nDataBit.W)))  

  val w_rdata = Wire(UInt(p.nDataBit.W))
  val w_wdata = Wire(UInt(p.nDataBit.W))  

  // ******************************
  //          DEFAULT I/Os
  // ******************************
  io.b_dma.hart := w_req.hart
  io.b_dma.addr := w_req.ctrl.get.addr
  io.b_dma.ren := 0.U
  io.b_dma.wen := 0.U
  io.b_dma.wdata := w_wdata   

  // ******************************
  //              REQ
  // ******************************  
  val w_req_wait = Wire(Bool())  

  val w_req_wwait = Wire(Bool())
  val w_req_await = Wire(Bool())

  val w_req_mask = Wire(UInt(p.nDataByte.W))

  // ------------------------------
  //             PORT
  // ------------------------------
  if (p.useHw) m_req.io.b_hw.get <> io.b_hw.get
  m_req.io.b_in <> io.b_port.req
  m_req.io.b_out.ready := ~w_req_wait & ~w_req_await

  w_req.valid := m_req.io.b_out.valid
  w_req.hart := m_req.io.b_out.hart
  w_req.ctrl.get := m_req.io.b_out.ctrl
  if (p.readOnly) w_req.ctrl.get.op := OP.R
  w_req_mask := SIZE.toMask(p.nDataByte, w_req.ctrl.get.size)

  // ------------------------------
  //             WAIT
  // ------------------------------  
  if (p.readOnly) {
    w_req_wwait := false.B
  } else {
    w_req_wwait := m_ack.io.o_val.valid & m_ack.io.o_val.ctrl.get.wa & w_req.ctrl.get.ra 
  }  

  w_req_wait := w_req_wwait

  // ------------------------------
  //             READ
  // ------------------------------
  when (w_req.valid & w_req.ctrl.get.ra) {
    io.b_dma.hart := w_req.hart
    io.b_dma.addr := w_req.ctrl.get.addr
    io.b_dma.ren := w_req_mask
  }   

  // ******************************
  //             ACK
  // ******************************  
  val w_ack_pwait = Wire(Bool())
  val w_milk_wwait = Wire(Bool())
  val w_milk_rwait = Wire(Bool())

  val w_ack_mask = Wire(UInt(p.nDataByte.W))

  val r_ack_rdata_av = RegInit(false.B)
  val r_ack_rdata = Reg(UInt((p.nDataByte * 8).W))

  val w_ack_rdata_av = Wire(Bool())
  val w_ack_rdata = Wire(UInt((p.nDataByte * 8).W))

  w_ack_rdata_av := r_ack_rdata_av
  w_ack_rdata := r_ack_rdata
  
  // ------------------------------
  //           REGISTER
  // ------------------------------  
  if (p.useHw) m_ack.io.b_hw.get <> io.b_hw.get
  for (h <- 0 until p.nHart) {
    m_ack.io.i_flush(h) := false.B
  }

  w_req_await := ~m_ack.io.b_in.ready
  m_ack.io.b_in.valid := w_req.valid & ~w_req_wait
  m_ack.io.b_in.hart := w_req.hart
  m_ack.io.b_in.ctrl.get := w_req.ctrl.get
  m_ack.io.b_in.data.get := w_rdata

  m_ack.io.b_out.ready := ~w_ack_pwait
  w_ack.valid := m_ack.io.b_out.valid
  w_ack.hart := m_ack.io.b_out.hart
  w_ack.ctrl.get := m_ack.io.b_out.ctrl.get
  w_ack.data.get := m_ack.io.b_out.data.get
  w_ack_mask := SIZE.toMask(p.nDataByte, w_ack.ctrl.get.size)

  // ------------------------------
  //             PORT
  // ------------------------------
  val m_wmilk = if (!p.readOnly) Some(Module(new MilkDataReg(p.pPort(0), true, false))) else None

  // Write
  if (!p.readOnly) {
    if (p.useHw) m_wmilk.get.io.b_hw.get <> io.b_hw.get
    m_wmilk.get.io.b_in <> io.b_port.write

    m_wmilk.get.io.b_out.ready := w_ack.valid & w_ack.ctrl.get.wa

    w_wdata := m_wmilk.get.io.b_out.data

  } else {
    io.b_port.write.ready := false.B    
    w_wdata := DontCare
  }

  // Read
  w_rdata := DontCare

  io.b_port.read.valid := w_ack.valid & w_ack.ctrl.get.ra
  io.b_port.read.hart := w_ack.hart 
  io.b_port.read.data := w_rdata 

  // ------------------------------
  //       READ DATA / WRITE
  // ------------------------------
  w_rdata := io.b_dma.rdata

  if (!p.readOnly) {
    when (w_ack.valid & ~w_ack_pwait & w_ack.ctrl.get.wa) {
      io.b_dma.hart := w_ack.hart
      io.b_dma.addr := w_ack.ctrl.get.addr
      io.b_dma.wen := w_ack_mask
    }
  }

  when (r_ack_rdata_av) {
    r_ack_rdata_av := w_ack_pwait
    w_rdata := r_ack_rdata
  }

  // ------------------------------
  //             WAIT
  // ------------------------------
  if (!p.readOnly) w_milk_wwait := w_ack.ctrl.get.wa & ~m_wmilk.get.io.b_out.valid else w_milk_wwait := false.B
  w_milk_rwait := w_ack.ctrl.get.ra & ~io.b_port.read.ready

  w_ack_pwait := w_ack.valid & (w_milk_wwait | w_milk_rwait)

  // ******************************
  //               HW
  // ******************************
  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      if (!p.readOnly)  {
        io.b_hw.get(h).free := m_req.io.b_hw.get(h).free & m_ack.io.b_hw.get(h).free & m_wmilk.get.io.b_hw.get(h).free
      } else {
        io.b_hw.get(h).free := m_req.io.b_hw.get(h).free & m_ack.io.b_hw.get(h).free      
      }
    }
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    dontTouch(io.b_port)
  } 
}

object MMap extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new MMap(DmaConfigBase),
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