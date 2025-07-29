/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-07-28 02:09:17 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.timer

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


// ******************************
//           PARAMETERS
// ******************************
trait TimerParams extends PeriphParams {
  def isSim: Boolean

  def nHart: Int = 1
  def nDataByte: Int
  
  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE

  def nIrqBusBit: Int 
}

// ******************************
//             CONFIG
// ******************************
case class TimerConfig (
  isSim: Boolean,
  
  nDataByte: Int,

  nMMapOffset: String,

  nIrqBusBit: Int
) extends TimerParams

case class TimerAbs (
  nMMapOffset: String,

  nIrqBusBit: Int
) extends PeriphAbs {
  def name: String = "Timer"
}

// ******************************
//             OBJECT
// ******************************
object TimerConfig {
  def apply(
    isSim: Boolean = true,

    nDataByte: Int = 4,

    nMMapOffset: String = "h00000000",

    nIrqBusBit: Int = 0
  ): TimerConfig = new TimerConfig(
    isSim = isSim,

    nDataByte = nDataByte,

    nMMapOffset = nMMapOffset,

    nIrqBusBit = nIrqBusBit
  )

  def apply(
    isSim: Boolean,

    nDataByte: Int,

    pAbs: TimerAbs
  ): TimerConfig = new TimerConfig(
    isSim = isSim,

    nDataByte = nDataByte,

    nMMapOffset = pAbs.nMMapOffset,

    nIrqBusBit = pAbs.nIrqBusBit
  )

  def Default: TimerParams = TimerConfig()
}