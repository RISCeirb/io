/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-21 10:44:16 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.gpio32

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.io.periph._


// ******************************
//           PARAMETERS
// ******************************
trait Gpio32Params extends PeriphParams {
  def pGen: GenParams
  
  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
  def nMMapDataByte: Int

  def nDataByte: Int = nMMapDataByte
}

// ******************************
//             CONFIG
// ******************************
case class Gpio32Config (
  pGen: GenParams,

  nMMapOffset: String,
  nMMapDataByte: Int
) extends Gpio32Params

case class Gpio32Abs (
  nMMapOffset: String
) extends PeriphAbs {
  def name: String = "Gpio32"
}

// ******************************
//             OBJECT
// ******************************
object Gpio32Config {
  def apply(
    pGen: GenParams = GenConfig.V0,

    nMMapOffset: String = "h00000000",
    nMMapDataByte: Int = 4
  ): Gpio32Config = new Gpio32Config(
    pGen = pGen,

    nMMapOffset = nMMapOffset,
    nMMapDataByte = nMMapDataByte
  )  

  def apply(
    pGen: GenParams,

    nMMapDataByte: Int,

    pAbs: Gpio32Abs
  ): Gpio32Config = new Gpio32Config(
    pGen = pGen,

    nMMapOffset = pAbs.nMMapOffset,
    nMMapDataByte = nMMapDataByte
  )

  def Default: Gpio32Params = Gpio32Config()
}
