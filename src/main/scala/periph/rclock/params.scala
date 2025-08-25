/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-22 08:27:35 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.rclock

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


// ******************************
//           PARAMETERS
// ******************************
trait RClockParams extends PeriphParams {
  def pGen: GenParams

  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
  def nMMapDataByte: Int

  def nDataByte: Int = nMMapDataByte
}

// ******************************
//             CONFIG
// ******************************
case class RClockConfig (
  pGen: GenParams,


  nMMapOffset: String,
  nMMapDataByte: Int
) extends RClockParams

case class RClockAbs (
  nMMapOffset: String
) extends PeriphAbs {
  def name: String = "RClock"
}

// ******************************
//             OBJECT
// ******************************
object RClockConfig {
  def apply(
    pGen: GenParams = GenConfig.V0,

    nMMapOffset: String = "h00000000",
    nMMapDataByte: Int = 4
  ): RClockConfig = new RClockConfig(
    pGen = pGen,

    nMMapOffset = nMMapOffset,
    nMMapDataByte = nMMapDataByte
  )
  
  def apply(
    pGen: GenParams,

    nMMapDataByte: Int,

    pAbs: RClockAbs
  ): RClockConfig = new RClockConfig(
    pGen = pGen,

    nMMapOffset = pAbs.nMMapOffset,
    nMMapDataByte = nMMapDataByte
  )

  def Default: RClockParams = RClockConfig()
}
