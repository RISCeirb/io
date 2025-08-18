/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-14 09:40:36 pm                                       *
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
import herd.io.periph.prng._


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

  def useHw: Boolean = pPort(0).useHw
  def usePlow: Boolean = pPort(0).usePlow
  def hasPlowExec: Boolean = pPort(0).hasPlowExec
  def hasPlowHard: String = pPort(0).hasPlowHard
  def usePlowRnd: Boolean = pPort(0).usePlowRnd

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

  def aMTimer: TimerAbs
  def useMTimer: Boolean = (aMTimer != null)
  def pMTimer: TimerParams = {
    if (useMTimer) {
      return TimerConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        pAbs = aMTimer
      )
    } else {
      return null
    }
  }

  def aPma: PmaAbs
  def usePma: Boolean = (aPma != null)
  def nPmaPort: Int
  def pPma: PmaParams = {
    if (usePma) {
      return PmaConfig (
        isSim = isSim,

        nHart = nHart,
        nAddrBit = nAddrBit,
        nDataByte = nDataByte,

        nPmaPort = nPmaPort,

        pAbs = aPma
      )
    } else {
      return null
    }
  }

  def aHpm: HpmAbs
  def useHpm: Boolean = (aHpm != null)
  def pHpm: HpmParams = {
    if (useHpm) {
      return HpmConfig (
        isSim = isSim,

        nHart = nHart,
        nDataByte = nDataByte,

        nBackPort = nBackPort,
        nRrWait = nRrWait,
        nMul = nMul,
        nDiv = nDiv,
        nLsuPort = nLsuPort,
        nCommit = nCommit,
        nL1IPort = nL1IPort,
        nL1DPort = nL1DPort,
        nL2Port = nL2Port,

        pAbs = aHpm
      )
    } else {
      return null
    }
  }

  def aIhc: IhcAbs
  def useIhc: Boolean = (aIhc != null)
  def pIhc: IhcParams = {
    if (useIhc) {
      return IhcConfig (
        isSim = isSim,

        nIdHart = nIdHart,
        nDataByte = nDataByte,

        pAbs = aIhc
      )
    } else {
      return null
    }
  }
  def hasIhcIn: Array[Array[IhcLinkParams]] = {
    if (useIhc) {
      return pIhc.hasIn
    } else {
      return Array(Array())
    }
  }
  def nIhcIn: Array[Int] = {
    var v_n: Array[Int] = Array.fill(nHart)(0)
    for (h <- 0 until nHart) {
      v_n(h) = hasIhcIn(h).size
    }
    v_n
  }
  def nIhcInIdHart: Array[String] = {
    var v_id: Array[String] = Array() 
     
    for (h <- 0 until nHart) {
      v_id = v_id :+ "h00000000"
      var v_num: Int = 0

      for (l <- hasIhcIn(h)) {
        if (BigInt(l.nIdHart.substring(1), 16).toInt > v_num) {
          v_num = BigInt(l.nIdHart.substring(1), 16).toInt
          v_id(h) = l.nIdHart
        }
      }
    }

    v_id
  }
  def nIhcInHart: Array[Int] = {
    var v_n: Array[Int] = Array()

    for (h <- 0 until nHart) {
      v_n = v_n :+ BigInt(nIhcInIdHart(h).substring(1), 16).toInt + 1
    }

    v_n
  }
  def pIhcIn: Array[Array[IhcLinkParams]] = {
    var v_a0: Array[Array[IhcLinkParams]] = Array()

    for (h0 <- 0 until nHart) {
      var v_a1: Array[IhcLinkParams] = Array()

      for (h1 <- 0 until nIhcInHart(h0)) {
        var v_has: Boolean = false

        for (l <- hasIhcIn(h0)) {
          if (!v_has && BigInt(l.nIdHart.substring(1), 16).toInt == h1) {
            v_has = true
            v_a1 = v_a1 :+ l
          }
        }

        if (!v_has) {
          v_a1 = v_a1 :+ IhcLinkConfig(
            nDataByte = nDataByte,
            nIdHart = "h" + h1.toString,
            nDepth = 0
          )
        }
      }
      v_a0 = v_a0 :+ v_a1
    }

    v_a0
  }
  
  def hasIhcOut: Array[Array[IhcLinkParams]] = {
    if (useIhc) {
      return pIhc.hasOut
    } else {
      return Array(Array())
    }
  }
  def nIhcOut: Array[Int] = {
    var v_n: Array[Int] = Array.fill(nHart)(0)
    for (h <- 0 until nHart) {
      v_n(h) = hasIhcOut(h).size
    }
    v_n
  }
  def nIhcOutIdHart: Array[String] = {
    var v_id: Array[String] = Array() 
     
    for (h <- 0 until nHart) {
      v_id = v_id :+ "h00000000"
      var v_num: Int = 0

      for (l <- hasIhcOut(h)) {
        if (BigInt(l.nIdHart.substring(1), 16).toInt > v_num) {
          v_num = BigInt(l.nIdHart.substring(1), 16).toInt
          v_id(h) = l.nIdHart
        }
      }
    }

    v_id
  }
  def nIhcOutHart: Array[Int] = {
    var v_n: Array[Int] = Array()

    for (h <- 0 until nHart) {
      v_n = v_n :+ BigInt(nIhcOutIdHart(h).substring(1), 16).toInt + 1
    }

    v_n
  }
  def pIhcOut: Array[Array[IhcLinkParams]] = {
    var v_a0: Array[Array[IhcLinkParams]] = Array()

    for (h0 <- 0 until nHart) {
      var v_a1: Array[IhcLinkParams] = Array()

      for (h1 <- 0 until nIhcOutHart(h0)) {
        var v_has: Boolean = false

        for (l <- hasIhcOut(h0)) {
          if (!v_has && BigInt(l.nIdHart.substring(1), 16).toInt == h1) {
            v_has = true
            v_a1 = v_a1 :+ l
          }
        }

        if (!v_has) {
          v_a1 = v_a1 :+ IhcLinkConfig(
            nDataByte = nDataByte,
            nIdHart = "h" + h1.toString,
            nDepth = 0
          )
        }
      }
      v_a0 = v_a0 :+ v_a1
    }

    v_a0
  }

  def nIrqBusBit: Int
  def nIrqBusMap: Array[Int]
  def aPeriph: Array[PeriphAbs]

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

  def aCPRng: Array[PRngAbs] = {
    var v_apr = Array[PRngAbs]()

    for (ap <- aPeriph) {
      if (ap.name == "PRng") {
        v_apr = v_apr :+ ap.asInstanceOf[PRngAbs]
      }
    }

    return v_apr
  }
  def nCPRng: Int = aCPRng.size
  def pCPRng: Array[PRngParams] = {
    var v_ppr: Array[PRngParams] = Array()

    for (pr <- 0 until aCPRng.size) {
      v_ppr = v_ppr :+ PRngConfig (
        isSim = isSim,

        nHart = nHart,
        nDataByte = nDataByte,

        pAbs = aCPRng(pr)
      )
    }

    return v_ppr
  }

  def nPeriphRange: Array[Array[BigInt]] = {
    var pr: Array[Array[BigInt]] = Array()

    if (useMTimer) pr = pr :+ Array(BigInt(pMTimer.nMMapOffset.substring(1), 16), BigInt(pMTimer.nMMapByte))
    for (cat <- 0 until nCAdvTimer) {
      pr = pr :+ Array(BigInt(pCAdvTimer(cat).nMMapOffset.substring(1), 16), BigInt(pCAdvTimer(cat).nMMapByte))
    }
    for (ct <- 0 until nCTimer) {
      pr = pr :+ Array(BigInt(pCTimer(ct).nMMapOffset.substring(1), 16), BigInt(pCTimer(ct).nMMapByte))
    }
    if (usePma) pr = pr :+ Array(BigInt(pPma.nMMapOffset.substring(1), 16), BigInt(pPma.nMMapByte))
    if (useHpm) pr = pr :+ Array(BigInt(pHpm.nMMapOffset.substring(1), 16), BigInt(pHpm.nMMapByte))
    for (cmr <- 0 until aCMemReg.size) {
      pr = pr :+ Array(BigInt(pCMemReg(cmr).nMMapOffset.substring(1), 16), BigInt(pCMemReg(cmr).nMMapByte))
    }
    for (pr1 <- 0 until nCPRng) {
      pr = pr :+ Array(BigInt(pCPRng(pr1).nMMapOffset.substring(1), 16), BigInt(pCPRng(pr1).nMMapByte))
    }
    if (useIhc) pr = pr :+ Array(BigInt(pIhc.nMMapOffset.substring(1), 16), BigInt(pIhc.nMMapByte))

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
    for (pr1 <- 0 until nCPRng) {
      pr = pr :+ ("Pseudo RNG " + pr1)
    }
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
  aMTimer: TimerAbs,
  aPma: PmaAbs,
  nPmaPort: Int,
  aHpm: HpmAbs,
  aIhc: IhcAbs,
  nIrqBusBit: Int,
  nIrqBusMap: Array[Int],
  aPeriph: Array[PeriphAbs]
) extends IOCoreParams

case class IOCoreAbs (
  nAddrBase: String,

  useReqReg: Boolean,
  aMTimer: TimerAbs,
  aPma: PmaAbs,
  nPmaPort: Int,
  aHpm: HpmAbs,
  aIhc: IhcAbs,
  nIrqBusBit: Int,
  nIrqBusMap: Array[Int],
  aPeriph: Array[PeriphAbs]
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
      nDataByte = 4,

      useHw = false,
      usePlow = false,
      hasPlowExec = false,
      hasPlowHard = "",
      usePlowRnd = false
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
    aMTimer: TimerAbs = new TimerAbs(
      nMMapOffset = "h00000000",
      nIrqMap = 0
    ),
    aPma: PmaAbs = new PmaAbs(
      nMMapOffset = "h00000400",
      nPma = 4,
      pPmaInit = Array[PmaInitParams](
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
      nPmaLowBit = 16
    ),
    nPmaPort: Int = 2,
    aHpm: HpmAbs = new HpmAbs(
      nMMapOffset = "h00010000",

      isHpmAct = Array("ALL"),
      hasHpmMap = Array()
    ),
    aIhc: IhcAbs = new IhcAbs(
      nMMapOffset = "h00020000",
      hasIn = Array(Array(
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
      hasOut = Array(Array(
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
    ),
    nIrqBusBit: Int = 32,
    nIrqBusMap: Array[Int] = Array(),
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
    )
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
    aMTimer = aMTimer,
    aPma = aPma,
    nPmaPort = nPmaPort,
    aHpm = aHpm,
    aIhc = aIhc,
    nIrqBusBit = nIrqBusBit,
    nIrqBusMap = nIrqBusMap,
    aPeriph = aPeriph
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

    nPmaPort: Int,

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
    aMTimer = pAbs.aMTimer,
    aPma = pAbs.aPma,
    nPmaPort = nPmaPort,
    aHpm = pAbs.aHpm,
    aIhc = pAbs.aIhc,
    nIrqBusBit = pAbs.nIrqBusBit,
    nIrqBusMap = pAbs.nIrqBusMap,
    aPeriph = pAbs.aPeriph
  )

  def Default: IOCoreParams = IOCoreConfig()
}
