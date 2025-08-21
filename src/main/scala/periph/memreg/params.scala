/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-19 04:36:16 pm                                       *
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

  def nDataByte: Int

  def nReg: Int
  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
}

// ******************************
//             CONFIG
// ******************************
case class MemRegConfig (
  pGen: GenParams,

  nDataByte: Int,

  nMMapOffset: String,
  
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
    pGen: GenParams = new GenConfig(
      isSim = true,

      nHart = 1
    ),

    nDataByte: Int = 4,

    nMMapOffset: String = "h00000000",

    nReg: Int = 4
  ): MemRegConfig = new MemRegConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    nMMapOffset = nMMapOffset,

    nReg = nReg
  )

  def apply(
    pGen: GenParams,

    nDataByte: Int,

    pAbs: MemRegAbs
  ): MemRegConfig = new MemRegConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    nMMapOffset = pAbs.nMMapOffset,

    nReg = pAbs.nReg
  )

  def Default: MemRegParams = MemRegConfig()
}
