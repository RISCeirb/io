/*
 * File: consts.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-05-16 01:40:50 pm                                       *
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

  def STATUS    = "h000"
  def CONFIG    = "h004"
  def CYCLE     = "h008"
  def ADDR      = "h00c"
  def CREQ      = "h010"
  def DREQ      = "h018"
  def READ      = "h020"
}

// ******************************
//            INTERNAL
// ******************************
object I2cFSM extends ChiselEnum {
  val s0IDLE, s1START, s2ADDR, s3RW, s4AACK, s5DATA, s6DACK, s7END, s8STOP, s9DELAY = Value
}

object BIT {
  def IDLE  = 1
  def START = 0
  def ACK   = 0
  def NACK  = 1
  def STOP  = 0
}

object IRQ {
  def NBIT  = 2

  def B1    = 0.U(NBIT.W)
  def B2    = 1.U(NBIT.W)
  def B4    = 2.U(NBIT.W)
  def B8    = 3.U(NBIT.W)
}