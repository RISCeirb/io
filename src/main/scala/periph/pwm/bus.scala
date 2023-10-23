/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-02-25 10:09:57 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.pwm

import chisel3._
import chisel3.util._



// ******************************
//            CONTROL
// ******************************
class PwmStatusBus extends Bundle {
  val inv = Bool()
}

class PwmConfigBus extends Bundle {
  val en = Bool()
  val pre = UInt(32.W)
  val inv = UInt(32.W)
  val period = UInt(32.W)
}

// ******************************
//       MEMORY REGISTER BUS
// ******************************
class PwmMMapIO extends Bundle {
  val wen = Input(Vec(6, Bool()))  
  val wdata = Input(UInt(32.W))    
  
  val status = Output(UInt(32.W))
  val config = Output(UInt(32.W))
  val pre = Output(UInt(32.W))
  val inv = Output(UInt(32.W))
  val period = Output(UInt(32.W))
  val cnt = Output(UInt(32.W))
}




