/*
 * File: consts.scala                                                          *
 * Created Date: 2023-04-23 04:33:06 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-21 04:59:09 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.dma

import chisel3._
import chisel3.util._


// ******************************
//            ADDRESS
// ******************************
object ADDR {
  def RANGE     = 0x100
  def NBIT      = log2Ceil(RANGE)

  def CONFIG    = "h000"
  def STATUS    = "h004"
  def RADDR     = "h010"
  def RADDRH    = "h014"
  def WADDR     = "h018"
  def WADDRH    = "h01c"
  def OFFSET    = "h020"
  def OFFSETH   = "h024"
  def DATA      = "h040"
  def DATA0     = "h040"
  def DATA0H    = "h044"
  def DATA1     = "h048"
  def DATA1H    = "h04c"
  def DATA2     = "h050"
  def DATA2H    = "h054"
  def DATA3     = "h058"
  def DATA3H    = "h05c"
}

// ******************************
//           INTERFACE
// ******************************
object INTF {
  def NBIT      = 1

  def MILK      = 0.U(NBIT.W)
  def DATA      = 1.U(NBIT.W)
}
