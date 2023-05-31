/*
 * File: dma.scala
 * Created Date: 2023-04-24 08:53:56 am                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-05-30 09:02:07 pm
 * Modified By: Mathieu Escouteloup
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.dma

import chisel3._
import chisel3.experimental.IO
import chisel3.util._
import scala.math._ 

import herd.common.gen._
import herd.common.mem.mb4s._
import herd.io.periph.spi_flash.{SpiFlashAutoIO}


class Dma (p: DmaParams) extends Module {
  require((p.nBufferDepth > p.nMb4sDepth), "Dma buffer must be greater than buffers in master and slave.")

  val io =  IO( new Bundle {
    val o_irq = Output(Bool())

    val b_regmem = if (p.useRegMem) Some(new DmaRegMemIO(p)) else None  

    val o_status = if (!p.useRegMem) Some(Input(new DmaStatusBus(p))) else None  
    val i_config = if (!p.useRegMem) Some(Input(new DmaConfigBus(p))) else None
    val i_field = if (!p.useRegMem && p.useField) Some(Output(UInt(log2Ceil(p.nField).W))) else None
    val i_hart = if (!p.useRegMem) Some(Input(UInt(32.W))) else None

    val b_mmb4s = new Mb4sIO(p.pPort) 
    val b_smb4s = new Mb4sIO(p.pPort) 
    val b_spi_flash = if (p.useSpiFlash) Some(Flipped(new SpiFlashAutoIO(p, p.nAddrBit, p.nDataByte))) else None
  })

  val m_master = Module(new DmaMaster(p))
  val m_buf_req = Module(new GenFifo(p, Bool(), UInt(0.W), 4, p.nBufferDepth, 1, 1))
  val m_buf_data = Module(new GenFifo(p, UInt(0.W), UInt(p.nDataBit.W), 4, p.nBufferDepth, 1, 1))
  val m_slave = Module(new DmaSlave(p))

  val r_status = Reg(new DmaStatusBus(p))
  val r_config = Reg(new DmaConfigBus(p))

  val w_status = Wire(new DmaStatusBus(p))
  val w_config = Wire(new DmaConfigBus(p))
  val w_end = Wire(Bool())  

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
  if (p.useRegMem) {
    io.b_regmem.get.status := Cat(
      0.U(8.W),
      0.U(8.W),
      0.U(8.W),
      0.U(6 - SIZE.NBIT), r_status.size, r_status.error, r_status.idle
    ) 
    io.b_regmem.get.hart := r_status.hart
  } else {
    io.o_status.get := r_status
  }

  // ------------------------------
  //             WRITE
  // ------------------------------  
  r_status.idle := w_status.idle
  r_status.error := w_status.error

  // Update at start
  if (p.useRegMem) {
    when (io.b_regmem.get.wen(1) & r_status.idle) {
      r_status.hart := io.b_regmem.get.whart
      if (p.useField) r_status.field.get := io.b_regmem.get.wfield.get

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
  } else {
    when (io.i_config.get.start) {
      r_status.hart := io.i_hart.get
      if (p.useField) r_status.field.get := io.i_field.get
    }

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
  if (p.useRegMem) {
    io.b_regmem.get.config := Cat(  0.U(8.W),
                                    0.U((8 - SMODE.NBIT).W), r_config.smode,
                                    0.U((8 - MMODE.NBIT).W), r_config.mmode,
                                    0.U((6 - SIZE.NBIT).W), r_config.size, r_config.rw, r_config.start)
    io.b_regmem.get.maddr := r_config.maddr
    io.b_regmem.get.saddr := r_config.saddr
    io.b_regmem.get.offset := r_config.offset
    io.b_regmem.get.data := r_config.data
    io.b_regmem.get.cmd := r_config.cmd
  }

  // ------------------------------
  //             WRITE
  // ------------------------------   
  r_config.start := false.B
  when (~r_config.start & r_status.idle) {
    if (p.useRegMem) {
      // Config
      when (io.b_regmem.get.wen(1)) {
        r_config.start := io.b_regmem.get.wdata(0)
        r_config.rw := io.b_regmem.get.wdata(1)
        r_config.size := io.b_regmem.get.wdata(2 + SIZE.NBIT - 1, 2)
        r_config.mmode := io.b_regmem.get.wdata(8 + MMODE.NBIT - 1, 8)
        r_config.smode := io.b_regmem.get.wdata(16 + SMODE.NBIT - 1, 16)
      }
      // Master address
      when (io.b_regmem.get.wen(4)) {
        r_config.maddr := Cat(r_config.maddr(63, 32), io.b_regmem.get.wdata)
      }
      when (io.b_regmem.get.wen(5)) {
        r_config.maddr := Cat(io.b_regmem.get.wdata, r_config.maddr(31, 0))
      }
      when (io.b_regmem.get.wen(4) & io.b_regmem.get.wen(5)) {
        r_config.maddr := io.b_regmem.get.wdata
      }
      // Slave Address
      when (io.b_regmem.get.wen(6)) {
        r_config.saddr := Cat(r_config.saddr(63, 32), io.b_regmem.get.wdata)
      }
      when (io.b_regmem.get.wen(7)) {
        r_config.saddr := Cat(io.b_regmem.get.wdata, r_config.saddr(31, 0))
      }
      when (io.b_regmem.get.wen(6) & io.b_regmem.get.wen(7)) {
        r_config.saddr := io.b_regmem.get.wdata
      }
      // Address offset
      when (io.b_regmem.get.wen(8)) {
        r_config.offset := Cat(r_config.offset(63, 32), io.b_regmem.get.wdata)
      }
      when (io.b_regmem.get.wen(9)) {
        r_config.offset := Cat(io.b_regmem.get.wdata, r_config.offset(31, 0))
      }
      when (io.b_regmem.get.wen(8) & io.b_regmem.get.wen(9)) {
        r_config.offset := io.b_regmem.get.wdata
      }
      // Data
      when (io.b_regmem.get.wen(10)) {
        r_config.data := Cat(r_config.data(255, 64),  r_config.data(63, 32),    io.b_regmem.get.wdata)
      }
      when (io.b_regmem.get.wen(11)) {
        r_config.data := Cat(r_config.data(255, 64),  io.b_regmem.get.wdata,    r_config.data(31, 0))
      }
      when (io.b_regmem.get.wen(10) & io.b_regmem.get.wen(11)) {
        r_config.data := Cat(r_config.data(255, 64),  io.b_regmem.get.wdata)
      }
      when (io.b_regmem.get.wen(12)) {
        r_config.data := Cat(r_config.data(255, 128), r_config.data(128, 96),   io.b_regmem.get.wdata,    r_config.data(63, 0))
      }
      when (io.b_regmem.get.wen(13)) {
        r_config.data := Cat(r_config.data(255, 128), io.b_regmem.get.wdata,    r_config.data(95, 64),    r_config.data(63, 0))
      }
      when (io.b_regmem.get.wen(12) & io.b_regmem.get.wen(13)) {
        r_config.data := Cat(r_config.data(255, 128), io.b_regmem.get.wdata,    r_config.data(63, 0))
      } 
      when (io.b_regmem.get.wen(14)) {
        r_config.data := Cat(r_config.data(255, 192), r_config.data(191, 128),  io.b_regmem.get.wdata,    r_config.data(127, 0))
      }
      when (io.b_regmem.get.wen(15)) {
        r_config.data := Cat(r_config.data(255, 192), io.b_regmem.get.wdata,    r_config.data(159, 128),  r_config.data(127, 0))
      }
      when (io.b_regmem.get.wen(14) & io.b_regmem.get.wen(15)) {
        r_config.data := Cat(r_config.data(255, 192), io.b_regmem.get.wdata,    r_config.data(127, 0))
      }
      when (io.b_regmem.get.wen(16)) {
        r_config.data := Cat(r_config.data(255, 224), r_config.data(191, 128),  io.b_regmem.get.wdata,    r_config.data(191, 0))
      }
      when (io.b_regmem.get.wen(17)) {
        r_config.data := Cat(io.b_regmem.get.wdata,   r_config.data(223, 192),  r_config.data(191, 0))
      }
      when (io.b_regmem.get.wen(16) & io.b_regmem.get.wen(17)) {
        r_config.data := Cat(io.b_regmem.get.wdata,   r_config.data(191, 0))
      }
      // Command
      for (c <- 0 until 2) {
        when (io.b_regmem.get.wen(18 + c)) {
          r_config.cmd(c) := io.b_regmem.get.wdata
        }
      }
    } else {
      r_config := io.i_config.get
    }
  } 

  // ******************************
  //             MASTER
  // ******************************
  m_master.io.i_idle := m_slave.io.o_idle & ~m_buf_req.io.o_val(0).valid & ~m_buf_data.io.o_val(0).valid
  m_master.io.i_wait := m_buf_req.io.o_val(p.nBufferDepth - p.nMb4sDepth).valid | m_buf_data.io.o_val(p.nBufferDepth - p.nMb4sDepth).valid 
  m_master.io.i_status := w_status 
  m_master.io.i_config := w_config 

  m_master.io.b_mb4s <> io.b_mmb4s

  // ******************************
  //             SLAVE
  // ******************************
  m_slave.io.i_idle := m_master.io.o_idle & ~m_buf_req.io.o_val(0).valid & ~m_buf_data.io.o_val(0).valid
  m_slave.io.i_wait := m_buf_req.io.o_val(p.nBufferDepth - p.nMb4sDepth).valid | m_buf_data.io.o_val(p.nBufferDepth - p.nMb4sDepth).valid 
  m_slave.io.i_status := w_status 
  m_slave.io.i_config := w_config 

  m_slave.io.b_mb4s <> io.b_smb4s
  if (p.useSpiFlash) m_slave.io.b_spi_flash.get <> io.b_spi_flash.get

  // ******************************
  //            BUFFER
  // ******************************
  m_buf_req.io.i_flush := false.B
  m_buf_data.io.i_flush := false.B
  m_buf_req.io.b_in(0).ctrl.get := DontCare

  when (w_config.rw) {
    m_slave.io.b_master.send.ready := false.B
    m_master.io.b_slave.req := DontCare
    m_master.io.b_slave.req.valid := false.B
    m_master.io.b_slave.data := DontCare
    m_master.io.b_slave.data.valid := false.B

    m_master.io.b_slave.send.ready := m_buf_req.io.b_in(0).ready & m_buf_data.io.b_in(0).ready
    m_buf_req.io.b_in(0).valid := m_master.io.b_slave.send.valid & m_buf_data.io.b_in(0).ready
    m_buf_data.io.b_in(0).valid := m_master.io.b_slave.send.valid & m_buf_req.io.b_in(0).ready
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
    m_buf_data.io.b_in(0).valid := m_slave.io.b_master.send.valid & m_buf_req.io.b_in(0).ready
    m_buf_data.io.b_in(0).data.get := m_slave.io.b_master.send.data.get

    m_master.io.b_slave.req <> m_buf_req.io.b_out(0)
    m_master.io.b_slave.data <> m_buf_data.io.b_out(0)
  }

  // ******************************
  //           INTERRUPT
  // ******************************
  io.o_irq := w_end

  // ******************************
  //             DEBUG
  // ******************************
  if (p.debug) {
    
  }
}

object Dma extends App {
  (new chisel3.stage.ChiselStage).emitVerilog(new Dma(DmaConfigBase), args)
}