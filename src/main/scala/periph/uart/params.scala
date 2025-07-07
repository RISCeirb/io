/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-02-15 11:31:32 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 - 2025 HerdWare                                          *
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

case class UartList (
  name: String = "Uart",

  nMMapOffset: String,

  nBufferDepth: Int
) extends PeriphList

// ******************************
//             OBJECT
// ******************************
object UartConfig {
  def apply(
    isSim: Boolean = true,

    nDataByte: Int = 4,

    useMMap: Boolean = true,
    nMMapOffset: String = "h00001000",

    nBufferDepth: Int = 6
  ): UartConfig = new UartConfig(
    isSim,

    nDataByte,

    useMMap,
    nMMapOffset,

    nBufferDepth
  )

  def apply(
    isSim: Boolean,

    nDataByte: Int,

    useMMap: Boolean,
    
    pList: UartList
  ): UartConfig = new UartConfig(
    isSim,

    nDataByte,

    useMMap,
    pList.nMMapOffset,

    pList.nBufferDepth
  )

  def Base: UartParams = UartConfig()
}