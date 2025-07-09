/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-07-08 05:34:37 pm                                       *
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
  def isSim: Boolean

  def nHart: Int = 1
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
  isSim: Boolean,
  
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
    isSim: Boolean = true,

    nDataByte: Int = 4,

    nMMapOffset: String = "h00000000",

    nBufferDepth: Int = 8
  ): D32Config = new D32Config(
    isSim,

    nDataByte,

    nMMapOffset,

    nBufferDepth
  )

  def apply(
    isSim: Boolean,

    nDataByte: Int,
    
    pAbs: D32Abs
  ): D32Config = new D32Config(
    isSim,

    nDataByte,

    pAbs.nMMapOffset,

    pAbs.nBufferDepth
  )

  def Base: D32Params = D32Config()
}
