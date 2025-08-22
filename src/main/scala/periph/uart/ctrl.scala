/*
 * File: ctrl.scala                                                            *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-21 12:12:26 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.uart

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._


class UartCtrl(p: UartParams) extends Module {
  require ((p.nDataByte <= 8), "Uart allows to simultaneously read or write only 8 or less bytes.")
  
  val io = IO(new Bundle {
    val i_config = Input(new UartConfigBus())
    val o_status = Output(new UartStatusBus())

    val b_port = new UartPortIO(p.pGen, p.nDataByte)
    val o_rx_valid = Output(Bool())
    val o_rx_data = Output(UInt(8.W))

    val b_uart = new UartIO()
  })

  val m_tx_fifo = Module (new GenFifo(p.pGen, UInt(0.W), UInt(8.W), 4, p.nBufferDepth, p.nDataByte, 1, false))
  val m_tx = Module(new UartTx(p))
  val m_rx = Module(new UartRx(p))
  val m_rx_fifo = Module (new GenFifo(p.pGen, Bool(), UInt(8.W), 4, p.nBufferDepth, 1, p.nDataByte, false))

  // ******************************
  //            STATUS
  // ******************************
  io.o_status := DontCare
  io.o_status.rx_idle := m_rx.io.o_idle
  io.o_status.tx_idle := m_tx.io.o_idle & ~m_tx_fifo.io.b_out(0).valid
  for (db <- 0 until 4) {
    if ((pow(2, db).toInt) <= p.nDataByte) {
      io.o_status.full(db) := ~m_tx_fifo.io.b_in(pow(2, db).toInt - 1).ready
      io.o_status.av(db) := m_rx_fifo.io.o_fifo(pow(2, db).toInt - 1).valid
    } else {
      io.o_status.full(db) := true.B
      io.o_status.av(db) := false.B
    }
  }

  // ******************************
  //              RX
  // ******************************  
  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      m_rx_fifo.io.b_hw.get(h).init("Input")
    }
  }
  if (p.usePRnd) m_rx_fifo.io.i_prnd.get := 0.U
  m_rx_fifo.io.i_flush := 0.U.asTypeOf(m_rx_fifo.io.i_flush)
  
  m_rx.io.i_config := io.i_config

  m_rx.io.i_rx := io.b_uart.rx

  m_rx_fifo.io.b_in(0) <> m_rx.io.b_out
  m_rx_fifo.io.b_out <> io.b_port.rx

  io.o_rx_valid := m_rx.io.b_out.valid
  io.o_rx_data := m_rx.io.b_out.data.get

  // ******************************
  //              TX
  // ******************************
  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      m_tx_fifo.io.b_hw.get(h).init("Input")
    }
  }
  if (p.usePRnd) m_tx_fifo.io.i_prnd.get := 0.U
  m_tx_fifo.io.i_flush := 0.U.asTypeOf(m_tx_fifo.io.i_flush)

  m_tx.io.i_config := io.i_config

  io.b_port.tx <> m_tx_fifo.io.b_in    
  m_tx_fifo.io.b_out(0) <> m_tx.io.b_in

  io.b_uart.tx := m_tx.io.o_tx

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

object UartCtrl extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new UartCtrl(UartConfig.Default),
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
