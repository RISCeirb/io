/*
 * File: params.scala                                                          *
 * Created Date: 2023-04-23 04:19:45 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-22 08:32:21 am                                       *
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

  def pGen: GenParams
  
  def nAddrBit: Int
  def nAddrBase: String
  def hasData: String = "RW"
  def nByte: String = "h" + ADDR.RANGE.toHexString
  def nDataByte: Int

  def useMMap: Boolean = true
  def nMMapOffset: String = ""
  def nMMapByte: Int = ADDR.RANGE

  def useReqReg: Boolean
  def nReqDepth: Int
  def nAckDepth: Int
  def nMilkDepth: Int

  def pRMilk: MilkParams = new MilkConfig(
    pGen = pGen,

    nAddrBit = nAddrBit,
    readOnly = true,
    useAmo = false,
    nDataByte = nDataByte
  )

  def pWMilk: MilkParams = new MilkConfig(
    pGen = pGen,

    nAddrBit = nAddrBit,
    readOnly = false,
    useAmo = false,
    nDataByte = nDataByte
  )
}

// ******************************
//             CONFIG
// ******************************
case class DmaConfig (
  pGen: GenParams,

  nAddrBit: Int,
  nAddrBase: String,
  nDataByte: Int,
  
  useReqReg: Boolean,
  nReqDepth: Int,
  nAckDepth: Int,
  nMilkDepth: Int
) extends DmaParams

case class DmaAbs (
  nAddrBase: String,
  nDataByte: Int,

  useReqReg: Boolean,
  nReqDepth: Int,
  nAckDepth: Int,
  nMilkDepth: Int
)

// ******************************
//             OBJECT
// ******************************
object DmaConfig {
  def apply(
    pGen: GenParams = GenConfig.V0,

    nAddrBit: Int = 32,
    nAddrBase: String = "h1f000000",
    nDataByte: Int = 8,

    useReqReg: Boolean = true,
    nReqDepth: Int = 8,
    nAckDepth: Int = 8,
    nMilkDepth: Int = 4
  ): DmaConfig = new DmaConfig(
    pGen = pGen,

    nAddrBit = nAddrBit,
    nAddrBase = nAddrBase,
    nDataByte = nDataByte,

    useReqReg = useReqReg,
    nReqDepth = nReqDepth,
    nAckDepth = nAckDepth,
    nMilkDepth = nMilkDepth
  )

  def apply(
    pGen: GenParams,
    
    nAddrBit: Int,

    pAbs: DmaAbs
  ): DmaConfig = new DmaConfig(
    pGen = pGen,

    nAddrBit = nAddrBit,
    nAddrBase = pAbs.nAddrBase,
    nDataByte = pAbs.nDataByte,

    useReqReg = pAbs.useReqReg,
    nReqDepth = pAbs.nReqDepth,
    nAckDepth = pAbs.nAckDepth,
    nMilkDepth = pAbs.nMilkDepth
  )

  def Default: DmaParams= DmaConfig()
}
