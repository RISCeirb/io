/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-14 09:43:04 pm                                       *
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

import herd.io.periph._


// ******************************
//           PARAMETERS
// ******************************
trait Gpio32Params extends PeriphParams {
  def isSim: Boolean

  def nHart: Int = 1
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
case class Gpio32Config (
  isSim: Boolean,

  nDataByte: Int,

  nMMapOffset: String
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
    isSim: Boolean = true,

    nDataByte: Int = 4,

    nMMapOffset: String = "h00000000"
  ): Gpio32Config = new Gpio32Config(
    isSim = isSim,

    nDataByte = nDataByte,

    nMMapOffset = nMMapOffset
  )  

  def apply(
    isSim: Boolean,

    nDataByte: Int,

    pAbs: Gpio32Abs
  ): Gpio32Config = new Gpio32Config(
    isSim = isSim,

    nDataByte = nDataByte,

    nMMapOffset = pAbs.nMMapOffset
  )

  def Default: Gpio32Params = Gpio32Config()
}
