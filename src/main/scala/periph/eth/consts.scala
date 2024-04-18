/*
 * File: consts.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-04-18 08:55:16 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._
import chisel3.experimental.ChiselEnum
import scala.math._



object FORMAT {
  def NBIT  = 2

  def MII   = 0.U(NBIT.W)
  def RMII  = 1.U(NBIT.W)
  def RGMII = 2.U(NBIT.W)
}

object SPEED {
  def NBIT  = 2

  def M10   = 0.U(NBIT.W)
  def M100  = 1.U(NBIT.W)
  def M1000 = 2.U(NBIT.W)
}