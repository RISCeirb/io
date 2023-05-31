/*
 * File: configs.scala
 * Created Date: 2023-04-23 04:19:45 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-05-31 08:46:09 am
 * Modified By: Mathieu Escouteloup
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.dma

import chisel3._
import chisel3.experimental.IO
import chisel3.util._

import herd.common.mem.mb4s._


object DmaConfigBase extends DmaConfig (
  debug = true,
  nHart = 1,
  nAddrBit = 32,
  nDataByte = 4,

  useField = true,
  nField = 2,
  nPart = 1,

  useRegMem = true,
  nSpi = 1,
  nMb4sDepth = 4,
  nBufferDepth = 8
)

