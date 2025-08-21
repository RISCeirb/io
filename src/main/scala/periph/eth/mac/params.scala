/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 01:16:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-19 04:34:03 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


// ******************************
//           PARAMETERS
// ******************************
trait EthMacParams extends PeriphParams {
  def pGen: GenParams
  
  def nDataByte: Int
  
  def useMMap: Boolean = true
  def nMMapOffset: String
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

// ******************************
//             CONFIG
// ******************************
case class EthMacConfig (
  pGen: GenParams,

  nDataByte: Int,
  
  nMMapOffset: String,

  hasFormat: Array[String],
  nTxFlowDepth: Int,
  nTxBuffer: Int,
  nTxBufferDepth: Int,
  nRxFlowDepth: Int,
  nRxBuffer: Int,
  nRxBufferDepth: Int
) extends EthMacParams

case class EthMacAbs (
  nMMapOffset: String,

  hasFormat: Array[String],
  nTxFlowDepth: Int,
  nTxBuffer: Int,
  nTxBufferDepth: Int,
  nRxFlowDepth: Int,
  nRxBuffer: Int,
  nRxBufferDepth: Int
) extends PeriphAbs {
  def name: String = "EthMac"
}

// ******************************
//             OBJECT
// ******************************
object EthMacConfig {
  def apply(
    pGen: GenParams = new GenConfig(
      isSim = true,

      nHart = 1
    ),

    nDataByte: Int = 4,

    nMMapOffset: String = "h00000000",

    hasFormat: Array[String] = Array("MII", "RMII", "RGMII"),
    nTxFlowDepth: Int = 64,
    nTxBuffer: Int = 2,
    nTxBufferDepth: Int = 256,
    nRxFlowDepth: Int = 64,
    nRxBuffer: Int = 2,
    nRxBufferDepth: Int = 256
  ): EthMacConfig = new EthMacConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    nMMapOffset = nMMapOffset,

    hasFormat = hasFormat,
    nTxFlowDepth = nTxFlowDepth,
    nTxBuffer = nTxBuffer,
    nTxBufferDepth = nTxBufferDepth,
    nRxFlowDepth = nRxFlowDepth,
    nRxBuffer = nRxBuffer,
    nRxBufferDepth = nRxBufferDepth
  )

  def apply(
    pGen: GenParams,

    nDataByte: Int,

    pAbs: EthMacAbs
  ): EthMacConfig = new EthMacConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    nMMapOffset = pAbs.nMMapOffset,

    hasFormat = pAbs.hasFormat,
    nTxFlowDepth = pAbs.nTxFlowDepth,
    nTxBuffer = pAbs.nTxBuffer,
    nTxBufferDepth = pAbs.nTxBufferDepth,
    nRxFlowDepth = pAbs.nRxFlowDepth,
    nRxBuffer = pAbs.nRxBuffer,
    nRxBufferDepth = pAbs.nRxBufferDepth
  )

  def Default: EthMacParams = EthMacConfig()
}