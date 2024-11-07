/*
 * File: params.scala                                                          *
 * Created Date: 2023-09-11 04:40:51 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2024-11-07 11:54:54 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2024 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.display

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._
import herd.common.mem.milk._
import herd.io.periph._
import herd.io.display.vdma._
import herd.io.display.vga._


trait DisplayParams extends PeriphParams
                  with MilkMemParams {
  def pMilk: MilkParams
  def pPort: Array[MilkParams]

  def isSim: Boolean = pMilk.isSim

  def nHart: Int = 1
  def nAddrBit: Int = pMilk.nAddrBit
  def nAddrBase: String
  def nByte: String = "h00000100"
  def nDataByte: Int = pMilk.nDataByte
  def readOnly: Boolean = pMilk.readOnly

  def useHw: Boolean
  def hasPlow: String = "NO"

  def useMMap: Boolean = true
  def nMMapByte: Int = ADDR.RANGE
  def useReqReg: Boolean

  def nVdmaMemFifoDepth: Int
  def hasVgaRes: Array[String]
  def nVgaBufferDepth: Int
  def nVgaBufferSync: Int
  def nPxMax: Int = {
    if (hasVgaRes.contains("1920x1080p 60Hz")) {
      return 2073600
    } else if (hasVgaRes.contains("1280x720p 60Hz")) {
      return 921600
    } else if (hasVgaRes.contains("800x600p 60Hz")) {
      return 480000
    } else {
      return 307200
    }
  }

  def pVdma: VdmaParams = new VdmaConfig(
    pMilk,

    nMemFifoDepth = nVdmaMemFifoDepth,
    nPxMax = nPxMax
  )

  def pVga: VgaParams = new VgaConfig(
    isSim = isSim,

    hasRes = hasVgaRes,
    nInPx = pVdma.nPxDataCeil,
    nBufferDepth = nVgaBufferDepth,
    nBufferSync = nVgaBufferSync
  )
}

case class DisplayConfig (
  pMilk: MilkParams, 
  pPort: Array[MilkParams],

  nAddrBase: String,

  useHw: Boolean,
  
  useReqReg: Boolean,
  nVdmaMemFifoDepth: Int,
  hasVgaRes: Array[String],
  nVgaBufferDepth: Int,
  nVgaBufferSync: Int
) extends DisplayParams