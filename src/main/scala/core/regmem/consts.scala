/*
 * File: consts.scala
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-08-21 02:52:42 pm
 * Modified By: Mathieu Escouteloup
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.regmem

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
  def HPC_TIME          = "h10008"
  def HPC_TIMEH         = "h1000c"
  def HPC_INSTRET       = "h10010"
  def HPC_INSTRETH      = "h10014"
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