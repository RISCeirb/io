/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 01:16:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-06-21 09:23:54 am                                       *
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
import herd.io.periph._


trait EthMacParams extends PeriphParams {
  def isSim: Boolean

  def nHart: Int = 1
  def nDataByte: Int

  def useHw: Boolean = false
  def hasPlow: String = "NO"
  
  def useMMap: Boolean = true
  def nMMapByte: Int = ADDR.RANGE
  def allFormat: Array[String] = Array("MII", "RMII", "RGMII")
  def hasFormat: Array[String]
  def hasMii: Boolean = (hasFormat contains "MII")
  def hasRmii: Boolean = (hasFormat contains "RMII")
  def hasRgmii: Boolean = (hasFormat contains "RGMII")
  def nTxFlowDepth: Int
  def nTxBuffer: Int
  def nTxBufferDepth: Int
  def nTxBufferByte: Int = nTxBufferDepth
  def nTxBufferData: Int = (nTxBufferDepth / nDataByte).toInt
  def nRxFlowDepth: Int
  def nRxBuffer: Int
  def nRxBufferDepth: Int
  def nRxBufferByte: Int = nRxBufferDepth
  def nRxBufferData: Int = (nRxBufferDepth / nDataByte).toInt
}

case class EthMacConfig (
  isSim: Boolean,
  
  nDataByte: Int,
  
  hasFormat: Array[String],
  nTxFlowDepth: Int,
  nTxBuffer: Int,
  nTxBufferDepth: Int,
  nRxFlowDepth: Int,
  nRxBuffer: Int,
  nRxBufferDepth: Int
) extends EthMacParams