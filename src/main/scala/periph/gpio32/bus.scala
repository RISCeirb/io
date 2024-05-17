/*
 * File: bus.scala
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-04-28 08:45:35 pm
 * Modified By: Mathieu Escouteloup
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.gpio32

import chisel3._
import chisel3.util._


// ******************************
//              I/O
// ******************************
class GpioIO(nGpio: Int) extends Bundle {
  val mode = Output(Vec(nGpio, UInt(MODE.NBIT.W)))
  val din = Input(UInt(nGpio.W))
  val dout = Output(UInt(nGpio.W))
}

// ******************************
//            CONTROL
// ******************************
class Gpio32StatusBus(p: Gpio32Params) extends Bundle {
  val din = UInt(32.W)
}

class Gpio32ConfigBus(p: Gpio32Params) extends Bundle {
  val mode = Vec(32, UInt(MODE.NBIT.W))
  val dout = UInt(32.W)
}
