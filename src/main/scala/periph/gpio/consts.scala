/*
 * File: consts.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-03-31 11:28:17 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.gpio


import chisel3._
import chisel3.util._
import scala.math._


object MODE {
  def NBIT  = 2
  def X     = 0

  def IN    = 0.U(NBIT.W)
  def OUT   = 1.U(NBIT.W)
}