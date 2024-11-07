/*
 * File: consts.scala                                                          *
 * Created Date: 2023-09-11 04:45:33 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2024-07-09 10:44:02 am                                       *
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


object RES {
  def NBIT: Int = 2

  def P480: UInt = 0.U(NBIT.W)
  def P600: UInt = 1.U(NBIT.W)
  def P720: UInt = 2.U(NBIT.W)
  def P1080: UInt = 3.U(NBIT.W)
}

abstract class TimingRef {
  def HBPORCH: Int
  def HAPX: Int
  def HFPORCH: Int
  def HSYNC: Int
  def HPX: Int

  def VBPORCH: Int
  def VAPX: Int
  def VFPORCH: Int
  def VSYNC: Int
  def VPX: Int

  def NPX: Int = HAPX * VAPX
}

object P480 extends TimingRef {  
  def HBPORCH: Int = 48
  def HAPX: Int = 640
  def HFPORCH: Int = 16
  def HSYNC: Int = 96
  def HPX: Int = 800

  def VBPORCH: Int = 33
  def VAPX: Int = 480
  def VFPORCH: Int = 10
  def VSYNC: Int = 2
  def VPX: Int = 525
}

object P600 extends TimingRef {  
  def HBPORCH: Int = 88
  def HAPX: Int = 800
  def HFPORCH: Int = 40
  def HSYNC: Int = 128
  def HPX: Int = 1056

  def VBPORCH: Int = 23
  def VAPX: Int = 600
  def VFPORCH: Int = 1
  def VSYNC: Int = 4
  def VPX: Int = 628
}

object P720 extends TimingRef {  
  def VBPORCH: Int = 20
  def VAPX: Int = 720
  def VFPORCH: Int = 5
  def VSYNC: Int = 5
  def VPX: Int = 750

  def HBPORCH: Int = 220
  def HAPX: Int = 1280
  def HFPORCH: Int = 110
  def HSYNC: Int = 40
  def HPX: Int = 1650
}

object P1080 extends TimingRef {  
  def VBPORCH: Int = 36
  def VAPX: Int = 1080
  def VFPORCH: Int = 4
  def VSYNC: Int = 5
  def VPX: Int = 1125

  def HBPORCH: Int = 148
  def HAPX: Int = 1920
  def HFPORCH: Int = 88
  def HSYNC: Int = 44
  def HPX: Int = 2200
}
