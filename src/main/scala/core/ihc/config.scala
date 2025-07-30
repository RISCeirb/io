/*
 * File: config.scala                                                          *
 * Created Date: 2025-02-27 08:38:17 am                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-02-27 04:59:22 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * Email: mathieu.escouteloup@ims-bordeaux.com                                 *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */



package herd.io.core.ihc

import chisel3._
import chisel3.util._

import herd.common.core._
import herd.common.gen._
import herd.io.periph._


object IhcConfigBase extends IhcConfig (
  isSim = true,
  
  nIdHart = Array("h00000000"),
  nDataByte = 4,
  
  hasIn = Array(Array(
    IhcLinkConfig(
      nDataByte = 4,
      nIdHart = "h00000001",
      nDepth = 4
    ),
    IhcLinkConfig(
      nDataByte = 1,
      nIdHart = "h00000002",
      nDepth = 2
    )
  )),  
  hasOut = Array(Array(
    IhcLinkConfig(
      nDataByte = 8,
      nIdHart = "h00000001",
      nDepth = 4
    ),
    IhcLinkConfig(
      nDataByte = 8,
      nIdHart = "h00000003",
      nDepth = 4
    )
  ))
)