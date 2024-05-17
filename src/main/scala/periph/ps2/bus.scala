/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-05-16 03:46:54 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.ps2

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.bus._
import herd.common.gen._


// ******************************
//             PS/2
// ******************************
class Ps2IO extends Bundle {
  val clk = new BiDirectIO(Bool())
  val data = new BiDirectIO(Bool())
}

// ******************************
//            KEYBOARD
// ******************************
class Ps2KeyboardStatusBus extends Bundle {
  val idle = Bool()
  val full = Vec(4, Bool())
  val av = Vec(4, Bool())
}

class Ps2KeyboardConfigBus extends Bundle {
  val en = Bool()
  val irq = UInt(IRQ.NBIT.W)
  val cycle = UInt(32.W)
}

// ******************************
//             PORT
// ******************************
class Ps2PortIO(p: GenParams, nDataByte: Int) extends Bundle {  
  val write = Vec(nDataByte, Flipped(new GenRVIO(p, UInt(0.W), UInt(8.W))))
  val read = Vec(nDataByte, new GenRVIO(p, Bool(), UInt(8.W)))
}
