/*
 * File: params.scala                                                          *
 * Created Date: 2023-04-23 04:19:45 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-04-23 05:44:08 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.dma

import chisel3._
import chisel3.experimental.IO
import chisel3.util._

import herd.common.gen._
import herd.common.mem.mb4s._


trait DmaParams extends GenParams {
  def debug: Boolean
  def nHart: Int
  def nAddrBit: Int
  def nDataByte: Int
  def nDataBit: Int = nDataByte * 8

  def useField: Boolean
  def nField: Int
  def multiField: Boolean = false
  def nPart: Int
  
  def useRegMem: Boolean
  def useSpiFlash: Boolean
  def nMb4sDepth: Int
  def nBufferDepth: Int

  def pPort: Mb4sParams = new Mb4sConfig (
    debug = debug,
    readOnly = false,
    nHart = nHart,
    nAddrBit = nAddrBit,
    useAmo = false,
    nDataByte = nDataByte,
    
    useField = useField,
    nField = nField,
    multiField = multiField
  )
}

case class DmaConfig (
  debug: Boolean,
  nHart: Int,
  nAddrBit: Int,
  nDataByte: Int,

  useField: Boolean,
  nField: Int,
  nPart: Int,

  useRegMem: Boolean,
  useSpiFlash: Boolean,
  nMb4sDepth: Int,
  nBufferDepth: Int
) extends DmaParams
