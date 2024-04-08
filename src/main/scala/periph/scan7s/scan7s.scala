/*
 * File: scan7s.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-04-05 11:33:35 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.scan7s

import chisel3._
import chisel3.util._

import herd.common.tools.{Counter}


class Scan7s (p: Scan7sParams) extends Module {
  val io = IO(new Bundle {
    val b_mmap = if (p.useMMap) Some(new Scan7sMMapIO()) else None    

    val o_seg7 = Output(Vec(8, Output(UInt(9.W))))
  })

  val init_config = Wire(new Scan7sConfigBus())

  init_config := DontCare
  init_config.en := 0.U.asTypeOf(init_config.en)
  init_config.bseg := false.B
  init_config.ball := false.B
  init_config.chain := true.B

  val r_config = RegInit(init_config)
  val r_seg7 = Reg(Vec(8, UInt(8.W)))

  // ******************************
  //            CONVERT
  // ******************************
  val w_convert = Wire(Vec(256, UInt(8.W)))

  w_convert := 0.U.asTypeOf(w_convert)

//                     PGFEDCBA
  w_convert(0)    := "b00111111".U // 0 
  w_convert(1)    := "b00000110".U // 1
  w_convert(2)    := "b01011011".U // 2
  w_convert(3)    := "b01001111".U // 3
  w_convert(4)    := "b01100110".U // 4
  w_convert(5)    := "b01101101".U // 5
  w_convert(6)    := "b01111101".U // 6
  w_convert(7)    := "b00000111".U // 7
  w_convert(8)    := "b01111111".U // 8
  w_convert(9)    := "b01101111".U // 9
  w_convert(10)   := "b01110111".U // A
  w_convert(11)   := "b01111111".U // B
  w_convert(12)   := "b00111001".U // C
  w_convert(13)   := "b00011111".U // D
  w_convert(14)   := "b01111001".U // E
  w_convert(15)   := "b01110001".U // F
  w_convert(16)   := "b00111101".U // G
  w_convert(17)   := "b01110110".U // H
  w_convert(18)   := "b00110000".U // I
  w_convert(19)   := "b00001110".U // J
  w_convert(20)   := "b01110101".U // K
  w_convert(21)   := "b00111000".U // L
  w_convert(22)   := "b00101011".U // M
  w_convert(23)   := "b00110111".U // N
  w_convert(24)   := "b00111111".U // O
  w_convert(25)   := "b01110011".U // P
  w_convert(26)   := "b01101011".U // Q
  w_convert(27)   := "b01111011".U // R
  w_convert(28)   := "b01101101".U // S
  w_convert(29)   := "b00110001".U // T
  w_convert(30)   := "b00111110".U // U
  w_convert(31)   := "b00101110".U // V
  w_convert(32)   := "b00011101".U // W
  w_convert(33)   := "b01001001".U // X
  w_convert(34)   := "b01101010".U // Y
  w_convert(35)   := "b01011011".U // Z
  w_convert(62)   := "b00000000".U //
  w_convert(63)   := "b01100011".U // °
  w_convert(64)   := "b01000000".U // -

  w_convert(128)  := "b10111111".U // 0. 
  w_convert(129)  := "b10000110".U // 1.
  w_convert(130)  := "b11011011".U // 2.
  w_convert(131)  := "b11001111".U // 3.
  w_convert(132)  := "b11100110".U // 4.
  w_convert(133)  := "b11101101".U // 5.
  w_convert(134)  := "b11111101".U // 6.
  w_convert(135)  := "b10000111".U // 7.
  w_convert(136)  := "b11111111".U // 8.
  w_convert(137)  := "b11101111".U // 9.
  w_convert(138)  := "b11110111".U // A.
  w_convert(139)  := "b11111111".U // B.
  w_convert(140)  := "b10111100".U // C.
  w_convert(141)  := "b10011111".U // D.
  w_convert(142)  := "b11111001".U // E.
  w_convert(143)  := "b11110001".U // F.
  w_convert(144)  := "b10111101".U // G.
  w_convert(145)  := "b11110110".U // H.
  w_convert(146)  := "b10110000".U // I.
  w_convert(147)  := "b10001110".U // J.
  w_convert(148)  := "b11110101".U // K.
  w_convert(149)  := "b10111000".U // L.
  w_convert(150)  := "b10101011".U // M.
  w_convert(151)  := "b10110111".U // N.
  w_convert(152)  := "b10111111".U // O.
  w_convert(153)  := "b11110011".U // P.
  w_convert(154)  := "b11101011".U // Q.
  w_convert(155)  := "b11111011".U // R.
  w_convert(156)  := "b11101101".U // S.
  w_convert(157)  := "b10110001".U // T.
  w_convert(158)  := "b10111110".U // U.
  w_convert(159)  := "b10101110".U // V.
  w_convert(160)  := "b10011101".U // W.
  w_convert(161)  := "b11001001".U // X.
  w_convert(162)  := "b11101010".U // Y.
  w_convert(163)  := "b11011011".U // Z.
  w_convert(190)  := "b10000000".U //  .
  w_convert(191)  := "b11100011".U // °.
  w_convert(192)  := "b11000000".U // -.

  // ******************************
  //            COUNTERS
  // ******************************
  val m_ccnt = Module(new Counter(32))
  val m_dcnt = Module(new Counter(3))

  m_ccnt.io.i_limit := r_config.cycle
  m_ccnt.io.i_init := ~r_config.en.asUInt.orR
  m_ccnt.io.i_en := r_config.en.asUInt.orR

  m_dcnt.io.i_limit := 0.U
  m_dcnt.io.i_init := ~r_config.en.asUInt.orR
  m_dcnt.io.i_en := m_ccnt.io.o_flag

  // ******************************
  //            CONFIG
  // ******************************
  // ------------------------------
  //             READ
  // ------------------------------  
  if (p.useMMap) {
    io.b_mmap.get.status := 0.U
    io.b_mmap.get.config := Cat(  0.U(8.W),
                                  0.U(8.W),
                                  0.U(5.W), r_config.chain, r_config.ball, r_config.bseg, 
                                  r_config.en.asUInt)
    io.b_mmap.get.cycle := r_config.cycle
  }

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  if (p.useMMap) {
    when (io.b_mmap.get.wen(WEN.CONFIG)) {
      r_config.en := io.b_mmap.get.wdata(7, 0).asBools
      r_config.bseg := io.b_mmap.get.wdata(8)
      r_config.ball := io.b_mmap.get.wdata(9)
      r_config.chain := io.b_mmap.get.wdata(10)
    }
    
    when (io.b_mmap.get.wen(WEN.CYCLE)) {
      r_config.cycle := io.b_mmap.get.wdata
    }
  }

  // ******************************
  //            VALUES
  // ******************************
  // ------------------------------
  //             READ
  // ------------------------------  
  if (p.useMMap) {
    io.b_mmap.get.seg7(0) := Cat( r_seg7(3),
                                  r_seg7(2),
                                  r_seg7(1), 
                                  r_seg7(0))
    io.b_mmap.get.seg7(1) := Cat( r_seg7(7),
                                  r_seg7(6),
                                  r_seg7(5), 
                                  r_seg7(4))
    io.b_mmap.get.conv(0) := 0.U
    io.b_mmap.get.conv(1) := 0.U
  }

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  if (p.useMMap) {
    when (io.b_mmap.get.wen(WEN.SEG70)) {
      r_seg7(0) := io.b_mmap.get.wdata(7,   0)
      r_seg7(1) := io.b_mmap.get.wdata(15,  8)
      r_seg7(2) := io.b_mmap.get.wdata(23,  16)
      r_seg7(3) := io.b_mmap.get.wdata(31,  24)
    }
    when (io.b_mmap.get.wen(WEN.SEG71)) {
      r_seg7(4) := io.b_mmap.get.wdata(7,   0)
      r_seg7(5) := io.b_mmap.get.wdata(15,  8)
      r_seg7(6) := io.b_mmap.get.wdata(23,  16)
      r_seg7(7) := io.b_mmap.get.wdata(31,  24)
    }
    when (io.b_mmap.get.wen(WEN.CONV0)) {
      r_seg7(0) := w_convert(io.b_mmap.get.wdata(7,   0))
      r_seg7(1) := w_convert(io.b_mmap.get.wdata(15,  8))
      r_seg7(2) := w_convert(io.b_mmap.get.wdata(23,  16))
      r_seg7(3) := w_convert(io.b_mmap.get.wdata(31,  24))
    }
    when (io.b_mmap.get.wen(WEN.CONV1)) {
      r_seg7(4) := w_convert(io.b_mmap.get.wdata(7,   0))
      r_seg7(5) := w_convert(io.b_mmap.get.wdata(15,  8))
      r_seg7(6) := w_convert(io.b_mmap.get.wdata(23,  16))
      r_seg7(7) := w_convert(io.b_mmap.get.wdata(31,  24))
    }
  }

  // ******************************
  //            DISPLAY
  // ******************************
  val w_slct = Wire(Vec(8, Bool()))

  when (r_config.chain) {
    for (d <- 0 until 8) {
      w_slct(d) := r_config.en(d) & (d.U === m_dcnt.io.o_val)
      io.o_seg7(d) := Cat(~(w_slct(d) ^ r_config.ball), ~(r_seg7(m_dcnt.io.o_val) ^ Fill(8, r_config.bseg)))
    }
  }.otherwise {
    for (d <- 0 until 8) {
      w_slct(d) := true.B
      io.o_seg7(d) := Cat(~(w_slct(d) ^ r_config.ball), ~(r_seg7(d) ^ Fill(8, r_config.bseg)))
    }
  }

  // ******************************
  //           SIMULATION
  // ******************************
//  if (p.isSim) {
//    
//  }
}

object Scan7s extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Scan7s(Scan7sConfigBase),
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
