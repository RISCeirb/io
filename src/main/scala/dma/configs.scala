/*
 * File: configs.scala                                                         *
 * Created Date: 2023-04-23 04:19:45 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-17 05:07:10 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.dma

import chisel3._
import chisel3.util._

import herd.common.mem.milk._


object DmaConfigBase extends DmaConfig (
  pMilk = new MilkConfig(
    isSim = true,

    readOnly = false,
    nHart = 1,
    nAddrBit = 32,
    useAmo = false,
    nDataByte = 4,
    useField = true,
    nField = 2,
    multiField = true,
    useHw = false
  ),
  pPort = Array(new MilkConfig(
    isSim = true,
    
    readOnly = false,
    nHart = 1,
    nAddrBit = 32,
    useAmo = false,
    nDataByte = 4,
    useField = true,
    nField = 2,
    multiField = true,
    useHw = false
  )),

  nAddrBase = "00000000",

  useHw = false,

  useReqReg = true,
  nSpi = 1,
  nMilkDepth = 4,
  nBufferDepth = 8
)

