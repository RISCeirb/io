/*
 * File: config.scala                                                          *
 * Created Date: 2023-09-11 04:40:51 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2024-09-05 01:55:14 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2024 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.display.vga

import chisel3._
import chisel3.util._


object VgaConfigBase extends VgaConfig (
  isSim = true, 
  
  hasRes = Array(
    "640x480p 60Hz",
    "800x600p 60Hz",
    "1280x720p 60Hz", 
    "1920x1080p 60Hz"
  ),
  nInPx = 8,
  nBufferDepth = 8,
  nBufferSync = 2
)