/*
 * File: mmap.scala                                                            *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-17 05:07:20 pm                                       *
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
import herd.common.field._
import herd.common.mem.milk._


class MMap (p: DmaParams) extends Module {
  val io = IO(new Bundle {        
    val b_field = if (p.useField) Some(Vec(p.nField, new FieldIO(p.nAddrBit, p.nDataBit))) else None  
    val b_hw = if (p.useHw) Some(Vec(p.nHart, new GenHwIO(p))) else None

    val i_slct = if (p.useFieldSlct) Some(Input(new SlctBus(p.nField, p.nPart, 1))) else None  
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

  val m_req = Module(new MilkReqSReg(p.pPort(0), true, p.useReqReg))
  val m_ack = Module(new GenSReg(p, new MilkReqBus(p.pPort(0)), UInt(p.nDataBit.W), true, false, false, true))

  val w_whart = Wire(UInt(log2Ceil(p.nHart).W))
  val w_wfield = if (p.useField) Some(Wire(UInt(log2Ceil(p.nField).W))) else None
  val w_wdata = Wire(UInt(p.nDataBit.W))
  
  // ******************************
  //        FIELD INTERFACE
  // ******************************
  val r_slct_req = Reg(new SlctBus(p.nField, p.nPart, 1))
  val r_slct_ack = Reg(new SlctBus(p.nField, p.nPart, 1))

  val w_slct_req = Wire(new SlctBus(p.nField, p.nPart, 1))
  val w_slct_ack = Wire(new SlctBus(p.nField, p.nPart, 1))

  if (p.useFieldSlct) {
    if (p.useReqReg) {
      w_slct_req := r_slct_req
    } else {
      w_slct_req := io.i_slct.get
    }    

    r_slct_ack := w_slct_req
    w_slct_ack := r_slct_ack
  } else {    
    w_slct_req := SLCT.ZERO
    w_slct_ack := SLCT.ZERO
  }

  // ******************************
  //         DEFAULT I/Os
  // ******************************
  // DMA
  for (w <- 0 until 20) {
    io.b_dma.wen(w) := false.B
  }
  io.b_dma.wdata := w_wdata
  io.b_dma.whart := w_whart
  if (p.useField) io.b_dma.wfield.get := w_wfield.get  

  // ******************************
  //              REQ
  // ******************************  
  val w_req = Wire(new GenSVBus(p, new MilkReqBus(p.pPort(0)), UInt(0.W)))

  val w_req_wait = Wire(Bool())  

  val w_req_wwait = Wire(Bool())
  val w_req_await = Wire(Bool())

  // ------------------------------
  //             PORT
  // ------------------------------
  if (p.useHw) m_req.io.b_hw.get <> io.b_hw.get
  m_req.io.b_port <> io.b_port.req
  if (p.useFieldSlct) m_req.io.i_slct.get := w_slct_req
  m_req.io.b_sout.ready := ~w_req_wait & ~w_req_await

  w_req.valid := m_req.io.b_sout.valid
  if (p.useField) w_req.field.get := m_req.io.b_sout.field.get
  w_req.hart := m_req.io.b_sout.hart
  w_req.ctrl.get := m_req.io.b_sout.ctrl.get

  // ------------------------------
  //             WAIT
  // ------------------------------  
  w_req_wwait := m_ack.io.o_val.valid(w_slct_req.field) & m_ack.io.o_val.ctrl.get(w_slct_req.field).wa & w_req.ctrl.get.ra 
 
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
  val w_ack = Wire(new GenSVBus(p, new MilkReqBus(p.pPort(0)), UInt(p.nDataBit.W)))  

  val w_ack_pwait = Wire(Bool())
  val w_milk_wwait = Wire(Bool())
  val w_milk_rwait = Wire(Bool())
  
  // ------------------------------
  //           REGISTER
  // ------------------------------  
  if (p.useHw) m_ack.io.b_hw.get <> io.b_hw.get

  w_req_await := ~m_ack.io.b_sin.ready
  if (p.useFieldSlct) m_ack.io.i_slct_in.get := w_slct_req
  m_ack.io.b_sin.valid := w_req.valid & ~w_req_wait
  if (p.useField) m_ack.io.b_sin.field.get := w_req.field.get
  m_ack.io.b_sin.hart := w_req.hart
  m_ack.io.b_sin.ctrl.get := w_req.ctrl.get
  m_ack.io.b_sin.data.get := w_rdata

  m_ack.io.b_sout.ready := ~w_ack_pwait
  if (p.useFieldSlct) m_ack.io.i_slct_out.get := w_slct_ack
  w_ack.valid := m_ack.io.b_sout.valid
  if (p.useField) w_ack.field.get := m_ack.io.b_sout.field.get
  w_ack.hart := m_ack.io.b_sout.hart
  w_ack.ctrl.get := m_ack.io.b_sout.ctrl.get
  w_ack.data.get := m_ack.io.b_sout.data.get

  // ------------------------------
  //             PORT
  // ------------------------------
  val m_wmilk = Module(new MilkDataSReg(p.pPort(0), true))

  // Write
  w_whart := w_ack.hart
  if (p.useField) w_wfield.get := w_ack.field.get

  if (p.useHw) m_wmilk.io.b_hw.get <> io.b_hw.get

  m_wmilk.io.b_port <> io.b_port.write

  if (p.useFieldSlct) m_wmilk.io.i_slct.get := w_slct_ack
  m_wmilk.io.b_sout.ready := w_ack.valid & w_ack.ctrl.get.wa

  w_wdata := m_wmilk.io.b_sout.data.get

  // Read
  io.b_port.read.valid := w_ack.valid & w_ack.ctrl.get.ra
  if (p.useFieldSlct) io.b_port.read.field.get := w_slct_ack.field else if (p.useField) io.b_port.read.field.get := w_ack.field.get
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
  w_milk_wwait := w_ack.ctrl.get.wa & ~m_wmilk.io.b_sout.valid
  w_milk_rwait := w_ack.ctrl.get.ra & ~io.b_port.read.ready(w_slct_ack.field) 

  w_ack_pwait := w_ack.valid & (w_milk_wwait | w_milk_rwait)

  // ******************************
  //             FIELD
  // ******************************
  if (p.useField) {
    for (f <- 0 until p.nField) {
      io.b_field.get(f).free := (~m_req.io.b_sout.valid | (f.U =/= m_req.io.b_sout.field.get)) & (~m_req.io.b_sout.valid | (f.U =/= m_req.io.b_sout.field.get))
    }
  }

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


