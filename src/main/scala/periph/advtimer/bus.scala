/*
 * File: bus.scala
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-05-01 08:53:10 am
 * Modified By: Mathieu Escouteloup
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.advtimer

import chisel3._
import chisel3.util._


// ******************************
//            CONTROL
// ******************************
class AdvTimerStatusBus extends Bundle {
  val over = Bool()
  val cco = Bool()
}

class AdvTimerConfigBus extends Bundle {
  val en = Bool()
  val max = UInt(64.W)
  val ccd = UInt(64.W)
  val mode = UInt(MODE.NBIT.W)
}




