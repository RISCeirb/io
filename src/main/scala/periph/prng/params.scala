/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-21 10:43:56 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.prng

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


// ******************************
//           PARAMETERS
// ******************************
trait PRngParams extends PeriphParams {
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
case class PRngConfig (
  pGen: GenParams,

  nMMapOffset: String,
  nMMapDataByte: Int
) extends PRngParams

case class PRngAbs (
  nMMapOffset: String
) extends PeriphAbs {
  def name: String = "PRng"
}

// ******************************
//             OBJECT
// ******************************
object PRngConfig {
  def apply(
    pGen: GenParams = GenConfig.V0,

    nMMapOffset: String = "h00000000",
    nMMapDataByte: Int = 4
  ): PRngConfig = new PRngConfig(
    pGen = pGen,

    nMMapOffset = nMMapOffset,
    nMMapDataByte = nMMapDataByte
  )

  def apply(
    pGen: GenParams,
    
    nMMapDataByte: Int,

    pAbs: PRngAbs
  ): PRngConfig = new PRngConfig(
    pGen = pGen,

    nMMapOffset = pAbs.nMMapOffset,
    nMMapDataByte = nMMapDataByte
  )

  def Default: PRngParams = PRngConfig()
}
