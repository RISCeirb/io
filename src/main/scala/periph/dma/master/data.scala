/*
 * File: data.scala                                                            *
 * Created Date: 2023-04-23 06:02:58 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-04-24 02:02:58 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */

/*
package herd.io.periph.dma

import chisel3._
import chisel3.experimental.IO
import chisel3.util._

import herd.common.gen._
import herd.common.mem.mb4s._
import herd.io.periph.spi_flash.{SpiFlashAutoIO}


class DmaSlaveData (p: DmaParams) extends Module {
  import herd.io.periph.dma.DmaSpiFlashFSM._

  val io =  IO( new Bundle {
    val o_idle = Output(Bool())
    val i_idle = Input(Bool())
    val i_status = Input(new DmaStatusBus(p))
    val i_config = Input(new DmaConfigBus(p))

    val b_master = new DmaSync(p)
  })

  val r_fsm = RegInit(s0IDLE)
  val r_addr = Reg(UInt(p.nAddrBit.W))

  val w_last = Wire(Bool())

  // ******************************
  //              FSM
  // ******************************
  w_last := (r_addr + SIZE.toByte(io.i_status.size)) >= (io.i_config.saddr + io.i_config.offset)

  switch (r_fsm) {
    is (s0IDLE) {
      when (io.i_config.start) {
        r_fsm := s1WRITE 
        r_addr := io.i_config.saddr
      }
    }

    is (s1WRITE) {
      when (io.b_master.send.ready) {
        r_addr := r_addr + SIZE.toByte(io.i_status.size)
        when (w_last) {
          r_fsm := s2WAIT
        }
      }
    }

    is (s2WRITE) {
      when (io.b_ack.ready & io.b_req.ready(0) & io.b_master.valid) {
        r_addr := r_addr + SIZE.toByte(io.i_status.size)
        when (w_last) {
          r_fsm := s3WAIT
        }
      }
    }

    is (s2WAIT) {
      when (io.i_idle) {
        r_fsm := s0IDLE
      }
    }
  }

  // ******************************
  //           SPI FLASH
  // ******************************
  io.b_spi_flash.req.valid := (r_fsm === s1REQ)
  io.b_spi_flash.req.ctrl.get.addr := io.i_config.saddr
  io.b_spi_flash.req.ctrl.get.offset := io.i_config.offset

  for (b <- 0 until p.nDataByte) {    
    io.b_spi_flash.read(b).ready := (r_fsm === s2DATA) & w_rvalid.asUInt.andR & io.b_master.send.ready & (b.U < SIZE.toByte(io.i_status.size))
    w_rvalid(b) := io.b_spi_flash.read(b).valid | (b.U >= SIZE.toByte(io.i_status.size))
    w_rdata(b) := io.b_spi_flash.read(b).data.get
  }

  // ******************************
  //            MASTER
  // ******************************
  io.b_master.req.ready := false.B
  io.b_master.data.ready := false.B

  io.b_master.send.valid := (r_fsm === s2DATA) & w_rvalid.asUInt.andR
  io.b_master.send.data.get := w_rdata.asUInt

  // ******************************
  //             I/Os
  // ******************************
  io.o_idle := (r_fsm === s0IDLE) | (r_fsm === s2WAIT)

  // ******************************
  //             DEBUG
  // ******************************
  if (p.debug) {
    
  }
}

object DmaSlaveSpiFlash extends App {
  (new chisel3.stage.ChiselStage).emitVerilog(new DmaSlaveSpiFlash(DmaConfigBase), args)
}*/
