/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-20 07:21:06 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph

import chisel3._
import chisel3.util._

import herd.common.gen._


// ******************************
//       MEMORY MAPPED BUS
// ******************************
class PeriphMMapReadIO (p: PeriphParams) extends Bundle {
  val en = Input(UInt(p.nDataByte.W))
  val exec = Input(new GenExecBus(p.pGen))
  val addr = Input(UInt(p.nMMapAddrBit.W))
  val data = Output(UInt(p.nDataBit.W)) 
}

class PeriphMMapWriteIO (p: PeriphParams) extends Bundle {
  val en = Input(UInt(p.nDataByte.W))
  val exec = Input(new GenExecBus(p.pGen))
  val addr = Input(UInt(p.nMMapAddrBit.W))
  val data = Input(UInt(p.nDataBit.W))
}

class PeriphMMapIO (p: PeriphParams) extends Bundle {
  val read = new PeriphMMapReadIO(p)
  val write = new PeriphMMapWriteIO(p)
}