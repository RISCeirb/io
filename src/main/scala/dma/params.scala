/*
 * File: params.scala                                                          *
 * Created Date: 2023-04-23 04:19:45 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-12 03:55:09 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.dma

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._
import herd.common.mem.milk._


trait DmaParams extends GenParams
                  with MilkMemParams {
  
  def pMilk: MilkParams
  def pPort: Array[MilkParams]
  
  def debug: Boolean = pMilk.debug
  def nHart: Int = 1
  def nAddrBit: Int = pMilk.nAddrBit
  def nAddrBase: String
  def nDataByte: Int = pMilk.nDataByte
  def nDataBit: Int = nDataByte * 8
  def nByte: String = "00000100"

  def useField: Boolean = pMilk.useField
  def nField: Int = pMilk.nField
  def multiField: Boolean = true
  def nPart: Int = pMilk.nPart

  def useHw: Boolean = false

  def useReqReg: Boolean
  def nSpi: Int
  def nMilkDepth: Int
  def nBufferDepth: Int
}

case class DmaConfig (
  pMilk: MilkParams,
  pPort: Array[MilkParams],

  nAddrBase: String,

  useReqReg: Boolean,
  nSpi: Int,
  nMilkDepth: Int,
  nBufferDepth: Int
) extends DmaParams
