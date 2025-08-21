/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-19 04:35:42 pm                                       *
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
  def pGen: GenParams
  
  def nDataByte: Int
  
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
  pGen: GenParams,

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
    pGen: GenParams = new GenConfig(
      isSim = true,

      nHart = 1
    ),

    nDataByte: Int = 4,

    useMMap: Boolean = true,
    nMMapOffset: String = "0x00000000",

    nBufferDepth: Int = 8,
    nChannel: Int = 2
  ): I2cConfig = new I2cConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    useMMap = useMMap,
    nMMapOffset = nMMapOffset,

    nBufferDepth = nBufferDepth,
    nChannel = nChannel
  )

  def apply(
    pGen: GenParams,

    nDataByte: Int,

    useMMap: Boolean,

    pAbs: I2cAbs
  ): I2cConfig = new I2cConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    useMMap = useMMap,
    nMMapOffset = pAbs.nMMapOffset,

    nBufferDepth = pAbs.nBufferDepth,
    nChannel = pAbs.nChannel
  )

  def Default: I2cParams = I2cConfig()
}