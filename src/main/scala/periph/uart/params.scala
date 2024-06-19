/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-05-04 06:45:14 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.uart

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


trait UartParams extends PeriphParams {
  def isSim: Boolean

  def nHart: Int = 1
  def nDataByte: Int

  def useHw: Boolean = false

  def useMMap: Boolean
  def nMMapByte: Int = ADDR.RANGE
  def nBufferDepth: Int
}

case class UartConfig (
  isSim: Boolean,
  
  nDataByte: Int,
  
  useMMap: Boolean,  
  nBufferDepth: Int
) extends UartParams
