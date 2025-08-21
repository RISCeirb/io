/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-19 04:32:37 pm                                       *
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
  
  def nDataByte: Int
  
  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
  def nIrqMap: Int 
}

// ******************************
//             CONFIG
// ******************************
case class AdvTimerConfig (
  pGen: GenParams,

  nDataByte: Int,

  nMMapOffset: String,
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
    pGen: GenParams = new GenConfig(
      isSim = true,

      nHart = 1
    ),

    nDataByte: Int = 4,

    nMMapOffset: String = "h00000000",
    nIrqMap: Int = 0
  ): AdvTimerConfig = new AdvTimerConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    nMMapOffset = nMMapOffset,
    nIrqMap = nIrqMap
  )

  def apply(
    pGen: GenParams,

    nDataByte: Int,

    pAbs: AdvTimerAbs
  ): AdvTimerConfig = new AdvTimerConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    nMMapOffset = pAbs.nMMapOffset,
    nIrqMap = pAbs.nIrqMap
  )

  def Default: AdvTimerParams = AdvTimerConfig()
}