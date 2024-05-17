/*
 * File: bus.scala
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-04-29 09:25:57 pm
 * Modified By: Mathieu Escouteloup
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph

import chisel3._
import chisel3.util._


// ******************************
//       MEMORY MAPPED BUS
// ******************************
class PeriphMMapIO (p: PeriphParams) extends Bundle {
  val hart = Input(UInt(log2Ceil(p.nHart).W))
  val addr = Input(UInt(p.nMMapAddrBit.W))
  val wen = Input(UInt(p.nDataByte.W))
  val wdata = Input(UInt(p.nDataBit.W))

  val ren = Input(UInt(p.nDataByte.W))
  val rdata = Output(UInt(p.nDataBit.W)) 
}
