/*
 * File: mac.scala                                                             *
 * Created Date: 2023-06-16 03:22:10 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2023-06-28 07:02:39 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2023 HerdWare
 * -----
 * Description: 
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._

import herd.common.gen._ 


class EthMac (p: EthMacParams) extends Module {
  val io = IO(new Bundle {
    val i_config = Input(new EthMacConfigBus())

    val b_mdio = new EthMacMdioPortIO(p)
    val b_tx = Flipped(new GenRVIO(p, UInt(0.W), UInt(8.W)))

    val clk_mdio = Input(Clock())
    val rst_mdio = Input(Bool())

    val clk_tx = Input(Clock())
    val rst_tx = Input(Bool())

    val b_phy = new EthMiiIO()
  })  

  val m_mdio_cmd = Module(new GenAFifo(p, new EthMacMdioCmdBus(), UInt(16.W), 4, 2))
  val m_mdio = withClockAndReset(io.clk_mdio, io.rst_mdio) { Module(new EthMacMdio(p))}
  val m_mdio_read = Module(new GenAFifo(p, UInt(0.W), UInt(16.W), 4, 2))

  val m_tx_fifo = Module(new GenFifo(p, UInt(0.W), UInt(8.W), 4, p.nTxBufferDepth, 1, 1))
  val m_tx_ctrl = Module(new EthMacTxCtrl(p))
  val m_tx_intf = Module(new EthMacTxIntf(p))

  // ******************************
  //             MDIO
  // ******************************
  m_mdio_cmd.io.clk_in := clock
  m_mdio_cmd.io.rst_in := reset.asBool
  m_mdio_cmd.io.b_in <> io.b_mdio.cmd

  m_mdio_cmd.io.clk_out := io.clk_mdio
  m_mdio_cmd.io.rst_out := io.rst_mdio
  m_mdio.io.b_port.cmd <> m_mdio_cmd.io.b_out

  m_mdio.io.b_mdio <> io.b_phy.mdio

  m_mdio_read.io.clk_in := io.clk_mdio
  m_mdio_read.io.rst_in := io.rst_mdio.asBool
  m_mdio_read.io.b_in <> m_mdio.io.b_port.read

  m_mdio_read.io.clk_out := clock
  m_mdio_read.io.rst_out := reset.asBool
  io.b_mdio.read <> m_mdio_read.io.b_out

  // ******************************
  //              RX
  // ******************************
  io.b_phy.rx := DontCare

  // ******************************
  //              TX
  // ******************************
  m_tx_fifo.io.i_flush := false.B

  m_tx_fifo.io.b_in(0) <> io.b_tx
  m_tx_ctrl.io.i_config := io.i_config.tx

  m_tx_ctrl.io.b_port <> m_tx_fifo.io.b_out(0)

  m_tx_intf.io.b_frame <> m_tx_ctrl.io.b_frame
  m_tx_intf.io.clk_tx := io.clk_tx
  m_tx_intf.io.rst_tx := io.rst_tx
  m_tx_intf.io.b_tx <> io.b_phy.tx
}

object EthMac extends App {
  (new chisel3.stage.ChiselStage).emitVerilog(new EthMac(EthMacConfigBase), args)
}