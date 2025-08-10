/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-10 08:36:42 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.rclock

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._


// ******************************
//            CONTROL
// ******************************
class RClockConfigBus extends Bundle {
  val en = Bool()
  val cycle = UInt(32.W)
}

class RClockTimeBus extends Bundle {
  val year = UInt(64.W)
  val day = UInt(9.W)
  val hour = UInt(5.W)
  val min = UInt(6.W)
  val sec = UInt(6.W)
  val mill = UInt(20.W)
  val count = UInt(32.W)
  val tsc = UInt(64.W)
}
