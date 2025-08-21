/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-19 04:42:16 pm                                       *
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
  def nDataByte: Int

  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
}

// ******************************
//             CONFIG
// ******************************
case class SwIrqConfig (
  pGen: GenParams,

  nContext: Int,
  nDataByte: Int,

  nMMapOffset: String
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
    pGen: GenParams = new GenConfig(
      isSim = true,

      nHart = 1
    ),

    nContext: Int = 2,
    nDataByte: Int = 4,

    nMMapOffset: String = "h00000000"
  ): SwIrqConfig = new SwIrqConfig(
    pGen = pGen,

    nContext = nContext,
    nDataByte = nDataByte,

    nMMapOffset = nMMapOffset
  )

  def apply(
    pGen: GenParams,

    nContext: Int,
    nDataByte: Int,

    pAbs: SwIrqAbs
  ): SwIrqConfig = new SwIrqConfig(
    pGen = pGen,

    nContext = nContext,
    nDataByte = nDataByte,

    nMMapOffset = pAbs.nMMapOffset
  )

  def Default: SwIrqParams = SwIrqConfig()
}