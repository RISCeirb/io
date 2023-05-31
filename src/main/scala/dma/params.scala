/*
 * File: params.scala
 * Created Date: 2023-04-23 04:19:45 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-05-31 01:49:41 pm
 * Modified By: Mathieu Escouteloup
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.dma

import chisel3._
import chisel3.experimental.IO
import chisel3.util._
import scala.math._

import herd.common.gen._
import herd.common.mem.mb4s._


trait DmaParams extends GenParams
                  with Mb4sMemParams {
  
  def pMb4s: Mb4sParams
  def pPort: Array[Mb4sParams]
  
  def debug: Boolean = pMb4s.debug
  def nHart: Int = pMb4s.nHart
  def nAddrBit: Int = pMb4s.nAddrBit
  def nAddrBase: String
  def nDataByte: Int = pMb4s.nDataByte
  def nDataBit: Int = nDataByte * 8
  def nByte: String = "00000100"

  def useField: Boolean = pMb4s.useField
  def nField: Int = pMb4s.nField
  def multiField: Boolean = true
  def nPart: Int = pMb4s.nPart

  def useReqReg: Boolean
  def nSpi: Int
  def nMb4sDepth: Int
  def nBufferDepth: Int
}

case class DmaConfig (
  pMb4s: Mb4sParams,
  pPort: Array[Mb4sParams],

  nAddrBase: String,

  useReqReg: Boolean,
  nSpi: Int,
  nMb4sDepth: Int,
  nBufferDepth: Int
) extends DmaParams
