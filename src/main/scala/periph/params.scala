/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-05-04 06:45:19 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._


trait PeriphParams extends GenParams {
  def isSim: Boolean

  def nHart: Int
  def nDataByte: Int
  def nDataBit: Int = nDataByte * 8

  def useHw: Boolean

  def useMMap: Boolean
  def nMMapByte: Int
  def nMMapAddrBit: Int = log2Ceil(nMMapByte)
}
