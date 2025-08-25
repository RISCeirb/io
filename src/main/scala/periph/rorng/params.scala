/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-21 10:43:38 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.rorng

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


// ******************************
//           PARAMETERS
// ******************************
trait RORngParams extends PeriphParams {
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
case class RORngConfig (
  pGen: GenParams,

  nMMapDataByte: Int,

  nMMapOffset: String
) extends RORngParams

case class RORngAbs (
  nMMapOffset: String
) extends PeriphAbs {
  def name: String = "RORng"
}

// ******************************
//             OBJECT
// ******************************
object RORngConfig {
  def apply(
    pGen: GenParams = GenConfig.V0,

    nMMapOffset: String = "h00000000",
    nMMapDataByte: Int = 4
  ): RORngConfig = new RORngConfig(
    pGen = pGen,

    nMMapOffset = nMMapOffset,
    nMMapDataByte = nMMapDataByte
  )  

  def apply(
    pGen: GenParams,

    nMMapDataByte: Int,

    pAbs: RORngAbs
  ): RORngConfig = new RORngConfig(
    pGen = pGen,

    nMMapOffset = pAbs.nMMapOffset,
    nMMapDataByte = nMMapDataByte
  )

  def Default: RORngParams = RORngConfig()
}