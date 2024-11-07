/*
 * File: consts.scala
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-07-20 08:11:41 am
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
import scala.math._


// ******************************
//            ADDRESS
// ******************************
object ADDR {
  def RANGE     = 0x80
  def NBIT      = log2Ceil(RANGE)

  def CONFIG    = "h000"
  def STATUS    = "h004"
  def CNT       = "h010"
  def CNTH      = "h014"
  def MAX       = "h018"
  def MAXH      = "h01c"
  def MODE      = "h020"
  def CCD       = "h040"
  def CCDH      = "h044"
}

// ******************************
//            INTERNAL
// ******************************
object MODE {
  def NBIT    = 2

  def LOW     = "b00".U
  def HIGH    = "b01".U
  def PWMH    = "b10".U
  def PWML    = "b11".U
}