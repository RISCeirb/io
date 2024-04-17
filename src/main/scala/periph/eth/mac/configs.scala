/*
 * File: configs.scala                                                         *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-04-17 08:36:42 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._


object EthMacConfigBase extends EthMacConfig (
  isSim = true,
  
  nDataByte = 4,
  useMMap = true,
  hasFormat = Array(("RMII")),
  nRxBufferDepth = 32,
  nTxFlowDepth = 64,
  nTxBuffer = 2,
  nTxBufferDepth = 256
)

