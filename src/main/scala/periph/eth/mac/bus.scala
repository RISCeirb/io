/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 01:16:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-10 09:59:28 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._

import herd.common.bus._
import herd.common.gen._


// ******************************
//             MDIO
// ******************************
class EthMacMdioStatusBus extends Bundle {
  val idle = Bool()
  val full = Bool()
  val av = Bool()
}

class EthMacMdioConfigBus extends Bundle {
  val en = Bool()
}

class EthMacMdioCmdBus extends Bundle {
  val rw = Bool()
  val phy = UInt(5.W)
  val reg = UInt(5.W)
}

class EthMacMdioPortIO (p: GenParams) extends Bundle {
  val creq = Flipped(new GenRVIO(p, UInt(16.W), UInt(0.W)))
  val dreq = Flipped(new GenRVIO(p, UInt(0.W), UInt(16.W)))
  val read = new GenRVIO(p, UInt(0.W), UInt(16.W))
}

// ******************************
//              RX
// ******************************
class EthMacRxStatusBus extends Bundle {
  val idle = Bool()
  val end = Bool()
  val cut = Bool()
  val err = Bool()
  val deep = Bool()
  val av = Vec(4, Bool())
}

class EthMacRxIntfConfigBus extends Bundle {
  val en = Bool()
  val ipg = UInt(8.W)
  val format = UInt(FORMAT.NBIT.W)
}

class EthMacRxCtrlConfigBus extends Bundle {
  val en = Bool()
  val raw = Bool()
  val mac = Vec(6, UInt(8.W))
  val fcs_init = UInt(32.W)
  val fcs_poly = UInt(32.W)
  val fcs_cmp = UInt(32.W)
}

class EthMacRxConfigBus extends Bundle {
  val intf = new EthMacRxIntfConfigBus()
  val ctrl = new EthMacRxCtrlConfigBus()
}

class EthMaxRxFrameBus extends Bundle {
  val end = Bool()
  val err = Bool()
}

// ******************************
//              TX
// ******************************
class EthMacTxStatusBus extends Bundle {
  val idle = Bool()
  val deep = Bool()
  val full = Vec(4, Bool())
}

class EthMacTxIntfConfigBus extends Bundle {
  val format = UInt(FORMAT.NBIT.W)
}

class EthMacTxCtrlConfigBus extends Bundle {
  val en = Bool()
  val raw = Bool()
  val mac = Vec(6, UInt(8.W))
  val dlen = UInt(16.W)
  val dpad = UInt(8.W)
  val fcs_init = UInt(32.W)
  val fcs_poly = UInt(32.W)
  val ipg = UInt(8.W)
}

class EthMacTxConfigBus extends Bundle {
  val ctrl = new EthMacTxCtrlConfigBus()
  val intf = new EthMacTxIntfConfigBus()
}

// ******************************
//              MAC
// ******************************
class EthMacStatusBus extends Bundle {
  val mdio = new EthMacMdioStatusBus()
  val rx = new EthMacRxStatusBus()
  val tx = new EthMacTxStatusBus()
}

class EthMacConfigBus extends Bundle {
  val mdio = new EthMacMdioConfigBus()

  val mac = UInt(64.W)

  val fcs_init = UInt(32.W)
  val fcs_poly = UInt(32.W)
  val fcs_cmp = UInt(32.W)

  val format = UInt(FORMAT.NBIT.W)

  val rx = new EthMacRxConfigBus()
  val tx = new EthMacTxConfigBus()
}

// ******************************
//        MEMORY REGISTER
// ******************************
class EthMacMMapIO(p: GenParams, nDataByte: Int) extends Bundle {
  val wen = Input(Vec(13, Bool()))  
  val wdata = Input(UInt((nDataByte * 8).W))    

  val mdio_status = Output(UInt(32.W))
  val mdio_config = Output(UInt(32.W))
  val mdio_creq = Flipped(new GenRVIO(p, UInt(16.W), UInt(0.W)))
  val mdio_dreq = Flipped(new GenRVIO(p, UInt(0.W), UInt(16.W)))
  val mdio_read = new GenRVIO(p, UInt(0.W), UInt(16.W))

  val mac = Output(UInt(64.W))

  val fcs_init = Output(UInt(32.W))
  val fcs_poly = Output(UInt(32.W))
  val fcs_cmp = Output(UInt(32.W))

  val format = Output(UInt(FORMAT.NBIT.W))

  val rx_status = Output(UInt(32.W))
  val rx_config = Output(UInt(32.W))
  val rx_depth = Output(UInt(32.W))
  val rx_frame = Vec(nDataByte, new GenRVIO(p, UInt(0.W), UInt(8.W)))

  val tx_status = Output(UInt(32.W))
  val tx_config = Output(UInt(32.W))
  val tx_depth = Output(UInt(32.W))
  val tx_dlen = Output(UInt(32.W))
  val tx_frame = Vec(nDataByte, Flipped(new GenRVIO(p, UInt(0.W), UInt(8.W))))
}

// ******************************
//              PORT
// ******************************
class EthMacPortIO(p: GenParams, nDataByte: Int) extends Bundle {  
  val mdio = new EthMacMdioPortIO(p)
  val rx = Vec(nDataByte, new GenRVIO(p, UInt(0.W), UInt(8.W)))
  val tx = Vec(nDataByte, Flipped(new GenRVIO(p, UInt(0.W), UInt(8.W))))
}


