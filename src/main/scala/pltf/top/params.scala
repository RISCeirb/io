/*
 * File: params.scala
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-10-22 02:37:33 pm
 * Modified By: Mathieu Escouteloup
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.pltf

import chisel3._
import chisel3.util._

import herd.common.mem.milk._
import herd.io.pltf.mmap._
import herd.io.periph.gpio._
import herd.io.periph.spi._
import herd.io.periph.uart._
import herd.io.periph.timer._
import herd.io.periph.ps2._
import herd.io.periph.i2c._
import herd.io.periph.eth._
import herd.io.periph.pwm._
import herd.io.periph.d32._


trait IOPltfParams extends MMapParams {
  def pPort: Array[MilkParams]

  def debug: Boolean
  def nAddrBit: Int
  def nAddrBase: String

  def nChampTrapLvl: Int

  def useReqReg: Boolean
  def nPlicPrio: Int
  def nGpio: Int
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
  def nEthMac: Int
  def nEthMacRxDepth: Int
  def nEthMacTxDepth: Int
  def nPwm: Int
  def nD32: Int
  def nD32Depth: Int

  def pGpio: GpioParams = new GpioConfig (
    debug = debug,
    nGpio = nGpio
  )

  def pPTimer: TimerParams = new TimerConfig (
    debug = debug
  )

  def pPs2Keyboard: Ps2Params = new Ps2Config (
    debug = debug,
    nDataByte = nDataByte,
    useMMap = true,
    nBufferDepth = nDataByte * 2
  )
  
  def pUart: UartParams = new UartConfig (
    debug = debug,
    nDataByte = nDataByte,
    useMMap = true,
    nBufferDepth = nUartFifoDepth
  )

  def pSpi: Array[SpiParams] = {
    var ps: Array[SpiParams] = Array()
    for (n <- 0 until nSpi) {
      ps = ps :+ (new SpiConfig (
        debug = debug,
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
    debug = debug,
    nDataByte = nDataByte,
    useMMap = true,
    nBufferDepth = nI2cFifoDepth
  )

  def pEthMac: EthMacParams = new EthMacConfig (
    debug = debug,
    nDataByte = nDataByte,
    useMMap = true,
    nRxBufferDepth = nEthMacRxDepth,
    nTxBufferDepth = nEthMacTxDepth
  )

  def pPwm: PwmParams = new PwmConfig (
    debug = debug
  )

  def pD32: D32Params = new D32Config (
    debug = debug,
    nDataByte = nDataByte,
    useMMap = true,
    nBufferDepth = nD32Depth
  )
}

case class IOPltfConfig (
  pPort: Array[MilkParams],

  debug: Boolean,
  nAddrBit: Int,
  nAddrBase: String,

  nChampTrapLvl: Int,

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
  nEthMac: Int,
  nEthMacRxDepth: Int,
  nEthMacTxDepth: Int,
  nPwm: Int,
  nD32: Int,
  nD32Depth: Int
) extends IOPltfParams
