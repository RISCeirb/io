/*
 * File: params.scala                                                          *
 * Created Date: 2023-04-23 04:19:45 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-14 09:42:34 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.dma

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._
import herd.common.mem.milk._
import herd.io.periph._


// ******************************
//           PARAMETERS
// ******************************
trait DmaParams extends PeriphParams
                  with MilkMemParams {

  def pPort: Array[MilkParams] = Array()
  
  def isSim: Boolean
  
  def nHart: Int = 1
  def nAddrBit: Int
  def nAddrBase: String
  def hasData: String = "RW"
  def nByte: String = "h" + ADDR.RANGE.toHexString

  def useHw: Boolean
  def usePlow: Boolean
  def hasPlowExec: Boolean
  def hasPlowHard: String
  def usePlowRnd: Boolean

  def useMMap: Boolean = true
  def nMMapOffset: String = ""
  def nMMapByte: Int = ADDR.RANGE

  def useReqReg: Boolean
  def nMilkDataByte: Int
  def nMilkDepth: Int
  def nBufferDepth: Int

  def nDataByte: Int = nMilkDataByte

  def pMilk: MilkParams = new MilkConfig(
    isSim = isSim,

    readOnly = false,
    nHart = nHart,
    nAddrBit = nAddrBit,
    useAmo = false,
    nDataByte = nMilkDataByte,

    useHw = useHw,
    usePlow = usePlow,
    hasPlowExec = hasPlowExec,
    hasPlowHard = hasPlowHard,
    usePlowRnd = usePlowRnd
  )
}

// ******************************
//             CONFIG
// ******************************
case class DmaConfig (
  isSim: Boolean,

  nAddrBit: Int,
  nAddrBase: String,

  useHw: Boolean,
  usePlow: Boolean,
  hasPlowExec: Boolean,
  hasPlowHard: String,
  usePlowRnd: Boolean,

  useReqReg: Boolean,
  nMilkDataByte: Int,
  nMilkDepth: Int,
  nBufferDepth: Int
) extends DmaParams

case class DmaAbs (
  nAddrBase: String,

  useReqReg: Boolean,
  nMilkDataByte: Int,
  nMilkDepth: Int,
  nBufferDepth: Int
)

// ******************************
//             OBJECT
// ******************************
object DmaConfig {
  def apply(
    isSim: Boolean = true,

    nAddrBit: Int = 32,
    nAddrBase: String = "h1f000000",

    useHw: Boolean = false,
    usePlow: Boolean = false,
    hasPlowExec: Boolean = false,
    hasPlowHard: String = "",
    usePlowRnd: Boolean = false,

    useReqReg: Boolean = true,
    nMilkDataByte: Int = 8,
    nMilkDepth: Int = 4,
    nBufferDepth: Int = 8
  ): DmaConfig = new DmaConfig(
    isSim = isSim,

    nAddrBit = nAddrBit,
    nAddrBase = nAddrBase,

    useHw = useHw,
    usePlow = usePlow,
    hasPlowExec = hasPlowExec,
    hasPlowHard = hasPlowHard,
    usePlowRnd = usePlowRnd,

    useReqReg = useReqReg,
    nMilkDataByte = nMilkDataByte,
    nMilkDepth = nMilkDepth,
    nBufferDepth = nBufferDepth
  )

  def apply(
    isSim: Boolean,

    nAddrBit: Int,

    useHw: Boolean,
    usePlow: Boolean,
    hasPlowExec: Boolean,
    hasPlowHard: String,
    usePlowRnd: Boolean,

    pAbs: DmaAbs
  ): DmaConfig = new DmaConfig(
    isSim = isSim,

    nAddrBit = nAddrBit,
    nAddrBase = pAbs.nAddrBase,

    useHw = useHw,
    usePlow = usePlow,
    hasPlowExec = hasPlowExec,
    hasPlowHard = hasPlowHard,
    usePlowRnd = usePlowRnd,

    useReqReg = pAbs.useReqReg,
    nMilkDataByte = pAbs.nMilkDataByte,
    nMilkDepth = pAbs.nMilkDepth,
    nBufferDepth = pAbs.nBufferDepth
  )

  def Default: DmaParams= DmaConfig()
}
