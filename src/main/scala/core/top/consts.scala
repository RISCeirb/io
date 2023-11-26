/*
 * File: consts.scala
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-11-14 04:38:17 pm
 * Modified By: Mathieu Escouteloup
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
  def CTIMER_MAX            = 8  
  def CTIMER_NBYTE          = 0x40
  def CTIMER_STATUS         = "h00200"
  def CTIMER_CONFIG         = "h00204"
  def CTIMER_CNT            = "h00210"
  def CTIMER_CNTH           = "h00214"
  def CTIMER_CMP            = "h00218"
  def CTIMER_CMPH           = "h0021c"

  // Scratch
  def SCRATCH               = "h400"

  // HPM 
  def HPM_STATUS            = "h10000"
  def HPM_CONFIG            = "h10004"

  // HPC Base counters
  def HPC_BASE              = "h10100"
  def HPC_CYCLE             = "h10100"
  def HPC_CYCLEH            = "h10104"
  def HPC_TIME              = "h10108"
  def HPC_TIMEH             = "h1010c"
  def HPC_INSTRET           = "h10110"
  def HPC_INSTRETH          = "h10114"

  // HPC Instruction: type
  def HPC_INSTR_TYPE        = "h10400"
  def HPC_ALU               = "h10400"
  def HPC_ALUH              = "h10404"
  def HPC_BRU               = "h10408"
  def HPC_BRUH              = "h1040c"
  def HPC_MUL               = "h10410"
  def HPC_MULH              = "h10414"
  def HPC_DIV               = "h10418"
  def HPC_DIVH              = "h1041c"
  def HPC_LD                = "h10420"
  def HPC_LDH               = "h10424"
  def HPC_ST                = "h10428"
  def HPC_STH               = "h1042c"
  def HPC_BR                = "h10430"
  def HPC_BRH               = "h10434"
  def HPC_BRFOR             = "h10438"
  def HPC_BRFORH            = "h1043c"
  def HPC_BRBACK            = "h10440"
  def HPC_BRBACKH           = "h10444"
  def HPC_JAL               = "h10448"
  def HPC_JALH              = "h1044c"
  def HPC_JALR              = "h10450"
  def HPC_JALRH             = "h10454"
  def HPC_CALL              = "h10458"
  def HPC_CALLH             = "h1045c"
  def HPC_RET               = "h10460"
  def HPC_RETH              = "h10464"
  def HPC_RDCYCLE           = "h10468"
  def HPC_RDCYCLEH          = "h1046c"
  def HPC_CFLUSH            = "h10470"
  def HPC_CFLUSHH           = "h10474"

  // HPC Instruction: extension
  def HPC_INSTR_EXT         = "h10800"

  // HPC Instruction: information
  def HPC_INSTR_INFO        = "h10c00"
  def HPC_I16               = "h10c00"
  def HPC_I16H              = "h10c04"
  def HPC_I32               = "h10c08"
  def HPC_I32H              = "h10c0c"
  def HPC_RPORT0            = "h10c10"
  def HPC_RPORT0H           = "h10c14"
  def HPC_RPORT1            = "h10c18"
  def HPC_RPORT1H           = "h10c1c"
  def HPC_RPORT2            = "h10c20"
  def HPC_RPORT2H           = "h10c24"

  // HPC Pipeline: event
  def HPC_PIPE_EVENT        = "h11000"
  def HPC_BRTAKEN           = "h11000"
  def HPC_BRTAKENH          = "h11004"
  def HPC_BRFORTAKEN        = "h11008"
  def HPC_BRFORTAKENH       = "h1100c"
  def HPC_BRBACKTAKEN       = "h11010"
  def HPC_BRBACKTAKENH      = "h11014"
  def HPC_BRNOT             = "h11018"
  def HPC_BRNOTH            = "h1101c"
  def HPC_BRFORNOT          = "h11020"
  def HPC_BRFORNOTH         = "h11024"
  def HPC_BRBACKNOT         = "h11028"
  def HPC_BRBACKNOTH        = "h1102c"
  def HPC_MISPRED           = "h11030"
  def HPC_MISPREDH          = "h11034"
  def HPC_MISBR             = "h11038"
  def HPC_MISBRH            = "h1103c"
  def HPC_MISBRTAKEN        = "h11040"
  def HPC_MISBRTAKENH       = "h11044"
  def HPC_MISBRFORTAKEN     = "h11048"
  def HPC_MISBRFORTAKENH    = "h1104c"
  def HPC_MISBRBACKTAKEN    = "h11050"
  def HPC_MISBRBACKTAKENH   = "h11054"
  def HPC_MISBRNOT          = "h11058"
  def HPC_MISBRNOTH         = "h1105c"
  def HPC_MISBRFORNOT       = "h11060"
  def HPC_MISBRFORNOTH      = "h11064"
  def HPC_MISBRBACKNOT      = "h11068"
  def HPC_MISBRBACKNOTH     = "h1106c"
  def HPC_MISJALR           = "h11070"
  def HPC_MISJALRH          = "h11074"
  def HPC_MISCALL           = "h11078"
  def HPC_MISCALLH          = "h1107c"
  def HPC_MISRET            = "h11080"
  def HPC_MISRETH           = "h11084"
  def HPC_IPART             = "h11088"
  def HPC_IPARTH            = "h1108c"
  def HPC_IFULL             = "h11090"
  def HPC_IFULLH            = "h11094"
  def HPC_IDEAD             = "h11098"
  def HPC_IDEADH            = "h1109c"

  // HPC Pipeline: wait
  def HPC_PIPE_WAIT         = "h11400"
  def HPC_WAITSRC           = "h11400"
  def HPC_WAITSRCH          = "h11404"
  def HPC_WAITMUL           = "h11408"
  def HPC_WAITMULH          = "h1140c"
  def HPC_WAITDIV           = "h11410"
  def HPC_WAITDIVH          = "h11414"
  def HPC_WAITDREQ          = "h11418"
  def HPC_WAITDREQH         = "h1141c"
  def HPC_WAITDACK          = "h11420"
  def HPC_WAITDACKH         = "h11424"

  // HPC Pipeline: empty
  def HPC_PIPE_EMPTY        = "h11800"
  def HPC_EIMISALIGN        = "h11800"
  def HPC_EIMISALIGNH       = "h11804"
  def HPC_EFETCH            = "h11808"
  def HPC_EFETCHH           = "h1180c"
  def HPC_ECOMMIT           = "h11810"
  def HPC_ECOMMITH          = "h11814"

  // HPC Memory: cache
  def HPC_MEM_CACHE         = "h11c00"
  def HPC_L1IHIT            = "h11c00"
  def HPC_L1IHITH           = "h11c04"
  def HPC_L1IMISS           = "h11c08"
  def HPC_L1IMISSH          = "h11c0c"
  def HPC_L1IPFTCH          = "h11c10"
  def HPC_L1IPFTCHH         = "h11c14"
  def HPC_L1DHIT            = "h11c18"
  def HPC_L1DHITH           = "h11c1c"
  def HPC_L1DMISS           = "h11c20"
  def HPC_L1DMISSH          = "h11c24"
  def HPC_L1DPFTCH          = "h11c28"
  def HPC_L1DPFTCHH         = "h11c2c"
  def HPC_L2HIT             = "h11c30"
  def HPC_L2HITH            = "h11c34"
  def HPC_L2MISS            = "h11c38"
  def HPC_L2MISSH           = "h11c3c"
  def HPC_L2PFTCH           = "h11c40"
  def HPC_L2PFTCHH          = "h11c44"

  // HPC Time window
  def HPC_WTIME             = "h12000"
  def HPC_W100INSTRET       = "h12000"
  def HPC_W100INSTRETH      = "h12004"
  def HPC_W100RDCYCLE       = "h12008"
  def HPC_W100RDCYCLEH      = "h1200c"
  def HPC_W100CFLUSH        = "h12010"
  def HPC_W100CFLUSHH       = "h12014"

  // HPC Others
  def HPC_OTHERS            = "h13000"
}

object PRIV {
  // Machine timer
  def MTIMER_NBYTE          = 0x40
  def MTIMER_STATUS         = "h00000"
  def MTIMER_CONFIG         = "h00004"
  def MTIMER_CNT            = "h00010"
  def MTIMER_CNTH           = "h00014"
  def MTIMER_CMP            = "h00018"
  def MTIMER_CMPH           = "h0001c"
}

object CHAMP {
  // Level 0 timer
  def L0TIMER_NBYTE         = 0x40
  def L0TIMER_STATUS        = "h00000"
  def L0TIMER_CONFIG        = "h00004"
  def L0TIMER_CNT           = "h00010"
  def L0TIMER_CNTH          = "h00014"
  def L0TIMER_CMP           = "h00018"
  def L0TIMER_CMPH          = "h0001c"

  // Level 1 timer
  def L1TIMER_NBYTE         = 0x40
  def L1TIMER_STATUS        = "h00020"
  def L1TIMER_CONFIG        = "h00024"
  def L1TIMER_CNT           = "h00030"
  def L1TIMER_CNTH          = "h00034"
  def L1TIMER_CMP           = "h00038"
  def L1TIMER_CMPH          = "h0003c"
}