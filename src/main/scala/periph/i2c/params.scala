/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-11-07 09:51:57 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.i2c

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


trait I2cParams extends PeriphParams {
  def isSim: Boolean

  def nHart: Int = 1
  def nDataByte: Int

  def useHw: Boolean = false
  def hasPlow: String = "NO"
  
  def useMMap: Boolean
  def nMMapByte: Int = ADDR.RANGE
  def nBufferDepth: Int
  def nChannel: Int
}

case class I2cConfig (
  isSim: Boolean,
  
  nDataByte: Int,
  useMMap: Boolean,
  nBufferDepth: Int,
  nChannel: Int
) extends I2cParams
