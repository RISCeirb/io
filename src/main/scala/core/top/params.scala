/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-07-28 02:08:08 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core

import chisel3._
import chisel3.util._

import herd.common.core._
import herd.common.gen._
import herd.common.mem.milk._
import herd.io.core.clint._
import herd.io.core.hpm._
import herd.io.core.ihc._
import herd.io.core.pma._
import herd.io.periph.memreg._
import herd.io.periph.timer._


trait IOCoreParams extends MilkMemParams 
                    with GenParams
                    with ClintParams {
  def pPort: Array[MilkParams]

  def isSim: Boolean  

  def nHartId: Array[String] 
  def nHart: Int = nHartId.size
  def nAddrBit: Int
  def nAddrBase: String
  def nDataByte: Int = pPort(0).nDataByte
  def nDataBit: Int = nDataByte * 8
  def readOnly: Boolean = pPort(0).readOnly

  def nBackPort: Int
  def nRrWait: Int
  def nMul: Int
  def nDiv: Int
  def nLsuPort: Int
  def nCommit: Int

  def nL1IPort: Int
  def nL1DPort: Int
  def nL2Port: Int

  def useReqReg: Boolean
  def nMTimerOffset: String 
  def nCTimerOffset: Array[String]
  def nCTimer: Int = nCTimerOffset.size
  def nCTimerIrqMap: Array[Int]
  def nPmaOffset: String
  def nPma: Int
  def pPmaInit: Array[PmaInitParams]
  def nPmaLowBit: Int
  def nPmaPort: Int
  def nHpmOffset: String
  def isHpmAct: Array[String]
  def hasHpmMap: Array[String]
  def nMemRegOffset: String
  def nMemReg: Int
  def nIhcOffset: String
  def hasIhcIn: Array[Array[IhcLinkParams]]
  def hasIhcOut: Array[Array[IhcLinkParams]]
  def nIrqBusBit: Int
  def nIrqBusMap: Array[Int]
  
  def pMTimer: TimerParams = new TimerConfig (
    isSim = isSim,

    nDataByte = nDataByte,

    nMMapOffset = nMTimerOffset,

    nIrqBusBit = 0
  )

  def pCTimer: Array[TimerParams] = {
    var pct: Array[TimerParams] = Array()
    
    for (ct <- 0 until nCTimer) {
      pct = pct :+ new TimerConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        nMMapOffset = nCTimerOffset(ct),

        nIrqBusBit = 0
      )
    }

    return pct
  }

  def pPma: PmaParams = new PmaConfig (
    isSim = isSim,

    nHart = nHart, 
    nAddrBit = nAddrBit,
    nDataByte = nDataByte,

    nPma = nPma,
    pPmaInit = pPmaInit,
    nPmaLowBit = nPmaLowBit,
    nPmaPort = nPmaPort
  )

  def pHpm: HpmParams = new HpmConfig (
    isSim = isSim,

    nHart = nHart, 
    nDataByte = nDataByte,

    isHpmAct = isHpmAct,
    hasHpmMap = hasHpmMap,

    nBackPort = nBackPort,
    nRrWait = nRrWait,
    nMul = nMul,
    nDiv = nDiv,
    nLsuPort = nLsuPort,
    nCommit = nCommit,

    nL1IPort = nL1IPort,
    nL1DPort = nL1DPort,
    nL2Port = nL2Port
  )

  def pMemReg: MemRegParams = new MemRegConfig (
    isSim = isSim,

    nDataByte = nDataByte,

    nMMapOffset = nMemRegOffset,

    nReg = nMemReg
  )

  def pIhc: IhcParams = new IhcConfig (
    isSim = isSim,

    nHartId = nHartId,
    nDataByte = nDataByte,

    hasIn = hasIhcIn,
    hasOut = hasIhcOut
  )

  def nPeriphRange: Array[Array[BigInt]] = {
    var pr: Array[Array[BigInt]] = Array()

    pr = pr :+ Array(BigInt(nMTimerOffset.substring(1), 16), BigInt(pMTimer.nMMapByte))
    for (ct <- 0 until nCTimer) {
      pr = pr :+ Array(BigInt(nCTimerOffset(ct).substring(1), 16), BigInt(pCTimer(ct).nMMapByte))
    }
    pr = pr :+ Array(BigInt(nPmaOffset.substring(1), 16), BigInt(pPma.nMMapByte))
    pr = pr :+ Array(BigInt(nHpmOffset.substring(1), 16), BigInt(pHpm.nMMapByte))
    pr = pr :+ Array(BigInt(nMemRegOffset.substring(1), 16), BigInt(pMemReg.nMMapByte))
    pr = pr :+ Array(BigInt(nIhcOffset.substring(1), 16), BigInt(pIhc.nMMapByte))
    
    return pr
  } 

  def nPeriphName: Array[String] = {
    var pr: Array[String] = Array()

    pr = pr :+ "Machine Timer"
    for (ct <- 0 until nCTimer) {
      pr = pr :+ ("Core Timer " + ct)
    }
    pr = pr :+ "PMA"
    pr = pr :+ "HPM"
    pr = pr :+ "Memory registers"
    pr = pr :+ "IHC"
    
    return pr
  } 
  def nByte: String = {
    var max: BigInt = 0

    for (pr <- nPeriphRange) {
      if ((pr(0) + pr(1)) > max) {
        max = pr(0) + pr(1)
      }
    }

    return "h%08x".format(max)
  }
}

case class IOCoreConfig (
  pPort: Array[MilkParams],

  isSim: Boolean,
  
  nHartId: Array[String],
  nAddrBit: Int,
  nAddrBase: String,
  
  nBackPort: Int,
  nRrWait: Int,
  nMul: Int,
  nDiv: Int,
  nLsuPort: Int,
  nCommit: Int,

  nL1IPort: Int,
  nL1DPort: Int,
  nL2Port: Int,

  useReqReg: Boolean,
  nMTimerOffset: String,
  nCTimerOffset: Array[String],
  nCTimerIrqMap: Array[Int],
  nPmaOffset: String,
  nPma: Int,
  pPmaInit: Array[PmaInitParams],
  nPmaLowBit: Int,
  nPmaPort: Int,
  nHpmOffset: String,
  isHpmAct: Array[String],
  hasHpmMap: Array[String],
  nMemRegOffset: String,
  nMemReg: Int,
  nIhcOffset: String,
  hasIhcIn: Array[Array[IhcLinkParams]],
  hasIhcOut: Array[Array[IhcLinkParams]],
  nIrqBusBit: Int,
  nIrqBusMap: Array[Int]
) extends IOCoreParams
