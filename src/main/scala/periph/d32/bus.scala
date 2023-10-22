/*
 * File: bus.scala
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-10-21 11:02:13 pm
 * Modified By: Mathieu Escouteloup
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.d32

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.bus._
import herd.common.gen._


// ******************************
//            DATA 32
// ******************************
class D32IO extends Bundle {
  val out = Decoupled(UInt(32.W))
  val in = Flipped(Decoupled(UInt(32.W)))
}

// ******************************
//        MEMORY REGISTER
// ******************************
class D32MMapIO extends Bundle {
  val in = Decoupled(UInt(32.W))
  val valid = Output(UInt(32.W))
  val out = Flipped(Decoupled(UInt(32.W)))
  val ready = Output(UInt(32.W))
}