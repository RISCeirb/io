/*
 * File: bus.scala                                                             *
 * Created Date: 2023-09-14 07:31:58 am
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2024-07-09 10:55:11 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2024 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.display.vdma

import chisel3._
import chisel3.util._


class VdmaConfigBus(p: VdmaParams) extends Bundle {
  val en = Bool()
  val align = Bool()
  val addr = UInt(p.nAddrBit.W)
  val offset = UInt(p.nAddrBit.W)
  val end = UInt(p.nAddrBit.W)
  val npx = UInt(log2Ceil(p.nPxMax + 1).W)
}

class VdmaCtrlBus() extends Bundle {
  val sync = Bool()
  val last = Bool()
}

class PxCtrlBus(nPx: Int) extends Bundle {
  val sync = Bool()
  val last = Bool()
  val en = Vec(nPx, Bool())
}