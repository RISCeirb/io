/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-04-02 07:26:21 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.gpio

import chisel3._
import chisel3.util._


// ******************************
//             GPIO
// ******************************
class GpioIO(nGpio: Int) extends Bundle {
  val mode = Output(Vec(nGpio, UInt(MODE.NBIT.W)))
  val din = Input(UInt(nGpio.W))
  val dout = Output(UInt(nGpio.W))
}

// ******************************
//       MEMORY REGISTER BUS
// ******************************
class GpioMMapIO (nGpio32b: Int) extends Bundle {
  val wen = Input(Vec(4 * nGpio32b, Bool()))  
  val wdata = Input(UInt(32.W))    

  val mode = Output(Vec(nGpio32b, Vec(2, UInt(32.W))))
  val din = Output(Vec(nGpio32b, UInt(32.W))) 
  val dout = Output(Vec(nGpio32b, UInt(32.W)))
}
