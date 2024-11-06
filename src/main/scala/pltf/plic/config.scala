/*
 * File: config.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-09-08 08:58:39 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.pltf.plic

import chisel3._
import chisel3.util._


object PlicConfigBase extends PlicConfig (
  isSim = true,

  nHart = 1,
  nDataByte = 4,

  nContext = 2,
  nSource = 32,
  nPrio = 16
)