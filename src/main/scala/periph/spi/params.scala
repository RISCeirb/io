/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-14 09:44:14 pm                                       *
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

  def nSlave: Int 
  def nBufferDepth: Int
}

// ******************************
//             CONFIG
// ******************************
case class SpiConfig (
  isSim: Boolean,
  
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
    isSim: Boolean = true,

    nDataByte: Int = 4,

    useMMap: Boolean = true,
    nMMapOffset: String = "h00000000",

    nSlave: Int = 1,
    nBufferDepth: Int = 8
  ): SpiConfig = new SpiConfig(
    isSim = isSim,

    nDataByte = nDataByte,

    useMMap = useMMap,
    nMMapOffset = nMMapOffset,

    nSlave = nSlave,
    nBufferDepth = nBufferDepth
  )

  def apply(
    isSim: Boolean,

    nDataByte: Int,

    useMMap: Boolean,

    pAbs: SpiAbs
  ): SpiConfig = new SpiConfig(
    isSim = isSim,

    nDataByte = nDataByte,

    useMMap = useMMap,
    nMMapOffset = pAbs.nMMapOffset,

    nSlave = pAbs.nSlave,
    nBufferDepth = pAbs.nBufferDepth
  )

  def Default: SpiParams = SpiConfig()
}
