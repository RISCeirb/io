/*
 * File: mmap.scala                                                            *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-13 10:01:31 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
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
import herd.io.periph.advtimer._
import herd.io.periph.memreg._
import herd.io.periph.timer._
import herd.io.periph.prng._


class MMap (p: IOCoreParams) extends Module {
  require((p.pPort.size == 1), "Only one port is available for MMap.")
  require(((p.nDataBit == 32) || (p.nDataBit == 64)), "MMap must have 32 or 64 data bits.")

  val io = IO(new Bundle {        
    val b_hw = if (p.useHw) Some(Vec(p.nHart, new GenHwIO(p))) else None
    val i_prnd = if (p.usePRnd) Some(Input(UInt(p.nPRndBit.W))) else None

    val b_port  = Flipped(new MilkIO(p.pPort(0)))

    val b_mtimer = if (p.useMTimer) Some(Flipped(new PeriphMMapIO(p.pMTimer))) else None
    val b_cadvtimer = MixedVec((0 until p.nCAdvTimer) map {
      cat => Flipped(new PeriphMMapIO(p.pCAdvTimer(cat)))
    })
    val b_ctimer = MixedVec((0 until p.nCTimer) map {
      ct => Flipped(new PeriphMMapIO(p.pCTimer(ct)))
    })
    val b_pma = if (p.usePma) Some(Flipped(new PeriphMMapIO(p.pPma))) else None
    val b_hpm = if (p.useHpm) Some(Flipped(new PeriphMMapIO(p.pHpm))) else None
    val b_cmemreg = MixedVec((0 until p.aCMemReg.size) map {
      cmr => Flipped(new PeriphMMapIO(p.pCMemReg(cmr)))
    })
    val b_cprng = MixedVec((0 until p.nCPRng) map {
      pr => Flipped(new PeriphMMapIO(p.pCPRng(pr)))
    })
    val b_ihc = if (p.useIhc) Some(Flipped(new PeriphMMapIO(p.pIhc))) else None
  })

  // ******************************
  //     AUTO-CONNECT FUNCTIONS
  // ******************************
  def doDefault(mmapio: PeriphMMapIO): Unit = {
    mmapio.read.en := 0.U 
    mmapio.read.hart := w_req.exec.hart
    mmapio.read.addr := w_req.ctrl.get.addr

    mmapio.write.en := 0.U
    mmapio.write.hart := w_ack.exec.hart
    mmapio.write.addr := w_ack.ctrl.get.addr
    mmapio.write.data := w_wdata   
  }

  def doDefaultArray[T <: PeriphParams](pp: Array[T], mmapio: MixedVec[PeriphMMapIO]): Unit = {
    for (s <- 0 until pp.size) {
      mmapio(s).read.en := 0.U 
      mmapio(s).read.hart := w_req.exec.hart
      mmapio(s).read.addr := w_req.ctrl.get.addr

      mmapio(s).write.en := 0.U
      mmapio(s).write.hart := w_ack.exec.hart
      mmapio(s).write.addr := w_ack.ctrl.get.addr
      mmapio(s).write.data := w_wdata   
    }
  }

  def doReq(pp: PeriphParams, mmapio: PeriphMMapIO): Unit = {
    val w_addr = Wire(UInt(p.nAddrBit.W))
    w_addr := p.nAddrBase.U + pp.nMMapOffset.U

    when (w_req.valid & w_req.ctrl.get.ra & w_req.ctrl.get.addr(p.nAddrBit - 1, pp.nMMapAddrBit) === w_addr(p.nAddrBit - 1, pp.nMMapAddrBit)) {
      mmapio.read.en := w_req_mask
    }       
  }

  def doReqArray[T <: PeriphParams](pp: Array[T], mmapio: MixedVec[PeriphMMapIO]): Unit = {
    for (s <- 0 until pp.size) {
      val w_addr = Wire(UInt(p.nAddrBit.W))
      w_addr := p.nAddrBase.U + pp(s).nMMapOffset.U

      when (w_req.valid & w_req.ctrl.get.ra & w_req.ctrl.get.addr(p.nAddrBit - 1, pp(s).nMMapAddrBit) === w_addr(p.nAddrBit - 1, pp(s).nMMapAddrBit)) {
        mmapio(s).read.en := w_req_mask
      }      
    }
  }

  def doAck(pp: PeriphParams, mmapio: PeriphMMapIO): Unit = {
    val w_addr = Wire(UInt(p.nAddrBit.W))
    w_addr := p.nAddrBase.U + pp.nMMapOffset.U

    when (w_ack.ctrl.get.addr(p.nAddrBit - 1, pp.nMMapAddrBit) === w_addr(p.nAddrBit - 1, pp.nMMapAddrBit)) {
      w_rdata := mmapio.read.data

      if (!p.readOnly) {
        when (w_ack.valid & ~w_ack_pwait & w_ack.ctrl.get.wa) {
          mmapio.write.en := w_ack_mask
        }
      }
    }   
  }

  def doAckArray[T <: PeriphParams](pp: Array[T], mmapio: MixedVec[PeriphMMapIO]): Unit = {
    for (s <- 0 until pp.size) {
      val w_addr = Wire(UInt(p.nAddrBit.W))
      w_addr := p.nAddrBase.U + pp(s).nMMapOffset.U

      when (w_ack.ctrl.get.addr(p.nAddrBit - 1, pp(s).nMMapAddrBit) === w_addr(p.nAddrBit - 1, pp(s).nMMapAddrBit)) {
        w_rdata := mmapio(s).read.data

        if (!p.readOnly) {
          when (w_ack.valid & ~w_ack_pwait & w_ack.ctrl.get.wa) {
            mmapio(s).write.en := w_ack_mask
          }
        }
      }      
    }
  }

  val m_req = Module(new MilkReqInBack(p.pPort(0), p.useReqReg, false))
  val m_ack = Module(new GenReg(p, new MilkReqBus(p.pPort(0)), UInt(p.nDataBit.W), true, false, false, true, false))

  val w_req = Wire(new GenVBus(p, new MilkReqBus(p.pPort(0)), UInt(0.W)))
  val w_ack = Wire(new GenVBus(p, new MilkReqBus(p.pPort(0)), UInt(p.nDataBit.W)))  

  val w_rdata = Wire(UInt(p.nDataBit.W))
  val w_wdata = Wire(UInt(p.nDataBit.W))  

  // ******************************
  //          DEFAULT I/O
  // ******************************
  if (p.useMTimer) doDefault        (               io.b_mtimer.get )
  doDefaultArray  [AdvTimerParams ] (p.pCAdvTimer,  io.b_cadvtimer  )
  doDefaultArray  [TimerParams    ] (p.pCTimer,     io.b_ctimer     )
  if (p.usePma) doDefault           (               io.b_pma.get    )
  if (p.useHpm) doDefault           (               io.b_hpm.get    )
  doDefaultArray  [MemRegParams   ] (p.pCMemReg,    io.b_cmemreg    )
  doDefaultArray  [PRngParams     ] (p.pCPRng,      io.b_cprng      )
  if (p.useIhc) doDefault           (               io.b_ihc.get    )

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
  if (p.usePRnd) m_req.io.i_prnd.get := io.i_prnd.get

  m_req.io.b_port <> io.b_port.req  
  m_req.io.b_out.ready := ~w_req_wait & ~w_req_await

  w_req.valid := m_req.io.b_out.valid
  w_req.exec := m_req.io.b_out.exec
  w_req.ctrl.get := m_req.io.b_out.ctrl.get
  if (p.readOnly) w_req.ctrl.get.op := OP.R
  w_req_mask := SIZE.toMask(p.nDataByte, w_req.ctrl.get.size)

  // ------------------------------
  //             WAIT
  // ------------------------------  
  if (p.readOnly) {
    w_req_wwait := false.B
  } else {
    w_req_wwait := m_ack.io.o_reg.valid & m_ack.io.o_reg.ctrl.get.wa & w_req.ctrl.get.ra 
  }  

  w_req_wait := w_req_wwait

  // ------------------------------
  //             READ
  // ------------------------------
  if (p.useMTimer) doReq        (p.pMTimer,       io.b_mtimer.get )
  doReqArray  [AdvTimerParams ] (p.pCAdvTimer,    io.b_cadvtimer  )
  doReqArray  [TimerParams    ] (p.pCTimer,       io.b_ctimer     )
  if (p.usePma) doReq           (p.pPma,          io.b_pma.get    )
  if (p.useHpm) doReq           (p.pHpm,          io.b_hpm.get    )
  doReqArray  [MemRegParams   ] (p.pCMemReg,      io.b_cmemreg    )
  doReqArray  [PRngParams     ] (p.pCPRng,        io.b_cprng      )
  if (p.useIhc) doReq           (p.pIhc,          io.b_ihc.get    )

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
  if (p.usePRnd) m_ack.io.i_prnd.get := io.i_prnd.get
  for (h <- 0 until p.nHart) {
    m_ack.io.i_flush(h) := false.B
  }

  w_req_await := ~m_ack.io.b_in.ready
  m_ack.io.b_in.valid := w_req.valid & ~w_req_wait
  m_ack.io.b_in.exec := w_req.exec
  m_ack.io.b_in.ctrl.get := w_req.ctrl.get
  m_ack.io.b_in.data.get := w_rdata

  m_ack.io.b_out.ready := ~w_ack_pwait
  w_ack.valid := m_ack.io.b_out.valid
  w_ack.exec := m_ack.io.b_out.exec
  w_ack.ctrl.get := m_ack.io.b_out.ctrl.get
  w_ack.data.get := m_ack.io.b_out.data.get
  w_ack_mask := SIZE.toMask(p.nDataByte, w_ack.ctrl.get.size)

  // ------------------------------
  //             PORT
  // ------------------------------
  val m_wmilk = if (!p.readOnly) Some(Module(new MilkDataInBack(p.pPort(0), false, false))) else None

  // Write
  if (!p.readOnly) {
    if (p.useHw) m_wmilk.get.io.b_hw.get <> io.b_hw.get
    if (p.usePRnd) m_wmilk.get.io.i_prnd.get := io.i_prnd.get

    m_wmilk.get.io.b_port <> io.b_port.write

    m_wmilk.get.io.b_out.ready := w_ack.valid & w_ack.ctrl.get.wa

    w_wdata := m_wmilk.get.io.b_out.data.get

  } else {
    io.b_port.write.ready := false.B    
    w_wdata := DontCare
  }

  // Read
  w_rdata := DontCare

  io.b_port.read.valid := w_ack.valid & w_ack.ctrl.get.ra
  io.b_port.read.exec := w_ack.exec 
  io.b_port.read.data := w_rdata 

  // ------------------------------
  //       READ DATA / WRITE
  // ------------------------------
  if (p.useMTimer) doAck        (p.pMTimer,     io.b_mtimer.get )
  doAckArray  [AdvTimerParams ] (p.pCAdvTimer,  io.b_cadvtimer  )
  doAckArray  [TimerParams    ] (p.pCTimer,     io.b_ctimer     )
  if (p.usePma) doAck           (p.pPma,        io.b_pma.get    )
  if (p.useHpm) doAck           (p.pHpm,        io.b_hpm.get    )
  doAckArray  [MemRegParams   ] (p.pCMemReg,    io.b_cmemreg    )
  doAckArray  [PRngParams     ] (p.pCPRng,      io.b_cprng      )
  if (p.useIhc) doAck           (p.pIhc,        io.b_ihc.get    )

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
    new MMap(IOCoreConfig.Default),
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