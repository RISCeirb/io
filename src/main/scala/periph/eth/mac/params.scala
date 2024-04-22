/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 01:16:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-04-22 10:43:58 am                                       *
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

  def useHw: Boolean = false
  
  def useMMap: Boolean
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
  useMMap: Boolean,
  hasFormat: Array[String],
  nTxFlowDepth: Int,
  nTxBuffer: Int,
  nTxBufferDepth: Int,
  nRxFlowDepth: Int,
  nRxBuffer: Int,
  nRxBufferDepth: Int
) extends EthMacParams