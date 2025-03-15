/*
 * File: consts.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-02-15 11:30:14 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 - 2025 HerdWare                                          *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.uart

import chisel3._
import chisel3.util._
import scala.math._


// ******************************
//            ADDRESS
// ******************************
object ADDR {
  def RANGE     = 0x40
  def NBIT      = log2Ceil(RANGE)

  def CONFIG    = "h000"
  def CYCLE     = "h004"
  def STATUS    = "h008"
  def RX_DATA   = "h010"
  def TX_DATA   = "h018"
  def FILTER    = "h030"
}

// ******************************
//            INTERNAL
// ******************************
object UartFSM extends ChiselEnum {
  val s0IDLE, s1START, s2DATA, s3PARITY, s4STOP0, s5STOP1, s6END = Value
}

object BIT {
  def IDLE  = 1
  def START = 0
  def STOP  = 1
}

object IRQ {
  def NBIT  = 3

  def B0    = 0.U(NBIT.W)
  def B1    = 1.U(NBIT.W)
  def B2    = 2.U(NBIT.W)
  def B4    = 3.U(NBIT.W)
  def B8    = 4.U(NBIT.W)
}