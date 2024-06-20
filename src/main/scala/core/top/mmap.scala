/*
 * File: mmap.scala                                                            *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-06-19 04:20:12 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core

import chisel3._
import chisel3.util._

import herd.common.bus._
import herd.common.gen._
import herd.common.mem.milk._
import herd.io.periph._
import herd.io.periph.timer._


class MMap (p: IOCoreParams) extends Module {
  require((p.pPort.size == 1), "Only one port is available for MMap.")
  require(((p.nDataBit == 32) || (p.nDataBit == 64)), "MMap must have 32 or 64 data bits.")

  val io = IO(new Bundle {        
    val b_hw = if (p.useHw) Some(Vec(p.nHart, new GenHwIO(p))) else None

    val b_port  = Flipped(new MilkIO(p.pPort(0)))

    val b_mtimer = Flipped(new PeriphMMapIO(p.pMTimer))
    val b_ctimer = MixedVec(for (pct <- p.pCTimer) yield {
        Flipped(new PeriphMMapIO(pct))
    })
    val b_hpm = Flipped(new PeriphMMapIO(p.pHpm))
  })

  // ******************************
  //     AUTO-CONNECT FUNCTIONS
  // ******************************
  def doDefault(mmapio: PeriphMMapIO): Unit = {
    mmapio.hart := w_req.hart
    mmapio.addr := w_req.ctrl.get.addr
    mmapio.ren := 0.U
    mmapio.wen := 0.U
    mmapio.wdata := w_wdata     
  }

  def doDefaultArray[T <: PeriphParams](pp: Array[T], mmapio: MixedVec[PeriphMMapIO]): Unit = {
    for (s <- 0 until pp.size) {
      mmapio(s).hart := w_req.hart
      mmapio(s).addr := w_req.ctrl.get.addr
      mmapio(s).ren := 0.U
      mmapio(s).wen := 0.U
      mmapio(s).wdata := w_wdata   
    }
  }

  def doReq(pp: PeriphParams, offset: String, mmapio: PeriphMMapIO): Unit = {
    val w_addr = Wire(UInt(p.nAddrBit.W))
    w_addr := p.nAddrBase.U + offset.U

    when (w_req.valid & w_req.ctrl.get.ra & w_req.ctrl.get.addr(p.nAddrBit - 1, pp.nMMapAddrBit) === w_addr(p.nAddrBit - 1, pp.nMMapAddrBit)) {
      mmapio.hart := w_req.hart
      mmapio.addr := w_req.ctrl.get.addr
      mmapio.ren := w_req_mask
    }       
  }

  def doReqArray[T <: PeriphParams](pp: Array[T], offset: Array[String], mmapio: MixedVec[PeriphMMapIO]): Unit = {
    for (s <- 0 until pp.size) {
      val w_addr = Wire(UInt(p.nAddrBit.W))
      w_addr := p.nAddrBase.U + offset(s).U

      when (w_req.valid & w_req.ctrl.get.ra & w_req.ctrl.get.addr(p.nAddrBit - 1, pp(s).nMMapAddrBit) === w_addr(p.nAddrBit - 1, pp(s).nMMapAddrBit)) {
        mmapio(s).hart := w_req.hart
        mmapio(s).addr := w_req.ctrl.get.addr
        mmapio(s).ren := w_req_mask
      }      
    }
  }

  def doAck(pp: PeriphParams, offset: String, mmapio: PeriphMMapIO): Unit = {
    val w_addr = Wire(UInt(p.nAddrBit.W))
    w_addr := p.nAddrBase.U + offset.U

    when (w_ack.ctrl.get.addr(p.nAddrBit - 1, pp.nMMapAddrBit) === w_addr(p.nAddrBit - 1, pp.nMMapAddrBit)) {
      w_rdata := mmapio.rdata

      if (!p.readOnly) {
        when (w_ack.valid & ~w_ack_pwait & w_ack.ctrl.get.wa) {
          mmapio.hart := w_ack.hart
          mmapio.addr := w_ack.ctrl.get.addr
          mmapio.wen := w_ack_mask
        }
      }
    }   
  }

  def doAckArray[T <: PeriphParams](pp: Array[T], offset: Array[String], mmapio: MixedVec[PeriphMMapIO]): Unit = {
    for (s <- 0 until pp.size) {
      val w_addr = Wire(UInt(p.nAddrBit.W))
      w_addr := p.nAddrBase.U + offset(s).U

      when (w_ack.ctrl.get.addr(p.nAddrBit - 1, pp(s).nMMapAddrBit) === w_addr(p.nAddrBit - 1, pp(s).nMMapAddrBit)) {
        w_rdata := mmapio(s).rdata

        if (!p.readOnly) {
          when (w_ack.valid & ~w_ack_pwait & w_ack.ctrl.get.wa) {
            mmapio(s).hart := w_ack.hart
            mmapio(s).addr := w_ack.ctrl.get.addr
            mmapio(s).wen := w_ack_mask
          }
        }
      }      
    }
  }

  val m_req = Module(new MilkReqReg(p.pPort(0), true, p.useReqReg))
  val m_ack = Module(new GenReg(p, new MilkReqBus(p.pPort(0)), UInt(p.nDataBit.W), true, false, false, true, false))

  val w_req = Wire(new GenVBus(p, new MilkReqBus(p.pPort(0)), UInt(0.W)))
  val w_ack = Wire(new GenVBus(p, new MilkReqBus(p.pPort(0)), UInt(p.nDataBit.W)))  

  val w_rdata = Wire(UInt(p.nDataBit.W))
  val w_wdata = Wire(UInt(p.nDataBit.W))  

  // ******************************
  //          DEFAULT I/Os
  // ******************************
  doDefault                         (               io.b_mtimer )
  doDefaultArray  [TimerParams    ] (p.pCTimer,     io.b_ctimer )
  doDefault                         (               io.b_hpm    )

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
  doReq                       (p.pMTimer,     p.nMTimerOffset,  io.b_mtimer )
  doReqArray  [TimerParams  ] (p.pCTimer,     p.nCTimerOffset,  io.b_ctimer )
  doReq                       (p.pHpm,        p.nHpmOffset,     io.b_hpm    )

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
  doAck                       (p.pMTimer,     p.nMTimerOffset,  io.b_mtimer )
  doAckArray  [TimerParams  ] (p.pCTimer,     p.nCTimerOffset,  io.b_ctimer )
  doAck                       (p.pHpm,        p.nHpmOffset,     io.b_hpm    )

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
    new MMap(IOCoreConfigBase),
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