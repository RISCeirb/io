/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-03-15 07:00:03 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.rorng

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


trait RORngParams extends PeriphParams {
  def isSim: Boolean

  def nHart: Int = 1
  def nDataByte: Int

  def useMMap: Boolean = true
  def nMMapOffset: String = ""
  def nMMapByte: Int = ADDR.RANGE
}

case class RORngConfig (
  isSim: Boolean,
  
  nDataByte: Int
) extends RORngParams
