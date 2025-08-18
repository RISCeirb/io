/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-14 09:44:36 pm                                       *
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

import herd.io.periph._

// ******************************
//           PARAMETERS
// ******************************
trait PlicParams extends PeriphParams {  
  def isSim: Boolean

  def nHart: Int
  def nDataByte: Int
  
  def useHw: Boolean = false
  def usePlow: Boolean = false
  def hasPlowExec: Boolean = false
  def hasPlowHard: String = ""
  def usePlowRnd: Boolean = false

  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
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
  isSim: Boolean,

  nHart: Int,
  nDataByte: Int,

  nMMapOffset: String,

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
    isSim: Boolean = true,

    nHart: Int = 1,
    nDataByte: Int = 4,

    nMMapOffset: String = "h00000000",

    nContext: Int = 2,
    nSource: Int = 32,
    nPrio: Int = 16
  ): PlicConfig = new PlicConfig(
    isSim = isSim,

    nHart = nHart,
    nDataByte = nDataByte,

    nMMapOffset = nMMapOffset,

    nContext = nContext,
    nSource = nSource,
    nPrio = nPrio
  )

  def apply(
    isSim: Boolean,

    nHart: Int,
    nDataByte: Int,

    nContext: Int,
    nSource: Int,

    pAbs: PlicAbs
  ): PlicConfig = new PlicConfig(
    isSim = isSim,

    nHart = nHart,
    nDataByte = nDataByte,

    nMMapOffset = pAbs.nMMapOffset,

    nContext = nContext,
    nSource = nSource,
    nPrio = pAbs.nPrio
  )

  def Default: PlicParams = PlicConfig()
}