/*
 * File: consts.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-12 11:31:59 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.prng


import chisel3._
import chisel3.util._
import scala.math._


// ******************************
//            ADDRESS
// ******************************
object ADDR {
  def RANGE     = 0x100
  def NBIT      = log2Ceil(RANGE)

  def CONFIG    = "h000"
  def LFSR      = "h040"
}