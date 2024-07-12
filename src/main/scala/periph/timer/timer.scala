/*
 * File: timer.scala                                                           *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-07-11 01:31:27 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.timer

import chisel3._
import chisel3.util._

import herd.io.periph._


class Timer(p: TimerParams) extends Module {
  val io = IO(new Bundle {
    val b_mmap = new PeriphMMapIO(p)

    val o_irq = Output(Bool()) 
  })

  val init_status = Wire(new TimerStatusBus())
  val init_config = Wire(new TimerConfigBus())

  init_status := DontCare
  init_config := DontCare
  init_config.en := false.B
  
  val r_status = RegInit(init_status)
  val r_config = RegInit(init_config)
  val r_cnt = RegInit(0.U(64.W))
  val r_rdata = Reg(UInt(p.nDataBit.W))

  val w_status = Wire(new TimerStatusBus())
  val w_config = Wire(new TimerConfigBus())
  val w_cnt = Wire(UInt(64.W))

  w_status := r_status
  w_config := r_config
  w_cnt := r_cnt

  r_status := w_status
  r_config := w_config
  r_cnt := w_cnt

  // ******************************
  //              READ
  // ******************************
  io.b_mmap.read.data := r_rdata

  r_rdata := 0.U
  switch (io.b_mmap.read.addr) {
    is (ADDR.STATUS.U) {
      r_rdata := Cat( 0.U(8.W),
                      0.U(8.W), 
                      0.U(8.W),
                      0.U(7.W), r_status.over)
    }
    is (ADDR.CONFIG.U) {
      r_rdata := Cat( 0.U(8.W),
                      0.U(8.W), 
                      0.U(8.W),
                      0.U(7.W), r_config.en)
    }
    is (ADDR.CNT.U) {
      r_rdata := r_cnt
    }
    is (ADDR.CNTH.U) {
      r_rdata := r_cnt(63, 32)
    }
    is (ADDR.MAX.U) {
      r_rdata := r_config.max
    }
    is (ADDR.MAXH.U) {
      r_rdata := r_config.max(63, 32)
    }
  }

  // ******************************
  //             WRITE
  // ******************************
  switch (io.b_mmap.write.addr) {
    is (ADDR.CONFIG.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {   
        w_config.en := io.b_mmap.write.data(0)            
      }
    }
    is (ADDR.CNT.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_cnt.asTypeOf(w_wbyte)
      for (w <- 0 until p.nDataByte) {
        when (io.b_mmap.write.en(w)) {
          w_wbyte(w) := io.b_mmap.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_cnt := w_wbyte.asTypeOf(w_cnt)
    }
    is (ADDR.CNTH.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_cnt.asTypeOf(w_wbyte)
      for (w <- 0 until 4) {
        when (io.b_mmap.write.en(w)) {
          w_wbyte(4 + w) := io.b_mmap.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_cnt := w_wbyte.asTypeOf(w_cnt)
    }
    is (ADDR.MAX.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_config.max.asTypeOf(w_wbyte)
      for (w <- 0 until p.nDataByte) {
        when (io.b_mmap.write.en(w)) {
          w_wbyte(w) := io.b_mmap.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.max := w_wbyte.asTypeOf(w_config.max)
    }
    is (ADDR.MAXH.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_config.max.asTypeOf(w_wbyte)
      for (w <- 0 until 4) {
        when (io.b_mmap.write.en(w)) {
          w_wbyte(4 + w) := io.b_mmap.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.max := w_wbyte.asTypeOf(w_config.max)
    }
  }

  // ******************************
  //            TIMER
  // ******************************
  w_status.over := r_config.en & (r_cnt >= r_config.max)

  when (~io.b_mmap.write.en.asUInt.orR | (io.b_mmap.write.addr =/= ADDR.CNT.U) | (io.b_mmap.write.addr =/= ADDR.CNTH.U)) {
    when (r_config.en) {
      when (w_status.over) {
        w_cnt := 0.U
      }.otherwise {
        w_cnt := r_cnt + 1.U
      }      
    } 
  }

  // ******************************
  //           INTERRUPT
  // ******************************
  io.o_irq := w_status.over

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

object Timer extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Timer(TimerConfigBase),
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