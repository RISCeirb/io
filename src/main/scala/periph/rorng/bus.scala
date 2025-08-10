/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-03-15 06:55:30 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.rorng

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._


// ******************************
//            CONTROL
// ******************************
class RORngConfigBus extends Bundle {
  val en = Bool()
}

class RORngStatusBus extends Bundle {
  val av = Bool()
}
