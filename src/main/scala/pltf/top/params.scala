/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-14 09:44:56 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.pltf

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.common.mem.milk._
import herd.io.pltf.plic._
import herd.io.pltf.swirq._
import herd.io.periph._
import herd.io.periph.advtimer._
import herd.io.periph.timer._
import herd.io.periph.gpio32._
import herd.io.periph.uart._
import herd.io.periph.spi._
import herd.io.periph.i2c._
import herd.io.periph.scan7s._
import herd.io.periph.prng._
import herd.io.periph.ps2._
import herd.io.periph.rorng._
import herd.io.periph.memreg._
import herd.io.periph.eth._
import herd.io.periph.d32._


// ******************************
//           PARAMETERS
// ******************************
trait IOPltfParams extends GenParams
                    with MilkMemParams {
  def pPort: Array[MilkParams]

  def isSim: Boolean

  def nHart: Int = pPort(0).nHart
  def nContext: Int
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

  def useReqReg: Boolean  
  
  def nIrqBusBit: Int

  def aPlic: PlicAbs
  def usePlic: Boolean = (aPlic != null)
  def pPlic: PlicParams = {
    if (usePlic) {
      return PlicConfig(
        isSim = isSim,

        nHart = nHart,
        nDataByte = nDataByte,
        
        nContext = nContext,
        nSource = nIrqBusBit,

        pAbs = aPlic
      )
    } else {
      return null
    }
  }

  def aSwIrq: SwIrqAbs
  def useSwIrq: Boolean = (aSwIrq != null)
  def pSwIrq: SwIrqParams = {
    if (useSwIrq) {
      return SwIrqConfig(
        isSim = isSim,

        nHart = nHart,
        nContext = nContext,
        nDataByte = nDataByte,

        pAbs = aSwIrq
      )
    } else {
      return null
    }
  }


  def aPeriph: Array[PeriphAbs]

  def aPAdvTimer: Array[AdvTimerAbs] = {
    var v_apat = Array[AdvTimerAbs]()

    for (ap <- aPeriph) {
      if (ap.name == "AdvTimer") {
        v_apat = v_apat :+ ap.asInstanceOf[AdvTimerAbs]
      }
    }

    return v_apat
  }
  def nPAdvTimer: Int = aPAdvTimer.size
  def pPAdvTimer: Array[AdvTimerParams] = {
    var v_ppat: Array[AdvTimerParams] = Array()

    for (pat <- 0 until nPAdvTimer) {
      v_ppat = v_ppat :+ AdvTimerConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        pAbs = aPAdvTimer(pat)
      )
    }

    return v_ppat
  }

  def aPTimer: Array[TimerAbs] = {
    var v_apt = Array[TimerAbs]()

    for (ap <- aPeriph) {
      if (ap.name == "Timer") {
        v_apt = v_apt :+ ap.asInstanceOf[TimerAbs]
      }
    }

    return v_apt
  }
  def nPTimer: Int = aPTimer.size
  def pPTimer: Array[TimerParams] = {
    var v_ppt: Array[TimerParams] = Array()

    for (pt <- 0 until nPTimer) {
      v_ppt = v_ppt :+ TimerConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        pAbs = aPTimer(pt)
      )
    }

    return v_ppt
  }

  def aGpio32: Array[Gpio32Abs] = {
    var v_ag32 = Array[Gpio32Abs]()

    for (ap <- aPeriph) {
      if (ap.name == "Gpio32") {
        v_ag32 = v_ag32 :+ ap.asInstanceOf[Gpio32Abs]
      }
    }

    return v_ag32
  }
  def nGpio32: Int = aGpio32.size
  def pGpio32: Array[Gpio32Params] = {
    var v_pg32: Array[Gpio32Params] = Array()
    
    for (g32 <- 0 until nGpio32) {
      v_pg32 = v_pg32 :+ Gpio32Config (
        isSim = isSim,

        nDataByte = nDataByte,

        pAbs = aGpio32(g32)
      )
    }

    return v_pg32
  }

  def aSpi: Array[SpiAbs] = {
    var v_as = Array[SpiAbs]()

    for (ap <- aPeriph) {
      if (ap.name == "Spi") {
        v_as = v_as :+ ap.asInstanceOf[SpiAbs]
      }
    }

    return v_as
  }
  def nSpi: Int = aSpi.size
  def pSpi: Array[SpiParams] = {
    var v_ps: Array[SpiParams] = Array()

    for (s <- 0 until nSpi) {
      v_ps = v_ps :+ SpiConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        useMMap = true,

        pAbs = aSpi(s)
      )
    }

    return v_ps
  }

  def aUart: Array[UartAbs] = {
    var v_au = Array[UartAbs]()

    for (ap <- aPeriph) {
      if (ap.name == "Uart") {
        v_au = v_au :+ ap.asInstanceOf[UartAbs]
      }
    }

    return v_au
  }
  def nUart: Int = aUart.size
  def pUart: Array[UartParams] = {
    var v_pu: Array[UartParams] = Array()
    
    for (u <- 0 until nUart) {
      v_pu = v_pu :+ UartConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        useMMap = true,

        pAbs = aUart(u),
      )
    }

    return v_pu
  }

  def aI2c: Array[I2cAbs] = {
    var v_ai = Array[I2cAbs]()

    for (ap <- aPeriph) {
      if (ap.name == "I2c") {
        v_ai = v_ai :+ ap.asInstanceOf[I2cAbs]
      }
    }

    return v_ai
  }
  def nI2c: Int = aI2c.size
  def pI2c: Array[I2cParams] = {
    var v_pi: Array[I2cParams] = Array()
    
    for (i <- 0 until nI2c) {
      v_pi = v_pi :+ I2cConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        useMMap = true,

        pAbs = aI2c(i)
      )
    }

    return v_pi
  }
  def aScan7s: Array[Scan7sAbs] = {
    var v_as7 = Array[Scan7sAbs]()

    for (ap <- aPeriph) {
      if (ap.name == "Scan7s") {
        v_as7 = v_as7 :+ ap.asInstanceOf[Scan7sAbs]
      }
    }

    return v_as7
  }
  def nScan7s: Int = aScan7s.size
  def pScan7s: Array[Scan7sParams] = {
    var v_ps7: Array[Scan7sParams] = Array()
    
    for (s7 <- 0 until nScan7s) {
      v_ps7 = v_ps7 :+ Scan7sConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        pAbs = aScan7s(s7)
      )
    }

    return v_ps7
  }

  def aPs2Keyboard: Array[Ps2KeyboardAbs] = {
    var v_apk = Array[Ps2KeyboardAbs]()

    for (ap <- aPeriph) {
      if (ap.name == "Ps2Keyboard") {
        v_apk = v_apk :+ ap.asInstanceOf[Ps2KeyboardAbs]
      }
    }

    return v_apk
  }
  def nPs2Keyboard: Int = aPs2Keyboard.size
  def pPs2Keyboard: Array[Ps2KeyboardParams] = {
    var v_ppk: Array[Ps2KeyboardParams] = Array()

    for (pk <- 0 until nPs2Keyboard) {
      v_ppk = v_ppk :+ Ps2KeyboardConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        useMMap = true,

        pAbs = aPs2Keyboard(pk)
      )
    }

    return v_ppk
  }

  def aRORng: Array[RORngAbs] = {
    var v_aro = Array[RORngAbs]()

    for (ap <- aPeriph) {
      if (ap.name == "RORng") {
        v_aro = v_aro :+ ap.asInstanceOf[RORngAbs]
      }
    }

    return v_aro
  }
  def nRORng: Int = aRORng.size
  def pRORng: Array[RORngParams] = {
    var v_pro: Array[RORngParams] = Array()
    
    for (ro <- 0 until nRORng) {
      v_pro = v_pro :+ RORngConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        pAbs = aRORng(ro)
      )
    }

    return v_pro
  }

  def aPPRng: Array[PRngAbs] = {
    var v_apr = Array[PRngAbs]()

    for (ap <- aPeriph) {
      if (ap.name == "PRng") {
        v_apr = v_apr :+ ap.asInstanceOf[PRngAbs]
      }
    }

    return v_apr
  }
  def nPPRng: Int = aPPRng.size
  def pPPRng: Array[PRngParams] = {
    var v_ppr: Array[PRngParams] = Array()

    for (pr <- 0 until aPPRng.size) {
      v_ppr = v_ppr :+ PRngConfig (
        isSim = isSim,

        nHart = nHart,
        nDataByte = nDataByte,

        pAbs = aPPRng(pr)
      )
    }

    return v_ppr
  }

  def aPMemReg: Array[MemRegAbs] = {
    var v_amr = Array[MemRegAbs]()

    for (ap <- aPeriph) {
      if (ap.name == "MemReg") {
        v_amr = v_amr :+ ap.asInstanceOf[MemRegAbs]
      }
    }

    return v_amr
  }
  def nPMemReg: Int = aPMemReg.size
  def pPMemReg: Array[MemRegParams] = {
    var v_pmr: Array[MemRegParams] = Array()

    for (mr <- 0 until aPMemReg.size) {
      v_pmr = v_pmr :+ MemRegConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        pAbs = aPMemReg(mr)
      )
    }

    return v_pmr
  }

  def aEthMac: Array[EthMacAbs] = {
    var v_aem = Array[EthMacAbs]()

    for (ap <- aPeriph) {
      if (ap.name == "EthMac") {
        v_aem = v_aem :+ ap.asInstanceOf[EthMacAbs]
      }
    }

    return v_aem
  }
  def nEthMac: Int = aEthMac.size
  def pEthMac: Array[EthMacParams] = {
    var v_pem: Array[EthMacParams] = Array()

    for (em <- 0 until nEthMac) {
      v_pem = v_pem :+ EthMacConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        pAbs = aEthMac(em)
      )
    }

    return v_pem
  }

  def aD32: Array[D32Abs] = {
    var v_ad32 = Array[D32Abs]()

    for (ap <- aPeriph) {
      if (ap.name == "D32") {
        v_ad32 = v_ad32 :+ ap.asInstanceOf[D32Abs]
      }
    }

    return v_ad32
  }
  def nD32: Int = aD32.size
  def pD32: Array[D32Params] = {
    var v_pd32: Array[D32Params] = Array()

    for (d32 <- 0 until nD32) {
      v_pd32 = v_pd32 :+ D32Config (
        isSim = isSim,

        nDataByte = nDataByte,

        pAbs = aD32(d32),
      )
    }

    return v_pd32
  }

  def nPeriphRange: Array[Array[BigInt]] = {
    var pr: Array[Array[BigInt]] = Array()

    if (usePlic) pr = pr :+ Array(BigInt(pPlic.nMMapOffset.substring(1), 16), BigInt(pPlic.nMMapByte))
    if (useSwIrq) pr = pr :+ Array(BigInt(pSwIrq.nMMapOffset.substring(1), 16), BigInt(pSwIrq.nMMapByte))
    for (pat <- 0 until nPAdvTimer) {
      pr = pr :+ Array(BigInt(pPAdvTimer(pat).nMMapOffset.substring(1), 16), BigInt(pPAdvTimer(pat).nMMapByte))
    }
    for (pt <- 0 until nPTimer) {
      pr = pr :+ Array(BigInt(pPTimer(pt).nMMapOffset.substring(1), 16), BigInt(pPTimer(pt).nMMapByte))
    }
    for (g32 <- 0 until nGpio32) {
      pr = pr :+ Array(BigInt(pGpio32(g32).nMMapOffset.substring(1), 16), BigInt(pGpio32(g32).nMMapByte))
    }
    for (s <- 0 until nSpi) {
      pr = pr :+ Array(BigInt(pSpi(s).nMMapOffset.substring(1), 16), BigInt(pSpi(s).nMMapByte))
    }
    for (u <- 0 until nUart) {
      pr = pr :+ Array(BigInt(pUart(u).nMMapOffset.substring(1), 16), BigInt(pUart(u).nMMapByte))
    }
    for (i <- 0 until nI2c) {
      pr = pr :+ Array(BigInt(pI2c(i).nMMapOffset.substring(1), 16), BigInt(pI2c(i).nMMapByte))
    }
    for (s7 <- 0 until nScan7s) {
      pr = pr :+ Array(BigInt(pScan7s(s7).nMMapOffset.substring(1), 16), BigInt(pScan7s(s7).nMMapByte))
    }
    for (pk <- 0 until nPs2Keyboard) {
      pr = pr :+ Array(BigInt(pPs2Keyboard(pk).nMMapOffset.substring(1), 16), BigInt(pPs2Keyboard(pk).nMMapByte))
    }
    for (ro <- 0 until nRORng) {
      pr = pr :+ Array(BigInt(pRORng(ro).nMMapOffset.substring(1), 16), BigInt(pRORng(ro).nMMapByte))
    }
    for (pr1 <- 0 until nPPRng) {
      pr = pr :+ Array(BigInt(pPPRng(pr1).nMMapOffset.substring(1), 16), BigInt(pPPRng(pr1).nMMapByte))
    }
    for (pmr <- 0 until aPMemReg.size) {
      pr = pr :+ Array(BigInt(pPMemReg(pmr).nMMapOffset.substring(1), 16), BigInt(pPMemReg(pmr).nMMapByte))
    }
    for (em <- 0 until nEthMac) {
      pr = pr :+ Array(BigInt(pEthMac(em).nMMapOffset.substring(1), 16), BigInt(pEthMac(em).nMMapByte))
    }
    for (d32 <- 0 until nD32) {
      pr = pr :+ Array(BigInt(pD32(d32).nMMapOffset.substring(1), 16), BigInt(pD32(d32).nMMapByte))
    }
    
    return pr
  } 

  def nPeriphName: Array[String] = {
    var pr: Array[String] = Array()

    if (usePlic) pr = pr :+ ("PLIC ")
    if (useSwIrq) pr = pr :+ ("Software IRQ ")
    for (pat <- 0 until nPAdvTimer) {
      pr = pr :+ ("Advanced Timer " + pat)
    }
    for (pt <- 0 until nPTimer) {
      pr = pr :+ ("Simple Timer " + pt)
    }
    for (g32 <- 0 until nGpio32) {
      pr = pr :+ ("GPIO32 " + g32)
    }
    for (s <- 0 until nSpi) {
      pr = pr :+ ("SPI " + s)
    }
    for (u <- 0 until nUart) {
      pr = pr :+ ("UART " + u)
    }
    for (i <- 0 until nI2c) {
      pr = pr :+ ("I2C " + i)
    }
    for (s7 <- 0 until nScan7s) {
      pr = pr :+ ("Scan 7-Segment " + s7)
    }
    for (pk <- 0 until nPs2Keyboard) {
      pr = pr :+ ("PS/2 Keyboard " + pk)
    }
    for (ro <- 0 until nRORng) {
      pr = pr :+ ("RO RNG " + ro)
    }
    for (pr1 <- 0 until nPPRng) {
      pr = pr :+ ("Pseudo RNG " + pr1)
    }
    for (pmr <- 0 until aPMemReg.size) {
      pr = pr :+ ("Memory Register " + pmr)
    }
    for (em <- 0 until nEthMac) {
      pr = pr :+ ("Ethernet MAC " + em)
    }
    for (d32 <- 0 until nD32) {
      pr = pr :+ ("D32 " + d32)
    }
    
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
case class IOPltfConfig (
  pPort: Array[MilkParams],

  isSim: Boolean,
  
  nContext: Int,
  nAddrBit: Int,
  nAddrBase: String,

  useReqReg: Boolean,
  nIrqBusBit: Int,
  aPlic: PlicAbs,
  aSwIrq: SwIrqAbs,
  aPeriph: Array[PeriphAbs],
) extends IOPltfParams

case class IOPltfAbs (
  nAddrBase: String,

  useReqReg: Boolean,
  nIrqBusBit: Int,
  aPlic: PlicAbs,
  aSwIrq: SwIrqAbs,
  aPeriph: Array[PeriphAbs]
)

// ******************************
//             OBJECT
// ******************************
object IOPltfConfig {
  def apply (
    pPort: Array[MilkParams] = Array(new MilkConfig (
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

    nContext: Int = 1,
    nAddrBit: Int = 32,
    nAddrBase: String = "h18000000",

    useReqReg: Boolean = false,
    nIrqBusBit: Int = 32,
    aPlic: PlicAbs = new PlicAbs(
      nMMapOffset = "h00000000",

      nPrio = 8
    ),
    aSwIrq: SwIrqAbs = new SwIrqAbs(
      nMMapOffset = "h04000000"
    ),
    aPeriph: Array[PeriphAbs] = Array(
      new AdvTimerAbs(
        nMMapOffset = "h04010000",
        nIrqMap = 1
      ),
      new AdvTimerAbs(
        nMMapOffset = "h04010080",
        nIrqMap = 2
      ),
      new TimerAbs(
        nMMapOffset = "h04010c00",
        nIrqMap = 0
      ),
      new TimerAbs(
        nMMapOffset = "h04010c40",
        nIrqMap = 0
      ),
      new Gpio32Abs(
        nMMapOffset = "h04011000"
      ),
      new Gpio32Abs(
        nMMapOffset = "h04011080"
      ),
      new SpiAbs(
        nMMapOffset = "h04012000",
        nBufferDepth = 8,
        nSlave = 1
      ),
      new UartAbs(
        nMMapOffset = "h04011200",
        nBufferDepth = 8,
        nFilter = 0
      ),
      new I2cAbs(
        nMMapOffset = "h04012800",
        nBufferDepth = 8,
        nChannel = 1
      ),
      new I2cAbs(
        nMMapOffset = "h04012880",
        nBufferDepth = 8,
        nChannel = 2
      ),
      new Scan7sAbs(
        nMMapOffset = "h04013000"
      ),
      new Ps2KeyboardAbs(
        nMMapOffset = "h04013400",
        nBufferDepth = 8
      ),
      new EthMacAbs(
        nMMapOffset = "h04080000",
        hasFormat = Array("MII"),
        nTxFlowDepth = 32,
        nTxBuffer = 2,
        nTxBufferDepth = 256,
        nRxFlowDepth = 32,
        nRxBuffer = 2,
        nRxBufferDepth = 256
      ),
      new D32Abs(
        nMMapOffset = "h04800000",
        nBufferDepth = 8
      ),
      new D32Abs(
        nMMapOffset = "h04800010",
        nBufferDepth = 8
      )
    )
  ): IOPltfConfig = new IOPltfConfig(
    pPort = pPort,

    isSim = isSim,

    nContext = nContext,
    nAddrBit = nAddrBit,
    nAddrBase = nAddrBase,

    useReqReg = useReqReg,
    nIrqBusBit = nIrqBusBit,
    aPlic = aPlic,
    aSwIrq = aSwIrq,
    aPeriph = aPeriph
  )

  def apply (
    pPort: Array[MilkParams],

    isSim: Boolean,

    nContext: Int,
    nAddrBit: Int,

    pAbs: IOPltfAbs
  ): IOPltfConfig = new IOPltfConfig(
    pPort = pPort,

    isSim = isSim,

    nContext = nContext,
    nAddrBit = nAddrBit,
    nAddrBase = pAbs.nAddrBase,

    useReqReg = pAbs.useReqReg,
    nIrqBusBit = pAbs.nIrqBusBit,
    aPlic = pAbs.aPlic,
    aSwIrq = pAbs.aSwIrq,
    aPeriph = pAbs.aPeriph
  )

  def Default: IOPltfParams = IOPltfConfig()
}