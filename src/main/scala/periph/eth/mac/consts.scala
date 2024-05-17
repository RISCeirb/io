/*
 * File: consts.scala
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-05-01 12:01:22 pm
 * Modified By: Mathieu Escouteloup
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


// ******************************
//            ADDRESS
// ******************************
object ADDR {
  def RANGE           = 0x40000
  def NBIT            = log2Ceil(RANGE)

  def STATUS          = "h00000"
  def CONFIG          = "h00004"
  def MAC             = "h00008"
  def MAC0            = "h00008"
  def MAC1            = "h0000c"
  def FCS_INIT        = "h00010"
  def FCS_POLY        = "h00014"
  def FCS_CMP         = "h00018"
  def IPG             = "h0001c"

  def MDIO_STATUS     = "h00040"
  def MDIO_CONFIG     = "h00044"
  def MDIO_CMD        = "h00048"
  def MDIO_DATA       = "h0004c"
  def MDIO_READ       = "h00050"

  def TX_STATUS       = "h01000"
  def TX_CONFIG       = "h01004"
  def TX_DPAD         = "h01008"
  def TX_FLOW_DEPTH   = "h01010"
  def TX_FLOW_SIZE    = "h01014"
  def TX_FLOW_DATA    = "h01018"
  def TX_BUF_DEPTH    = "h01040"
  def TX_BUF_RSLCT    = "h01044"
  def TX_BUF_RCNT     = "h01048"
  def TX_BUF_WSLCT    = "h0104c"
  def TX_BUF_STATE    = "h01050"
  def TX_BUF_STATE0   = "h01050"
  def TX_BUF_STATE1   = "h01054"
  def TX_BUF_START    = "h01100"
  def TX_BUF_SIZE     = "h01180"

  def RX_STATUS       = "h02000"
  def RX_CONFIG       = "h02004"
  def RX_FLOW_DEPTH   = "h02010"
  def RX_FLOW_SIZE    = "h02014"
  def RX_FLOW_DATA    = "h02018"
  def RX_BUF_DEPTH    = "h02040"
  def RX_BUF_WSLCT    = "h02044"
  def RX_BUF_WCNT     = "h02048"
  def RX_BUF_RSLCT    = "h0204c"
  def RX_BUF_STATE    = "h02050"
  def RX_BUF_STATE0   = "h02050"
  def RX_BUF_STATE1   = "h02054"
  def RX_BUF_START    = "h02100"
  def RX_BUF_SIZE     = "h02180"

  def TX_BUF_DATA     = "h20000"
  def RX_BUF_DATA     = "h30000"
}

// ******************************
//            INTERNAL
// ******************************
object RSRC {
  def RDATA   = "b00".U(2.W)
  def RX_BUF  = "b01".U(2.W)
  def TX_BUF  = "b10".U(2.W)
}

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
  def N             = 161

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
  def TX_BUF_WSLCT  = TX + 8
  def TX_BUF_STATE  = TX + 9
  def TX_BUF_STATE0 = TX + 9
  def TX_BUF_STATE1 = TX + 10
  def TX_BUF_START  = TX + 11
  def TX_BUF_SIZE   = TX + 43
//  def TX_BUF_DATA  = TX + 

  def RX            = 86
  def RX_STATUS     = RX + 0
  def RX_CONFIG     = RX + 1
  def RX_FLOW_DEPTH = RX + 2
  def RX_FLOW_SIZE  = RX + 3
  def RX_BUF_DEPTH  = RX + 4
  def RX_BUF_WSLCT  = RX + 5
  def RX_BUF_WCNT   = RX + 6
  def RX_BUF_RSLCT  = RX + 7
  def RX_BUF_STATE  = RX + 8
  def RX_BUF_STATE0 = RX + 8
  def RX_BUF_STATE1 = RX + 9
  def RX_BUF_START  = RX + 10
  def RX_BUF_SIZE   = RX + 42
}
