/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-03-03 11:07:28 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.memreg

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


trait MemRegParams extends PeriphParams {
  def isSim: Boolean

  def nHart: Int
  def nDataByte: Int

  def nReg: Int
  def useMMap: Boolean = true
  def nMMapOffset: String = ""
  def nMMapByte: Int = ADDR.RANGE
}

case class MemRegConfig (
  isSim: Boolean,
  
  nHart: Int,
  nDataByte: Int,
  
  nReg: Int
) extends MemRegParams
