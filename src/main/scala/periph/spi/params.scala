/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-06-21 09:24:19 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.spi

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


trait SpiParams extends PeriphParams {
  def isSim: Boolean

  def nHart: Int = 1
  def nDataByte: Int

  def useHw: Boolean = false
  def hasPlow: String = "NO"
  
  def nSlave: Int 
  def useMMap: Boolean
  def nMMapByte: Int = ADDR.RANGE
  def nBufferDepth: Int
}

case class SpiConfig (
  isSim: Boolean,
  
  nDataByte: Int,
  
  nSlave: Int,
  useMMap: Boolean,
  nBufferDepth: Int
) extends SpiParams
