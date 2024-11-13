/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-11-07 11:54:50 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.pltf.plic

import chisel3._
import chisel3.util._

import herd.io.periph._


trait PlicParams extends PeriphParams {  
  def isSim: Boolean

  def nHart: Int
  def nDataByte: Int

  def useHw: Boolean = false
  def hasPlow: String = "NO"

  def useMMap: Boolean = true
  def nMMapByte: Int = ADDR.RANGE
  def nContext: Int
  def nContext32b: Int = ((nContext + 32 - 1) / 32).toInt
  def nSource: Int
  def nSource32b: Int = ((nSource + 32 - 1) / 32).toInt
  def nPrio: Int
}

case class PlicConfig (
  isSim: Boolean,

  nHart: Int,
  nDataByte: Int,

  nContext: Int,
  nSource: Int,
  nPrio: Int
) extends PlicParams
