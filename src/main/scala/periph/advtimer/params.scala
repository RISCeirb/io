/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-21 10:44:37 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.advtimer

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


// ******************************
//           PARAMETERS
// ******************************
trait AdvTimerParams extends PeriphParams {
  def pGen: GenParams
  
  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
  def nMMapDataByte: Int
  def nIrqMap: Int

  def nDataByte: Int = nMMapDataByte
}

// ******************************
//             CONFIG
// ******************************
case class AdvTimerConfig (
  pGen: GenParams,

  nMMapOffset: String,
  nMMapDataByte: Int,
  nIrqMap: Int
) extends AdvTimerParams

case class AdvTimerAbs (
  nMMapOffset: String,
  nIrqMap: Int
) extends PeriphAbs {
  def name: String = "AdvTimer"
}

// ******************************
//             OBJECT
// ******************************
object AdvTimerConfig {
  def apply(
    pGen: GenParams = GenConfig.V0,

    nMMapOffset: String = "h00000000",
    nMMapDataByte: Int = 4,
    nIrqMap: Int = 0
  ): AdvTimerConfig = new AdvTimerConfig(
    pGen = pGen,

    nMMapOffset = nMMapOffset,
    nMMapDataByte = nMMapDataByte,
    nIrqMap = nIrqMap
  )

  def apply(
    pGen: GenParams,

    nMMapDataByte: Int,

    pAbs: AdvTimerAbs
  ): AdvTimerConfig = new AdvTimerConfig(
    pGen = pGen,

    nMMapOffset = pAbs.nMMapOffset,
    nMMapDataByte = nMMapDataByte,
    nIrqMap = pAbs.nIrqMap
  )

  def Default: AdvTimerParams = AdvTimerConfig()
}