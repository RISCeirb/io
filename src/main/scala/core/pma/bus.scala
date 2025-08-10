/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-02-21 10:24:15 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.pma

import chisel3._
import chisel3.util._
import Array._


class PmaBus extends Bundle {
  val min = UInt(64.W)
  val max = UInt(64.W)
  val en = Bool()
  val main = Bool()
  val cache = Bool()
  val buffer = Bool()
  val atomic = Bool()
}

class PmaIO(nAddrBit: Int) extends Bundle {
  val addr = Input(UInt(nAddrBit.W))
  val cache = Output(Bool())
}