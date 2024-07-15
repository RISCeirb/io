/*
 * File: bus.scala                                                             *
 * Created Date: 2023-09-11 04:43:23 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2024-07-09 10:45:24 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2024 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.display

import chisel3._
import chisel3.util._

import herd.io.display.vga._


// ******************************
//            CONTROL
// ******************************
class DisplayConfigBus(p: DisplayParams) extends Bundle {
  val en = Bool()
  val align = Bool()
  val res = UInt(RES.NBIT.W)

  val addr = UInt(p.nAddrBit.W)
  val offset = UInt(p.nAddrBit.W)
  val end = UInt(p.nAddrBit.W)
  val npx = UInt(log2Ceil(p.nPxMax + 1).W)
}

class DisplayStatusBus(p: DisplayParams) extends Bundle {
  val cpx = UInt(log2Ceil(p.nPxMax + 1).W)
}