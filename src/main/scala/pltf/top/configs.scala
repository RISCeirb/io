/*
 * File: configs.scala                                                         *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-07-05 08:53:10 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.pltf

import chisel3._
import chisel3.experimental.IO
import chisel3.util._

import herd.common.mem.milk._


object IOPltfConfigBase extends IOPltfConfig (
  pPort = Array(new MilkConfig (
    debug = true,
    readOnly = false,
    nHart = 2,
    nAddrBit = 32,
    useAmo = false,
    nDataByte = 4,
    useField = true,
    nField = 2,
    multiField = false
  )),

  debug = true,
  nAddrBit = 32,
  nAddrBase = "00000000",

  nChampTrapLvl = 2,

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
  nEthMac = 1,
  nEthMacRxDepth = 32,
  nEthMacTxDepth = 32
)
