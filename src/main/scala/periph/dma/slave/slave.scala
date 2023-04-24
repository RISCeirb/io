/*
 * File: slave.scala                                                           *
 * Created Date: 2023-04-23 06:02:58 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-04-24 01:54:44 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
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

import herd.common.gen._
import herd.common.mem.mb4s._
import herd.io.periph.spi_flash.{SpiFlashAutoIO}


class DmaSlave (p: DmaParams) extends Module {
  val io =  IO( new Bundle {
    val o_idle = Output(Bool())
    val i_idle = Input(Bool())
    val i_wait = Input(Bool())
    val i_status = Input(new DmaStatusBus(p))
    val i_config = Input(new DmaConfigBus(p))

    val b_mb4s = new Mb4sIO(p.pPort) 
    val b_spi_flash = if (p.useSpiFlash) Some(Flipped(new SpiFlashAutoIO(p, p.nAddrBit, p.nDataByte))) else None

    val b_master = new DmaSync(p)
  })

  val m_mb4s = Module(new DmaSlaveMb4s(p))
  val m_spi_flash = if (p.useSpiFlash) Some(Module(new DmaSlaveSpiFlash(p))) else None

  // ******************************
  //             MB4S
  // ******************************
  m_mb4s.io.i_idle := io.i_idle
  m_mb4s.io.i_wait := io.i_wait
  m_mb4s.io.i_status := io.i_status
  m_mb4s.io.i_config := io.i_config
  m_mb4s.io.i_config.start := io.i_config.start & (io.i_config.smode === SMODE.MB4S)

  m_mb4s.io.b_port <> io.b_mb4s

  // ******************************
  //           SPI FLASH
  // ******************************
  if (p.useSpiFlash) {
    m_spi_flash.get.io.i_idle := io.i_idle
    m_spi_flash.get.io.i_status := io.i_status
    m_spi_flash.get.io.i_config := io.i_config
    m_spi_flash.get.io.i_config.start := io.i_config.start & (io.i_config.smode === SMODE.SPI_FLASH)

    m_spi_flash.get.io.b_spi_flash <> io.b_spi_flash.get
  }

  // ******************************
  //            MASTER
  // ******************************
  io.b_master.send := DontCare
  io.b_master.send.valid := false.B
  io.b_master.req.ready := false.B
  io.b_master.data.ready := false.B

  m_mb4s.io.b_master.send.ready := false.B
  m_mb4s.io.b_master.req := DontCare
  m_mb4s.io.b_master.req.valid := false.B
  m_mb4s.io.b_master.data := DontCare
  m_mb4s.io.b_master.data.valid := false.B

  if (p.useSpiFlash) {
    m_spi_flash.get.io.b_master.send.ready := false.B
    m_spi_flash.get.io.b_master.req := DontCare
    m_spi_flash.get.io.b_master.req.valid := false.B
    m_spi_flash.get.io.b_master.data := DontCare
    m_spi_flash.get.io.b_master.data.valid := false.B
  }

  switch (io.i_config.smode) {
    // ------------------------------
    //             MB4S
    // ------------------------------
    is (SMODE.MB4S) {
      io.b_master <> m_mb4s.io.b_master 
    }

    // ------------------------------
    //           SPI FLASH
    // ------------------------------
    is (SMODE.SPI_FLASH) {
      if (p.useSpiFlash) {
        io.b_master <> m_spi_flash.get.io.b_master
      }
    }
  }

  // ******************************
  //              I/Os
  // ******************************
  io.o_idle := false.B
  switch (io.i_config.smode) {
    is (SMODE.MB4S) {
      io.o_idle := m_mb4s.io.o_idle
    }
    is (SMODE.SPI_FLASH) {
      if (p.useSpiFlash) {
        io.o_idle := m_spi_flash.get.io.o_idle
      }
    }   
  }

  // ******************************
  //             DEBUG
  // ******************************
  if (p.debug) {
    
  }
}

object DmaSlave extends App {
  (new chisel3.stage.ChiselStage).emitVerilog(new DmaSlave(DmaConfigBase), args)
}
