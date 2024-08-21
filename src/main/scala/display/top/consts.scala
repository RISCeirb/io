/*
 * File: consts.scala                                                          *
 * Created Date: 2023-04-23 04:33:06 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-07-09 10:45:10 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.display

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
  def ADDR      = "h010"
  def OFFSET    = "h018"
  def END       = "h020"
  def NPX       = "h030"
  def CPX       = "h038"
}

// ******************************
//            INTERNAL
// ******************************
