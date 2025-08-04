/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-04 09:39:04 am                                       *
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
import herd.io.periph._
import herd.io.periph.advtimer._
import herd.io.periph.memreg._
import herd.io.periph.timer._


// ******************************
//           PARAMETERS
// ******************************
trait IOCoreParams extends MilkMemParams 
                    with GenParams
                    with ClintParams {
  def pPort: Array[MilkParams]

  def isSim: Boolean  

  def nIdHart: Array[String] 
  def nHart: Int = nIdHart.size
  def nAddrBit: Int
  def nAddrBase: String
  def hasData: String = "RW"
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
  def aPeriph: Array[PeriphAbs]
  def nMTimerOffset: String 
  def nPmaOffset: String
  def nPma: Int
  def pPmaInit: Array[PmaInitParams]
  def nPmaLowBit: Int
  def nPmaPort: Int
  def nHpmOffset: String
  def isHpmAct: Array[String]
  def hasHpmMap: Array[String]
  def nIhcOffset: String
  def hasIhcIn: Array[Array[IhcLinkParams]]
  def hasIhcOut: Array[Array[IhcLinkParams]]
  def nIrqBusBit: Int
  def nIrqBusMap: Array[Int]
  
  def pMTimer: TimerParams = new TimerConfig (
    isSim = isSim,

    nDataByte = nDataByte,

    nMMapOffset = nMTimerOffset,

    nIrqMap = 0
  )

  def aCAdvTimer: Array[AdvTimerAbs] = {
    var v_acat = Array[AdvTimerAbs]()

    for (ap <- aPeriph) {
      if (ap.name == "AdvTimer") {
        v_acat = v_acat :+ ap.asInstanceOf[AdvTimerAbs]
      }
    }

    return v_acat
  }
  def nCAdvTimer: Int = aCAdvTimer.size
  def pCAdvTimer: Array[AdvTimerParams] = {
    var v_pcat: Array[AdvTimerParams] = Array()

    for (cat <- 0 until nCAdvTimer) {
      v_pcat = v_pcat :+ AdvTimerConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        pAbs = aCAdvTimer(cat)
      )
    }

    return v_pcat
  }

  def aCTimer: Array[TimerAbs] = {
    var v_act = Array[TimerAbs]()

    for (ap <- aPeriph) {
      if (ap.name == "Timer") {
        v_act = v_act :+ ap.asInstanceOf[TimerAbs]
      }
    }

    return v_act
  }
  def nCTimer: Int = aCTimer.size
  def pCTimer: Array[TimerParams] = {
    var v_pct: Array[TimerParams] = Array()

    for (ct <- 0 until nCTimer) {
      v_pct = v_pct :+ TimerConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        pAbs = aCTimer(ct)
      )
    }

    return v_pct
  }

  def aCMemReg: Array[MemRegAbs] = {
    var v_amr = Array[MemRegAbs]()

    for (ap <- aPeriph) {
      if (ap.name == "MemReg") {
        v_amr = v_amr :+ ap.asInstanceOf[MemRegAbs]
      }
    }

    return v_amr
  }
  def nCMemReg: Int = {
    var v_mr: Int = 0

    for (mr <- 0 until aCMemReg.size) {
      v_mr = v_mr + aCMemReg(mr).nReg
    }

    return v_mr
  }
  def pCMemReg: Array[MemRegParams] = {
    var v_pmr: Array[MemRegParams] = Array()

    for (mr <- 0 until aCMemReg.size) {
      v_pmr = v_pmr :+ MemRegConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        pAbs = aCMemReg(mr)
      )
    }

    return v_pmr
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

  def pIhc: IhcParams = new IhcConfig (
    isSim = isSim,

    nIdHart = nIdHart,
    nDataByte = nDataByte,

    hasIn = hasIhcIn,
    hasOut = hasIhcOut
  )

  def nPeriphRange: Array[Array[BigInt]] = {
    var pr: Array[Array[BigInt]] = Array()

    pr = pr :+ Array(BigInt(nMTimerOffset.substring(1), 16), BigInt(pMTimer.nMMapByte))
    for (cat <- 0 until nCAdvTimer) {
      pr = pr :+ Array(BigInt(pCAdvTimer(cat).nMMapOffset.substring(1), 16), BigInt(pCAdvTimer(cat).nMMapByte))
    }
    for (ct <- 0 until nCTimer) {
      pr = pr :+ Array(BigInt(pCTimer(ct).nMMapOffset.substring(1), 16), BigInt(pCTimer(ct).nMMapByte))
    }
    pr = pr :+ Array(BigInt(nPmaOffset.substring(1), 16), BigInt(pPma.nMMapByte))
    pr = pr :+ Array(BigInt(nHpmOffset.substring(1), 16), BigInt(pHpm.nMMapByte))
    for (cmr <- 0 until aCMemReg.size) {
      pr = pr :+ Array(BigInt(pCMemReg(cmr).nMMapOffset.substring(1), 16), BigInt(pCMemReg(cmr).nMMapByte))
    }
    pr = pr :+ Array(BigInt(nIhcOffset.substring(1), 16), BigInt(pIhc.nMMapByte))
    
    return pr
  } 

  def nPeriphName: Array[String] = {
    var pr: Array[String] = Array()

    pr = pr :+ "Machine Timer"
    for (cat <- 0 until nCAdvTimer) {
      pr = pr :+ ("Advanced Timer " + cat)
    }
    for (ct <- 0 until nCTimer) {
      pr = pr :+ ("Simple Timer " + ct)
    }
    pr = pr :+ "PMA"
    pr = pr :+ "HPM"
    for (cmr <- 0 until aCMemReg.size) {
      pr = pr :+ ("Memory Register " + cmr)
    }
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

// ******************************
//             CONFIG
// ******************************
case class IOCoreConfig (
  pPort: Array[MilkParams],

  isSim: Boolean,
  
  nIdHart: Array[String],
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
  aPeriph: Array[PeriphAbs],
  nPmaOffset: String,
  nPma: Int,
  pPmaInit: Array[PmaInitParams],
  nPmaLowBit: Int,
  nPmaPort: Int,
  nHpmOffset: String,
  isHpmAct: Array[String],
  hasHpmMap: Array[String],
  nIhcOffset: String,
  hasIhcIn: Array[Array[IhcLinkParams]],
  hasIhcOut: Array[Array[IhcLinkParams]],
  nIrqBusBit: Int,
  nIrqBusMap: Array[Int]
) extends IOCoreParams

case class IOCoreAbs (
  nAddrBase: String,

  useReqReg: Boolean,
  nMTimerOffset: String,
  aPeriph: Array[PeriphAbs],
  nPmaOffset: String,
  nPma: Int,
  pPmaInit: Array[PmaInitParams],
  nPmaLowBit: Int,
  nPmaPort: Int,
  nHpmOffset: String,
  isHpmAct: Array[String],
  hasHpmMap: Array[String],
  nIhcOffset: String,
  hasIhcIn: Array[Array[IhcLinkParams]],
  hasIhcOut: Array[Array[IhcLinkParams]],
  nIrqBusBit: Int,
  nIrqBusMap: Array[Int]
)

// ******************************
//             OBJECT
// ******************************
object IOCoreConfig {
  def apply(
    pPort: Array[MilkParams] = Array(new MilkConfig(
      isSim = true,

      readOnly = false,
      nHart = 2,
      nAddrBit = 32,
      useAmo = false,
      nDataByte = 4
    )),

    isSim: Boolean = true,

    nIdHart: Array[String] = Array("h00000000"),
    nAddrBit: Int = 32,
    nAddrBase: String = "h10000000",

    nBackPort: Int = 1,
    nRrWait: Int = 1,
    nMul: Int = 1,
    nDiv: Int = 1,
    nLsuPort: Int = 1,
    nCommit: Int = 1,

    nL1IPort: Int = 1,
    nL1DPort: Int = 1,
    nL2Port: Int = 1,

    useReqReg: Boolean = false,
    nMTimerOffset: String = "h00000000",
    aPeriph: Array[PeriphAbs] = Array(
      new TimerAbs(
        nMMapOffset = "h00000200",
        nIrqMap = 0
      ),
      new TimerAbs(
        nMMapOffset = "h00000240",
        nIrqMap = 0
      ),
      new MemRegAbs(
        nMMapOffset = "h00018000",
        nReg = 8
      )
    ),
    nPmaOffset: String = "h00000400",
    nPma: Int = 4,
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
    nPmaPort: Int = 2,
    
    nHpmOffset: String = "h00010000",
    isHpmAct: Array[String] = Array(),
    hasHpmMap: Array[String] = Array(),

    nIhcOffset: String = "h00000000",
    hasIhcIn: Array[Array[IhcLinkParams]] = Array(Array(
      IhcLinkConfig(
        nDataByte = 4,
        nIdHart = "h00000001",
        nDepth = 4
      ),
      IhcLinkConfig(
        nDataByte = 1,
        nIdHart = "h00000002",
        nDepth = 2
      )
    )),
    hasIhcOut: Array[Array[IhcLinkParams]] = Array(Array(
      IhcLinkConfig(
        nDataByte = 8,
        nIdHart = "h00000001",
        nDepth = 4
      ),
      IhcLinkConfig(
        nDataByte = 8,
        nIdHart = "h00000003",
        nDepth = 4
      )
    )),

    nIrqBusBit: Int = 32,
    nIrqBusMap: Array[Int] = Array()
  ): IOCoreConfig = new IOCoreConfig (
    pPort = pPort,

    isSim = isSim,

    nIdHart = nIdHart,
    nAddrBit = nAddrBit,
    nAddrBase = nAddrBase,

    nBackPort = nBackPort,
    nRrWait = nRrWait,
    nMul = nMul,
    nDiv = nDiv,
    nLsuPort = nLsuPort,
    nCommit = nCommit,

    nL1IPort = nL1IPort,
    nL1DPort = nL1DPort,
    nL2Port = nL2Port,

    useReqReg = useReqReg,
    nMTimerOffset = nMTimerOffset,
    aPeriph = aPeriph,
    nPmaOffset = nPmaOffset,
    nPma = nPma,
    pPmaInit = pPmaInit,
    nPmaLowBit = nPmaLowBit,
    nPmaPort = nPmaPort,
    
    nHpmOffset = nHpmOffset,
    isHpmAct = isHpmAct,
    hasHpmMap = hasHpmMap,

    nIhcOffset = nIhcOffset,
    hasIhcIn = hasIhcIn,
    hasIhcOut = hasIhcOut,

    nIrqBusBit = nIrqBusBit,
    nIrqBusMap = nIrqBusMap
  )

  def apply(
    pPort: Array[MilkParams],

    isSim: Boolean,

    nIdHart: Array[String],
    nAddrBit: Int,

    nBackPort: Int,
    nRrWait: Int,
    nMul: Int,
    nDiv: Int,
    nLsuPort: Int,
    nCommit: Int,

    nL1IPort: Int,
    nL1DPort: Int,
    nL2Port: Int,

    pAbs: IOCoreAbs
  ): IOCoreConfig = new IOCoreConfig (
    pPort = pPort,

    isSim = isSim,

    nIdHart = nIdHart,
    nAddrBit = nAddrBit,
    nAddrBase = pAbs.nAddrBase,

    nBackPort = nBackPort,
    nRrWait = nRrWait,
    nMul = nMul,
    nDiv = nDiv,
    nLsuPort = nLsuPort,
    nCommit = nCommit,

    nL1IPort = nL1IPort,
    nL1DPort = nL1DPort,
    nL2Port = nL2Port,

    useReqReg = pAbs.useReqReg,
    nMTimerOffset = pAbs.nMTimerOffset,
    aPeriph = pAbs.aPeriph,
    nPmaOffset = pAbs.nPmaOffset,
    nPma = pAbs.nPma,
    pPmaInit = pAbs.pPmaInit,
    nPmaLowBit = pAbs.nPmaLowBit,
    nPmaPort = pAbs.nPmaPort,

    nHpmOffset = pAbs.nHpmOffset,
    isHpmAct = pAbs.isHpmAct,
    hasHpmMap = pAbs.hasHpmMap,

    nIhcOffset = pAbs.nIhcOffset,
    hasIhcIn = pAbs.hasIhcIn,
    hasIhcOut = pAbs.hasIhcOut,

    nIrqBusBit = pAbs.nIrqBusBit,
    nIrqBusMap = pAbs.nIrqBusMap
  )

  def Default: IOCoreParams = IOCoreConfig()
}
