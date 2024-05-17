/*
 * File: consts.scala                                                          *
 * Created Date: 2023-04-23 04:33:06 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-05-04 08:03:01 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.dma

import chisel3._
import chisel3.util._


// ******************************
//            ADDRESS
// ******************************
object ADDR {
  def RANGE     = 0x100
  def NBIT      = log2Ceil(RANGE)

  def STATUS    = "h000"
  def CONFIG    = "h004"
  def HART      = "h008"
  def HARTH     = "h00c"
  def MADDR     = "h010"
  def MADDRH    = "h014"
  def SADDR     = "h018"
  def SADDRH    = "h01c"
  def OFFSET    = "h020"
  def OFFSETH   = "h024"
  def DATA      = "h040"
  def DATA0     = "h040"
  def DATA0H    = "h044"
  def DATA1     = "h048"
  def DATA1H    = "h04c"
  def DATA2     = "h050"
  def DATA2H    = "h054"
  def DATA3     = "h058"
  def DATA3H    = "h05c"
  def CMD0      = "h080"
  def CMD1      = "h084"
}

// ******************************
//            INTERNAL
// ******************************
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
