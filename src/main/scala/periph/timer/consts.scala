/*
 * File: consts.scala
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-05-01 09:38:30 am
 * Modified By: Mathieu Escouteloup
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.timer

import chisel3._
import chisel3.util._
import scala.math._


// ******************************
//            ADDRESS
// ******************************
object ADDR {
  def RANGE     = 0x40
  def NBIT      = log2Ceil(RANGE)

  def STATUS    = "h000"
  def CONFIG    = "h004"
  def CNT       = "h010"
  def CNTH      = "h014"
  def MAX       = "h018"
  def MAXH      = "h01c"
}