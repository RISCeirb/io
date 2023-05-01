/*
 * File: consts.scala                                                          *
 * Created Date: 2023-04-23 04:33:06 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-04-30 01:48:32 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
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

object DmaSpiFlashFSM extends ChiselEnum {
  val s0IDLE, s1REQ, s2DATA, s3WAIT = Value
}

object MMODE {
  def NBIT      = 1

  def DATA      = 0.U(NBIT.W)
  def MB4S      = 1.U(NBIT.W)
}

object SMODE {
  def NBIT      = 2

  def MB4S      = 1.U(NBIT.W)
  def SPI_FLASH = 2.U(NBIT.W)
}
