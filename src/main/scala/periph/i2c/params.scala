/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-11 09:05:09 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.i2c

import chisel3._
import chisel3.util._

import herd.common.gen._


trait I2cParams extends GenParams {
  def debug: Boolean
  def nHart: Int = 0
  def nDataByte: Int
  def nDataBit: Int = nDataByte * 8

  def useField: Boolean = false
  def nField: Int = 1
  def multiField: Boolean = false
  def nPart: Int = 1

  def useHw: Boolean = false
  
  def useMMap: Boolean
  def nBufferDepth: Int
}

case class I2cConfig (
  debug: Boolean,
  nDataByte: Int,
  useMMap: Boolean,
  nBufferDepth: Int
) extends I2cParams
