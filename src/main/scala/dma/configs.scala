/*
 * File: configs.scala
 * Created Date: 2023-04-23 04:19:45 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-05-31 01:09:49 pm
 * Modified By: Mathieu Escouteloup
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.dma

import chisel3._
import chisel3.experimental.IO
import chisel3.util._

import herd.common.mem.milk._


object DmaConfigBase extends DmaConfig (
  pMilk = new MilkConfig(
    debug = true,
    readOnly = false,
    nHart = 1,
    nAddrBit = 32,
    useAmo = false,
    nDataByte = 4,
    useField = true,
    nField = 2,
    multiField = true
  ),
  pPort = Array(new MilkConfig(
    debug = true,
    readOnly = false,
    nHart = 1,
    nAddrBit = 32,
    useAmo = false,
    nDataByte = 4,
    useField = true,
    nField = 2,
    multiField = true
  )),

  nAddrBase = "00000000",

  useReqReg = true,
  nSpi = 1,
  nMilkDepth = 4,
  nBufferDepth = 8
)

