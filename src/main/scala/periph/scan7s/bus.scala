/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-04-12 04:42:48 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.scan7s

import chisel3._
import chisel3.util._

// ******************************
//            CONTROL
// ******************************
class Scan7sConfigBus extends Bundle {
  val en = Vec(8, Bool())
  val bseg = Bool()
  val ball = Bool()
  val chain = Bool()
  val cycle = UInt(32.W)
}

// ******************************
//      MEMORY REGISTER BUS      
// ******************************
class Scan7sMMapIO extends Bundle {
  val wen = Input(Vec(WEN.N, Bool()))  
  val wdata = Input(UInt(32.W))    

  val status = Output(UInt(32.W)) 
  val config = Output(UInt(32.W)) 
  val cycle = Output(UInt(32.W))
  val seg7 = Output(Vec(2, UInt(32.W)))
  val conv = Output(Vec(2, UInt(32.W)))
}