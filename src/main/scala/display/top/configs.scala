/*
 * File: configs.scala                                                         *
 * Created Date: 2023-09-11 04:40:51 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2024-08-28 02:52:13 pm                                       *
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
    nDataByte = 16
  ),
  pPort = Array(new MilkConfig(
    isSim = true,
    
    readOnly = false,
    nHart = 1,
    nAddrBit = 32,
    useAmo = false,
    nDataByte = 4
  )),

  nAddrBase = "h1e000000",
  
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