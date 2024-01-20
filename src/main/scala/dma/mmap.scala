/*
 * File: mmap.scala                                                            *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-19 05:57:22 pm                                       *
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


class MMap (p: DmaParams) extends Module {
  val io = IO(new Bundle {        
    val b_hw = if (p.useHw) Some(Vec(p.nHart, new GenHwIO(p))) else None

    val b_port  = Flipped(new MilkIO(p.pPort(0)))

    val b_dma = Flipped(new DmaMMapIO(p))
  })

  def isReqAddr(off: UInt): Bool = {
    val w_addr = Wire(UInt(p.nAddrBit.W))
    w_addr := BigInt(p.nAddrBase, 16).U + off
    return (w_req.ctrl.get.addr(ADDR.NBIT, 0) === w_addr(ADDR.NBIT, 0))
  }
  
  def isAckAddr(off: UInt): Bool = {
    val w_addr = Wire(UInt(p.nAddrBit.W))
    w_addr := BigInt(p.nAddrBase, 16).U + off
    return (w_ack.ctrl.get.addr(ADDR.NBIT, 0) === w_addr(ADDR.NBIT, 0))
  }

  val m_req = Module(new MilkReqReg(p.pPort(0), true, p.useReqReg))
  val m_ack = Module(new GenReg(p, new MilkReqBus(p.pPort(0)), UInt(p.nDataBit.W), true, false, false, true))

  val w_whart = Wire(UInt(log2Ceil(p.nHart).W))
  val w_wdata = Wire(UInt(p.nDataBit.W))

  // ******************************
  //         DEFAULT I/Os
  // ******************************
  // DMA
  for (w <- 0 until 20) {
    io.b_dma.wen(w) := false.B
  }
  io.b_dma.wdata := w_wdata
  io.b_dma.whart := w_whart

  // ******************************
  //              REQ
  // ******************************  
  val w_req = Wire(new GenVBus(p, new MilkReqBus(p.pPort(0)), UInt(0.W)))

  val w_req_wait = Wire(Bool())  

  val w_req_wwait = Wire(Bool())
  val w_req_await = Wire(Bool())

  // ------------------------------
  //             PORT
  // ------------------------------
  if (p.useHw) m_req.io.b_hw.get <> io.b_hw.get
  m_req.io.b_port <> io.b_port.req
  m_req.io.b_out.ready := ~w_req_wait & ~w_req_await

  w_req.valid := m_req.io.b_out.valid
  w_req.hart := m_req.io.b_out.hart
  w_req.ctrl.get := m_req.io.b_out.ctrl.get

  // ------------------------------
  //             WAIT
  // ------------------------------  
  w_req_wwait := m_ack.io.o_val.valid & m_ack.io.o_val.ctrl.get.wa & w_req.ctrl.get.ra 
 
  w_req_wait := w_req_wwait

  // ------------------------------
  //             READ
  // ------------------------------
  val w_rdata = Wire(UInt(32.W))

  w_rdata := DontCare
  when (w_req.valid & w_req.ctrl.get.ra) {

    // ''''''''''''''''''''''''''''''
    //            32 BITS
    // ''''''''''''''''''''''''''''''
    when (isReqAddr(ADDR.STATUS.U)) {
      w_rdata := io.b_dma.status        
    } 
    when (isReqAddr(ADDR.CONFIG.U)) {
      w_rdata := io.b_dma.config        
    } 
    when (isReqAddr(ADDR.HART.U)) {
      w_rdata := io.b_dma.hart(31, 0)        
    } 
    when (isReqAddr(ADDR.HARTH.U)) {
      w_rdata := io.b_dma.hart(63, 32)       
    } 
    when (isReqAddr(ADDR.MADDR.U)) {
      w_rdata := io.b_dma.maddr(31, 0)       
    } 
    when (isReqAddr(ADDR.MADDRH.U)) {
      w_rdata := io.b_dma.maddr(63, 32)        
    } 
    when (isReqAddr(ADDR.SADDR.U)) {
      w_rdata := io.b_dma.saddr(31, 0)        
    } 
    when (isReqAddr(ADDR.SADDRH.U)) {
      w_rdata := io.b_dma.saddr(63, 32)        
    } 
    when (isReqAddr(ADDR.OFFSET.U)) {
      w_rdata := io.b_dma.offset(31, 0)        
    } 
    when (isReqAddr(ADDR.OFFSETH.U)) {
      w_rdata := io.b_dma.offset(63, 32)        
    } 

    for (d <- 0 until 8) {
      when (isReqAddr(ADDR.DATA.U + (d * 4).U)) {
        w_rdata := io.b_dma.data(((d + 1) * 32 - 1), d * 32)        
      } 
    }

    // ''''''''''''''''''''''''''''''
    //            64 BITS
    // ''''''''''''''''''''''''''''''
    if (p.nDataBit >= 64) {
      when (w_req.ctrl.get.size === SIZE.B8.U) {
        when (isReqAddr(ADDR.HART.U)) {
          w_rdata := io.b_dma.hart        
        } 
        when (isReqAddr(ADDR.MADDR.U)) {
          w_rdata := io.b_dma.maddr       
        } 
        when (isReqAddr(ADDR.SADDR.U)) {
          w_rdata := io.b_dma.saddr    
        } 
        when (isReqAddr(ADDR.OFFSET.U)) {
          w_rdata := io.b_dma.offset    
        } 

        for (d <- 0 until 4) {
          when (isReqAddr(ADDR.DATA.U + (d * 8).U)) {
            w_rdata := io.b_dma.data(((d + 1) * 64 - 1), d * 64)        
          } 
        }        
      }
    }
  }

  // ******************************
  //             ACK
  // ******************************  
  val w_ack = Wire(new GenVBus(p, new MilkReqBus(p.pPort(0)), UInt(p.nDataBit.W)))  

  val w_ack_pwait = Wire(Bool())
  val w_milk_wwait = Wire(Bool())
  val w_milk_rwait = Wire(Bool())
  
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

  // ------------------------------
  //             PORT
  // ------------------------------
  val m_wmilk = Module(new MilkDataReg(p.pPort(0), true))

  // Write
  w_whart := w_ack.hart

  if (p.useHw) m_wmilk.io.b_hw.get <> io.b_hw.get

  m_wmilk.io.b_port <> io.b_port.write

  m_wmilk.io.b_out.ready := w_ack.valid & w_ack.ctrl.get.wa

  w_wdata := m_wmilk.io.b_out.data.get

  // Read
  io.b_port.read.valid := w_ack.valid & w_ack.ctrl.get.ra
  io.b_port.read.hart := w_ack.hart 
  io.b_port.read.data := w_ack.data.get 

  // ------------------------------
  //            WRITE
  // ------------------------------
  // Operation
  when (w_ack.valid & w_ack.ctrl.get.wo & ~w_ack_pwait) {  
    // ''''''''''''''''''''''''''''''
    //            32 BITS
    // ''''''''''''''''''''''''''''''
    io.b_dma.wen(1) := isAckAddr(ADDR.CONFIG.U)
    io.b_dma.wen(4) := isAckAddr(ADDR.MADDR.U)
    io.b_dma.wen(5) := isAckAddr(ADDR.MADDRH.U)
    io.b_dma.wen(6) := isAckAddr(ADDR.SADDR.U)
    io.b_dma.wen(7) := isAckAddr(ADDR.SADDRH.U)
    io.b_dma.wen(8) := isAckAddr(ADDR.OFFSET.U)
    io.b_dma.wen(9) := isAckAddr(ADDR.OFFSETH.U)

    for (d <- 0 until 8) {
      io.b_dma.wen(10 + d) := isAckAddr(ADDR.DATA.U + (d * 4).U)
    }
    
    // ''''''''''''''''''''''''''''''
    //            64 BITS
    // ''''''''''''''''''''''''''''''
    if (p.nDataBit >= 64) {
      when (w_ack.ctrl.get.size === SIZE.B8.U) {   
        io.b_dma.wen(5) := isAckAddr(ADDR.MADDR.U)
        io.b_dma.wen(7) := isAckAddr(ADDR.SADDR.U)
        io.b_dma.wen(9) := isAckAddr(ADDR.OFFSET.U)

        for (d <- 0 until 4) {
          io.b_dma.wen(10 + 1 + (d * 2)) := isAckAddr(ADDR.DATA.U + (d * 2 * 4).U)
        }          
      }
    }
  }
  

  // ------------------------------
  //             WAIT
  // ------------------------------
  w_milk_wwait := w_ack.ctrl.get.wa & ~m_wmilk.io.b_out.valid
  w_milk_rwait := w_ack.ctrl.get.ra & ~io.b_port.read.ready 

  w_ack_pwait := w_ack.valid & (w_milk_wwait | w_milk_rwait)

  // ******************************
  //               HW
  // ******************************
  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      io.b_hw.get(h).free := m_req.io.b_hw.get(h).free & m_ack.io.b_hw.get(h).free & m_wmilk.io.b_hw.get(h).free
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


