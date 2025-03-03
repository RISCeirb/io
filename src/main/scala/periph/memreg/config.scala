/*
 * File: config.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-03-03 11:07:15 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.memreg

import chisel3._
import chisel3.util._


object MemRegConfigBase extends MemRegConfig (
  isSim = true,
  
  nHart = 1,
  nDataByte = 4,
  
  nReg = 4
)

