/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-02-20 04:16:23 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.pma

import chisel3._
import chisel3.util._
import Array._

import herd.io.periph._

trait PmaInitParams {
  def nBase: String
  def nByte: String
  def isFixed: Boolean
  def useCache: Boolean
}

case class PmaInitConfig (
  nBase: String,
  nByte: String,
  isFixed: Boolean,
  useCache: Boolean
) extends PmaInitParams

trait PmaParams extends PeriphParams {
  def isSim: Boolean

  def nHart: Int
  def nAddrBit: Int
  def nDataByte: Int

  def useMMap: Boolean = true
  def nMMapOffset: String = ""
  def nMMapByte: Int = ADDR.RANGE
  def nPma: Int
  def pPmaInit: Array[PmaInitParams]
  def nPmaLowBit: Int
  def nPmaPort: Int
}

case class PmaConfig (
  isSim: Boolean,
  
  nHart: Int, 
  nAddrBit: Int,
  nDataByte: Int,

  nPma: Int,
  pPmaInit: Array[PmaInitParams],
  nPmaLowBit: Int,
  nPmaPort: Int
) extends PmaParams
