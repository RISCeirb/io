/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-19 04:40:25 pm                                       *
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
  def pGen: GenParams

  def nDataByte: Int
  
  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
  def nIrqMap: Int 
}

// ******************************
//             CONFIG
// ******************************
case class TimerConfig (
  pGen: GenParams,

  nDataByte: Int,

  nMMapOffset: String,
  nIrqMap: Int
) extends TimerParams

case class TimerAbs (
  nMMapOffset: String,
  nIrqMap: Int
) extends PeriphAbs {
  def name: String = "Timer"
}

// ******************************
//             OBJECT
// ******************************
object TimerConfig {
  def apply(
    pGen: GenParams = new GenConfig(
      isSim = true,

      nHart = 1
    ),

    nDataByte: Int = 4,

    nMMapOffset: String = "h00000000",
    nIrqMap: Int = 0
  ): TimerConfig = new TimerConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    nMMapOffset = nMMapOffset,
    nIrqMap = nIrqMap
  )

  def apply(
    pGen: GenParams,

    nDataByte: Int,

    pAbs: TimerAbs
  ): TimerConfig = new TimerConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    nMMapOffset = pAbs.nMMapOffset,
    nIrqMap = pAbs.nIrqMap
  )

  def Default: TimerParams = TimerConfig()
}