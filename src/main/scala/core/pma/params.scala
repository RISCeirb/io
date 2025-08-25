/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-22 08:39:33 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.pma

import chisel3._
import chisel3.util._
import Array._

import herd.common.gen._
import herd.io.periph._

// ******************************
//            PMA INIT
// ******************************
// ------------------------------
//           PARAMETERS
// ------------------------------
trait PmaInitParams {
  def nBase: String
  def nByte: String
  def isFixed: Boolean
  def useCache: Boolean
}

// ------------------------------
//             CONFIG
// ------------------------------
case class PmaInitConfig (
  nBase: String,
  nByte: String,
  isFixed: Boolean,
  useCache: Boolean
) extends PmaInitParams

// ******************************
//              PMA
// ******************************
// ------------------------------
//           PARAMETERS
// ------------------------------
trait PmaParams extends PeriphParams {
  def pGen: GenParams

  def nAddrBit: Int

  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE
  def nMMapDataByte: Int

  def nDataByte: Int = nMMapDataByte

  def nPma: Int
  def pPmaInit: Array[PmaInitParams]
  def nPmaLowBit: Int
  def nPmaPort: Int
}

// ------------------------------
//             CONFIG
// ------------------------------
case class PmaConfig (
  pGen: GenParams,

  nAddrBit: Int,

  nMMapOffset: String,
  nMMapDataByte: Int,

  nPma: Int,
  pPmaInit: Array[PmaInitParams],
  nPmaLowBit: Int,
  nPmaPort: Int
) extends PmaParams

case class PmaAbs (
  nMMapOffset: String,

  nPma: Int,
  pPmaInit: Array[PmaInitParams],
  nPmaLowBit: Int
) extends PeriphAbs {
  def name: String = "Pma"
}

// ------------------------------
//             OBJECT
// ------------------------------
object PmaConfig {
  def apply(
    pGen: GenParams = GenConfig.V0,

    nAddrBit: Int = 32,

    nMMapOffset: String = "h00000000",
    nMMapDataByte: Int = 4,

    nPma: Int = 1,
    pPmaInit: Array[PmaInitParams] = Array[PmaInitParams](
      new PmaInitConfig(
        nBase = "h18000000",
        nByte = "h08000000",
        isFixed = true,
        useCache = false
      ),
      new PmaInitConfig(
        nBase = "h28000000",
        nByte = "h08000000",
        isFixed = false,
        useCache = false
      )
    ),
    nPmaLowBit: Int = 16,
    nPmaPort: Int = 2
  ): PmaConfig = new PmaConfig(
    pGen = pGen,

    nAddrBit = nAddrBit,

    nMMapOffset = nMMapOffset,
    nMMapDataByte = nMMapDataByte,

    nPma = nPma,
    pPmaInit = pPmaInit,
    nPmaLowBit = nPmaLowBit,
    nPmaPort = nPmaPort
  )

  def apply(
    pGen: GenParams,
    
    nAddrBit: Int,

    nMMapDataByte: Int,

    nPmaPort: Int,

    pAbs: PmaAbs
  ): PmaConfig = new PmaConfig(
    pGen = pGen,

    nAddrBit = nAddrBit,

    nMMapOffset = pAbs.nMMapOffset,
    nMMapDataByte = nMMapDataByte,

    nPma = pAbs.nPma,
    pPmaInit = pAbs.pPmaInit,
    nPmaLowBit = pAbs.nPmaLowBit,
    nPmaPort = nPmaPort
  )

  def Default: PmaParams = PmaConfig()
}
