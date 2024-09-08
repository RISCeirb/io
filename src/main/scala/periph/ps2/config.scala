/*
 * File: config.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-09-05 01:57:55 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.ps2

import chisel3._
import chisel3.util._


object Ps2ConfigBase extends Ps2Config (
  isSim = true,
  
  nDataByte = 4,
  useMMap = false,
  nBufferDepth = 8
)

