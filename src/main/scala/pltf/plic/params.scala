/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-22 08:23:48 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.pltf.plic

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._

// ******************************
//           PARAMETERS
// ******************************
trait PlicParams extends PeriphParams {
  def pGen: GenParams

  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
  def nMMapDataByte: Int

  def nDataByte: Int = nMMapDataByte
  
  def nContext: Int
  def nContext32b: Int = ((nContext + 32 - 1) / 32).toInt
  def nSource: Int
  def nSource32b: Int = ((nSource + 32 - 1) / 32).toInt
  def nPrio: Int
}

// ******************************
//             CONFIG
// ******************************
case class PlicConfig (
  pGen: GenParams,

  nMMapOffset: String,
  nMMapDataByte: Int,

  nContext: Int,
  nSource: Int,
  nPrio: Int
) extends PlicParams

case class PlicAbs (
  nMMapOffset: String,

  nPrio: Int
) extends PeriphAbs {
  def name: String = "PLIC"
}

// ******************************
//             OBJECT
// ******************************
object PlicConfig {
  def apply(
    pGen: GenParams = GenConfig.V0,

    nMMapOffset: String = "h00000000",
    nMMapDataByte: Int = 4,

    nContext: Int = 2,
    nSource: Int = 32,
    nPrio: Int = 16
  ): PlicConfig = new PlicConfig(
    pGen = pGen,

    nMMapOffset = nMMapOffset,
    nMMapDataByte = nMMapDataByte,

    nContext = nContext,
    nSource = nSource,
    nPrio = nPrio
  )

  def apply(
    pGen: GenParams,

    nMMapDataByte: Int,

    nContext: Int,
    nSource: Int,

    pAbs: PlicAbs
  ): PlicConfig = new PlicConfig(
    pGen = pGen,

    nMMapOffset = pAbs.nMMapOffset,
    nMMapDataByte = nMMapDataByte,

    nContext = nContext,
    nSource = nSource,
    nPrio = pAbs.nPrio
  )

  def Default: PlicParams = PlicConfig()
}