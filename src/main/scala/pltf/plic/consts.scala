/*
 * File: consts.scala
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-07-19 10:08:30 pm
 * Modified By: Mathieu Escouteloup
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.pltf.plic

import chisel3._
import chisel3.util._
import scala.math._


// ******************************
//            ADDRESS
// ******************************
object ADDR {     
  def RANGE       = 0x4000000
  def NBIT        = log2Ceil(RANGE)

  def PRIORITY    = "h0000000"
  def PENDING     = "h0001000"
  def TRIGGER     = "h0001400"
  def ENABLE      = "h0002000"
  def XENABLE     = "h0000080"
  def THRESHOLD   = "h0200000"
  def XTHRESHOLD  = "h0001000"
  def CLAIM       = "h0200004"
  def XCLAIM      = "h0001000"
  def COMPLETE    = "h0200004"
  def XCOMPLETE   = "h0001000"
}

// ******************************
//            INTERNAL
// ******************************
object TRIG {
  def NBIT    = 2

  def RISE    = 0.U(NBIT.W)
  def FALL    = 1.U(NBIT.W)
  def HIGH    = 2.U(NBIT.W)
  def LOW     = 3.U(NBIT.W)
}