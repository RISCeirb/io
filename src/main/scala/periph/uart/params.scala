/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-07-20 10:36:53 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.uart

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._

// ******************************
//           PARAMETERS
// ******************************
trait UartParams extends PeriphParams {
  def isSim: Boolean

  def nHart: Int = 1
  def nDataByte: Int

  def useMMap: Boolean
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
  
  def nBufferDepth: Int
  def nFilter: Int = 0
}

// ******************************
//             CONFIG
// ******************************
case class UartConfig (
  isSim: Boolean,
  
  nDataByte: Int,
  
  useMMap: Boolean,
  nMMapOffset: String,

  nBufferDepth: Int
) extends UartParams

case class UartAbs (
  nMMapOffset: String,

  nBufferDepth: Int
) extends PeriphAbs {
  def name: String = "Uart"
}

// ******************************
//             OBJECT
// ******************************
object UartConfig {
  def apply(
    isSim: Boolean = true,

    nDataByte: Int = 4,

    useMMap: Boolean = true,
    nMMapOffset: String = "h00000000",

    nBufferDepth: Int = 6
  ): UartConfig = new UartConfig(
    isSim = isSim,

    nDataByte = nDataByte,

    useMMap = useMMap,
    nMMapOffset = nMMapOffset,

    nBufferDepth = nBufferDepth
  )

  def apply(
    isSim: Boolean,

    nDataByte: Int,

    useMMap: Boolean,
    
    pAbs: UartAbs
  ): UartConfig = new UartConfig(
    isSim = isSim,

    nDataByte = nDataByte,

    useMMap = useMMap,
    nMMapOffset = pAbs.nMMapOffset,

    nBufferDepth = pAbs.nBufferDepth
  )

  def Default: UartParams = UartConfig()
}