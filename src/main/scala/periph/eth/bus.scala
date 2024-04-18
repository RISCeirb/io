/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 01:16:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-04-18 03:02:10 pm                                       *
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


// ******************************
//         ETHERNET MII
// ******************************
class EthMiiTxIO extends Bundle {
  val valid = Output(Bool())
  val data = Output(UInt(8.W))
}

class EthMiiRxIO extends Bundle {
  val valid = Input(Bool())
  val err = Input(Bool())
  val data = Input(UInt(8.W))
}

class EthMiiIO extends Bundle {
  val mdio = new BiDirectIO(Bool())
  val format = Output(UInt(FORMAT.NBIT.W))
  val speed = Output(UInt(SPEED.NBIT.W))
  val tx = new EthMiiTxIO()
  val rx = new EthMiiRxIO()
  val crs = Input(Bool())
  val col = Input(Bool())
}
