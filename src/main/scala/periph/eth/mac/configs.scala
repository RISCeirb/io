/*
 * File: configs.scala                                                         *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-05-04 06:44:18 pm                                       *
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
  
  hasFormat = Array(("RMII")),
  nTxFlowDepth = 64,
  nTxBuffer = 2,
  nTxBufferDepth = 256,
  nRxFlowDepth = 64,
  nRxBuffer = 2,
  nRxBufferDepth = 256
)

