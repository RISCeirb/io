/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-07-05 09:00:36 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.pltf.regmem

import chisel3._
import chisel3.experimental.IO
import chisel3.util._

import herd.common.gen._
import herd.common.mem.mb4s._
import herd.io.pltf.plic._


trait RegMemParams extends Mb4sMemParams 
                  with GenParams
                  with PlicParams {
  def pPort: Array[Mb4sParams]

  def debug: Boolean  
  def nDataByte: Int = pPort(0).nDataByte
  def nDataBit: Int = nDataByte * 8
  def nHart: Int = pPort(0).nHart
  def nHart32b: Int = {
    if (nDataBit >= 64) {
      return (nHart + 64 - 1) / 32
    } else {
      return (nHart + 32 - 1) / 32
    }    
  }
  def nHart64b: Int = (nHart + 64 - 1) / 64
  def nByte: String = "04020000"
  def nAddrBit: Int
  def nAddrBase: String
  def readOnly: Boolean = pPort(0).readOnly

  def useChamp: Boolean = pPort(0).useField
  def nChampTrapLvl: Int
  def useField: Boolean = pPort(0).useField
  def nField: Int = pPort(0).nField
  def multiField: Boolean = pPort(0).multiField
  def nPart: Int = pPort(0).nPart

  def useReqReg: Boolean
  def nPlicContext: Int = {
    if (useChamp) {
      return nHart * nChampTrapLvl
    } else {
      return nHart
    }
  }
  def nPlicPrio: Int
  def nGpio: Int
  def nGpio32b: Int = (nGpio + 32 - 1) / 32
  def useDma: Boolean
  def nUart: Int
  def nPTimer: Int 
  def usePs2Keyboard: Boolean
  def nSpi: Int 
  def nI2c: Int 
  def nEthMac: Int
  def nEthMacRxDepth: Int
  def nEthMacTxDepth: Int
  def nPlicCauseUse: Array[Boolean] = CAUSE.USE(
    useDma = useDma,
    nUart = nUart,
    nPTimer = nPTimer
  )
}

case class RegMemConfig (
  pPort: Array[Mb4sParams],

  debug: Boolean,
  nAddrBit: Int,
  nAddrBase: String,

  nChampTrapLvl: Int,

  useReqReg: Boolean,
  nPlicPrio: Int,
  nGpio: Int,
  useDma: Boolean,
  nUart: Int,
  nPTimer: Int,
  usePs2Keyboard: Boolean,
  nSpi: Int, 
  nI2c: Int,
  nEthMac: Int,
  nEthMacRxDepth: Int,
  nEthMacTxDepth: Int
) extends RegMemParams
