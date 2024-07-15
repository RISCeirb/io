/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-07-11 01:32:41 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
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
class PeriphMMapReadIO (p: PeriphParams) extends Bundle {
  val en = Input(UInt(p.nDataByte.W))
  val hart = Input(UInt(log2Ceil(p.nHart).W))
  val addr = Input(UInt(p.nMMapAddrBit.W))
  val data = Output(UInt(p.nDataBit.W)) 
}

class PeriphMMapWriteIO (p: PeriphParams) extends Bundle {
  val en = Input(UInt(p.nDataByte.W))
  val hart = Input(UInt(log2Ceil(p.nHart).W))
  val addr = Input(UInt(p.nMMapAddrBit.W))
  val data = Input(UInt(p.nDataBit.W))
}

class PeriphMMapIO (p: PeriphParams) extends Bundle {
  val read = new PeriphMMapReadIO(p)
  val write = new PeriphMMapWriteIO(p)
}
