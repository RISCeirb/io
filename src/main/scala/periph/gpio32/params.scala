/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-06-21 09:24:01 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.gpio32

import chisel3._
import chisel3.util._

import herd.io.periph._


trait Gpio32Params extends PeriphParams {
  def isSim: Boolean

  def nHart: Int = 1
  def nDataByte: Int

  def useHw: Boolean = false
  def hasPlow: String = "NO"
  
  def useMMap: Boolean = true
  def nMMapByte: Int = ADDR.RANGE
}

case class Gpio32Config (
  isSim: Boolean,

  nDataByte: Int
) extends Gpio32Params
