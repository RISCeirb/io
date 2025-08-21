/*
 * File: params.scala                                                          *
 * Created Date: 2023-04-23 04:19:45 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-19 04:54:44 pm                                       *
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

  def useMMap: Boolean = true
  def nMMapOffset: String = ""
  def nMMapByte: Int = ADDR.RANGE

  def useReqReg: Boolean
  def nMilkDataByte: Int
  def nMilkDepth: Int
  def nBufferDepth: Int

  def nDataByte: Int = nMilkDataByte

  def pMilk: MilkParams = new MilkConfig(
    pGen = pGen,

    nAddrBit = nAddrBit,
    readOnly = false,
    useAmo = false,
    nDataByte = nMilkDataByte
  )
}

// ******************************
//             CONFIG
// ******************************
case class DmaConfig (
  pGen: GenParams,

  nAddrBit: Int,
  nAddrBase: String,
  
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
    pGen: GenParams = new GenConfig(
      isSim = true,
      
      nHart = 1
    ),

    nAddrBit: Int = 32,
    nAddrBase: String = "h1f000000",

    useReqReg: Boolean = true,
    nMilkDataByte: Int = 8,
    nMilkDepth: Int = 4,
    nBufferDepth: Int = 8
  ): DmaConfig = new DmaConfig(
    pGen = pGen,

    nAddrBit = nAddrBit,
    nAddrBase = nAddrBase,

    useReqReg = useReqReg,
    nMilkDataByte = nMilkDataByte,
    nMilkDepth = nMilkDepth,
    nBufferDepth = nBufferDepth
  )

  def apply(
    pGen: GenParams,
    
    nAddrBit: Int,

    pAbs: DmaAbs
  ): DmaConfig = new DmaConfig(
    pGen = pGen,

    nAddrBit = nAddrBit,
    nAddrBase = pAbs.nAddrBase,

    useReqReg = pAbs.useReqReg,
    nMilkDataByte = pAbs.nMilkDataByte,
    nMilkDepth = pAbs.nMilkDepth,
    nBufferDepth = pAbs.nBufferDepth
  )

  def Default: DmaParams= DmaConfig()
}
