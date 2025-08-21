/*
 * File: params.scala                                                          *
 * Created Date: 2023-09-11 04:40:51 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2025-08-20 08:00:50 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2025 HerdWare                                                 *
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


// ******************************
//           PARAMETERS
// ******************************
trait DisplayParams extends PeriphParams
                  with MilkMemParams {
  def pPort: Array[MilkParams]

  def pGen: GenParams

  def nAddrBit: Int
  def nAddrBase: String
  def hasData: String = "RW"
  def nByte: String = "h" + ADDR.RANGE.toHexString

  def useMMap: Boolean = true
  def nMMapOffset: String = ""
  def nMMapByte: Int = ADDR.RANGE

  def useReqReg: Boolean
  def nMilkDataByte: Int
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

  def nDataByte: Int = nMilkDataByte

  def pMilk: MilkParams = new MilkConfig(
    pGen = pGen,

    nAddrBit = nAddrBit,
    readOnly = true,
    useAmo = false,
    nDataByte = nMilkDataByte
  )

  def pVdma: VdmaParams = new VdmaConfig(
    pMilk,

    nMemFifoDepth = nVdmaMemFifoDepth,
    nPxMax = nPxMax
  )

  def pVga: VgaParams = new VgaConfig(
    pGen = pGen,

    hasRes = hasVgaRes,
    nInPx = pVdma.nPxDataCeil,
    nBufferDepth = nVgaBufferDepth,
    nBufferSync = nVgaBufferSync
  )
}

// ******************************
//             CONFIG
// ******************************
case class DisplayConfig (
  pPort: Array[MilkParams],

  pGen: GenParams,

  nAddrBit: Int,
  nAddrBase: String,
  
  useReqReg: Boolean,
  nMilkDataByte: Int,
  nVdmaMemFifoDepth: Int,
  hasVgaRes: Array[String],
  nVgaBufferDepth: Int,
  nVgaBufferSync: Int
) extends DisplayParams

case class DisplayAbs (
  nAddrBase: String,

  useReqReg: Boolean,
  nMilkDataByte: Int,
  nVdmaMemFifoDepth: Int,
  hasVgaRes: Array[String],
  nVgaBufferDepth: Int,
  nVgaBufferSync: Int
)

// ******************************
//             OBJECT
// ******************************
object DisplayConfig {
  def apply(
    pPort: Array[MilkParams] = Array(new MilkConfig(
      pGen = new GenConfig(
        isSim = true,

        nHart = 1
      ),

      nAddrBit = 32,
      readOnly = false,
      useAmo = false,
      nDataByte = 4
    )),

    pGen: GenParams = new GenConfig(
      isSim = true,

      nHart = 1
    ),

    nAddrBit: Int = 32,
    nAddrBase: String = "h1e000000",

    useReqReg: Boolean = true,
    nMilkDataByte: Int = 16,
    nVdmaMemFifoDepth: Int = 16,
    hasVgaRes: Array[String] = Array(
      "640x480p 60Hz",
      "800x600p 60Hz",
      "1280x720p 60Hz", 
      "1920x1080p 60Hz"
    ),
    nVgaBufferDepth: Int = 8,
    nVgaBufferSync: Int = 2
  ): DisplayConfig = new DisplayConfig(
    pPort = pPort,

    pGen = pGen,

    nAddrBit = nAddrBit,
    nAddrBase = nAddrBase,

    useReqReg = useReqReg,
    nMilkDataByte = nMilkDataByte,
    nVdmaMemFifoDepth = nVdmaMemFifoDepth,
    hasVgaRes = hasVgaRes,
    nVgaBufferDepth = nVgaBufferDepth,
    nVgaBufferSync = nVgaBufferSync
  )

  def apply(
    pPort: Array[MilkParams],

    pGen: GenParams,

    nAddrBit: Int,

    pAbs: DisplayAbs
  ): DisplayConfig = new DisplayConfig(
    pPort = pPort,

    pGen = pGen,

    nAddrBit = nAddrBit,
    nAddrBase = pAbs.nAddrBase,

    useReqReg = pAbs.useReqReg,
    nMilkDataByte = pAbs.nMilkDataByte,
    nVdmaMemFifoDepth = pAbs.nVdmaMemFifoDepth,
    hasVgaRes = pAbs.hasVgaRes,
    nVgaBufferDepth = pAbs.nVgaBufferDepth,
    nVgaBufferSync = pAbs.nVgaBufferSync
  )

  def Default: DisplayParams = DisplayConfig()
}