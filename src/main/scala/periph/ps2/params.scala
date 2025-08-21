/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-19 04:37:50 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.ps2

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._

// ******************************
//           PARAMETERS
// ******************************
trait Ps2KeyboardParams extends PeriphParams {
  def pGen: GenParams

  def nDataByte: Int
  
  def useMMap: Boolean
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE

  def nBufferDepth: Int
}

// ******************************
//             CONFIG
// ******************************
case class Ps2KeyboardConfig (
  pGen: GenParams,

  nDataByte: Int,

  useMMap: Boolean,
  nMMapOffset: String,

  nBufferDepth: Int
) extends Ps2KeyboardParams

case class Ps2KeyboardAbs (
  nMMapOffset: String,
  
  nBufferDepth: Int
) extends PeriphAbs {
  def name: String = "Ps2Keyboard"
}

// ******************************
//             OBJECT
// ******************************
object Ps2KeyboardConfig {
  def apply(
    pGen: GenParams = new GenConfig(
      isSim = true,

      nHart = 1
    ),

    nDataByte: Int = 1,

    useMMap: Boolean = true,
    nMMapOffset: String = "h00000000",

    nBufferDepth: Int = 8
  ): Ps2KeyboardConfig = new Ps2KeyboardConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    useMMap = useMMap,
    nMMapOffset = nMMapOffset,

    nBufferDepth = nBufferDepth
  )

  def apply(
    pGen: GenParams,

    nDataByte: Int,

    useMMap: Boolean,

    pAbs: Ps2KeyboardAbs
  ): Ps2KeyboardConfig = new Ps2KeyboardConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    useMMap = useMMap,
    nMMapOffset = pAbs.nMMapOffset,

    nBufferDepth = pAbs.nBufferDepth
  )

  def Default: Ps2KeyboardParams = Ps2KeyboardConfig()
}
