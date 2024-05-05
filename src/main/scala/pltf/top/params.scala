/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-05-03 08:23:14 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.pltf

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.common.mem.milk._
import herd.io.pltf.plic._
import herd.io.periph.gpio._
import herd.io.periph.spi._
import herd.io.periph.uart._
import herd.io.periph.timer._
import herd.io.periph.ps2._
import herd.io.periph.i2c._
import herd.io.periph.eth._
import herd.io.periph.pwm._
import herd.io.periph.scan7s._
import herd.io.periph.d32._


trait IOPltfParams extends MilkMemParams 
                  with GenParams
                  with PlicParams {
  def pPort: Array[MilkParams]

  def isSim: Boolean

  def nHart: Int = pPort(0).nHart
  def nHart32b: Int = {
    if (nDataBit >= 64) {
      return (nHart + 64 - 1) / 32
    } else {
      return (nHart + 32 - 1) / 32
    }    
  }
  def nHart64b: Int = (nHart + 64 - 1) / 64
  def nByte: String = "h04800010"
  def nAddrBit: Int
  def nAddrBase: String
  def nDataByte: Int = pPort(0).nDataByte
  def nDataBit: Int = nDataByte * 8
  def readOnly: Boolean = pPort(0).readOnly

  def useHw: Boolean

  def useReqReg: Boolean
  def nPlicPrio: Int
  def nPlicContext: Int = {
    return nHart    
  }
  def nGpio: Int
  def nGpio32b: Int = (nGpio + 32 - 1) / 32
  def useDma: Boolean
  def nUart: Int
  def nUartFifoDepth: Int
  def nPTimer: Int  
  def usePs2Keyboard: Boolean
  def nSpi: Int 
  def nSpiSlave: Array[Int]
  def nSpiFifoDepth: Int
  def nI2c: Int 
  def nI2cFifoDepth: Int
  def nPwm: Int
  def nScan7s: Int
  def nEthMac: Int
  def hasEthMacFormat: Array[String]
  def nEthMacTxFlowDepth: Int
  def nEthMacTxBuffer : Int
  def nEthMacTxBufferDepth: Int
  def nEthMacRxFlowDepth: Int
  def nEthMacRxBuffer : Int
  def nEthMacRxBufferDepth: Int
  def nD32: Int
  def nD32Depth: Int

  def nPlicCauseUse: Array[Boolean] = CAUSE.USE(
    useDma = useDma,
    nUart = nUart,
    nPTimer = nPTimer
  )

  def pGpio: GpioParams = new GpioConfig (
    isSim = isSim,

    nGpio = nGpio
  )

  def pPTimer: TimerParams = new TimerConfig (
    isSim = isSim
  )

  def pPs2Keyboard: Ps2Params = new Ps2Config (
    isSim = isSim,

    nDataByte = nDataByte,
    useMMap = true,
    nBufferDepth = nDataByte * 2
  )
  
  def pUart: UartParams = new UartConfig (
    isSim = isSim,

    nDataByte = nDataByte,
    useMMap = true,
    nBufferDepth = nUartFifoDepth
  )

  def pSpi: Array[SpiParams] = {
    var ps: Array[SpiParams] = Array()
    for (n <- 0 until nSpi) {
      ps = ps :+ (new SpiConfig (
        isSim = isSim,

        nDataByte = nDataByte,
        nSlave = if (nSpiSlave.size > n) {
          nSpiSlave(n)
        } else {
          1
        },
        useMMap = true,
        nBufferDepth = nSpiFifoDepth
      ))
    }
    return ps
  }

  def pI2c: I2cParams = new I2cConfig (
    isSim = isSim,

    nDataByte = nDataByte,
    useMMap = true,
    nBufferDepth = nI2cFifoDepth
  )

  def pPwm: PwmParams = new PwmConfig (
    isSim = isSim
  )

  def pScan7s: Scan7sParams = new Scan7sConfig (
    isSim = isSim,
    useMMap = true
  )

  def pEthMac: EthMacParams = new EthMacConfig (
    isSim = isSim,

    nDataByte = nDataByte,
    useMMap = true,
    hasFormat = hasEthMacFormat,
    nTxFlowDepth = nEthMacTxFlowDepth,
    nTxBuffer = nEthMacTxBuffer,
    nTxBufferDepth = nEthMacTxBufferDepth,
    nRxFlowDepth = nEthMacRxFlowDepth,
    nRxBuffer = nEthMacRxBuffer,
    nRxBufferDepth = nEthMacRxBufferDepth
  )

  def pD32: D32Params = new D32Config (
    isSim = isSim,

    nDataByte = nDataByte,
    useMMap = true,
    nBufferDepth = nD32Depth
  )
}

case class IOPltfConfig (
  pPort: Array[MilkParams],

  isSim: Boolean,
  
  nAddrBit: Int,
  nAddrBase: String,

  useHw: Boolean,

  useReqReg: Boolean,
  nPlicPrio: Int,
  nGpio: Int,
  useDma: Boolean,
  nUart: Int,
  nUartFifoDepth: Int,
  nPTimer: Int,  
  usePs2Keyboard: Boolean,
  nSpi: Int,
  nSpiSlave: Array[Int],
  nSpiFifoDepth: Int,
  nI2c: Int,
  nI2cFifoDepth: Int,
  nPwm: Int,
  nScan7s: Int,
  nEthMac: Int,
  hasEthMacFormat: Array[String],
  nEthMacTxFlowDepth: Int,
  nEthMacTxBuffer : Int,
  nEthMacTxBufferDepth: Int,
  nEthMacRxFlowDepth: Int,
  nEthMacRxBuffer : Int,
  nEthMacRxBufferDepth: Int,
  nD32: Int,
  nD32Depth: Int
) extends IOPltfParams
