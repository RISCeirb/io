/*
 * File: data.scala                                                            *
 * Created Date: 2023-04-23 06:02:58 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-04-30 08:38:41 pm                                       *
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


class DmaMasterData (p: DmaParams) extends Module {
  import herd.io.periph.dma.DmaDataFSM._

  val io =  IO( new Bundle {
    val o_idle = Output(Bool())
    val i_idle = Input(Bool())
    val i_status = Input(new DmaStatusBus(p))
    val i_config = Input(new DmaConfigBus(p))

    val b_slave = new DmaSync(p)
  })

  val r_fsm = RegInit(s0IDLE)
  val r_addr = Reg(UInt(p.nAddrBit.W))

  val w_last = Wire(Bool())

  // ******************************
  //              FSM
  // ******************************
  w_last := (r_addr + SIZE.toByte(io.i_status.size)) >= (io.i_config.maddr + io.i_config.offset)

  switch (r_fsm) {
    is (s0IDLE) {
      when (io.i_config.start & ~io.i_status.error) {
        r_fsm := s1WRITE 
        r_addr := io.i_config.maddr
      }
    }

    is (s1WRITE) {
      when (io.b_slave.send.ready) {        
        when (w_last) {
          r_fsm := s2WAIT
        }.otherwise {
          r_addr := r_addr + SIZE.toByte(io.i_status.size)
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
  //            SLAVE
  // ******************************
  io.b_slave.req.ready := true.B
  io.b_slave.data.ready := true.B

  io.b_slave.send.valid := (r_fsm === s1WRITE)
  io.b_slave.send.data.get := io.i_config.data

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

object DmaMasterData extends App {
  (new chisel3.stage.ChiselStage).emitVerilog(new DmaMasterData(DmaConfigBase), args)
}
