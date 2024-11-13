/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-11-07 11:54:52 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.pltf.swirq

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


trait SwIrqParams extends PeriphParams {
  def isSim: Boolean

  def nHart: Int
  def nContext: Int
  def nContext32b: Int = ((nContext + 32 - 1) / 32).toInt
  def nDataByte: Int

  def useHw = false
  def hasPlow: String = "NO"
  
  def useMMap: Boolean = true
  def nMMapByte: Int = ADDR.RANGE
}

case class SwIrqConfig (
  isSim: Boolean,
  
  nHart: Int,
  nContext: Int,
  nDataByte: Int
) extends SwIrqParams
