/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-22 08:28:11 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.memreg

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


// ******************************
//           PARAMETERS
// ******************************
trait MemRegParams extends PeriphParams {
  def pGen: GenParams

  def nReg: Int
  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
  def nMMapDataByte: Int

  def nDataByte: Int = nMMapDataByte
}

// ******************************
//             CONFIG
// ******************************
case class MemRegConfig (
  pGen: GenParams,

  nMMapOffset: String,
  nMMapDataByte: Int,
  
  nReg: Int
) extends MemRegParams

case class MemRegAbs (
  nMMapOffset: String,

  nReg: Int
) extends PeriphAbs {
  def name: String = "MemReg"
}

// ******************************
//             OBJECT
// ******************************
object MemRegConfig {
  def apply(
    pGen: GenParams = GenConfig.V0,

    nMMapOffset: String = "h00000000",
    nMMapDataByte: Int = 4,

    nReg: Int = 4
  ): MemRegConfig = new MemRegConfig(
    pGen = pGen,

    nMMapOffset = nMMapOffset,
    nMMapDataByte = nMMapDataByte,

    nReg = nReg
  )

  def apply(
    pGen: GenParams,

    nMMapDataByte: Int,

    pAbs: MemRegAbs
  ): MemRegConfig = new MemRegConfig(
    pGen = pGen,

    nMMapOffset = pAbs.nMMapOffset,
    nMMapDataByte = nMMapDataByte,

    nReg = pAbs.nReg
  )

  def Default: MemRegParams = MemRegConfig()
}
