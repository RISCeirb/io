/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-19 04:33:12 pm                                       *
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

  def nDataByte: Int

  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE

  def nBufferDepth: Int
}

// ******************************
//             CONFIG
// ******************************
case class D32Config (
  pGen: GenParams,

  nDataByte: Int,

  nMMapOffset: String,
  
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
    pGen: GenParams = new GenConfig(
      isSim = true,

      nHart = 1
    ),

    nDataByte: Int = 4,

    nMMapOffset: String = "h00000000",

    nBufferDepth: Int = 8
  ): D32Config = new D32Config(
    pGen = pGen,

    nDataByte = nDataByte,

    nMMapOffset = nMMapOffset,

    nBufferDepth = nBufferDepth
  )

  def apply(
    pGen: GenParams,

    nDataByte: Int,
    
    pAbs: D32Abs
  ): D32Config = new D32Config(
    pGen = pGen,

    nDataByte = nDataByte,

    nMMapOffset = pAbs.nMMapOffset,

    nBufferDepth = pAbs.nBufferDepth
  )

  def Default: D32Params = D32Config()
}
