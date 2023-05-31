/*
 * File: consts.scala
 * Created Date: 2023-04-23 04:33:06 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-05-31 08:56:25 am
 * Modified By: Mathieu Escouteloup
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.dma

import chisel3._
import chisel3.util._
import chisel3.experimental.ChiselEnum


object DmaMb4sFSM extends ChiselEnum {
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
  def MB4S      = 1.U(NBIT.W)
}

object SMODE {
  def NBIT      = 3

  def MB4S      = 1.U(NBIT.W)
  def SPI0      = 4.U(NBIT.W)
  def SPI1      = 5.U(NBIT.W)
  def SPI2      = 6.U(NBIT.W)
  def SPI3      = 7.U(NBIT.W)
}
