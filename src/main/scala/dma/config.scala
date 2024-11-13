/*
 * File: config.scala                                                          *
 * Created Date: 2023-04-23 04:19:45 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-11-07 09:51:27 am                                       *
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
    useHw = false,
    hasPlow = "NO"
  ),
  pPort = Array(new MilkConfig(
    isSim = true,
    
    readOnly = false,
    nHart = 1,
    nAddrBit = 32,
    useAmo = false,
    nDataByte = 4,
    useHw = false,
    hasPlow = "NO"
  )),

  nAddrBase = "h1f000000",

  useHw = false,
  hasPlow = "NO",
  
  useReqReg = true,
  nSpi = 1,
  nMilkDepth = 4,
  nBufferDepth = 8
)

