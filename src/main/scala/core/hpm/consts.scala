/*
 * File: consts.scala
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-05-01 09:37:13 am
 * Modified By: Mathieu Escouteloup
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.hpm


import chisel3._
import chisel3.util._
import scala.math._


// ******************************
//            ADDRESS
// ******************************
object ADDR {
  def RANGE                 = 0x4000
  def NBIT                  = log2Ceil(RANGE)

  // HPM Control
  def HPM_STATUS            = "h0000"
  def HPM_CONFIG            = "h0004"

  // HPC Base counters
  def HPC_BASE              = "h0100"
  def HPC_CYCLE             = "h0100"
  def HPC_CYCLEH            = "h0104"
  def HPC_TIME              = "h0108"
  def HPC_TIMEH             = "h010c"
  def HPC_INSTRET           = "h0110"
  def HPC_INSTRETH          = "h0114"

  // HPC Instruction: type
  def HPC_INSTR_TYPE        = "h0400"
  def HPC_ALU               = "h0400"
  def HPC_ALUH              = "h0404"
  def HPC_BRU               = "h0408"
  def HPC_BRUH              = "h040c"
  def HPC_MUL               = "h0410"
  def HPC_MULH              = "h0414"
  def HPC_DIV               = "h0418"
  def HPC_DIVH              = "h041c"
  def HPC_LD                = "h0420"
  def HPC_LDH               = "h0424"
  def HPC_ST                = "h0428"
  def HPC_STH               = "h042c"
  def HPC_BR                = "h0430"
  def HPC_BRH               = "h0434"
  def HPC_BRFOR             = "h0438"
  def HPC_BRFORH            = "h043c"
  def HPC_BRBACK            = "h0440"
  def HPC_BRBACKH           = "h0444"
  def HPC_JAL               = "h0448"
  def HPC_JALH              = "h044c"
  def HPC_JALR              = "h0450"
  def HPC_JALRH             = "h0454"
  def HPC_CALL              = "h0458"
  def HPC_CALLH             = "h045c"
  def HPC_RET               = "h0460"
  def HPC_RETH              = "h0464"
  def HPC_RDCYCLE           = "h0468"
  def HPC_RDCYCLEH          = "h046c"
  def HPC_CFLUSH            = "h0470"
  def HPC_CFLUSHH           = "h0474"

  // HPC Instruction: extension
  def HPC_INSTR_EXT         = "h0800"

  // HPC Instruction: information
  def HPC_INSTR_INFO        = "h0c00"
  def HPC_I16               = "h0c00"
  def HPC_I16H              = "h0c04"
  def HPC_I32               = "h0c08"
  def HPC_I32H              = "h0c0c"
  def HPC_RPORT0            = "h0c10"
  def HPC_RPORT0H           = "h0c14"
  def HPC_RPORT1            = "h0c18"
  def HPC_RPORT1H           = "h0c1c"
  def HPC_RPORT2            = "h0c20"
  def HPC_RPORT2H           = "h0c24"

  // HPC Pipeline: event
  def HPC_PIPE_EVENT        = "h1000"
  def HPC_BRTAKEN           = "h1000"
  def HPC_BRTAKENH          = "h1004"
  def HPC_BRFORTAKEN        = "h1008"
  def HPC_BRFORTAKENH       = "h100c"
  def HPC_BRBACKTAKEN       = "h1010"
  def HPC_BRBACKTAKENH      = "h1014"
  def HPC_BRNOT             = "h1018"
  def HPC_BRNOTH            = "h101c"
  def HPC_BRFORNOT          = "h1020"
  def HPC_BRFORNOTH         = "h1024"
  def HPC_BRBACKNOT         = "h1028"
  def HPC_BRBACKNOTH        = "h102c"
  def HPC_MISPRED           = "h1030"
  def HPC_MISPREDH          = "h1034"
  def HPC_MISBR             = "h1038"
  def HPC_MISBRH            = "h103c"
  def HPC_MISBRTAKEN        = "h1040"
  def HPC_MISBRTAKENH       = "h1044"
  def HPC_MISBRFORTAKEN     = "h1048"
  def HPC_MISBRFORTAKENH    = "h104c"
  def HPC_MISBRBACKTAKEN    = "h1050"
  def HPC_MISBRBACKTAKENH   = "h1054"
  def HPC_MISBRNOT          = "h1058"
  def HPC_MISBRNOTH         = "h105c"
  def HPC_MISBRFORNOT       = "h1060"
  def HPC_MISBRFORNOTH      = "h1064"
  def HPC_MISBRBACKNOT      = "h1068"
  def HPC_MISBRBACKNOTH     = "h106c"
  def HPC_MISJALR           = "h1070"
  def HPC_MISJALRH          = "h1074"
  def HPC_MISCALL           = "h1078"
  def HPC_MISCALLH          = "h107c"
  def HPC_MISRET            = "h1080"
  def HPC_MISRETH           = "h1084"
  def HPC_IPART             = "h1088"
  def HPC_IPARTH            = "h108c"
  def HPC_IFULL             = "h1090"
  def HPC_IFULLH            = "h1094"
  def HPC_IDEAD             = "h1098"
  def HPC_IDEADH            = "h109c"

  // HPC Pipeline: wait
  def HPC_PIPE_WAIT         = "h1400"
  def HPC_WAITSRC           = "h1400"
  def HPC_WAITSRCH          = "h1404"
  def HPC_WAITMUL           = "h1408"
  def HPC_WAITMULH          = "h140c"
  def HPC_WAITDIV           = "h1410"
  def HPC_WAITDIVH          = "h1414"
  def HPC_WAITDREQ          = "h1418"
  def HPC_WAITDREQH         = "h141c"
  def HPC_WAITDACK          = "h1420"
  def HPC_WAITDACKH         = "h1424"

  // HPC Pipeline: empty
  def HPC_PIPE_EMPTY        = "h1800"
  def HPC_EIMISALIGN        = "h1800"
  def HPC_EIMISALIGNH       = "h1804"
  def HPC_EFETCH            = "h1808"
  def HPC_EFETCHH           = "h180c"
  def HPC_ECOMMIT           = "h1810"
  def HPC_ECOMMITH          = "h1814"

  // HPC Memory: cache
  def HPC_MEM_CACHE         = "h1c00"
  def HPC_L1IHIT            = "h1c00"
  def HPC_L1IHITH           = "h1c04"
  def HPC_L1IMISS           = "h1c08"
  def HPC_L1IMISSH          = "h1c0c"
  def HPC_L1IPFTCH          = "h1c10"
  def HPC_L1IPFTCHH         = "h1c14"
  def HPC_L1DHIT            = "h1c18"
  def HPC_L1DHITH           = "h1c1c"
  def HPC_L1DMISS           = "h1c20"
  def HPC_L1DMISSH          = "h1c24"
  def HPC_L1DPFTCH          = "h1c28"
  def HPC_L1DPFTCHH         = "h1c2c"
  def HPC_L2HIT             = "h1c30"
  def HPC_L2HITH            = "h1c34"
  def HPC_L2MISS            = "h1c38"
  def HPC_L2MISSH           = "h1c3c"
  def HPC_L2PFTCH           = "h1c40"
  def HPC_L2PFTCHH          = "h1c44"

  // HPC Time window
  def HPC_WTIME             = "h2000"
  def HPC_W100INSTRET       = "h2000"
  def HPC_W100INSTRETH      = "h2004"
  def HPC_W100RDCYCLE       = "h2008"
  def HPC_W100RDCYCLEH      = "h200c"
  def HPC_W100CFLUSH        = "h2010"
  def HPC_W100CFLUSHH       = "h2014"

  // HPC Others
  def HPC_OTHERS            = "h3000"
}

  