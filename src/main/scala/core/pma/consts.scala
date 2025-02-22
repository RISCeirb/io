/*
 * File: consts.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-02-21 09:06:12 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.pma


import chisel3._
import chisel3.util._
import scala.math._


// ******************************
//            ADDRESS
// ******************************
object ADDR {
  def RANGE     = 0x400
  def NBIT      = log2Ceil(RANGE)

  def PMA_MIN   = "h0000"
  def PMA_MINL  = "h0000"
  def PMA_MINH  = "h0004"
  def PMA_MAX   = "h0008"
  def PMA_MAXL  = "h0008"
  def PMA_MAXH  = "h000c"
  def PMA_ATT   = "h0010"
}

  