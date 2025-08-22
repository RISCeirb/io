/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-21 10:37:02 am                                       *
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
  
  def nDataByte: Int

  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
}

// ******************************
//             CONFIG
// ******************************
case class PRngConfig (
  pGen: GenParams,

  nDataByte: Int,

  nMMapOffset: String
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
    pGen: GenParams = GenConfig.Default,

    nDataByte: Int = 4,

    nMMapOffset: String = "h00000000"
  ): PRngConfig = new PRngConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    nMMapOffset = nMMapOffset
  )

  def apply(
    pGen: GenParams,
    
    nDataByte: Int,

    pAbs: PRngAbs
  ): PRngConfig = new PRngConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    nMMapOffset = pAbs.nMMapOffset
  )

  def Default: PRngParams = PRngConfig()
}
