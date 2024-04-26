/*
 * File: consts.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-04-23 06:27:35 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._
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

object TXSTATE {
  def NBIT  = 2
  def X     = 0

  def FREE  = 0.U(NBIT.W)
  def LOCK  = 1.U(NBIT.W)
  def WAIT  = 2.U(NBIT.W)
  def FIRE  = 3.U(NBIT.W)
}

object EthMacTxFSM extends ChiselEnum {
  val s0IDLE, s1PRE, s2SFD, s3DST, s4SRC, s5TYPE, s6DATA, s7PAD, s8FCS, s9IPG, s10RAW = Value
}

object RXSTATE {
  def NBIT  = 2
  def X     = 0

  def FREE  = 0.U(NBIT.W)
  def WRITE = 1.U(NBIT.W)
  def WAIT  = 2.U(NBIT.W)
  def LOCK  = 3.U(NBIT.W)
}

object EthMacRxFSM extends ChiselEnum {
  val s0IDLE, s1PRE, s2DST, s3BYTE, s4RAW, s5IPG = Value
}

object WEN {
  def N             = 159

  def ETH           = 0
  def STATUS        = ETH + 0
  def CONFIG        = ETH + 1
  def MAC           = ETH + 2
  def MAC0          = ETH + 2
  def MAC1          = ETH + 3
  def FCS_INIT      = ETH + 4
  def FCS_POLY      = ETH + 5
  def FCS_CMP       = ETH + 6
  def IPG           = ETH + 7

  def MDIO          = 8
  def MDIO_STATUS   = MDIO + 0
  def MDIO_CONFIG   = MDIO + 1
//  def MDIO_CMD      = MDIO + 2
//  def MDIO_DATA     = MDIO + 3
//  def MDIO_READ     = MDIO + 4

  def TX            = 10
  def TX_STATUS     = TX + 0
  def TX_CONFIG     = TX + 1
  def TX_DPAD       = TX + 2
  def TX_FLOW_DEPTH = TX + 3
  def TX_FLOW_SIZE  = TX + 4
//  def TX_FLOW_DATA  = TX + 5
  def TX_BUF_DEPTH  = TX + 5
  def TX_BUF_RSLCT  = TX + 6
  def TX_BUF_RCNT   = TX + 7
  def TX_BUF_STATE  = TX + 8
  def TX_BUF_STATE0 = TX + 8
  def TX_BUF_STATE1 = TX + 9
  def TX_BUF_START  = TX + 10
  def TX_BUF_SIZE   = TX + 42
//  def TX_BUF_DATA  = TX + 

  def RX            = 85
  def RX_STATUS     = RX + 0
  def RX_CONFIG     = RX + 1
  def RX_FLOW_DEPTH = RX + 2
  def RX_FLOW_SIZE  = RX + 3
  def RX_BUF_DEPTH  = RX + 4
  def RX_BUF_WSLCT  = RX + 5
  def RX_BUF_WCNT   = RX + 6
  def RX_BUF_STATE  = RX + 7
  def RX_BUF_STATE0 = RX + 7
  def RX_BUF_STATE1 = RX + 8
  def RX_BUF_START  = RX + 9
  def RX_BUF_SIZE   = RX + 41
}