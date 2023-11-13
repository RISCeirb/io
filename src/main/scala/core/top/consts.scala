/*
 * File: consts.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-11-11 05:47:17 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core

import chisel3._
import chisel3.util._


// ******************************
//           CONSTANTS
// ******************************
object CST {
  def MAXCTIMER     = 8
  def MAXSCRATCH    = 32
}

// ******************************
//        REGISTER ADDRESSES
// ******************************
object COMMON {
  def NBIT = 20    

  // Core timer
  def CTIMER_MAX        = 8  
  def CTIMER_NBYTE      = 0x40
  def CTIMER_STATUS     = "h00200"
  def CTIMER_CONFIG     = "h00204"
  def CTIMER_CNT        = "h00210"
  def CTIMER_CNTH       = "h00214"
  def CTIMER_CMP        = "h00218"
  def CTIMER_CMPH       = "h0021c"

  // Scratch
  def SCRATCH           = "h400"

  // HPC
  def HPC_CYCLE         = "h10000"
  def HPC_CYCLEH        = "h10004"
  def HPC_INSTRET       = "h10008"
  def HPC_INSTRETH      = "h1000c"
  def HPC_TIME          = "h10010"
  def HPC_TIMEH         = "h10014"
  def HPC_ALU           = "h10018"
  def HPC_ALUH          = "h1001c"
  def HPC_BRU           = "h10020"
  def HPC_BRUH          = "h10024"
  def HPC_I16           = "h10028"
  def HPC_I16H          = "h1002c"
  def HPC_I32           = "h10030"
  def HPC_I32H          = "h10034"
  def HPC_LD            = "h10038"
  def HPC_LDH           = "h1003c"
  def HPC_ST            = "h10040"
  def HPC_STH           = "h10044"
  def HPC_RDCYCLE       = "h10048"
  def HPC_RDCYCLEH      = "h1004c"
  def HPC_MISPRED       = "h10050"
  def HPC_MISPREDH      = "h10054"
  def HPC_EIMISALIGN    = "h10058"
  def HPC_EIMISALIGNH   = "h1005c"
  def HPC_EFETCH        = "h10060"
  def HPC_EFETCHH       = "h10064"
  def HPC_ECOMMIT       = "h10068"
  def HPC_ECOMMITH      = "h1006c"
  def HPC_RPORT0        = "h10070"
  def HPC_RPORT0H       = "h10074"
  def HPC_RPORT1        = "h10078"
  def HPC_RPORT1H       = "h1007c"
  def HPC_RPORT2        = "h10080"
  def HPC_RPORT2H       = "h10084"
  def HPC_CALL          = "h10088"
  def HPC_CALLH         = "h1008c"
  def HPC_RET           = "h10090"
  def HPC_RETH          = "h10094"
  def HPC_JAL           = "h10098"
  def HPC_JALH          = "h1009c"
  def HPC_JALR          = "h100a0"
  def HPC_JALRH         = "h100a4"
  def HPC_WAITSRC       = "h100a8"
  def HPC_WAITSRCH      = "h100ac"
  def HPC_IPART         = "h100b0"
  def HPC_IPARTH        = "h100b4"
  def HPC_CFLUSH        = "h100b8"
  def HPC_CFLUSHH       = "h100bc"
  def HPC_L1IHIT        = "h100c0"
  def HPC_L1IHITH       = "h100c4"
  def HPC_L1IMISS       = "h100c8"
  def HPC_L1IMISSH      = "h100cc"
  def HPC_L1IPFTCH      = "h100d0"
  def HPC_L1IPFTCHH     = "h100d4"
  def HPC_L1DHIT        = "h100d8"
  def HPC_L1DHITH       = "h100dc"
  def HPC_L1DMISS       = "h100e0"
  def HPC_L1DMISSH      = "h100e4"
  def HPC_L1DPFTCH      = "h100e8"
  def HPC_L1DPFTCHH     = "h100ec"
  def HPC_L2HIT         = "h100f0"
  def HPC_L2HITH        = "h100f4"
  def HPC_L2MISS        = "h100f8"
  def HPC_L2MISSH       = "h100fc"
  def HPC_L2PFTCH       = "h10100"
  def HPC_L2PFTCHH      = "h10104"
  def HPC_W100INSTRET   = "h10108"
  def HPC_W100INSTRETH  = "h1010c"
  def HPC_W100RDCYCLE   = "h10110"
  def HPC_W100RDCYCLEH  = "h10114"
  def HPC_W100CFLUSH    = "h10118"
  def HPC_W100CFLUSHH   = "h1011c"
}

object PRIV {
  // Machine timer
  def MTIMER_NBYTE      = 0x40
  def MTIMER_STATUS     = "h00000"
  def MTIMER_CONFIG     = "h00004"
  def MTIMER_CNT        = "h00010"
  def MTIMER_CNTH       = "h00014"
  def MTIMER_CMP        = "h00018"
  def MTIMER_CMPH       = "h0001c"
}

object CHAMP {
  // Level 0 timer
  def L0TIMER_NBYTE      = 0x40
  def L0TIMER_STATUS     = "h00000"
  def L0TIMER_CONFIG     = "h00004"
  def L0TIMER_CNT        = "h00010"
  def L0TIMER_CNTH       = "h00014"
  def L0TIMER_CMP        = "h00018"
  def L0TIMER_CMPH       = "h0001c"

  // Level 1 timer
  def L1TIMER_NBYTE      = 0x40
  def L1TIMER_STATUS     = "h00020"
  def L1TIMER_CONFIG     = "h00024"
  def L1TIMER_CNT        = "h00030"
  def L1TIMER_CNTH       = "h00034"
  def L1TIMER_CMP        = "h00038"
  def L1TIMER_CMPH       = "h0003c"
}