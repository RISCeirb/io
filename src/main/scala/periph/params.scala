/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-14 04:20:38 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._


// ******************************
//           PARAMETERS
// ******************************
trait PeriphParams extends GenParams {
  def name: String = ""
  def isSim: Boolean

  def nHart: Int
  def nDataByte: Int
  def nDataBit: Int = nDataByte * 8

  def useHw: Boolean
  def usePlow: Boolean
  def hasPlow: String
  def isPlowRnd: Boolean

  def useMMap: Boolean
  def nMMapOffset: String
  def nMMapByte: Int
  def nMMapAddrBit: Int = log2Ceil(nMMapByte)
}

// ******************************
//             CONFIG
// ******************************
trait PeriphAbs {
  def name: String
  
  def nMMapOffset: String
}
