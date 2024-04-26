/*
 * File: consts.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-04-23 03:56:14 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.pltf

import chisel3._
import chisel3.util._


// ******************************
//           CONSTANTS
// ******************************
object CST {
  def MAXGPIO     = 256
  def MAXPTIMER   = 8
  def MAXUART     = 4
  def MAXSPI      = 4
  def MAXI2C      = 4
}

// ******************************
//        REGISTER ADDRESSES
// ******************************
object COMMON {
  def NBIT = 27

  // PLIC
  def PLIC_SIP                = "h0000000"
  def PLIC_IP                 = "h0001000"
  def PLIC_ATTR               = "h0001400"
  def PLIC_EN                 = "h0002000"
  def PLIC_THRESHOLD          = "h0200000"
  def PLIC_CLAIM              = "h0200004"

  // PTimer (First 0)        
  def PTIMER0_MAX             = 8  
  def PTIMER0_NBYTE           = 0x40
  def PTIMER0_STATUS          = "h4010000"
  def PTIMER0_CONFIG          = "h4010004"
  def PTIMER0_CNT             = "h4010010"
  def PTIMER0_CNTH            = "h4010014"
  def PTIMER0_CMP             = "h4010018"
  def PTIMER0_CMPH            = "h401001c"  

  // GPIO (First A)   
  def GPIOA_MAX               = 8 
  def GPIOA_NBYTE             = 0x80
  def GPIOA_MODE              = "h4010400"
  def GPIOA_MODE0             = "h4010400"
  def GPIOA_MODE1             = "h4010404"
  def GPIOA_DIN               = "h4010420"
  def GPIOA_DOUT              = "h4010424"
  def GPIOA_DSET              = "h4010428"
  def GPIOA_DRST              = "h401042c"

  // PS/2 Keyboard     
  def PS2_KB_NBYTE            = 0x40
  def PS2_KB_STATUS           = "h4010800"
  def PS2_KB_CONFIG           = "h4010804"
  def PS2_KB_CYCLE            = "h4010808"
  def PS2_KB_DATA             = "h4010810"

  // SPI (First 0)     
  def SPI0_MAX                = 4
  def SPI0_NBYTE              = 0x80
  def SPI0_STATUS             = "h4011000"
  def SPI0_CONFIG             = "h4011004"
  def SPI0_CYCLE              = "h4011008"
  def SPI0_CMD                = "h4011010"
  def SPI0_DATA               = "h4011018"

  // UART (First 0)     
  def UART0_MAX               = 4
  def UART0_NBYTE             = 0x80
  def UART0_STATUS            = "h4011200"
  def UART0_CONFIG            = "h4011204"
  def UART0_CYCLE             = "h4011208"
  def UART0_DATA              = "h4011210"

  // I2C (First 0)     
  def I2C0_MAX                = 4
  def I2C0_NBYTE              = 0x80
  def I2C0_STATUS             = "h4011400"
  def I2C0_CONFIG             = "h4011404"
  def I2C0_CYCLE              = "h4011408"
  def I2C0_ADDR               = "h401140c"
  def I2C0_CMD                = "h4011410"
  def I2C0_DATA               = "h4011418"

  // PWM (First 0)
  def PWM_MAX                 = 32  
  def PWM_NBYTE               = 0x20
  def PWM_STATUS              = "h4011c00"
  def PWM_CONFIG              = "h4011c04"
  def PWM_PRE                 = "h4011c10"
  def PWM_INV                 = "h4011c14"
  def PWM_PERIOD              = "h4011c18"
  def PWM_CNT                 = "h4011c1c"  

  // Scan7s (First 0)
  def SCAN7S_MAX              = 4
  def SCAN7S_NBYTE            = 0x80
  def SCAN7S_STATUS           = "h4012000"
  def SCAN7S_CONFIG           = "h4012004"
  def SCAN7S_CYCLE            = "h4012008"
  def SCAN7S_SEG7             = "h4012010"
  def SCAN7S_SEG70            = "h4012010"
  def SCAN7S_SEG71            = "h4012014"
  def SCAN7S_CONV             = "h4012018"
  def SCAN7S_CONV0            = "h4012018"
  def SCAN7S_CONV1            = "h401201c"

  // Ethernet MAC (First 0)
  def ETH_MAC0_MAX            = 2
  def ETH_MAC0_NBYTE          = 0x40000

  def ETH_MAC0_STATUS         = "h4080000"
  def ETH_MAC0_CONFIG         = "h4080004"
  def ETH_MAC0_MAC            = "h4080008"
  def ETH_MAC0_MAC0           = "h4080008"
  def ETH_MAC0_MAC1           = "h408000c"
  def ETH_MAC0_FCS_INIT       = "h4080010"
  def ETH_MAC0_FCS_POLY       = "h4080014"
  def ETH_MAC0_FCS_CMP        = "h4080018"
  def ETH_MAC0_IPG            = "h408001c"

  def ETH_MAC0_MDIO_STATUS    = "h4080040"
  def ETH_MAC0_MDIO_CONFIG    = "h4080044"
  def ETH_MAC0_MDIO_CMD       = "h4080048"
  def ETH_MAC0_MDIO_DATA      = "h408004c"
  def ETH_MAC0_MDIO_READ      = "h4080050"

  def ETH_MAC0_TX_STATUS      = "h4081000"
  def ETH_MAC0_TX_CONFIG      = "h4081004"
  def ETH_MAC0_TX_DPAD        = "h4081008"
  def ETH_MAC0_TX_FLOW_DEPTH  = "h4081010"
  def ETH_MAC0_TX_FLOW_SIZE   = "h4081014"
  def ETH_MAC0_TX_FLOW_DATA   = "h4081018"
  def ETH_MAC0_TX_BUF_DEPTH   = "h4081040"
  def ETH_MAC0_TX_BUF_RSLCT   = "h4081044"
  def ETH_MAC0_TX_BUF_RCNT    = "h4081048"
  def ETH_MAC0_TX_BUF_STATE   = "h4081050"
  def ETH_MAC0_TX_BUF_STATE0  = "h4081050"
  def ETH_MAC0_TX_BUF_STATE1  = "h4081054"
  def ETH_MAC0_TX_BUF_START   = "h4081100"
  def ETH_MAC0_TX_BUF_SIZE    = "h4081180"

  def ETH_MAC0_RX_STATUS      = "h4082000"
  def ETH_MAC0_RX_CONFIG      = "h4082004"
  def ETH_MAC0_RX_FLOW_DEPTH  = "h4082010"
  def ETH_MAC0_RX_FLOW_SIZE   = "h4082014"
  def ETH_MAC0_RX_FLOW_DATA   = "h4082018"
  def ETH_MAC0_RX_BUF_DEPTH   = "h4082040"
  def ETH_MAC0_RX_BUF_WSLCT   = "h4082044"
  def ETH_MAC0_RX_BUF_WCNT    = "h4082048"
  def ETH_MAC0_RX_BUF_STATE   = "h4082050"
  def ETH_MAC0_RX_BUF_STATE0  = "h4082050"
  def ETH_MAC0_RX_BUF_STATE1  = "h4082054"
  def ETH_MAC0_RX_BUF_START   = "h4082100"
  def ETH_MAC0_RX_BUF_SIZE    = "h4082180"

  def ETH_MAC0_TX_BUF_DATA    = "h40a0000"
  def ETH_MAC0_RX_BUF_DATA    = "h40b0000"
  
  // Data 32
  def D32_MAX                 = 8
  def D32_NBYTE               = 0x10
  def D32_IN_VALID            = "h4800000"
  def D32_IN_DATA             = "h4800004"
  def D32_OUT_READY           = "h4800008"
  def D32_OUT_DATA            = "h480000c"
}

object PRIV {
  // Software interrupts
  def MSI             = "h4000000"
  def SSI             = "h4001000"
}