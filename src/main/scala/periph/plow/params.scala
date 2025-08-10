/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-10 09:29:01 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.plow

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


// ******************************
//           PARAMETERS
// ******************************
trait PlowParams extends PeriphParams {
  def isSim: Boolean

  def nHart: Int
  def nDataByte: Int

  def useHw: Boolean = false
  def hasPlow: String

  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
}

// ******************************
//             CONFIG
// ******************************
case class PlowConfig (
  isSim: Boolean,
  
  nHart: Int,
  nDataByte: Int,

  hasPlow: String,

  nMMapOffset: String
) extends PlowParams

case class PlowAbs (
  nMMapOffset: String
) extends PeriphAbs {
  def name: String = "Plow"
}

// ******************************
//             OBJECT
// ******************************
object PlowConfig {
  def apply(
    isSim: Boolean = true,

    nHart: Int = 1,
    nDataByte: Int = 4,

    hasPlow: String = "DUAL",

    nMMapOffset: String = "h00000000"
  ): PlowConfig = new PlowConfig(
    isSim = isSim,

    nHart = nHart,
    nDataByte = nDataByte,

    hasPlow = hasPlow,

    nMMapOffset = nMMapOffset
  )

  def apply(
    isSim: Boolean,

    nHart: Int,
    nDataByte: Int,

    hasPlow: String,

    pAbs: PlowAbs
  ): PlowConfig = new PlowConfig(
    isSim = isSim,

    nHart = nHart,
    nDataByte = nDataByte,

    hasPlow = hasPlow,

    nMMapOffset = pAbs.nMMapOffset
  )

  def Default: PlowParams = PlowConfig()
}
