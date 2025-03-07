/*
 * File: config.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-12-09 08:25:31 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.plow

import chisel3._
import chisel3.util._


object PlowConfigBase extends PlowConfig (
  isSim = true,
  
  nHart = 1,
  nDataByte = 4,

  hasPlow = "DUAL"
)

