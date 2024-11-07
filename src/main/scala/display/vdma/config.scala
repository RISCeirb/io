/*
 * File: config.scala                                                          *
 * Created Date: 2023-09-12 11:42:16 am
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2024-11-07 11:49:07 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2024 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.display.vdma

import chisel3._
import chisel3.util._

import herd.common.mem.milk._


object VdmaConfigBase extends VdmaConfig (
  pMilk = new MilkConfig(
    isSim = true,  

    readOnly = false,
    nHart = 1,
    nAddrBit = 32,
    useAmo = false,
    nDataByte = 16,

    useHw = false,
    hasPlow = "NO"
  ), 

  nMemFifoDepth = 4,
  nPxMax = 480000
)