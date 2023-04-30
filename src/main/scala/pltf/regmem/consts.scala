/*
 * File: consts.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-04-30 10:41:35 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.pltf.regmem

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
  def NBIT = 28

  // PLIC
  def PLIC_SIP              = "h0000000"
  def PLIC_IP               = "h0001000"
  def PLIC_ATTR             = "h0001400"
  def PLIC_EN               = "h0002000"
  def PLIC_THRESHOLD        = "h0200000"
  def PLIC_CLAIM            = "h0200004"

  // GPIO (First A)   
  def GPIOA_MAX             = 8 
  def GPIOA_NBYTE           = 0x80
  def GPIOA_ENO             = "h4010000"
  def GPIOA_REG             = "h4010004"
  def GPIOA_SET             = "h4010008"
  def GPIOA_RST             = "h401000c"

  // PTimer (First 0)       
  def PTIMER0_MAX           = 8  
  def PTIMER0_NBYTE         = 0x40
  def PTIMER0_STATUS        = "h4010400"
  def PTIMER0_CONFIG        = "h4010404"
  def PTIMER0_CNT           = "h4010410"
  def PTIMER0_CNTH          = "h4010414"
  def PTIMER0_CMP           = "h4010418"
  def PTIMER0_CMPH          = "h401041c"

  // DMA      
  def DMA_NBYTE             = 0x100
  def DMA_STATUS            = "h4010600"
  def DMA_CONFIG            = "h4010604"
  def DMA_HART              = "h4010608"
  def DMA_HARTH             = "h4010608"
  def DMA_MADDR             = "h4010610"
  def DMA_MADDRH            = "h4010614"
  def DMA_SADDR             = "h4010618"
  def DMA_SADDRH            = "h401061c"
  def DMA_OFFSET            = "h4010620"
  def DMA_OFFSETH           = "h4010624"
  def DMA_DATA              = "h4010640"
  def DMA_DATA0             = "h4010640"
  def DMA_DATA0H            = "h4010644"
  def DMA_DATA1             = "h4010648"
  def DMA_DATA1H            = "h401064c"
  def DMA_DATA2             = "h4010650"
  def DMA_DATA2H            = "h4010654"
  def DMA_DATA3             = "h4010658"
  def DMA_DATA3H            = "h401065c"

  // SPI Flash   
  def SPI_NBYTE             = 0x100
  def SPI_FLASH_STATUS      = "h4010700"
  def SPI_FLASH_CONFIG      = "h4010704"
  def SPI_FLASH_CYCLE       = "h4010708"
  def SPI_FLASH_ADDR        = "h401070c"
  def SPI_FLASH_OFFSET      = "h4010710"
  def SPI_FLASH_CMD         = "h4010720"
  def SPI_FLASH_DATA        = "h4010728"

  // PS/2 Keyboard     
  def PS2_KB_NBYTE          = 0x40
  def PS2_KB_STATUS         = "h4010800"
  def PS2_KB_CONFIG         = "h4010804"
  def PS2_KB_CYCLE          = "h4010808"
  def PS2_KB_DATA           = "h4010810"

  // UART (First 0)     
  def UART0_MAX             = 4
  def UART0_NBYTE           = 0x80
  def UART0_STATUS          = "h4011000"
  def UART0_CONFIG          = "h4011004"
  def UART0_CYCLE           = "h4011008"
  def UART0_DATA            = "h4011010"

  // SPI (First 0)     
  def SPI0_MAX              = 4
  def SPI0_NBYTE            = 0x80
  def SPI0_STATUS           = "h4011200"
  def SPI0_CONFIG           = "h4011204"
  def SPI0_CYCLE            = "h4011208"
  def SPI0_CMD              = "h4011210"
  def SPI0_DATA             = "h4011218"

  // I2C (First 0)     
  def I2C0_MAX              = 4
  def I2C0_NBYTE            = 0x80
  def I2C0_STATUS           = "h4011400"
  def I2C0_CONFIG           = "h4011404"
  def I2C0_CYCLE            = "h4011408"
  def I2C0_ADDR             = "h401140c"
  def I2C0_CMD              = "h4011410"
  def I2C0_DATA             = "h4011418"
}

object PRIV {
  // Software interrupts
  def MSI             = "h4000000"
  def SSI             = "h4001000"
}

object CHAMP {
  // Software interrupts
  def LXSI            = "h4000000"
  def L0SI            = "h4000000"
  def L1SI            = "h4001000"
  def L2SI            = "h4002000"
  def L3SI            = "h4003000"
}