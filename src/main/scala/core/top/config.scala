/*
 * File: config.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-12-09 05:38:42 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core

import chisel3._
import chisel3.util._

import herd.common.mem.milk._


object IOCoreConfigBase extends IOCoreConfig (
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
  
  nHart = 1,
  nAddrBit = 32,
  nAddrBase = "h10000000",

  useHw = false,
  hasPlow = "NO",
  
  nBackPort = 1,
  nRrWait = 1,
  nMul = 1,
  nDiv = 1,
  nLsuPort = 1,
  nCommit = 1,

  nL1IPort = 1,
  nL1DPort = 1,
  nL2Port = 1,

  useReqReg = false,
  nMTimerOffset = "h00000000",
  nCTimerOffset = Array(
    "h00000200",
    "h00000240"
  ),
  nCTimerIrqMap = Array(
    16, 17
  ),
  nHpmOffset = "h00010000",
  isHpmAct = Array(),
  hasHpmMap = Array(),
  nScratchOffset = "h00018000",
  nScratchReg = 8,
  nPlowOffset = "h00018800",
  nIrqBusBit = 32,
  nIrqBusMap = Array()
)
