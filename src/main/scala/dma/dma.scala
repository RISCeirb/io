/*
 * File: dma.scala                                                             *
 * Created Date: 2023-04-24 08:53:56 am                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-17 05:07:16 pm                                       *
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
import scala.math._ 

import herd.common.gen._
import herd.common.field._
import herd.common.mem.milk._


class Dma (p: DmaParams) extends Module {
  require((p.nBufferDepth > p.nMilkDepth), "Dma buffer must be greater than buffers in master and slave.")

  val io =  IO( new Bundle {
    val b_field = if (p.useField) Some(Vec(p.nField, new FieldIO(p.nAddrBit, p.nDataBit))) else None
    val b_hw = if (p.useHw) Some(Vec(p.nHart, new GenHwIO(p))) else None

    val i_slct = if (p.useFieldSlct) Some(Input(new SlctBus(p.nField, p.nPart, 1))) else None  
    val b_port = Flipped(new MilkIO(p.pPort(0)))

    val o_irq = Output(Bool())

    val b_mmilk = new MilkIO(p.pMilk) 
    val b_smilk = new MilkIO(p.pMilk) 
  })

  val m_mmap = Module(new MMap(p))
  val m_master = Module(new DmaMaster(p))
  val m_buf_req = Module(new GenFifo(p, Bool(), UInt(0.W), 4, p.nBufferDepth, 1, 1, false))
  val m_buf_data = Module(new GenFifo(p, UInt(0.W), UInt(p.nDataBit.W), 4, p.nBufferDepth, 1, 1, false))
  val m_slave = Module(new DmaSlave(p))

  val r_status = Reg(new DmaStatusBus(p))
  val r_config = Reg(new DmaConfigBus(p))

  val w_status = Wire(new DmaStatusBus(p))
  val w_config = Wire(new DmaConfigBus(p))
  val w_end = Wire(Bool())  

  // ******************************
  //             MMAP 
  // ******************************
  if (p.useField) m_mmap.io.b_field.get <> io.b_field.get
  if (p.useHw) m_mmap.io.b_hw.get <> io.b_hw.get

  if (p.useFieldSlct) m_mmap.io.i_slct.get := io.i_slct.get
  m_mmap.io.b_port <> io.b_port

  // ******************************
  //            STATUS
  // ******************************
  w_status := r_status

  w_status.idle := ~r_config.start & m_master.io.o_idle & m_slave.io.o_idle & ~m_buf_req.io.o_val(0).valid & ~m_buf_data.io.o_val(0).valid
  w_status.error := false.B
  when ((r_config.mmode === MMODE.DATA) & (r_status.size =/= r_config.size)) {
    w_status.error := true.B
  }
  when ((r_config.smode === 0.U)) {
    w_status.error := true.B
  }
  when ((r_config.mmode >= 2.U) | (r_config.smode >= 3.U)) {
    w_status.error := true.B
  }

  w_end := ~r_status.idle & ~r_status.error & w_status.idle

  // ------------------------------
  //             READ
  // ------------------------------  
  m_mmap.io.b_dma.status := Cat(
    0.U(8.W),
    0.U(8.W),
    0.U(8.W),
    0.U((6 - SIZE.NBIT).W), r_status.size, r_status.error, r_status.idle
  ) 
  m_mmap.io.b_dma.hart := r_status.hart

  // ------------------------------
  //             WRITE
  // ------------------------------  
  r_status.idle := w_status.idle
  r_status.error := w_status.error

  // Update at start
  when (m_mmap.io.b_dma.wen(1) & r_status.idle) {
    r_status.hart := m_mmap.io.b_dma.whart
    if (p.useField) r_status.field.get := m_mmap.io.b_dma.wfield.get

    r_status.size := SIZE.B1.U
    for (b <- 1 to log2Ceil(p.nDataByte)) {
      when ((r_config.maddr(b - 1, 0) === 0.U) & (r_config.saddr(b - 1, 0) === 0.U)) {
        val w_size = Wire(UInt(SIZE.NBIT.W))

        w_size := (SIZE.toSize(pow(2,b).toInt)).U
        when ((r_config.size === SIZE.B0.U) | (r_config.size > w_size)) {
          r_status.size := w_size
        }
      }
    }
  }

  // Update at end
  when (w_end) {
    r_status.hart := 0.U
    if (p.useField) r_status.field.get := 0.U
  }

  // ******************************
  //            CONFIG
  // ******************************
  w_config := r_config

  // ------------------------------
  //             READ
  // ------------------------------  
  m_mmap.io.b_dma.config := Cat(  0.U(8.W),
                                  0.U((8 - SMODE.NBIT).W), r_config.smode,
                                  0.U((8 - MMODE.NBIT).W), r_config.mmode,
                                  0.U((6 - SIZE.NBIT).W), r_config.size, r_config.rw, r_config.start)
  m_mmap.io.b_dma.maddr := r_config.maddr
  m_mmap.io.b_dma.saddr := r_config.saddr
  m_mmap.io.b_dma.offset := r_config.offset
  m_mmap.io.b_dma.data := r_config.data
  m_mmap.io.b_dma.cmd := r_config.cmd  

  // ------------------------------
  //             WRITE
  // ------------------------------   
  r_config.start := false.B
  when (~r_config.start & r_status.idle) {
    // Config
    when (m_mmap.io.b_dma.wen(1)) {
      r_config.start := m_mmap.io.b_dma.wdata(0)
      r_config.rw := m_mmap.io.b_dma.wdata(1)
      r_config.size := m_mmap.io.b_dma.wdata(2 + SIZE.NBIT - 1, 2)
      r_config.mmode := m_mmap.io.b_dma.wdata(8 + MMODE.NBIT - 1, 8)
      r_config.smode := m_mmap.io.b_dma.wdata(16 + SMODE.NBIT - 1, 16)
    }
    // Master address
    when (m_mmap.io.b_dma.wen(4)) {
      r_config.maddr := Cat(r_config.maddr(63, 32), m_mmap.io.b_dma.wdata)
    }
    when (m_mmap.io.b_dma.wen(5)) {
      r_config.maddr := Cat(m_mmap.io.b_dma.wdata, r_config.maddr(31, 0))
    }
    when (m_mmap.io.b_dma.wen(4) & m_mmap.io.b_dma.wen(5)) {
      r_config.maddr := m_mmap.io.b_dma.wdata
    }
    // Slave Address
    when (m_mmap.io.b_dma.wen(6)) {
      r_config.saddr := Cat(r_config.saddr(63, 32), m_mmap.io.b_dma.wdata)
    }
    when (m_mmap.io.b_dma.wen(7)) {
      r_config.saddr := Cat(m_mmap.io.b_dma.wdata, r_config.saddr(31, 0))
    }
    when (m_mmap.io.b_dma.wen(6) & m_mmap.io.b_dma.wen(7)) {
      r_config.saddr := m_mmap.io.b_dma.wdata
    }
    // Address offset
    when (m_mmap.io.b_dma.wen(8)) {
      r_config.offset := Cat(r_config.offset(63, 32), m_mmap.io.b_dma.wdata)
    }
    when (m_mmap.io.b_dma.wen(9)) {
      r_config.offset := Cat(m_mmap.io.b_dma.wdata, r_config.offset(31, 0))
    }
    when (m_mmap.io.b_dma.wen(8) & m_mmap.io.b_dma.wen(9)) {
      r_config.offset := m_mmap.io.b_dma.wdata
    }
    // Data
    when (m_mmap.io.b_dma.wen(10)) {
      r_config.data := Cat(r_config.data(255, 64),  r_config.data(63, 32),    m_mmap.io.b_dma.wdata)
    }
    when (m_mmap.io.b_dma.wen(11)) {
      r_config.data := Cat(r_config.data(255, 64),  m_mmap.io.b_dma.wdata,    r_config.data(31, 0))
    }
    when (m_mmap.io.b_dma.wen(10) & m_mmap.io.b_dma.wen(11)) {
      r_config.data := Cat(r_config.data(255, 64),  m_mmap.io.b_dma.wdata)
    }
    when (m_mmap.io.b_dma.wen(12)) {
      r_config.data := Cat(r_config.data(255, 128), r_config.data(128, 96),   m_mmap.io.b_dma.wdata,    r_config.data(63, 0))
    }
    when (m_mmap.io.b_dma.wen(13)) {
      r_config.data := Cat(r_config.data(255, 128), m_mmap.io.b_dma.wdata,    r_config.data(95, 64),    r_config.data(63, 0))
    }
    when (m_mmap.io.b_dma.wen(12) & m_mmap.io.b_dma.wen(13)) {
      r_config.data := Cat(r_config.data(255, 128), m_mmap.io.b_dma.wdata,    r_config.data(63, 0))
    } 
    when (m_mmap.io.b_dma.wen(14)) {
      r_config.data := Cat(r_config.data(255, 192), r_config.data(191, 128),  m_mmap.io.b_dma.wdata,    r_config.data(127, 0))
    }
    when (m_mmap.io.b_dma.wen(15)) {
      r_config.data := Cat(r_config.data(255, 192), m_mmap.io.b_dma.wdata,    r_config.data(159, 128),  r_config.data(127, 0))
    }
    when (m_mmap.io.b_dma.wen(14) & m_mmap.io.b_dma.wen(15)) {
      r_config.data := Cat(r_config.data(255, 192), m_mmap.io.b_dma.wdata,    r_config.data(127, 0))
    }
    when (m_mmap.io.b_dma.wen(16)) {
      r_config.data := Cat(r_config.data(255, 224), r_config.data(191, 128),  m_mmap.io.b_dma.wdata,    r_config.data(191, 0))
    }
    when (m_mmap.io.b_dma.wen(17)) {
      r_config.data := Cat(m_mmap.io.b_dma.wdata,   r_config.data(223, 192),  r_config.data(191, 0))
    }
    when (m_mmap.io.b_dma.wen(16) & m_mmap.io.b_dma.wen(17)) {
      r_config.data := Cat(m_mmap.io.b_dma.wdata,   r_config.data(191, 0))
    }

    // Command
    for (c <- 0 until 2) {
      when (m_mmap.io.b_dma.wen(18 + c)) {
        r_config.cmd(c) := m_mmap.io.b_dma.wdata
      }
    }
  } 

  // ******************************
  //             MASTER
  // ******************************
  if (p.useHw) m_master.io.b_hw.get <> io.b_hw.get(r_status.hart)

  m_master.io.i_idle := m_slave.io.o_idle & ~m_buf_req.io.o_val(0).valid & ~m_buf_data.io.o_val(0).valid
  m_master.io.i_wait := m_buf_req.io.o_val(p.nBufferDepth - p.nMilkDepth).valid | m_buf_data.io.o_val(p.nBufferDepth - p.nMilkDepth).valid 
  m_master.io.i_status := w_status 
  m_master.io.i_config := w_config 

  m_master.io.b_milk <> io.b_mmilk

  // ******************************
  //             SLAVE
  // ******************************
  if (p.useHw) m_slave.io.b_hw.get <> io.b_hw.get(r_status.hart)

  m_slave.io.i_idle := m_master.io.o_idle & ~m_buf_req.io.o_val(0).valid & ~m_buf_data.io.o_val(0).valid
  m_slave.io.i_wait := m_buf_req.io.o_val(p.nBufferDepth - p.nMilkDepth).valid | m_buf_data.io.o_val(p.nBufferDepth - p.nMilkDepth).valid 
  m_slave.io.i_status := w_status 
  m_slave.io.i_config := w_config 

  m_slave.io.b_milk <> io.b_smilk

  // ******************************
  //            BUFFER
  // ******************************
  if (p.useHw) m_buf_req.io.b_hw.get(0) <> io.b_hw.get(r_status.hart)
  m_buf_req.io.i_flush(0) := false.B
  if (p.useHw) m_buf_data.io.b_hw.get(0) <> io.b_hw.get(r_status.hart)
  m_buf_data.io.i_flush(0) := false.B
  m_buf_req.io.b_in(0).hart := DontCare
  m_buf_req.io.b_in(0).ctrl.get := DontCare

  when (w_config.rw) {
    m_slave.io.b_master.send.ready := false.B
    m_master.io.b_slave.req := DontCare
    m_master.io.b_slave.req.valid := false.B
    m_master.io.b_slave.data := DontCare
    m_master.io.b_slave.data.valid := false.B

    m_master.io.b_slave.send.ready := m_buf_req.io.b_in(0).ready & m_buf_data.io.b_in(0).ready
    m_buf_req.io.b_in(0).valid := m_master.io.b_slave.send.valid & m_buf_data.io.b_in(0).ready
    m_buf_req.io.b_in(0).hart := m_master.io.b_slave.send.hart
    m_buf_data.io.b_in(0).valid := m_master.io.b_slave.send.valid & m_buf_req.io.b_in(0).ready
    m_buf_data.io.b_in(0).hart := m_master.io.b_slave.send.hart
    m_buf_data.io.b_in(0).data.get := m_master.io.b_slave.send.data.get

    m_slave.io.b_master.req <> m_buf_req.io.b_out(0)
    m_slave.io.b_master.data <> m_buf_data.io.b_out(0)
  }.otherwise {
    m_master.io.b_slave.send.ready := false.B
    m_slave.io.b_master.req := DontCare
    m_slave.io.b_master.req.valid := false.B
    m_slave.io.b_master.data := DontCare
    m_slave.io.b_master.data.valid := false.B

    m_slave.io.b_master.send.ready := m_buf_req.io.b_in(0).ready & m_buf_data.io.b_in(0).ready
    m_buf_req.io.b_in(0).valid := m_slave.io.b_master.send.valid & m_buf_data.io.b_in(0).ready
    m_buf_req.io.b_in(0).hart := m_slave.io.b_master.send.hart
    m_buf_data.io.b_in(0).valid := m_slave.io.b_master.send.valid & m_buf_req.io.b_in(0).ready
    m_buf_data.io.b_in(0).hart := m_slave.io.b_master.send.hart
    m_buf_data.io.b_in(0).data.get := m_slave.io.b_master.send.data.get

    m_master.io.b_slave.req <> m_buf_req.io.b_out(0)
    m_master.io.b_slave.data <> m_buf_data.io.b_out(0)
  }

  // ******************************
  //           INTERRUPT
  // ******************************
  io.o_irq := w_end

  // ******************************
  //               HW
  // ******************************
  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      when (h.U === r_status.hart) {
        io.b_hw.get(h).free := m_mmap.io.b_hw.get(h).free & m_master.io.b_hw.get.free & m_slave.io.b_hw.get.free & m_buf_req.io.b_hw.get(0).free & m_buf_data.io.b_hw.get(0).free
      }.otherwise {
        io.b_hw.get(h).free := m_mmap.io.b_hw.get(h).free
      }
    }
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

object Dma extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Dma(DmaConfigBase),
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