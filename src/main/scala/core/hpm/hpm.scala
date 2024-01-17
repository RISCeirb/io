/*
 * File: hpm.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-17 05:05:32 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.hpm

import chisel3._
import chisel3.util._
import Array._

import herd.common.core.{HpcBus,HpcPipelineBus,HpcMemoryBus}


class Hpm(p: HpmParams) extends Module {  
  val io = IO( new Bundle {
    val i_pipe = Input(Vec(p.nHart, new HpcPipelineBus(p.nBackPort, p.nRrWait, p.nMul, p.nDiv, p.nLsuPort, p.nCommit)))
    val i_mem = Input(Vec(p.nHart, new HpcMemoryBus(p.nL1IPort, p.nL1DPort, p.nL2Port)))

    val i_rdcycle = Input(Vec(p.nHart, Bool()))
    val o_hpc = Output(Vec(p.nHart, new HpcBus()))
    val o_csr = Output(Vec(p.nHart, Vec(32, UInt(64.W))))    
  })

  val init_hpc = Wire(Vec(p.nHart, new HpcBus()))

  init_hpc := 0.U.asTypeOf(init_hpc)

  val r_hpc = RegInit(init_hpc)

  // ******************************
  //            COUNTERS
  // ******************************
  io.o_hpc := DontCare

  // ------------------------------
  //         WINDOW COUNTERS
  // ------------------------------
  val m_instret = Seq.fill(p.nHart){Module(new WCounter(p, p.nCommit, Array(10, 100, 1000)))}
  val m_rdcycle = Seq.fill(p.nHart){Module(new WCounter(p, (p.nCommit + 1), Array(10, 100, 1000)))}
  val m_cflush = Seq.fill(p.nHart){Module(new WCounter(p, p.nCommit, Array(10, 100, 1000)))}

  for (h <- 0 until p.nHart) {
    m_instret(h).io.i_event := io.i_pipe(h).instret.asUInt
    m_rdcycle(h).io.i_event := Cat(io.i_rdcycle(h), io.i_pipe(h).rdcycle.asUInt)
    m_cflush(h).io.i_event := io.i_pipe(h).cflush.asUInt
  }

  // ------------------------------
  //           REGISTERS
  // ------------------------------
  r_hpc(0).cycle := r_hpc(0).cycle + 1.U
  r_hpc(0).time := r_hpc(0).time + 1.U
  for (h <- 0 until p.nHart) {
    r_hpc(h).instret := r_hpc(h).instret + PopCount(io.i_pipe(h).instret.asUInt)

    io.o_hpc(h).cycle := r_hpc(0).cycle
    io.o_hpc(h).time := r_hpc(0).time
    io.o_hpc(h).instret := r_hpc(h).instret
    
    for (str <- p.hasHpmList) {
      if (List("ALU", "ALL").contains(str)) {
        r_hpc(h).alu := r_hpc(h).alu + PopCount(io.i_pipe(h).alu.asUInt)
        io.o_hpc(h).alu := r_hpc(h).alu
      }
      if (List("BRU", "ALL").contains(str)) {
        r_hpc(h).bru := r_hpc(h).bru + PopCount(io.i_pipe(h).bru.asUInt)
        io.o_hpc(h).bru := r_hpc(h).bru
      }
      if (List("MUL", "ALL").contains(str)) {
        r_hpc(h).mul := r_hpc(h).mul + PopCount(io.i_pipe(h).mul.asUInt)
        io.o_hpc(h).mul := r_hpc(h).mul
      }
      if (List("DIV", "ALL").contains(str)) {
        r_hpc(h).div := r_hpc(h).div + PopCount(io.i_pipe(h).div.asUInt)
        io.o_hpc(h).div := r_hpc(h).div
      }
      if (List("LD", "ALL").contains(str)) {
        r_hpc(h).ld := r_hpc(h).ld + PopCount(io.i_pipe(h).ld.asUInt)
        io.o_hpc(h).ld := r_hpc(h).ld
      }
      if (List("ST", "ALL").contains(str)) {
        r_hpc(h).st := r_hpc(h).st + PopCount(io.i_pipe(h).st.asUInt)
        io.o_hpc(h).st := r_hpc(h).st
      }
      if (List("BR", "ALL").contains(str)) {
        r_hpc(h).br := r_hpc(h).br + PopCount(io.i_pipe(h).br.asUInt)
        io.o_hpc(h).br := r_hpc(h).br
      }
      if (List("BRFOR", "ALL").contains(str)) {
        r_hpc(h).brfor := r_hpc(h).brfor + PopCount(io.i_pipe(h).brfor.asUInt)
        io.o_hpc(h).brfor := r_hpc(h).brfor
      }
      if (List("BRBACK", "ALL").contains(str)) {
        r_hpc(h).brback := r_hpc(h).brback + PopCount(io.i_pipe(h).brback.asUInt)
        io.o_hpc(h).brback := r_hpc(h).brback
      }
      if (List("JAL", "ALL").contains(str)) {
        r_hpc(h).jal := r_hpc(h).jal + PopCount(io.i_pipe(h).jal.asUInt)
        io.o_hpc(h).jal := r_hpc(h).jal
      }
      if (List("JALR", "ALL").contains(str)) {
        r_hpc(h).jalr := r_hpc(h).jalr + PopCount(io.i_pipe(h).jalr.asUInt)
        io.o_hpc(h).jalr := r_hpc(h).jalr
      }
      if (List("CALL", "ALL").contains(str)) {
        r_hpc(h).call := r_hpc(h).call + PopCount(io.i_pipe(h).call.asUInt)
        io.o_hpc(h).call := r_hpc(h).call
      }
      if (List("RET", "ALL").contains(str)) {
        r_hpc(h).ret := r_hpc(h).ret + PopCount(io.i_pipe(h).ret.asUInt)
        io.o_hpc(h).ret := r_hpc(h).ret
      }
      if (List("RDCYCLE", "ALL").contains(str)) {
        r_hpc(h).rdcycle := r_hpc(h).rdcycle + PopCount(Cat(io.i_rdcycle(h), io.i_pipe(h).rdcycle.asUInt))
        io.o_hpc(h).rdcycle := r_hpc(h).rdcycle
      }
      if (List("CFLUSH", "ALL").contains(str)) {
        r_hpc(h).cflush := r_hpc(h).cflush + PopCount(io.i_pipe(h).cflush.asUInt)
        io.o_hpc(h).cflush := r_hpc(h).cflush
      }
      if (List("I16", "ALL").contains(str)) {
        r_hpc(h).i16 := r_hpc(h).i16 + PopCount(io.i_pipe(h).i16.asUInt)
        io.o_hpc(h).i16 := r_hpc(h).i16
      }
      if (List("I32", "ALL").contains(str)) {
        r_hpc(h).i32 := r_hpc(h).i32 + PopCount(io.i_pipe(h).i32.asUInt)
        io.o_hpc(h).i32 := r_hpc(h).i32
      }
      if (List("RPORT0", "ALL").contains(str)) {
        r_hpc(h).rport0 := r_hpc(h).rport0 + PopCount(io.i_pipe(h).rport0.asUInt)
        io.o_hpc(h).rport0 := r_hpc(h).rport0
      }
      if (List("RPORT1", "ALL").contains(str)) {
        r_hpc(h).rport1 := r_hpc(h).rport1 + PopCount(io.i_pipe(h).rport1.asUInt)
        io.o_hpc(h).rport1 := r_hpc(h).rport1
      }
      if (List("RPORT2", "ALL").contains(str)) {
        r_hpc(h).rport2 := r_hpc(h).rport2 + PopCount(io.i_pipe(h).rport2.asUInt)
        io.o_hpc(h).rport2 := r_hpc(h).rport2
      }
      if (List("BRTAKEN", "ALL").contains(str)) {
        r_hpc(h).brtaken := r_hpc(h).brtaken + PopCount(io.i_pipe(h).brtaken.asUInt)
        io.o_hpc(h).brtaken := r_hpc(h).brtaken
      }
      if (List("BRFORTAKEN", "ALL").contains(str)) {
        r_hpc(h).brfortaken := r_hpc(h).brfortaken + PopCount(io.i_pipe(h).brfor.asUInt & io.i_pipe(h).brtaken.asUInt)
        io.o_hpc(h).brfortaken := r_hpc(h).brfortaken
      }
      if (List("BRBACKTAKEN", "ALL").contains(str)) {
        r_hpc(h).brbacktaken := r_hpc(h).brbacktaken + PopCount(io.i_pipe(h).brback.asUInt & io.i_pipe(h).brtaken.asUInt)
        io.o_hpc(h).brbacktaken := r_hpc(h).brbacktaken
      }
      if (List("BRNOT", "ALL").contains(str)) {
        r_hpc(h).brnot := r_hpc(h).brnot + PopCount(io.i_pipe(h).br.asUInt & ~io.i_pipe(h).brtaken.asUInt)
        io.o_hpc(h).brnot := r_hpc(h).brnot
      }
      if (List("BRFORNOT", "ALL").contains(str)) {
        r_hpc(h).brfornot := r_hpc(h).brfornot + PopCount(io.i_pipe(h).brfor.asUInt & ~io.i_pipe(h).brtaken.asUInt)
        io.o_hpc(h).brfornot := r_hpc(h).brfornot
      }
      if (List("BRBACKNOT", "ALL").contains(str)) {
        r_hpc(h).brbacknot := r_hpc(h).brbacknot + PopCount(io.i_pipe(h).brback.asUInt & ~io.i_pipe(h).brtaken.asUInt)
        io.o_hpc(h).brbacknot := r_hpc(h).brbacknot
      }
      if (List("MISPRED", "ALL").contains(str)) {
        r_hpc(h).mispred := r_hpc(h).mispred + PopCount(io.i_pipe(h).mispred.asUInt)
        io.o_hpc(h).mispred := r_hpc(h).mispred
      }
      if (List("MISBR", "ALL").contains(str)) {
        r_hpc(h).misbr := r_hpc(h).misbr + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).br.asUInt)
        io.o_hpc(h).misbr := r_hpc(h).misbr
      }
      if (List("MISBRTAKEN", "ALL").contains(str)) {
        r_hpc(h).misbrtaken := r_hpc(h).misbrtaken + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).brtaken.asUInt)
        io.o_hpc(h).misbrtaken := r_hpc(h).misbrtaken
      }
      if (List("MISBRFORTAKEN", "ALL").contains(str)) {
        r_hpc(h).misbrfortaken := r_hpc(h).misbrfortaken + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).brfor.asUInt & io.i_pipe(h).brtaken.asUInt)
        io.o_hpc(h).misbrfortaken := r_hpc(h).misbrfortaken
      }
      if (List("MISBRBACKTAKEN", "ALL").contains(str)) {
        r_hpc(h).misbrbacktaken := r_hpc(h).misbrbacktaken + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).brback.asUInt & io.i_pipe(h).brtaken.asUInt)
        io.o_hpc(h).misbrbacktaken := r_hpc(h).misbrbacktaken
      }
      if (List("MISBRNOT", "ALL").contains(str)) {
        r_hpc(h).misbrnot := r_hpc(h).misbrnot + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).br.asUInt & ~io.i_pipe(h).brtaken.asUInt)
        io.o_hpc(h).misbrnot := r_hpc(h).misbrnot
      }
      if (List("MISBRFORNOT", "ALL").contains(str)) {
        r_hpc(h).misbrfornot := r_hpc(h).misbrfornot + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).brfor.asUInt & ~io.i_pipe(h).brtaken.asUInt)
        io.o_hpc(h).misbrfornot := r_hpc(h).misbrfornot
      }
      if (List("MISBRBACKNOT", "ALL").contains(str)) {
        r_hpc(h).misbrbacknot := r_hpc(h).misbrbacknot + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).brback.asUInt & ~io.i_pipe(h).brtaken.asUInt)
        io.o_hpc(h).misbrbacknot := r_hpc(h).misbrbacknot
      }
      if (List("MISJALR", "ALL").contains(str)) {
        r_hpc(h).misjalr := r_hpc(h).misjalr + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).jalr.asUInt)
        io.o_hpc(h).misjalr := r_hpc(h).misjalr
      }
      if (List("MISCALL", "ALL").contains(str)) {
        r_hpc(h).miscall := r_hpc(h).miscall + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).call.asUInt)
        io.o_hpc(h).miscall := r_hpc(h).miscall
      }
      if (List("MISRET", "ALL").contains(str)) {
        r_hpc(h).misret := r_hpc(h).misret + PopCount(io.i_pipe(h).mispred.asUInt & io.i_pipe(h).ret.asUInt)
        io.o_hpc(h).misret := r_hpc(h).misret
      }
      if (List("IPART", "ALL").contains(str)) {
        r_hpc(h).ipart := r_hpc(h).ipart + PopCount(io.i_pipe(h).ipart.asUInt)
        io.o_hpc(h).ipart := r_hpc(h).ipart
      }
      if (List("IFULL", "ALL").contains(str)) {
        r_hpc(h).ifull := r_hpc(h).ifull + PopCount(io.i_pipe(h).ifull.asUInt)
        io.o_hpc(h).ifull := r_hpc(h).ifull
      }
      if (List("IDEAD", "ALL").contains(str)) {
        r_hpc(h).idead := r_hpc(h).idead + PopCount(io.i_pipe(h).idead.asUInt)
        io.o_hpc(h).idead := r_hpc(h).idead
      }
      if (List("WAITSRC", "ALL").contains(str)) {
        r_hpc(h).waitsrc := r_hpc(h).waitsrc + PopCount(io.i_pipe(h).waitsrc.asUInt)
        io.o_hpc(h).waitsrc := r_hpc(h).waitsrc
      }
      if (List("WAITMUL", "ALL").contains(str)) {
        r_hpc(h).waitmul := r_hpc(h).waitmul + PopCount(io.i_pipe(h).waitmul.asUInt)
        io.o_hpc(h).waitmul := r_hpc(h).waitmul
      }
      if (List("WAITDIV", "ALL").contains(str)) {
        r_hpc(h).waitdiv := r_hpc(h).waitdiv + PopCount(io.i_pipe(h).waitdiv.asUInt)
        io.o_hpc(h).waitdiv := r_hpc(h).waitdiv
      }
      if (List("WAITDREQ", "ALL").contains(str)) {
        r_hpc(h).waitdreq := r_hpc(h).waitdreq + PopCount(io.i_pipe(h).waitdreq.asUInt)
        io.o_hpc(h).waitdreq := r_hpc(h).waitdreq
      }
      if (List("WAITDACK", "ALL").contains(str)) {
        r_hpc(h).waitdack := r_hpc(h).waitdack + PopCount(io.i_pipe(h).waitdack.asUInt)
        io.o_hpc(h).waitdack := r_hpc(h).waitdack
      }
      if (List("EIMISALIGN", "ALL").contains(str)) {
        r_hpc(h).eimisalign := r_hpc(h).eimisalign + PopCount(io.i_pipe(h).eimisalign.asUInt)
        io.o_hpc(h).eimisalign := r_hpc(h).eimisalign
      }
      if (List("EFETCH", "ALL").contains(str)) {
        r_hpc(h).efetch := r_hpc(h).efetch + PopCount(io.i_pipe(h).efetch.asUInt)
        io.o_hpc(h).efetch := r_hpc(h).efetch
      }
      if (List("ECOMMIT", "ALL").contains(str)) {
        r_hpc(h).ecommit := r_hpc(h).ecommit + PopCount(io.i_pipe(h).ecommit.asUInt)
        io.o_hpc(h).ecommit := r_hpc(h).ecommit
      }
      if (List("L1IHIT", "ALL").contains(str)) {
        r_hpc(h).l1ihit := r_hpc(h).l1ihit + PopCount(io.i_mem(h).l1ihit.asUInt)
        io.o_hpc(h).l1ihit := r_hpc(h).l1ihit
      }
      if (List("L1IPFTCH", "ALL").contains(str)) {
        r_hpc(h).l1ipftch := r_hpc(h).l1ipftch + PopCount(io.i_mem(h).l1ipftch.asUInt)
        io.o_hpc(h).l1ipftch := r_hpc(h).l1ipftch
      }
      if (List("L1IMISS", "ALL").contains(str)) {
        r_hpc(h).l1imiss := r_hpc(h).l1imiss + PopCount(io.i_mem(h).l1imiss.asUInt)
        io.o_hpc(h).l1imiss := r_hpc(h).l1imiss
      }
      if (List("L1DHIT", "ALL").contains(str)) {
        r_hpc(h).l1dhit := r_hpc(h).l1dhit + PopCount(io.i_mem(h).l1dhit.asUInt)
        io.o_hpc(h).l1dhit := r_hpc(h).l1dhit
      }
      if (List("L1DPFTCH", "ALL").contains(str)) {
        r_hpc(h).l1dpftch := r_hpc(h).l1dpftch + PopCount(io.i_mem(h).l1dpftch.asUInt)
        io.o_hpc(h).l1dpftch := r_hpc(h).l1dpftch
      }
      if (List("L1DMISS", "ALL").contains(str)) {
        r_hpc(h).l1dmiss := r_hpc(h).l1dmiss + PopCount(io.i_mem(h).l1dmiss.asUInt)
        io.o_hpc(h).l1dmiss := r_hpc(h).l1dmiss
      }
      if (List("L2HIT", "ALL").contains(str)) {
        r_hpc(h).l2hit := r_hpc(h).l2hit + PopCount(io.i_mem(h).l2hit.asUInt)
        io.o_hpc(h).l2hit := r_hpc(h).l2hit
      }
      if (List("L2PFTCH", "ALL").contains(str)) {
        r_hpc(h).l2pftch := r_hpc(h).l2pftch + PopCount(io.i_mem(h).l2pftch.asUInt)
        io.o_hpc(h).l2pftch := r_hpc(h).l2pftch
      }
      if (List("L2MISS", "ALL").contains(str)) {
        r_hpc(h).l2miss := r_hpc(h).l2miss + PopCount(io.i_mem(h).l2miss.asUInt)
        io.o_hpc(h).l2miss := r_hpc(h).l2miss
      }
      if (List("W100INSTRET", "ALL").contains(str)) {
        r_hpc(h).w100instret := m_instret(h).io.o_cnt(1)
        io.o_hpc(h).w100instret := r_hpc(h).w100instret
      }
      if (List("W100RDCYCLE", "ALL").contains(str)) {
        r_hpc(h).w100rdcycle := m_rdcycle(h).io.o_cnt(1)
        io.o_hpc(h).w100rdcycle := r_hpc(h).w100rdcycle
      }
      if (List("W100CFLUSH", "ALL").contains(str)) {
        r_hpc(h).w100cflush := m_cflush(h).io.o_cnt(1)
        io.o_hpc(h).w100rdcycle := r_hpc(h).w100rdcycle
      }
    }    
  }  

  // ******************************
  //          CSR MAPPING
  // ******************************
  io.o_csr := 0.U.asTypeOf(io.o_csr)
  for (h <- 0 until p.nHart) {
    io.o_csr(h)(0) := r_hpc(0).cycle
    io.o_csr(h)(1) := r_hpc(0).time
    io.o_csr(h)(2) := r_hpc(h).instret

    for (nm <- 0 until p.nHpmMap) {
      (p.hasHpmMap(nm).toUpperCase()) match {
        case "CYCLE"            => {io.o_csr(h)(3 + nm) := r_hpc(h).cycle}
        case "TIME"             => {io.o_csr(h)(3 + nm) := r_hpc(h).time}
        case "INSTRET"          => {io.o_csr(h)(3 + nm) := r_hpc(h).instret}
        case "ALU"              => {io.o_csr(h)(3 + nm) := r_hpc(h).alu}
        case "BRU"              => {io.o_csr(h)(3 + nm) := r_hpc(h).bru}
        case "MUL"              => {io.o_csr(h)(3 + nm) := r_hpc(h).mul}
        case "DIV"              => {io.o_csr(h)(3 + nm) := r_hpc(h).div}
        case "LD"               => {io.o_csr(h)(3 + nm) := r_hpc(h).ld}
        case "ST"               => {io.o_csr(h)(3 + nm) := r_hpc(h).st}
        case "BR"               => {io.o_csr(h)(3 + nm) := r_hpc(h).br}
        case "BRFOR"            => {io.o_csr(h)(3 + nm) := r_hpc(h).brfor}
        case "BRBACK"           => {io.o_csr(h)(3 + nm) := r_hpc(h).brback}
        case "JAL"              => {io.o_csr(h)(3 + nm) := r_hpc(h).jal}
        case "JALR"             => {io.o_csr(h)(3 + nm) := r_hpc(h).jalr}
        case "CALL"             => {io.o_csr(h)(3 + nm) := r_hpc(h).call}
        case "RET"              => {io.o_csr(h)(3 + nm) := r_hpc(h).ret}
        case "RDCYCLE"          => {io.o_csr(h)(3 + nm) := r_hpc(h).rdcycle}
        case "CFLUSH"           => {io.o_csr(h)(3 + nm) := r_hpc(h).cflush}
        case "I16"              => {io.o_csr(h)(3 + nm) := r_hpc(h).i16}
        case "I32"              => {io.o_csr(h)(3 + nm) := r_hpc(h).i32}
        case "RPORT0"           => {io.o_csr(h)(3 + nm) := r_hpc(h).rport0}
        case "RPORT1"           => {io.o_csr(h)(3 + nm) := r_hpc(h).rport1}
        case "RPORT2"           => {io.o_csr(h)(3 + nm) := r_hpc(h).rport2}
        case "BRTAKEN"          => {io.o_csr(h)(3 + nm) := r_hpc(h).brtaken}
        case "BRFORTAKEN"       => {io.o_csr(h)(3 + nm) := r_hpc(h).brfortaken}
        case "BRBACKTAKEN"      => {io.o_csr(h)(3 + nm) := r_hpc(h).brbacktaken}
        case "BRNOT"            => {io.o_csr(h)(3 + nm) := r_hpc(h).brnot}
        case "BRFORNOT"         => {io.o_csr(h)(3 + nm) := r_hpc(h).brfornot}
        case "BRBACKNOT"        => {io.o_csr(h)(3 + nm) := r_hpc(h).brbacknot}
        case "MISPRED"          => {io.o_csr(h)(3 + nm) := r_hpc(h).mispred}
        case "MISBR"            => {io.o_csr(h)(3 + nm) := r_hpc(h).misbr}
        case "MISBRTAKEN"       => {io.o_csr(h)(3 + nm) := r_hpc(h).misbrtaken}
        case "MISBRFORTAKEN"    => {io.o_csr(h)(3 + nm) := r_hpc(h).misbrfortaken}
        case "MISBRBACKTAKEN"   => {io.o_csr(h)(3 + nm) := r_hpc(h).misbrbacktaken}
        case "MISBRNOT"         => {io.o_csr(h)(3 + nm) := r_hpc(h).misbrnot}
        case "MISBRFORNOT"      => {io.o_csr(h)(3 + nm) := r_hpc(h).misbrfornot}
        case "MISBRBACKNOT"     => {io.o_csr(h)(3 + nm) := r_hpc(h).misbrbacknot}
        case "MISJALR"          => {io.o_csr(h)(3 + nm) := r_hpc(h).misjalr}
        case "MISCALL"          => {io.o_csr(h)(3 + nm) := r_hpc(h).miscall}
        case "MISRET"           => {io.o_csr(h)(3 + nm) := r_hpc(h).misret}
        case "IPART"            => {io.o_csr(h)(3 + nm) := r_hpc(h).ipart}
        case "IFULL"            => {io.o_csr(h)(3 + nm) := r_hpc(h).ifull}
        case "IDEAD"            => {io.o_csr(h)(3 + nm) := r_hpc(h).idead}
        case "WAITSRC"          => {io.o_csr(h)(3 + nm) := r_hpc(h).waitsrc}
        case "WAITMUL"          => {io.o_csr(h)(3 + nm) := r_hpc(h).waitmul}
        case "WAITDIV"          => {io.o_csr(h)(3 + nm) := r_hpc(h).waitdiv}
        case "WAITDREQ"         => {io.o_csr(h)(3 + nm) := r_hpc(h).waitdreq}
        case "WAITDACK"         => {io.o_csr(h)(3 + nm) := r_hpc(h).waitdack}
        case "EIMISALIGN"       => {io.o_csr(h)(3 + nm) := r_hpc(h).eimisalign}
        case "EFETCH"           => {io.o_csr(h)(3 + nm) := r_hpc(h).efetch}
        case "ECOMMIT"          => {io.o_csr(h)(3 + nm) := r_hpc(h).ecommit}
        case "L1IHIT"           => {io.o_csr(h)(3 + nm) := r_hpc(h).l1ihit}
        case "L1IMISS"          => {io.o_csr(h)(3 + nm) := r_hpc(h).l1imiss}
        case "L1IPFTCH"         => {io.o_csr(h)(3 + nm) := r_hpc(h).l1ipftch}
        case "L1DHIT"           => {io.o_csr(h)(3 + nm) := r_hpc(h).l1dhit}
        case "L1DMISS"          => {io.o_csr(h)(3 + nm) := r_hpc(h).l1dmiss}
        case "L1DPFTCH"         => {io.o_csr(h)(3 + nm) := r_hpc(h).l1dpftch}
        case "L2HIT"            => {io.o_csr(h)(3 + nm) := r_hpc(h).l2hit}
        case "L2MISS"           => {io.o_csr(h)(3 + nm) := r_hpc(h).l2miss}
        case "L2PFTCH"          => {io.o_csr(h)(3 + nm) := r_hpc(h).l2pftch}
        case "W100INSTRET"      => {io.o_csr(h)(3 + nm) := r_hpc(h).w100instret}
        case "W100RDCYCLE"      => {io.o_csr(h)(3 + nm) := r_hpc(h).w100rdcycle}
        case "W100CFLUSH"       => {io.o_csr(h)(3 + nm) := r_hpc(h).w100cflush}
      }
    }
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    // ------------------------------
    //            SIGNALS
    // ------------------------------
    
  }
}

object Hpm extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Hpm(HpmConfigBase),
    firtoolOpts = Array.concat(
      Array(
        "--disable-all-randomization",
        "--strip-debug-info",
        "--split-verilog"
      ),
      args
    )      
  )
}