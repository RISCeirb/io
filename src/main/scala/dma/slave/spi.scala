/*
 * File: spi.scala                                                             *
 * Created Date: 2023-04-23 06:02:58 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-20 03:39:21 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.dma

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.common.mem.milk._

/*
class DmaSlaveSpi (p: DmaParams) extends Module {
  import herd.io.dma.DmaSpiFSM._

  val io =  IO( new Bundle {
    val o_idle = Output(Bool())
    val i_idle = Input(Bool())
    val i_status = Input(new DmaStatusBus(p))
    val i_config = Input(new DmaConfigBus(p))

    val b_spi = Flipped(new SpiPortIO(p, p.nDataByte))

    val b_master = new DmaSync(p)
  })

  val r_fsm = RegInit(s0IDLE)
  val r_addr = Reg(UInt(24.W))

  val w_last = Wire(Bool())
  val w_rvalid = Wire(Vec(p.nDataByte, Bool()))
  val w_rdata = Wire(Vec(p.nDataByte, UInt(8.W)))
  val w_cmd = Wire(Vec(2, new SpiCmdBus()))

  for (c <- 0 until 2) {
    w_cmd(c).fromUInt(io.i_config.cmd(c))
  }

  // ******************************
  //              FSM
  // ******************************
  w_last := (r_addr === io.i_config.offset)

  switch (r_fsm) {
    is (s0IDLE) {
      when (io.i_config.start & ~io.i_status.error) {
        r_fsm := s1CMD 
        r_addr := io.i_config.saddr
      }
    }

    is (s1CMD) {
      when (io.b_spi_flash.req.ready) {
        r_fsm := s2ADDR
        r_addr := 0.U
      }
    }

    is (s2ADDR) {
      when (io.b_spi_flash.req.ready) {
        r_fsm := s3DATA
        r_addr := 0.U
      }
    }

    is (s3DATA) {
      when (w_rvalid.asUInt.andR & io.b_master.send.ready) {        
        when (w_last) {
          r_fsm := s4WAIT
        }.otherwise {
          r_addr := r_addr + SIZE.toByte(io.i_status.size)
        }
      }
    }

    is (s4WAIT) {
      when (io.i_idle) {
        r_fsm := s0IDLE
      }
    }
  }

  // ******************************
  //           SPI FLASH
  // ******************************
  io.b_spi_flash.req.valid := (r_fsm === s1CMD)
  io.b_spi_flash.req.ctrl.get.addr := io.i_config.saddr
  io.b_spi_flash.req.ctrl.get.offset := io.i_config.offset

  for (b <- 0 until p.nDataByte) {    
    io.b_spi_flash.read(b).ready := (r_fsm === s3DATA) & w_rvalid.asUInt.andR & io.b_master.send.ready & (b.U < SIZE.toByte(io.i_status.size))
    w_rvalid(b) := io.b_spi_flash.read(b).valid | (b.U >= SIZE.toByte(io.i_status.size))
    w_rdata(b) := io.b_spi_flash.read(b).data.get
  }

  // ******************************
  //            MASTER
  // ******************************
  io.b_master.req.ready := true.B
  io.b_master.data.ready := true.B

  io.b_master.send.valid := (r_fsm === s3DATA) & w_rvalid.asUInt.andR
  io.b_master.send.data.get := w_rdata.asUInt

  // ******************************
  //              I/O
  // ******************************
  io.o_idle := (r_fsm === s0IDLE) | (r_fsm === s4WAIT)

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

object DmaSlaveSpi extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new DmaSlaveSpi(DmaConfig.Default),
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
*/
