/*
 * File: consts.scala
 * Created Date: 2023-04-23 04:33:06 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-05-31 09:51:58 am
 * Modified By: Mathieu Escouteloup
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.dma

import chisel3._
import chisel3.util._
import chisel3.experimental.ChiselEnum


object DmaMilkFSM extends ChiselEnum {
  val s0IDLE, s1READ, s2WRITE, s3WAIT = Value
}

object DmaDataFSM extends ChiselEnum {
  val s0IDLE, s1WRITE, s2WAIT = Value
}

object DmaSpiFSM extends ChiselEnum {
  val s0IDLE, s1CMD, s2ADDR, s3DATA, s4WAIT = Value
}

object MMODE {
  def NBIT      = 1

  def DATA      = 0.U(NBIT.W)
  def MILK      = 1.U(NBIT.W)
}

object SMODE {
  def NBIT      = 3

  def MILK      = 1.U(NBIT.W)
  def SPI0      = 4.U(NBIT.W)
  def SPI1      = 5.U(NBIT.W)
  def SPI2      = 6.U(NBIT.W)
  def SPI3      = 7.U(NBIT.W)
}

// ******************************
//        REGISTER ADDRESSES
// ******************************
object ADDR {
  def NBIT      = 28

  def NBYTE     = 0x100
  def STATUS    = "h0000000"
  def CONFIG    = "h0000004"
  def HART      = "h0000008"
  def HARTH     = "h0000008"
  def MADDR     = "h0000010"
  def MADDRH    = "h0000014"
  def SADDR     = "h0000018"
  def SADDRH    = "h000001c"
  def OFFSET    = "h0000020"
  def OFFSETH   = "h0000024"
  def DATA      = "h0000040"
  def DATA0     = "h0000040"
  def DATA0H    = "h0000044"
  def DATA1     = "h0000048"
  def DATA1H    = "h000004c"
  def DATA2     = "h0000050"
  def DATA2H    = "h0000054"
  def DATA3     = "h0000058"
  def DATA3H    = "h000005c"
  def CMD0      = "h0000080"
  def CMD1      = "h0000084"
}
