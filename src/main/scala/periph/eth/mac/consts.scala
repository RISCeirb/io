/*
 * File: consts.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-07-03 04:10:36 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._
import chisel3.experimental.ChiselEnum
import scala.math._


object EthMacMdioFSM extends ChiselEnum {
  val s0INIT, s1IDLE, s2START, s3CODE, s4PHY, s5REG, s6TURN, s7READ, s8SEND, s9WRITE = Value
}

object MDIO {
  def START = "b10".U(2.W)
  def READ  = "b01".U(2.W)
  def WRITE = "b10".U(2.W)
  def TURN  = "b00".U(2.W)
}

object EthMacRxFSM extends ChiselEnum {
  val s0IDLE, s1PRE, s2DST, s3BYTE, s4IPG, s5RAW = Value
}
/*
object EthMacTxFSM extends ChiselEnum {
  val s0IDLE, s1PRE, s2SFD, s3DST, s4SRC, s5TYPE, s6DATA, s7PAD, s8FCS, s9IPG, s10RAW = Value
}*/

object EthMacTxFSM extends ChiselEnum {
  val s0IDLE, s1PRE, s2SFD, s3DST, s4SRC, s5TYPE, s6DATA, s7PAD, s8FCS, s9IPG, s10RAW = Value
}