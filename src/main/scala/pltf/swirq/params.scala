/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-22 08:23:44 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.pltf.swirq

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


// ******************************
//           PARAMETERS
// ******************************
trait SwIrqParams extends PeriphParams {
  def pGen: GenParams

  def nContext: Int
  def nContext32b: Int = ((nContext + 32 - 1) / 32).toInt
  
  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
  def nMMapDataByte: Int

  def nDataByte: Int = nMMapDataByte
}

// ******************************
//             CONFIG
// ******************************
case class SwIrqConfig (
  pGen: GenParams,

  nContext: Int,

  nMMapOffset: String,
  nMMapDataByte: Int
) extends SwIrqParams

case class SwIrqAbs (
  nMMapOffset: String
) extends PeriphAbs {
  def name: String = "SwIrq"
}

// ******************************
//             OBJECT
// ******************************
object SwIrqConfig {
  def apply(
    pGen: GenParams = GenConfig.V0,

    nContext: Int = 2,

    nMMapOffset: String = "h00000000",
    nMMapDataByte: Int = 4
  ): SwIrqConfig = new SwIrqConfig(
    pGen = pGen,

    nContext = nContext,

    nMMapOffset = nMMapOffset,
    nMMapDataByte = nMMapDataByte
  )

  def apply(
    pGen: GenParams,

    nContext: Int,

    nMMapDataByte: Int,

    pAbs: SwIrqAbs
  ): SwIrqConfig = new SwIrqConfig(
    pGen = pGen,

    nContext = nContext,

    nMMapOffset = pAbs.nMMapOffset,    
    nMMapDataByte = nMMapDataByte
  )

  def Default: SwIrqParams = SwIrqConfig()
}