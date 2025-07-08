/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-07-07 09:01:25 pm                                       *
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
import herd.io.periph.ps2._
import herd.io.periph.rorng._
import herd.io.periph.eth._
import herd.io.periph.d32._


trait IOPltfParams extends GenParams
                    with MilkMemParams {
  def pPort: Array[MilkParams]

  def isSim: Boolean

  def nHart: Int = pPort(0).nHart
  def nContext: Int
  def nAddrBit: Int
  def nAddrBase: String
  def nDataByte: Int = pPort(0).nDataByte
  def nDataBit: Int = nDataByte * 8
  def readOnly: Boolean = pPort(0).readOnly

  def useReqReg: Boolean  
  
  def nIrqBusBit: Int
  def aPeriph: Array[PeriphAbs]
  def nPlicOffset: String
  def usePlic: Boolean = (nPlicOffset != "")
  def nPlicSource: Int = nIrqBusBit
  def nPlicPrio: Int
  def nSwIrqOffset: String
  def useSwIrq: Boolean  = (nSwIrqOffset != "")
  def nPAdvTimerOffset: Array[String]
  def nPAdvTimer: Int = nPAdvTimerOffset.size
  def nPAdvTimerIrqBus: Array[Int]
  def nPTimerOffset: Array[String]
  def nPTimer: Int = nPTimerOffset.size
  def nGpio32Offset: Array[String]
  def nGpio32: Int = nGpio32Offset.size
  def nGpio: Int = nGpio32 * 32
  def nSpiOffset: Array[String]
  def nSpi: Int = nSpiOffset.size
  def nSpiSlave: Array[Int]
  def nSpiFifoDepth: Int

  def aUart: Array[UartAbs] = {
    var v_au = Array[UartAbs]()

    for (ap <- aPeriph) {
      if (ap.name == "Uart") {
        v_au = v_au :+ ap.asInstanceOf[UartAbs]
      }
    }

    return v_au
  }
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
  def nUart: Int = aUart.size

  def nI2cOffset: Array[String]
  def nI2c: Int = nI2cOffset.size
  def nI2cFifoDepth: Int
  def nI2cChannel: Array[Int]
  def nScan7sOffset: Array[String]
  def nScan7s: Int = nScan7sOffset.size
  def nPs2KeyboardOffset: Array[String]
  def nPs2Keyboard: Int = nPs2KeyboardOffset.size
  def nPs2KeyboardFifoDepth: Int
  def nRORngOffset: Array[String] = Array("h04014000")
  def nRORng: Int = nRORngOffset.size
  def nEthMacOffset: Array[String]
  def nEthMac: Int = nEthMacOffset.size
  def hasEthMacFormat: Array[String]
  def nEthMacTxFlowDepth: Int
  def nEthMacTxBuffer : Int
  def nEthMacTxBufferDepth: Int
  def nEthMacRxFlowDepth: Int
  def nEthMacRxBuffer : Int
  def nEthMacRxBufferDepth: Int

  def aD32: Array[D32Abs] = {
    var v_ad32 = Array[D32Abs]()

    for (ap <- aPeriph) {
      if (ap.name == "D32") {
        v_ad32 = v_ad32 :+ ap.asInstanceOf[D32Abs]
      }
    }

    return v_ad32
  }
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
  def nD32: Int = aD32.size

  def pPlic: PlicParams = new PlicConfig (
    isSim = isSim,

    nHart = nHart,
    nDataByte = nDataByte,

    nContext = nContext,
    nSource = nPlicSource,
    nPrio = nPlicPrio
  )
  
  def pSwIrq: SwIrqParams = new SwIrqConfig (
    isSim = isSim,

    nHart = nHart,
    nContext = nContext,
    nDataByte = nDataByte
  )

  def pPAdvTimer: Array[AdvTimerParams] = {
    var pat: Array[AdvTimerParams] = Array()
    
    for (at <- 0 until nPAdvTimer) {
      pat = pat :+ new AdvTimerConfig (
        isSim = isSim,

        nDataByte = nDataByte
      )
    }

    return pat
  }

  def pPTimer: Array[TimerParams] = {
    var ppt: Array[TimerParams] = Array()
    
    for (pt <- 0 until nPTimer) {
      ppt = ppt :+ new TimerConfig (
        isSim = isSim,

        nDataByte = nDataByte
      )
    }

    return ppt
  }

  def pGpio32: Array[Gpio32Params] = {
    var pg32: Array[Gpio32Params] = Array()
    
    for (g32 <- 0 until nGpio32) {
      pg32 = pg32 :+ new Gpio32Config (
        isSim = isSim,

        nDataByte = nDataByte
      )
    }

    return pg32
  }

  def pSpi: Array[SpiParams] = {
    var ps: Array[SpiParams] = Array()
    
    for (s <- 0 until nSpi) {
      ps = ps :+ new SpiConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        nSlave = nSpiSlave(s),
        useMMap = true,
        nBufferDepth = nSpiFifoDepth
      )
    }

    return ps
  }

  def pI2c: Array[I2cParams] = {
    var pi: Array[I2cParams] = Array()
    
    for (i <- 0 until nI2c) {
      pi = pi :+ new I2cConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        useMMap = true,
        nBufferDepth = nI2cFifoDepth,
        nChannel = nI2cChannel(i)
      )
    }

    return pi
  }

  def pScan7s: Array[Scan7sParams] = {
    var ps7: Array[Scan7sParams] = Array()
    
    for (s7 <- 0 until nScan7s) {
      ps7 = ps7 :+ new Scan7sConfig (
        isSim = isSim,

        nDataByte = nDataByte
      )
    }

    return ps7
  }

  def pPs2Keyboard: Array[Ps2Params] = {
    var ppk: Array[Ps2Params] = Array()
    
    for (pk <- 0 until nPs2Keyboard) {
      ppk = ppk :+ new Ps2Config (
        isSim = isSim,

        nDataByte = nDataByte,

        useMMap = true,
        nBufferDepth = nPs2KeyboardFifoDepth
      )
    }

    return ppk
  }

  def pRORng: Array[RORngParams] = {
    var pro: Array[RORngParams] = Array()
    
    for (ro <- 0 until nRORng) {
      pro = pro :+ new RORngConfig (
        isSim = isSim,

        nDataByte = nDataByte
      )
    }

    return pro
  }

  def pEthMac: Array[EthMacParams] = {
    var pem: Array[EthMacParams] = Array()
    
    for (em <- 0 until nEthMac) {
      pem = pem :+ new EthMacConfig (
        isSim = isSim,

        nDataByte = nDataByte,

        hasFormat = hasEthMacFormat,
        nTxFlowDepth = nEthMacTxFlowDepth,
        nTxBuffer = nEthMacTxBuffer,
        nTxBufferDepth = nEthMacTxBufferDepth,
        nRxFlowDepth = nEthMacRxFlowDepth,
        nRxBuffer = nEthMacRxBuffer,
        nRxBufferDepth = nEthMacRxBufferDepth
      )
    }

    return pem
  }

  def nPeriphRange: Array[Array[BigInt]] = {
    var pr: Array[Array[BigInt]] = Array()

    if (usePlic) pr = pr :+ Array(BigInt(nPlicOffset.substring(1), 16), BigInt(pPlic.nMMapByte))
    if (useSwIrq) pr = pr :+ Array(BigInt(nSwIrqOffset.substring(1), 16), BigInt(pSwIrq.nMMapByte))
    for (at <- 0 until nPAdvTimer) {
      pr = pr :+ Array(BigInt(nPAdvTimerOffset(at).substring(1), 16), BigInt(pPAdvTimer(at).nMMapByte))
    }
    for (pt <- 0 until nPTimer) {
      pr = pr :+ Array(BigInt(nPTimerOffset(pt).substring(1), 16), BigInt(pPTimer(pt).nMMapByte))
    }
    for (g32 <- 0 until nGpio32) {
      pr = pr :+ Array(BigInt(nGpio32Offset(g32).substring(1), 16), BigInt(pGpio32(g32).nMMapByte))
    }
    for (s <- 0 until nSpi) {
      pr = pr :+ Array(BigInt(nSpiOffset(s).substring(1), 16), BigInt(pSpi(s).nMMapByte))
    }
    for (u <- 0 until nUart) {
      pr = pr :+ Array(BigInt(pUart(u).nMMapOffset.substring(1), 16), BigInt(pUart(u).nMMapByte))
    }
    for (i <- 0 until nI2c) {
      pr = pr :+ Array(BigInt(nI2cOffset(i).substring(1), 16), BigInt(pI2c(i).nMMapByte))
    }
    for (s7 <- 0 until nScan7s) {
      pr = pr :+ Array(BigInt(nScan7sOffset(s7).substring(1), 16), BigInt(pScan7s(s7).nMMapByte))
    }
    for (pk <- 0 until nPs2Keyboard) {
      pr = pr :+ Array(BigInt(nPs2KeyboardOffset(pk).substring(1), 16), BigInt(pPs2Keyboard(pk).nMMapByte))
    }
    for (ro <- 0 until nRORng) {
      pr = pr :+ Array(BigInt(nRORngOffset(ro).substring(1), 16), BigInt(pRORng(ro).nMMapByte))
    }
    for (em <- 0 until nEthMac) {
      pr = pr :+ Array(BigInt(nEthMacOffset(em).substring(1), 16), BigInt(pEthMac(em).nMMapByte))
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

case class IOPltfConfig (
  pPort: Array[MilkParams],

  isSim: Boolean,
  
  nContext: Int,
  nAddrBit: Int,
  nAddrBase: String,

  useReqReg: Boolean,
  nIrqBusBit: Int,
  aPeriph: Array[PeriphAbs],
  nPlicOffset: String,
  nPlicPrio: Int,
  nSwIrqOffset: String,
  nPAdvTimerOffset: Array[String],
  nPAdvTimerIrqBus: Array[Int],
  nPTimerOffset: Array[String],
  nGpio32Offset: Array[String],
  nSpiOffset: Array[String],
  nSpiSlave: Array[Int],
  nSpiFifoDepth: Int,
  nI2cOffset: Array[String],
  nI2cFifoDepth: Int,
  nI2cChannel: Array[Int],
  nScan7sOffset: Array[String],
  nPs2KeyboardOffset: Array[String],
  nPs2KeyboardFifoDepth: Int,
  nEthMacOffset: Array[String],
  hasEthMacFormat: Array[String],
  nEthMacTxFlowDepth: Int,
  nEthMacTxBuffer: Int,
  nEthMacTxBufferDepth: Int,
  nEthMacRxFlowDepth: Int,
  nEthMacRxBuffer: Int,
  nEthMacRxBufferDepth: Int
) extends IOPltfParams
