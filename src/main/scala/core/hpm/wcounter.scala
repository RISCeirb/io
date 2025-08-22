/*
 * File: wcounter.scala                                                        *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-20 03:34:32 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.hpm

import chisel3._
import chisel3.util._


class WCounter(p: HpmParams, nBit: Int, hasCnt: Array[Int]) extends Module {  
  def nCnt: Int = hasCnt.size
  def nReg: Int = {
    var max: Int = 0
    for (c <- hasCnt) {
      if (c > max) {
        max = c
      }
    }
    return max
  }

  val io = IO( new Bundle {
    val i_event = Input(UInt(nBit.W))
    val o_cnt = Output(Vec(nCnt, UInt((log2Ceil(nBit * nReg) + 1).W)))
  })

  val r_shift = RegInit(VecInit(Seq.fill(nReg)(0.U(nBit.W))))

  val w_event = Wire(Vec(nCnt, Vec(nReg, UInt(nBit.W))))

  for (c <- 0 until nCnt) {
    for (r <- 0 until nReg) {
      if (r < hasCnt(c)) {
        w_event(c)(r) := r_shift(r)
      } else {
        w_event(c)(r) := 0.U
      }      
    }
  }

  for (c <- 0 until nCnt) {
    io.o_cnt(c) := PopCount(w_event(c).asUInt)
  }

  r_shift(0) := io.i_event
  for (r <- 1 until nReg) {
    r_shift(r) := r_shift(r - 1)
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

object WCounter extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new WCounter(HpmConfig.Default, 8, Array(10, 20)),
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