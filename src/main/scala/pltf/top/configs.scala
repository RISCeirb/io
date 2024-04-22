/*
 * File: configs.scala                                                         *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-04-22 10:22:52 am                                       *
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

import herd.common.mem.milk._


object IOPltfConfigBase extends IOPltfConfig (
  pPort = Array(new MilkConfig (
    isSim = true,

    readOnly = false,
    nHart = 2,
    nAddrBit = 32,
    useAmo = false,
    nDataByte = 4,
    useHw = false
  )),

  isSim = true,
  
  nAddrBit = 32,
  nAddrBase = "00000000",

  useHw = false,

  useReqReg = false,
  nPlicPrio = 8,
  nGpio = 128,
  useDma = false,
  nUart = 1,
  nUartFifoDepth = 8,
  nPTimer = 4,  
  usePs2Keyboard = true,
  nSpi = 1,
  nSpiSlave = Array(1),
  nSpiFifoDepth = 8,
  nI2c = 1,
  nI2cFifoDepth = 8,
  nPwm = 6,
  nScan7s = 1,
  nEthMac = 1,
  hasEthMacFormat = Array("MII"),
  nEthMacRxDepth = 32,
  nEthMacTxFlowDepth = 32,
  nEthMacTxBuffer = 2,
  nEthMacTxBufferDepth = 256,
  nEthMacRxFlowDepth = 32,
  nEthMacRxBuffer = 2,
  nEthMacRxBufferDepth = 256,
  nD32 = 0,
  nD32Depth = 4
)
