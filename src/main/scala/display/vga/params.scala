/*
 * File: params.scala                                                          *
 * Created Date: 2023-09-11 04:40:51 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2024-11-07 11:55:02 am                                       *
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
import scala.math._

import herd.common.gen._


trait VgaParams extends GenParams {
  def isSim: Boolean

  def nHart: Int = 1
  
  def useHw: Boolean = false
  def hasPlow: String = "NO"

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

case class VgaConfig (
  isSim: Boolean,

  hasRes: Array[String],
  nInPx: Int,
  nBufferDepth: Int,
  nBufferSync: Int
) extends VgaParams