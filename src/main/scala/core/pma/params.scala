/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-14 09:40:13 pm                                       *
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
  def isSim: Boolean

  def nHart: Int
  def nAddrBit: Int
  def nDataByte: Int  
  
  def useHw: Boolean = false
  def usePlow: Boolean = false
  def hasPlowExec: Boolean = false
  def hasPlowHard: String = ""
  def usePlowRnd: Boolean = false

  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE

  def nPma: Int
  def pPmaInit: Array[PmaInitParams]
  def nPmaLowBit: Int
  def nPmaPort: Int
}

// ------------------------------
//             CONFIG
// ------------------------------
case class PmaConfig (
  isSim: Boolean,
  
  nHart: Int, 
  nAddrBit: Int,
  nDataByte: Int,

  nMMapOffset: String,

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
    isSim: Boolean = true,

    nHart: Int = 1, 
    nAddrBit: Int = 32,
    nDataByte: Int = 4,

    nMMapOffset: String = "h00000000",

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
    isSim = isSim,

    nHart = nHart, 
    nAddrBit = nAddrBit,
    nDataByte = nDataByte,

    nMMapOffset = nMMapOffset,

    nPma = nPma,
    pPmaInit = pPmaInit,
    nPmaLowBit = nPmaLowBit,
    nPmaPort = nPmaPort
  )

  def apply(
    isSim: Boolean,

    nHart: Int, 
    nAddrBit: Int,
    nDataByte: Int,

    nPmaPort: Int,

    pAbs: PmaAbs
  ): PmaConfig = new PmaConfig(
    isSim = isSim,

    nHart = nHart, 
    nAddrBit = nAddrBit,
    nDataByte = nDataByte,

    nMMapOffset = pAbs.nMMapOffset,

    nPma = pAbs.nPma,
    pPmaInit = pAbs.pPmaInit,
    nPmaLowBit = pAbs.nPmaLowBit,
    nPmaPort = nPmaPort
  )

  def Default: PmaParams = PmaConfig()
}
