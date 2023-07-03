/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 01:16:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-07-03 02:36:11 pm                                       *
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
  val cmd = Flipped(new GenRVIO(p, new EthMacMdioCmdBus(), UInt(16.W)))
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
  val av = Vec(4, Bool())
}

class EthMacRxIntfConfigBus extends Bundle {
  val en = Bool()
  val ipg = UInt(8.W)
}

class EthMacRxCtrlConfigBus extends Bundle {
  val en = Bool()
  val raw = Bool()
  val src = Vec(6, UInt(8.W))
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
  val full = Vec(4, Bool())
}

class EthMacTxCtrlConfigBus extends Bundle {
  val en = Bool()
  val raw = Bool()
  val src = Vec(6, UInt(8.W))
  val dst = Vec(6, UInt(8.W))
  val dtype = Vec(2, UInt(8.W))
  val dlen = UInt(16.W)
  val dpad = UInt(8.W)
  val fcs_init = UInt(32.W)
  val fcs_poly = UInt(32.W)
  val ipg = UInt(8.W)
}

class EthMacTxConfigBus extends Bundle {
  val ctrl = new EthMacTxCtrlConfigBus()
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

  val mac_src = UInt(64.W)
  val mac_dst = UInt(64.W)

  val fcs_init = UInt(32.W)
  val fcs_poly = UInt(32.W)
  val fcs_cmp = UInt(32.W)

  val rx = new EthMacRxConfigBus()
  val tx = new EthMacTxConfigBus()
}

// ******************************
//        MEMORY REGISTER
// ******************************
class EthMacRegMemIO(p: GenParams, nDataByte: Int) extends Bundle {
  val wen = Input(Vec(13, Bool()))  
  val wdata = Input(UInt((nDataByte * 8).W))    

  val mdio_status = Output(UInt(32.W))
  val mdio_config = Output(UInt(32.W))
  val mdio_cmd = Flipped(new GenRVIO(p, new EthMacMdioCmdBus(), UInt(16.W)))
  val mdio_read = new GenRVIO(p, UInt(0.W), UInt(16.W))

  val mac_src = Output(UInt(64.W))
  val mac_dst = Output(UInt(64.W))

  val fcs_init = UInt(32.W)
  val fcs_poly = UInt(32.W)
  val fcs_cmp = UInt(32.W)

  val rx_status = Output(UInt(32.W))
  val rx_config = Output(UInt(32.W))
  val rx = Vec(nDataByte, new GenRVIO(p, UInt(0.W), UInt(8.W)))

  val tx_status = Output(UInt(32.W))
  val tx_config = Output(UInt(32.W))
  val tx = Vec(nDataByte, Flipped(new GenRVIO(p, UInt(8.W), UInt(0.W))))
  
}

// ******************************
//              PORT
// ******************************
class EthMacPortIO(p: GenParams, nDataByte: Int) extends Bundle {  
  val mdio = new EthMacMdioPortIO(p)
  val rx = Vec(nDataByte, new GenRVIO(p, UInt(0.W), UInt(8.W)))
  val tx = Vec(nDataByte, Flipped(new GenRVIO(p, UInt(8.W), UInt(0.W))))
}


