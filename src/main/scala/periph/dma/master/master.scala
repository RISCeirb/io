/*
 * File: master.scala                                                          *
 * Created Date: 2023-04-23 05:03:17 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-04-30 01:56:43 pm                                       *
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


class DmaMaster (p: DmaParams) extends Module {
  val io =  IO( new Bundle {
    val o_idle = Output(Bool())
    val i_idle = Input(Bool())
    val i_wait = Input(Bool())
    val i_status = Input(new DmaStatusBus(p))
    val i_config = Input(new DmaConfigBus(p))

    val b_mb4s = new Mb4sIO(p.pPort) 

    val b_slave = new DmaSync(p)
  })

  val m_data = Module(new DmaMasterData(p))
  val m_mb4s = Module(new DmaMasterMb4s(p))

  // ******************************
  //             DATA
  // ******************************
  m_data.io.i_idle := io.i_idle
  m_data.io.i_status := io.i_status
  m_data.io.i_config := io.i_config
  m_data.io.i_config.start := io.i_config.start & (io.i_config.mmode === MMODE.DATA)

  // ******************************
  //             MB4S
  // ******************************
  m_mb4s.io.i_idle := io.i_idle
  m_mb4s.io.i_wait := io.i_wait
  m_mb4s.io.i_status := io.i_status
  m_mb4s.io.i_config := io.i_config
  m_mb4s.io.i_config.start := io.i_config.start & (io.i_config.mmode === MMODE.MB4S)

  m_mb4s.io.b_port <> io.b_mb4s

  // ******************************
  //             SLAVE
  // ******************************
  io.b_slave.send := DontCare
  io.b_slave.send.valid := false.B
  io.b_slave.req.ready := false.B
  io.b_slave.data.ready := false.B

  m_data.io.b_slave.send.ready := false.B
  m_data.io.b_slave.req := DontCare
  m_data.io.b_slave.req.valid := false.B
  m_data.io.b_slave.data := DontCare
  m_data.io.b_slave.data.valid := false.B

  m_mb4s.io.b_slave.send.ready := false.B
  m_mb4s.io.b_slave.req := DontCare
  m_mb4s.io.b_slave.req.valid := false.B
  m_mb4s.io.b_slave.data := DontCare
  m_mb4s.io.b_slave.data.valid := false.B

  switch (io.i_config.mmode) {
    // ------------------------------
    //             DATA
    // ------------------------------
    is (MMODE.DATA) {
      io.b_slave <> m_data.io.b_slave 
    }

    // ------------------------------
    //             MB4S
    // ------------------------------
    is (MMODE.MB4S) {
      io.b_slave <> m_mb4s.io.b_slave 
    }
  }

  // ******************************
  //              I/Os
  // ******************************
  io.o_idle := true.B
  switch (io.i_config.mmode) {
    is (MMODE.DATA) {
      io.o_idle := m_data.io.o_idle
    }  
    is (MMODE.MB4S) {
      io.o_idle := m_mb4s.io.o_idle
    }  
  }

  // ******************************
  //             DEBUG
  // ******************************
  if (p.debug) {
    
  }
}

object DmaMaster extends App {
  (new chisel3.stage.ChiselStage).emitVerilog(new DmaMaster(DmaConfigBase), args)
}