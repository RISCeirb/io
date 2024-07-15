/*
 * File: bus.scala                                                             *
 * Created Date: 2023-09-11 04:43:23 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2024-07-09 08:28:31 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2024 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.display.vga

import chisel3._
import chisel3.util._


class VgaTimingBus(p: VgaParams) extends Bundle {
  val de = Bool()
  val hsp = UInt(p.nTimingBit.W)
  val vsp = UInt(p.nTimingBit.W)
  val hsync = Bool()
  val vsync = Bool()
}

class TimingRefBus(p: VgaParams) extends Bundle {
  val hpx = UInt(p.nTimingBit.W)
  val hdmin = UInt(p.nTimingBit.W)
  val hdmax = UInt(p.nTimingBit.W)
  val hsmin = UInt(p.nTimingBit.W)

  val vpx = UInt(p.nTimingBit.W)
  val vdmin = UInt(p.nTimingBit.W)
  val vdmax = UInt(p.nTimingBit.W)
  val vsmin = UInt(p.nTimingBit.W)
}

class VgaBus extends Bundle {
  val red = UInt(4.W)
  val green = UInt(4.W)
  val blue = UInt(4.W)
  val hsync = Bool()
  val vsync = Bool()
}

class VgaIO extends Bundle {
  val red = Output(UInt(4.W))
  val green = Output(UInt(4.W))
  val blue = Output(UInt(4.W))
  val hsync = Output(Bool())
  val vsync = Output(Bool())
}

class VgaConfigBus extends Bundle {
  val en = Bool()
  val res = UInt(RES.NBIT.W)
}

class VgaCtrlBus() extends Bundle {
  val sync = Bool()
  val last = Bool()
}