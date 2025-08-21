/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-19 04:38:48 pm                                       *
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

  def nDataByte: Int

  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
}

// ******************************
//             CONFIG
// ******************************
case class RORngConfig (
  pGen: GenParams,

  nDataByte: Int,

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
    pGen: GenParams = new GenConfig(
      isSim = true,

      nHart = 1
    ),

    nDataByte: Int = 4,

    nMMapOffset: String = "h00000000"
  ): RORngConfig = new RORngConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    nMMapOffset = nMMapOffset
  )  

  def apply(
    pGen: GenParams,

    nDataByte: Int,

    pAbs: RORngAbs
  ): RORngConfig = new RORngConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    nMMapOffset = pAbs.nMMapOffset
  )

  def Default: RORngParams = RORngConfig()
}