/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 01:16:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-09-11 08:29:12 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._

import herd.common.bus._
import herd.common.gen._


// ******************************
//             BUFFER
// ******************************
class BufferIO (nAddrBit: Int, nDataByte: Int) extends Bundle {
  val en = Input(Bool())
  val wen = Input(UInt(nDataByte.W))
  val addr = Input(UInt(nAddrBit.W))
  val wdata = Input(UInt((nDataByte * 8).W))
  val rdata = Output(UInt((nDataByte * 8).W))
}

// ******************************
//             MDIO
// ******************************
class EthMacMdioConfigBus extends Bundle {
  val en = Bool()
}

class EthMacMdioStatusBus extends Bundle {
  val idle = Bool()
  val full = Bool()
  val av = Bool()
}

class EthMacMdioCmdBus extends Bundle {
  val rw = Bool()
  val phy = UInt(5.W)
  val reg = UInt(5.W)
}

class EthMacMdioPortIO (p: GenParams) extends Bundle {
  val cmd = Flipped(new GenRVIO(p, UInt(16.W), UInt(0.W)))
  val tx = Flipped(new GenRVIO(p, UInt(0.W), UInt(16.W)))
  val rx = new GenRVIO(p, UInt(0.W), UInt(16.W))
}

// ******************************
//              RX
// ******************************
class EthMacRxConfigBus(p: EthMacParams) extends Bundle {
  val en = Bool()
  val format = UInt(FORMAT.NBIT.W)
  val speed = UInt(SPEED.NBIT.W)
  val buf = Bool()
  val raw = Bool()
  val filter_cut = Bool()
  val filter_mac = Bool()
  val filter_broad = Bool()
  val filter_fcs = Bool()
  val mac = Vec(6, UInt(8.W))
  val fcs_init = UInt(32.W)
  val fcs_poly = UInt(32.W)
  val fcs_cmp = UInt(32.W)
  val ipg = UInt(8.W)

  val buf_state = Vec(p.nRxBuffer, UInt(RXSTATE.NBIT.W))
  val buf_start = Vec(p.nRxBuffer, UInt(log2Ceil(p.nRxBufferByte).W))
  val buf_size = Vec(p.nRxBuffer, UInt(log2Ceil(p.nRxBufferByte + 1).W))
}

class EthMacRxStatusBus(p: EthMacParams) extends Bundle {
  val idle = Bool()
  val cut = Bool()
  val err = Bool()
  val filter = Bool()
  val end = Bool()
  val flow_depth = UInt(32.W)
  val flow_av = Vec(4, Bool())
  val flow_size = UInt(32.W)
  val buf_av = Bool()
  val buf_rslct = UInt(log2Ceil(p.nRxBuffer + 1).W)
  val buf_depth = UInt(32.W)
  val buf_wslct = UInt(log2Ceil(p.nRxBuffer + 1).W)
  val buf_wstart = UInt(log2Ceil(p.nRxBufferByte).W)
  val buf_wcnt = UInt(log2Ceil(p.nRxBufferByte + 1).W)
}

class EthMaxRxFrameBus extends Bundle {
  val err = Bool()
  val end = Bool()
  val ipg = Bool()
}

// ******************************
//              TX
// ******************************
class EthMacTxConfigBus(p: EthMacParams) extends Bundle {
  val en = Bool()
  val format = UInt(FORMAT.NBIT.W)
  val speed = UInt(SPEED.NBIT.W)
  val buf = Bool()
  val raw = Bool()
  val mac = Vec(6, UInt(8.W))
  val dpad = UInt(8.W)
  val fcs_init = UInt(32.W)
  val fcs_poly = UInt(32.W)
  val ipg = UInt(8.W)
  val flow_size = UInt(16.W)

  val buf_state = Vec(p.nTxBuffer, UInt(TXSTATE.NBIT.W))
  val buf_start = Vec(p.nTxBuffer, UInt(log2Ceil(p.nTxBufferByte).W))
  val buf_size = Vec(p.nTxBuffer, UInt(log2Ceil(p.nTxBufferByte + 1).W))
}

class EthMacTxStatusBus(p: EthMacParams) extends Bundle {
  val idle = Bool()
  val end = Bool()
  val cut = Bool()
  val flow_depth = UInt(32.W)
  val flow_full = Vec(4, Bool())
  val buf_full = Bool()
  val buf_wslct = UInt(log2Ceil(p.nTxBuffer + 1).W)
  val buf_depth = UInt(32.W)
  val buf_rslct = UInt(log2Ceil(p.nTxBuffer + 1).W)
  val buf_rcnt = UInt(log2Ceil(p.nTxBufferByte + 1).W)
}

class EthMaxTxFrameBus extends Bundle {
  val start = Bool()
  val ipg = Bool()
}

// ******************************
//              MAC
// ******************************
class EthMacConfigBus(p: EthMacParams) extends Bundle {
  // ------------------------------
  //            COMMON
  // ------------------------------
  val en = Bool()
  val loop = Bool()
  val format = UInt(FORMAT.NBIT.W)
  val speed = UInt(SPEED.NBIT.W)
  val mac = Vec(6, UInt(8.W))
  val fcs_init = UInt(32.W)
  val fcs_poly = UInt(32.W)
  val fcs_cmp = UInt(32.W)
  val ipg = UInt(8.W)

  // ------------------------------
  //             MDIO
  // ------------------------------
  val mdio_en = Bool()

  // ------------------------------
  //              RX
  // ------------------------------
  val rx_en = Bool()
  val rx_buf = Bool()
  val rx_raw = Bool()
  val rx_filter_cut = Bool()
  val rx_filter_mac = Bool()
  val rx_filter_broad = Bool()
  val rx_filter_fcs = Bool()
  val rx_flow_size = UInt(16.W)
  val rx_buf_state = Vec(p.nRxBuffer, UInt(RXSTATE.NBIT.W))
  val rx_buf_start = Vec(p.nRxBuffer, UInt(log2Ceil(p.nRxBufferByte).W))
  val rx_buf_size = Vec(p.nRxBuffer, UInt(log2Ceil(p.nRxBufferByte + 1).W))

  // ------------------------------
  //              TX
  // ------------------------------
  val tx_en = Bool()
  val tx_buf = Bool()
  val tx_raw = Bool()
  val tx_dpad = UInt(8.W)
  val tx_flow_size = UInt(16.W)
  val tx_buf_state = Vec(p.nTxBuffer, UInt(TXSTATE.NBIT.W))
  val tx_buf_start = Vec(p.nTxBuffer, UInt(log2Ceil(p.nTxBufferByte).W))
  val tx_buf_size = Vec(p.nTxBuffer, UInt(log2Ceil(p.nTxBufferByte + 1).W))
}

class EthMacStatusBus(p: EthMacParams) extends Bundle {
  // ------------------------------
  //            COMMON
  // ------------------------------

  // ------------------------------
  //             MDIO
  // ------------------------------
  val mdio_idle = Bool()
  val mdio_full = Bool()
  val mdio_av = Bool()

  // ------------------------------
  //              RX
  // ------------------------------
  val rx_idle = Bool()
  val rx_end = Bool()
  val rx_cut = Bool()
  val rx_filter = Bool()
  val rx_err = Bool()
  val rx_flow_depth = UInt(32.W)
  val rx_flow_av = Vec(4, Bool())
  val rx_flow_size = UInt(32.W)
  val rx_buf_av = Bool()
  val rx_buf_rslct = UInt(log2Ceil(p.nRxBuffer + 1).W)
  val rx_buf_depth = UInt(32.W)
  val rx_buf_wslct = UInt(log2Ceil(p.nRxBuffer + 1).W)
  val rx_buf_wcnt = UInt(log2Ceil(p.nRxBufferByte + 1).W)

  // ------------------------------
  //              TX
  // ------------------------------
  val tx_idle = Bool()
  val tx_end = Bool()
  val tx_cut = Bool()
  val tx_flow_depth = UInt(32.W)
  val tx_flow_av = Vec(4, Bool())
  val tx_buf_full = Bool()
  val tx_buf_wslct = UInt(log2Ceil(p.nTxBuffer + 1).W)
  val tx_buf_depth = UInt(32.W)
  val tx_buf_rslct = UInt(log2Ceil(p.nTxBuffer + 1).W)
  val tx_buf_rcnt = UInt(log2Ceil(p.nTxBufferByte + 1).W)
}


class EthMacRxIntfDebug extends Bundle {
  val en = Bool()
  val cnt = UInt(3.W)
  val format = UInt(3.W)
  val valid = Bool()
  val data = UInt(8.W)
}

class EthMacRxCtrlDebug extends Bundle {
  val fsm = UInt(3.W)
  val ready = Bool()
  val valid = Bool()
  val data = UInt(8.W)
  val ipg = Bool()
  val end = Bool()
  val full = Bool()
  val wslct = UInt(5.W)
  val wcnt = UInt(9.W)
  val wstart = UInt(8.W)
}

class EthMacDebug extends Bundle {
  val rx_intf = new EthMacRxIntfDebug()
  val rx_ctrl = new EthMacRxCtrlDebug()
  val rx_state = Vec(2, UInt(2.W))
  val rx_size = Vec(2, UInt(9.W))
  val rx_start = Vec(2, UInt(8.W))
}

