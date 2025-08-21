/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-19 04:39:18 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.scan7s

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


// ******************************
//           PARAMETERS
// ******************************
trait Scan7sParams extends PeriphParams {
  def pGen: GenParams

  def nDataByte: Int
  
  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
}

// ******************************
//             CONFIG
// ******************************
case class Scan7sConfig (
  pGen: GenParams,

  nDataByte: Int,

  nMMapOffset: String
) extends Scan7sParams

case class Scan7sAbs (
  nMMapOffset: String
) extends PeriphAbs {
  def name: String = "Scan7s"
}

// ******************************
//             OBJECT
// ******************************
object Scan7sConfig {
  def apply(
    pGen: GenParams = new GenConfig(
      isSim = true,

      nHart = 1
    ),

    nDataByte: Int = 4,

    nMMapOffset: String = "0x00000000"
  ): Scan7sConfig = new Scan7sConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    nMMapOffset = nMMapOffset
  )

  def apply(
    pGen: GenParams,

    nDataByte: Int,

    pAbs: Scan7sAbs
  ): Scan7sConfig = new Scan7sConfig(
    pGen = pGen,

    nDataByte = nDataByte,

    nMMapOffset = pAbs.nMMapOffset
  )

  def Default: Scan7sParams = Scan7sConfig()
}
