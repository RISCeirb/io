/*
 * File: config.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-11-07 09:52:05 am                                       *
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
    useHw = false,
    hasPlow = "NO"
  )),

  isSim = true,
  
  nContext = 1,
  nAddrBit = 32,
  nAddrBase = "h18000000",

  useHw = false,
  hasPlow = "NO",

  useReqReg = false,
  nIrqBusBit = 32,
  nPlicOffset = "h00000000",
  nPlicPrio = 8,
  nSwIrqOffset = "h04013000",
  nPAdvTimerOffset = Array(
    "h04000000",
    "h04000080"
  ),
  nPAdvTimerIrqBus = Array(1, 2),
  nPTimerOffset = Array(
    "h04000100",
    "h04000140"
  ),
  nGpio32Offset = Array(
    "h04000400",
    "h04000480",
    "h04000500",
    "h04000580"
  ),
  nSpiOffset = Array(
    "h04011000",
    "h04011080"
  ),
  nSpiSlave = Array(
    1, 4
  ),
  nSpiFifoDepth = 8,
  nUartOffset = Array(
    "h04011200"
  ),
  nUartFifoDepth = 8,
  nI2cOffset = Array(
    "h04011400"
  ),
  nI2cFifoDepth = 8,
  nI2cChannel = Array(
    1, 2
  ),
  nScan7sOffset = Array(
    "h04012000"
  ),
  nPs2KeyboardOffset = Array(
    "h04010800"
  ),
  nPs2KeyboardFifoDepth = 8,
  nEthMacOffset = Array(
    "h04080000"
  ),
  hasEthMacFormat = Array("MII"),
  nEthMacTxFlowDepth = 32,
  nEthMacTxBuffer = 2,
  nEthMacTxBufferDepth = 256,
  nEthMacRxFlowDepth = 32,
  nEthMacRxBuffer = 2,
  nEthMacRxBufferDepth = 256,
  nD32Offset = Array(
    "h04800000",
    "h04800010",
    "h04800020",
    "h04800030"
  ),
  nD32FifoDepth = 8
)
