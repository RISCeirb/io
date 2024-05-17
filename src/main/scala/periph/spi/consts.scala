/*
 * File: consts.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-05-07 07:22:04 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.spi


import chisel3._
import chisel3.util._
import scala.math._


// ******************************
//            ADDRESS
// ******************************
object ADDR {
  def RANGE     = 0x80
  def NBIT      = log2Ceil(RANGE)

  def STATUS    = "h000"
  def CONFIG    = "h004"
  def CYCLE     = "h008"
  def CREQ      = "h010"
  def DREQ      = "h018"
  def READ      = "h020"
}

// ******************************
//            INTERNAL
// ******************************
object SpiFSM extends ChiselEnum {
  val s0IDLE, s1SYNC, s2DATA, s3END, s4DELAY, s5SCLK = Value
}

object MODE {
  def NBIT  = 2
  def X     = 0

  def AUTO  = 0.U(NBIT.W)
  def BASE  = 1.U(NBIT.W)
  def DUAL  = 2.U(NBIT.W)
  def QUAD  = 3.U(NBIT.W)
}

object CMD {
  def NBIT  = 3
  def X     = 0

  def NO    = 0.U(NBIT.W)
  def R     = 1.U(NBIT.W)
  def W     = 2.U(NBIT.W)
  def RW    = 3.U(NBIT.W)
  def D     = 4.U(NBIT.W)
}

object IRQ {
  def NBIT  = 2

  def B1    = 0.U(NBIT.W)
  def B2    = 1.U(NBIT.W)
  def B4    = 2.U(NBIT.W)
  def B8    = 3.U(NBIT.W)
}