/*
 * File: consts.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-08-29 05:15:58 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.rclock


import chisel3._
import chisel3.util._
import scala.math._


// ******************************
//            ADDRESS
// ******************************
object ADDR {
  def RANGE     = 0x40
  def NBIT      = log2Ceil(RANGE)

  def CONFIG    = "h000"
  def CYCLE     = "h008"
  def YEAR      = "h010"
  def YEARH     = "h014"
  def DAY       = "h018"
  def HOUR      = "h01c"
  def MIN       = "h020"
  def SEC       = "h024"
  def MILL      = "h028"
  def COUNT     = "h02c"
  def TSC       = "h030"
  def TSCH      = "h034"
}