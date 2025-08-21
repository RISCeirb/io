/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-19 04:39:49 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.spi

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


// ******************************
//           PARAMETERS
// ******************************
trait SpiParams extends PeriphParams {
  def pGen: GenParams

  def nDataByte: Int
  
  def useMMap: Boolean
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE

  def nSlave: Int 
  def nBufferDepth: Int
}

// ******************************
//             CONFIG
// ******************************
case class SpiConfig (
  pGen: GenParams,

  nDataByte: Int,

  useMMap: Boolean,
  nMMapOffset: String,

  nSlave: Int,
  nBufferDepth: Int
) extends SpiParams

case class SpiAbs (
  nMMapOffset: String,
  
  nSlave: Int,
  nBufferDepth: Int
) extends PeriphAbs {
  def name: String = "Spi"
}

// ******************************
//             OBJECT
// ******************************
object SpiConfig {
  def apply(
    pGen: GenParams = new GenConfig(
      isSim = true,

      nHart = 1
    ),

    nDataByte: Int = 4,

    useMMap: Boolean = true,
    nMMapOffset: String = "h00000000",

    nSlave: Int = 1,
    nBufferDepth: Int = 8
  ): SpiConfig = new SpiConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    useMMap = useMMap,
    nMMapOffset = nMMapOffset,

    nSlave = nSlave,
    nBufferDepth = nBufferDepth
  )

  def apply(
    pGen: GenParams,

    nDataByte: Int,

    useMMap: Boolean,

    pAbs: SpiAbs
  ): SpiConfig = new SpiConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    useMMap = useMMap,
    nMMapOffset = pAbs.nMMapOffset,

    nSlave = pAbs.nSlave,
    nBufferDepth = pAbs.nBufferDepth
  )

  def Default: SpiParams = SpiConfig()
}
