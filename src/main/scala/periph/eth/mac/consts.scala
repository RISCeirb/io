/*
 * File: consts.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-06-15 09:11:45 am                                       *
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


// ******************************
//            ADDRESS
// ******************************
object ADDR {
  def RANGE           = 0x40000
  def NBIT            = log2Ceil(RANGE)

  def CONFIG          = "h00000"
  def STATUS          = "h00004"
  def MAC             = "h00008"
  def MAC0            = "h00008"
  def MAC1            = "h0000c"
  def FCS_INIT        = "h00010"
  def FCS_POLY        = "h00014"
  def FCS_CMP         = "h00018"
  def IPG             = "h0001c"

  def MDIO_CONFIG     = "h00040"
  def MDIO_STATUS     = "h00044"
  def MDIO_CMD        = "h00048"
  def MDIO_DATA       = "h0004c"
  def MDIO_READ       = "h00050"

  def RX_CONFIG       = "h01000"
  def RX_STATUS       = "h01004"
  def RX_FLOW_DEPTH   = "h01010"
  def RX_FLOW_SIZE    = "h01014"
  def RX_FLOW_DATA    = "h01018"
  def RX_BUF_DEPTH    = "h01040"
  def RX_BUF_WSLCT    = "h01044"
  def RX_BUF_WCNT     = "h01048"
  def RX_BUF_RSLCT    = "h0104c"
  def RX_BUF_STATE    = "h01050"
  def RX_BUF_STATE0   = "h01050"
  def RX_BUF_STATE1   = "h01054"
  def RX_BUF_START    = "h01100"
  def RX_BUF_SIZE     = "h01180"

  def TX_CONFIG       = "h02000"
  def TX_STATUS       = "h02004"
  def TX_DPAD         = "h02008"
  def TX_FLOW_DEPTH   = "h02010"
  def TX_FLOW_SIZE    = "h02014"
  def TX_FLOW_DATA    = "h02018"
  def TX_BUF_DEPTH    = "h02040"
  def TX_BUF_RSLCT    = "h02044"
  def TX_BUF_RCNT     = "h02048"
  def TX_BUF_WSLCT    = "h0204c"
  def TX_BUF_STATE    = "h02050"
  def TX_BUF_STATE0   = "h02050"
  def TX_BUF_STATE1   = "h02054"
  def TX_BUF_START    = "h02100"
  def TX_BUF_SIZE     = "h02180"

  def RX_BUF_DATA     = "h20000"
  def TX_BUF_DATA     = "h30000"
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
