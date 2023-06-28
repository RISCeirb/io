/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 01:16:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-06-28 06:37:07 pm                                       *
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
//              TX
// ******************************
class EthMacTxCtrlConfigBus extends Bundle {
  val start = Bool()
  val raw = Bool()
  val src = Vec(6, UInt(8.W))
  val dst = Vec(6, UInt(8.W))
  val dtype = Vec(2, UInt(8.W))
  val dlen = UInt(16.W)
  val dpad = UInt(8.W)
  val fcsinit = UInt(32.W)
  val fcspoly = UInt(32.W)
  val ipg = UInt(8.W)
}
/*
class EthMacTxPortIO extends Bundle {
  val ready = Output(Bool())
  val valid = Input(Bool())
  val data = Input(UInt(8.W))
}*/

// ******************************
//              MAC
// ******************************
class EthMacConfigBus extends Bundle {
  val tx = new EthMacTxCtrlConfigBus()
}


