/*
 * File: bus.scala
 * Created Date: 2023-02-25 01:16:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-06-27 02:09:13 pm
 * Modified By: Mathieu Escouteloup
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


// ******************************
//         ETHERNET MII
// ******************************
class EthMiiTxIO extends Bundle {
  val en = Output(Bool())
  val data = Output(UInt(4.W))
}

class EthMiiRxIO extends Bundle {
  val dv = Input(Bool())
  val err = Input(Bool())
  val data = Input(UInt(4.W))
}

class EthMiiIO extends Bundle {
  val mdio = new BiDirectIO(Bool())
  val tx = new EthMiiTxIO()
  val rx = new EthMiiRxIO()
  val col = Input(Bool())
  val crs = Input(Bool())
}
