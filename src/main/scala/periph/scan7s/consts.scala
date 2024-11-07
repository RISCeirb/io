/*
 * File: consts.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-09-06 11:46:39 am                                       *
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
import scala.math._


// ******************************
//            ADDRESS
// ******************************
object ADDR {
  def RANGE     = 0x40
  def NBIT      = log2Ceil(RANGE)

  def CONFIG    = "h000"
  def CYCLE     = "h004"
  def STATUS    = "h008"
  def SEG7      = "h010"
  def SEG70     = "h010"
  def SEG71     = "h014"
  def CONV      = "h018"
  def CONV0     = "h018"
  def CONV1     = "h01c"
}

// ******************************
//            INTERNAL
// ******************************
object MODE {
  def NBIT  = 1

  def SAME  = 0.U(NBIT.W)
  def CHAIN = 1.U(NBIT.W)
}