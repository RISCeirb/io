/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 01:16:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-17 05:08:18 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._

import herd.common.gen._


trait EthMacParams extends GenParams {
  def isSim: Boolean

  def nHart: Int = 1
  def nDataByte: Int
  def nDataBit: Int = nDataByte * 8

  def useField: Boolean = false
  def nField: Int = 1
  def multiField: Boolean = false
  def nPart: Int = 1

  def useHw: Boolean = false
  
  def useMMap: Boolean
  def hasFormat: Array[String] = Array("MII", "RMII")
  def hasMii: Boolean = (hasFormat contains "MII")
  def hasRmii: Boolean = (hasFormat contains "RMII")
  def nRxBufferDepth: Int
  def nTxBufferDepth: Int
}

case class EthMacConfig (
  isSim: Boolean,
  
  nDataByte: Int,
  useMMap: Boolean,
  nRxBufferDepth: Int,
  nTxBufferDepth: Int
) extends EthMacParams