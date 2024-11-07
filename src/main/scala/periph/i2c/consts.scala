/*
 * File: consts.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-09-03 01:16:58 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.i2c


import chisel3._
import chisel3.util._
import scala.math._


// ******************************
//            ADDRESS
// ******************************
object ADDR {
  def RANGE     = 0x80
  def NBIT      = log2Ceil(RANGE)

  def CONFIG    = "h000"
  def CYCLE     = "h004"
  def STATUS    = "h008"
  def ADDR      = "h010"
  def CMD       = "h020"
  def RX_DATA   = "h030"
  def TX_DATA   = "h038"
}

// ******************************
//            INTERNAL
// ******************************
object I2cFSM extends ChiselEnum {
  val s0IDLE, s1START, s2ADDR, s3RW, s4AACK, s5DATA, s6DACK, s7END, s8RESTART, s9SCAN, s10STOP, s11DELAY = Value
}

object BIT {
  def IDLE  = 1
  def START = 0
  def ACK   = 0
  def NACK  = 1
  def STOP  = 0
}

object OP {
  def NBIT  = 2

  def READ  = 0.U(NBIT.W)
  def WRITE = 1.U(NBIT.W)
  def SCAN  = 2.U(NBIT.W)
}

object IRQ {
  def NBIT  = 2

  def BX    = 0.U(NBIT.W)
  def B1    = 1.U(NBIT.W)
  def B2    = 2.U(NBIT.W)
  def B4    = 3.U(NBIT.W)
}