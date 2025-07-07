/*
 * File: random.scala                                                          *
 * Created Date: 2025-03-15 08:47:13 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-03-16 09:15:07 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * Email: mathieu.escouteloup@ims-bordeaux.com                                 *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 * Source: https://github.com/stnolting/neoTRNG                                *
 */


package herd.io.periph.rorng

import chisel3._
import chisel3.util._

class ROSv (NINV: Int)
  extends BlackBox(Map( "NINV" -> NINV)) with HasBlackBoxResource {
  val io = IO(new Bundle() {
    val clock = Input(Clock())
    val reset = Input(Reset())

    val i_en = Input(Bool())
    val o_en = Output(Bool())
    val o_bit = Output(Bool())
  })

  addResource("/sv/ROSv.sv")
}

class Random (nInv: Int, nRO: Int, nSample: Int) extends Module {  
  val io = IO(new Bundle {
    val i_en = Input(Bool())

    val o_valid = Output(Bool())
    val o_data = Output(UInt(8.W))
  })

  // ******************************
  //        RING OSCILLATORS
  // ******************************
  val m_ro = Seq.tabulate(nRO) { s =>
    val m_ro = Module(new ROSv(nInv + s * 2))
    m_ro
  }

  val w_ro = Wire(Vec(nRO, Bool()))

  for (c <- 0 until nRO) {
    m_ro(c).io.clock := clock
    m_ro(c).io.reset := reset

    m_ro(c).io.i_en := 1.B
    w_ro(c) := m_ro(c).io.o_bit
  }

  m_ro(0).io.i_en := io.i_en
  for (c <- 1 until nRO) {
    m_ro(c).io.i_en := m_ro(c - 1).io.o_en
  }

  // ******************************
  //            XOR TREE
  // ******************************
  val w_xor = Wire(Bool())

  w_xor := w_ro.asUInt.xorR 

  // ******************************
  //           DE-BIASING
  // ******************************
  val r_toggle = RegInit(false.B)
  val r_xor = RegInit(VecInit(Seq.fill(2)(false.B)))

  val w_bias_valid = Wire(Bool())
  val w_bias_bit = Wire(Bool())

  r_toggle := m_ro(nRO - 1).io.o_en & ~r_toggle
  r_xor(0) := w_xor
  r_xor(1) := r_xor(0)

  w_bias_valid := r_toggle & (r_xor(0) ^ r_xor(1))
  w_bias_bit := r_xor(0)

  // ******************************
  //            SAMPLING
  // ******************************
  val r_cnt = RegInit(0.U(log2Ceil(nSample + 1).W))
  val r_lfsr = RegInit(VecInit(Seq.fill(8)(false.B)))

  when(~io.i_en | (r_cnt === nSample.U)) {
    r_cnt := 0.U
  }.elsewhen (w_bias_valid) {
    r_cnt := r_cnt + 1.U
  }

  when(~io.i_en) {
    r_lfsr := 0.U.asTypeOf(r_lfsr)
  }.elsewhen(w_bias_valid) {
    r_lfsr(0) := r_lfsr(7) ^ w_bias_bit
    for (c <- 1 until 8) {
      r_lfsr(c) := r_lfsr(c - 1)
    }
  }

  // ******************************
  //             OUTPUT
  // ******************************
  io.o_valid := (r_cnt === nSample.U)
  io.o_data := r_lfsr.asUInt
}

object Random extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Random(5, 3, 64),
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