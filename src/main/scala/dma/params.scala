/*
 * File: params.scala                                                          *
 * Created Date: 2023-04-23 04:19:45 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-06-21 09:25:22 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.dma

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._
import herd.common.mem.milk._
import herd.io.periph._


trait DmaParams extends PeriphParams
                  with MilkMemParams {
  
  def pMilk: MilkParams
  def pPort: Array[MilkParams]
  
  def isSim: Boolean = pMilk.isSim
  
  def nHart: Int = 1
  def nAddrBit: Int = pMilk.nAddrBit
  def nAddrBase: String
  def nByte: String = "h00000100"
  def nDataByte: Int = pMilk.nDataByte
  def readOnly: Boolean = pMilk.readOnly

  def useHw: Boolean
  def hasPlow: String

  def useMMap: Boolean = true
  def nMMapByte: Int = ADDR.RANGE
  def useReqReg: Boolean
  def nSpi: Int
  def nMilkDepth: Int
  def nBufferDepth: Int
}

case class DmaConfig (
  pMilk: MilkParams,
  pPort: Array[MilkParams],

  nAddrBase: String,

  useHw: Boolean,
  hasPlow: String,
  
  useReqReg: Boolean,
  nSpi: Int,
  nMilkDepth: Int,
  nBufferDepth: Int
) extends DmaParams
