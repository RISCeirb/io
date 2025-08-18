/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-14 09:43:47 pm                                       *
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
  def isSim: Boolean

  def nHart: Int = 1
  def nDataByte: Int
  
  def useHw: Boolean = false
  def usePlow: Boolean = false
  def hasPlowExec: Boolean = false
  def hasPlowHard: String = ""
  def usePlowRnd: Boolean = false

  def nReg: Int
  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
}

// ******************************
//             CONFIG
// ******************************
case class MemRegConfig (
  isSim: Boolean,
  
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
    isSim: Boolean = true,

    nDataByte: Int = 4,

    nMMapOffset: String = "h00000000",

    nReg: Int = 4
  ): MemRegConfig = new MemRegConfig(
    isSim = isSim,

    nDataByte = nDataByte,

    nMMapOffset = nMMapOffset,

    nReg = nReg
  )

  def apply(
    isSim: Boolean,

    nDataByte: Int,

    pAbs: MemRegAbs
  ): MemRegConfig = new MemRegConfig(
    isSim = isSim,

    nDataByte = nDataByte,

    nMMapOffset = pAbs.nMMapOffset,

    nReg = pAbs.nReg
  )

  def Default: MemRegParams = MemRegConfig()
}
