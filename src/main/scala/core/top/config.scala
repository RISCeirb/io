/*
 * File: config.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-02-27 04:58:52 pm                                       *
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
import herd.common.mem.milk._
import herd.io.core.pma._


object IOCoreConfigBase extends IOCoreConfig (
  pPort = Array(new MilkConfig (
    isSim = true,

    readOnly = false,
    nHart = 2,
    nAddrBit = 32,
    useAmo = false,
    nDataByte = 4
  )),

  isSim = true,
  
  nHartId = Array("h00000000"),
  nAddrBit = 32,
  nAddrBase = "h10000000",
  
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
  nPmaOffset = "h00000400",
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
  nPmaLowBit = 16,
  nPmaPort = 2,
  nHpmOffset = "h00010000",
  isHpmAct = Array(),
  hasHpmMap = Array(),
  nScratchOffset = "h00018000",
  nScratchReg = 8,
  nIhcOffset = "h00020000",
  hasIhcIn = Array(Array(
    IhcLinkConfig(
      nDataByte = 4,
      nHartId = "h00000001",
      nDepth = 4
    ),
    IhcLinkConfig(
      nDataByte = 1,
      nHartId = "h00000002",
      nDepth = 2
    )
  )),
  hasIhcOut = Array(Array(
    IhcLinkConfig(
      nDataByte = 8,
      nHartId = "h00000001",
      nDepth = 4
    ),
    IhcLinkConfig(
      nDataByte = 8,
      nHartId = "h00000003",
      nDepth = 4
    )
  )),
  nIrqBusBit = 32,
  nIrqBusMap = Array()
)
