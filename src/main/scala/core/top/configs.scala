/*
 * File: configs.scala                                                         *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-17 05:06:08 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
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
    useField = true,
    nField = 2,
    multiField = false,
    useHw = false
  )),

  isSim = true,
  
  nHart = 1,
  nAddrBit = 32,
  nAddrBase = "00000000",

  nChampTrapLvl = 2,

  useHw = false,
  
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
  nScratch = 4,
  nCTimer = 2,
  isHpmAct = Array(),
  hasHpmMap = Array()
)
