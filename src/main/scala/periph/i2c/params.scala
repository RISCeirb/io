/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-14 09:43:13 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.i2c

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


// ******************************
//           PARAMETERS
// ******************************
trait I2cParams extends PeriphParams {
  def isSim: Boolean

  def nHart: Int = 1
  def nDataByte: Int
  
  def useHw: Boolean = false
  def usePlow: Boolean = false
  def hasPlowExec: Boolean = false
  def hasPlowHard: String = ""
  def usePlowRnd: Boolean = false
  
  def useMMap: Boolean
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
  def nBufferDepth: Int
  def nChannel: Int
}

// ******************************
//             CONFIG
// ******************************
case class I2cConfig (
  isSim: Boolean,
  
  nDataByte: Int,

  useMMap: Boolean,
  nMMapOffset: String,

  nBufferDepth: Int,
  nChannel: Int
) extends I2cParams

case class I2cAbs (
  nMMapOffset: String,
  
  nBufferDepth: Int,
  nChannel: Int
) extends PeriphAbs {
  def name: String = "I2c"
}

// ******************************
//             OBJECT
// ******************************
object I2cConfig {
  def apply(
    isSim: Boolean = true,

    nDataByte: Int = 4,

    useMMap: Boolean = true,
    nMMapOffset: String = "0x00000000",

    nBufferDepth: Int = 8,
    nChannel: Int = 2
  ): I2cConfig = new I2cConfig(
    isSim = isSim,

    nDataByte = nDataByte,

    useMMap = useMMap,
    nMMapOffset = nMMapOffset,

    nBufferDepth = nBufferDepth,
    nChannel = nChannel
  )

  def apply(
    isSim: Boolean,

    nDataByte: Int,

    useMMap: Boolean,

    pAbs: I2cAbs
  ): I2cConfig = new I2cConfig(
    isSim = isSim,

    nDataByte = nDataByte,

    useMMap = useMMap,
    nMMapOffset = pAbs.nMMapOffset,

    nBufferDepth = pAbs.nBufferDepth,
    nChannel = pAbs.nChannel
  )

  def Default: I2cParams = I2cConfig()
}