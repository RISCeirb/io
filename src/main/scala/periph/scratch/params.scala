/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-11-07 11:54:57 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.scratch

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


trait ScratchParams extends PeriphParams {
  def isSim: Boolean

  def nHart: Int
  def nDataByte: Int

  def useHw: Boolean = false
  def hasPlow: String = "NO"

  def nReg: Int
  def useMMap: Boolean = true
  def nMMapByte: Int = ADDR.RANGE
}

case class ScratchConfig (
  isSim: Boolean,
  
  nHart: Int,
  nDataByte: Int,
  
  nReg: Int
) extends ScratchParams
