/*
 * File: params.scala                                                          *
 * Created Date: 2023-09-11 04:40:51 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2025-08-14 09:41:33 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2025 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.display.vga

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._

// ******************************
//           PARAMETERS
// ******************************
trait VgaParams extends GenParams {
  def isSim: Boolean

  def nHart: Int = 1
  
  def useHw: Boolean = false
  def usePlow: Boolean = false
  def hasPlowExec: Boolean = false
  def hasPlowHard: String = ""
  def usePlowRnd: Boolean = false

  def hasRes: Array[String]
  def nInPx: Int
  def nBufferDepth: Int
  def nBufferSync: Int
  def nTimingBit: Int = {
    if (hasRes.contains("1920x1080p 60Hz")) {
      return 12
    } else if (hasRes.contains("1280x720p 60Hz") || hasRes.contains("800x600p 60Hz")) {
      return 11
    } else {
      return 10
    }
  }
}

// ******************************
//             CONFIG
// ******************************
case class VgaConfig (
  isSim: Boolean,

  hasRes: Array[String],
  nInPx: Int,
  nBufferDepth: Int,
  nBufferSync: Int
) extends VgaParams

// ******************************
//             OBJECT
// ******************************
object VgaConfig {
  def apply(
    isSim: Boolean = true,

    hasRes: Array[String] = Array(
      "1920x1080p 60Hz",
      "1280x720p 60Hz",
      "800x600p 60Hz"
    ),
    nInPx: Int = 8,
    nBufferDepth: Int = 8,
    nBufferSync: Int = 2
  ): VgaConfig = new VgaConfig(
    isSim = isSim,

    hasRes = hasRes,
    nInPx = nInPx,
    nBufferDepth = nBufferDepth,
    nBufferSync = nBufferSync
  )

  def Default: VgaParams = VgaConfig()
}