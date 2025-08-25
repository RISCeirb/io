/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-22 08:29:59 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.d32

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


// ******************************
//           PARAMETERS
// ******************************
trait D32Params extends PeriphParams {
  def pGen: GenParams

  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
  def nMMapDataByte: Int

  def nDataByte: Int = nMMapDataByte

  def nBufferDepth: Int
}

// ******************************
//             CONFIG
// ******************************
case class D32Config (
  pGen: GenParams,

  nMMapOffset: String,
  nMMapDataByte: Int,

  nBufferDepth: Int
) extends D32Params

case class D32Abs (  
  nMMapOffset: String,
  
  nBufferDepth: Int
) extends PeriphAbs {
  def name: String = "D32"
}

// ******************************
//             OBJECT
// ******************************
object D32Config {
  def apply(
    pGen: GenParams = GenConfig.V0,

    nMMapOffset: String = "h00000000",
    nMMapDataByte: Int = 4,

    nBufferDepth: Int = 8
  ): D32Config = new D32Config(
    pGen = pGen,

    nMMapOffset = nMMapOffset,
    nMMapDataByte = nMMapDataByte,

    nBufferDepth = nBufferDepth
  )

  def apply(
    pGen: GenParams,

    nMMapDataByte: Int,
    
    pAbs: D32Abs
  ): D32Config = new D32Config(
    pGen = pGen,

    nMMapOffset = pAbs.nMMapOffset,
    nMMapDataByte = nMMapDataByte,

    nBufferDepth = pAbs.nBufferDepth
  )

  def Default: D32Params = D32Config()
}
