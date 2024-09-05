/*
 * File: config.scala                                                          *
 * Created Date: 2023-04-23 04:19:45 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-09-05 01:55:26 pm                                       *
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
    nDataByte = 4
  ),
  pPort = Array(new MilkConfig(
    isSim = true,
    
    readOnly = false,
    nHart = 1,
    nAddrBit = 32,
    useAmo = false,
    nDataByte = 4
  )),

  nAddrBase = "h1f000000",
  
  useReqReg = true,
  nSpi = 1,
  nMilkDepth = 4,
  nBufferDepth = 8
)

