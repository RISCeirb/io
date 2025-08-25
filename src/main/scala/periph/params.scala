/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-21 10:03:39 am                                       *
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
trait PeriphParams extends GenStemParams {
  def name: String = ""

  def pGen: GenParams
  
  def nDataByte: Int
  def nDataBit: Int = nDataByte * 8

  def useMMap: Boolean
  def nMMapOffset: String
  def nMMapByte: Int
  def nMMapAddrBit: Int = log2Ceil(nMMapByte)
  def nMMapDataByte: Int
  def nMMapDataBit: Int = nMMapDataByte * 8
}

// ******************************
//             CONFIG
// ******************************
trait PeriphAbs {
  def name: String
  
  def nMMapOffset: String
}
