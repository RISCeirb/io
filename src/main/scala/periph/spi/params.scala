/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-17 05:10:04 pm                                       *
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


trait SpiParams extends GenParams {
  def isSim: Boolean

  def nHart: Int = 1
  def nDataByte: Int
  def nDataBit: Int = nDataByte * 8
  def nSlave: Int 

  def useField: Boolean = false
  def nField: Int = 1
  def multiField: Boolean = false
  def nPart: Int = 1

  def useHw: Boolean = false
  
  def useMMap: Boolean
  def nBufferDepth: Int
}

case class SpiConfig (
  isSim: Boolean,
  
  nDataByte: Int,
  nSlave: Int,
  useMMap: Boolean,
  nBufferDepth: Int
) extends SpiParams
