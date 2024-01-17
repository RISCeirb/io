/*
 * File: configs.scala                                                         *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-17 05:05:09 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.hpm

import chisel3._
import chisel3.util._

object HpmConfigBase extends HpmConfig (
  isSim = true,
  
  nHart = 1, 

  isHpmAct = Array("ALL"),
  hasHpmMap = Array(),
  
  nBackPort = 1,
  nRrWait = 1,
  nMul = 1,
  nDiv = 1,
  nLsuPort = 1,
  nCommit = 1,

  nL1IPort = 1,
  nL1DPort = 1,
  nL2Port = 1
)