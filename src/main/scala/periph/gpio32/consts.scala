/*
 * File: consts.scala
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-05-01 09:38:20 am
 * Modified By: Mathieu Escouteloup
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.gpio32


import chisel3._
import chisel3.util._
import scala.math._


// ******************************
//            ADDRESS
// ******************************
object ADDR {
  def RANGE     = 0x80
  def NBIT      = log2Ceil(RANGE)

  def MODE      = "h000"
  def MODE0     = "h000"
  def MODE1     = "h004"
  def DIN       = "h020"
  def DOUT      = "h024"
  def DSET      = "h028"
  def DRST      = "h02c"
}

// ******************************
//            INTERNAL
// ******************************
object MODE {
  def NBIT  = 2
  def X     = 0

  def IN    = 0.U(NBIT.W)
  def OUT   = 1.U(NBIT.W)
}