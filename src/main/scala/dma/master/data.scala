/*
 * File: data.scala                                                            *
 * Created Date: 2023-04-23 06:02:58 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-11 05:31:01 pm                                       *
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


class DmaMasterData (p: DmaParams) extends Module {
  import herd.io.dma.DmaDataFSM._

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
  io.b_slave.send.exec := DontCare
  io.b_slave.send.exec.hart := io.i_status.hart
  io.b_slave.send.data.get := io.i_config.data

  // ******************************
  //             I/Os
  // ******************************
  io.o_idle := (r_fsm === s0IDLE) | (r_fsm === s2WAIT)

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

object DmaMasterData extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new DmaMasterData(DmaConfig.Default),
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
