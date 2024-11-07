/*
 * File: config.scala                                                          *
 * Created Date: 2023-09-11 04:40:51 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2024-11-07 11:52:17 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2024 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.display

import chisel3._
import chisel3.util._

import herd.common.mem.milk._


object DisplayConfigBase extends DisplayConfig (
  pMilk = new MilkConfig(
    isSim = true,  

    readOnly = true,
    nHart = 1,
    nAddrBit = 32,
    useAmo = false,
    nDataByte = 16,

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

  nAddrBase = "h1e000000",

  useHw = false,
  
  useReqReg = true,

  nVdmaMemFifoDepth = 16,
  
  hasVgaRes = Array(
    "640x480p 60Hz",
    "800x600p 60Hz",
    "1280x720p 60Hz", 
    "1920x1080p 60Hz"
  ),
  nVgaBufferDepth = 8,
  nVgaBufferSync = 2
)