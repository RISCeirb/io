/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-14 09:43:52 pm                                       *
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
}

// ******************************
//             CONFIG
// ******************************
case class PRngConfig (
  isSim: Boolean,
  
  nHart: Int,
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
    isSim: Boolean = true,

    nHart: Int = 1,
    nDataByte: Int = 4,

    nMMapOffset: String = "h00000000"
  ): PRngConfig = new PRngConfig(
    isSim = isSim,

    nHart = nHart,
    nDataByte = nDataByte,

    nMMapOffset = nMMapOffset
  )

  def apply(
    isSim: Boolean,

    nHart: Int,
    nDataByte: Int,

    pAbs: PRngAbs
  ): PRngConfig = new PRngConfig(
    isSim = isSim,

    nHart = nHart,
    nDataByte = nDataByte,

    nMMapOffset = pAbs.nMMapOffset
  )

  def Default: PRngParams = PRngConfig()
}
