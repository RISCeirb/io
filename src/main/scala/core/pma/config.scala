/*
 * File: config.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-02-21 09:53:45 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.pma

import chisel3._
import chisel3.util._

object PmaConfigBase extends PmaConfig (
  isSim = true,
  
  nHart = 1, 
  nAddrBit = 32,
  nDataByte = 4,

  nPma = 1,
  pPmaInit = Array[PmaInitParams](
    new PmaInitConfig(
      nBase = "h18000000",
      nByte = "h08000000",
      isFixed = true,
      useCache = false
    ),
    new PmaInitConfig(
      nBase = "h28000000",
      nByte = "h08000000",
      isFixed = false,
      useCache = false
    )
  ),
  nPmaLowBit = 16,
  nPmaPort = 2
)
