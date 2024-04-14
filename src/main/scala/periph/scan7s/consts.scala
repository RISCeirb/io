/*
 * File: consts.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-04-12 09:13:59 am                                       *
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


object WEN {
  def N       = 7

  def STATUS  = 0
  def CONFIG  = 1
  def CYCLE   = 2
  def SEG7    = 3
  def SEG70   = 3
  def SEG71   = 4
  def CONV    = 5
  def CONV0   = 5
  def CONV1   = 6
}