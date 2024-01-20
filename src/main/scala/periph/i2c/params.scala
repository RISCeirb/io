/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-19 03:40:37 pm                                       *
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


trait I2cParams extends GenParams {
  def isSim: Boolean

  def nHart: Int = 1
  def nDataByte: Int
  def nDataBit: Int = nDataByte * 8

  def useHw: Boolean = false
  
  def useMMap: Boolean
  def nBufferDepth: Int
}

case class I2cConfig (
  isSim: Boolean,
  
  nDataByte: Int,
  useMMap: Boolean,
  nBufferDepth: Int
) extends I2cParams
