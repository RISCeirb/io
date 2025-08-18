/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 01:16:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-14 09:42:57 pm                                       *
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
  def isSim: Boolean

  def nHart: Int = 1
  def nDataByte: Int
  
  def useHw: Boolean = false
  def usePlow: Boolean = false
  def hasPlowExec: Boolean = false
  def hasPlowHard: String = ""
  def usePlowRnd: Boolean = false
  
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
  isSim: Boolean,
  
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
    isSim: Boolean = true,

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
    isSim = isSim,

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
    isSim: Boolean,

    nDataByte: Int,

    pAbs: EthMacAbs
  ): EthMacConfig = new EthMacConfig(
    isSim = isSim,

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