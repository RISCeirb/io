/*
 * File: advtimer.scala                                                        *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-20 03:40:05 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.advtimer

import chisel3._
import chisel3.util._

import herd.io.periph._


class AdvTimer(p: AdvTimerParams) extends Module {
  val io = IO(new Bundle {
    val o_irq = Output(Bool())

    val b_mmap = new PeriphMMapIO(p)

    val o_out = Output(Bool())
  })

  val init_config = Wire(new AdvTimerConfigBus())
  val init_status = Wire(new AdvTimerStatusBus())

  init_config := DontCare
  init_config.en := false.B
  init_status := DontCare
  
  val r_config = RegInit(init_config)
  val r_status = RegInit(init_status)
  val r_cnt = RegInit(0.U(64.W))
  val r_rdata = Reg(UInt(p.nMMapDataBit.W))
  val r_out = RegInit(0.B)

  val w_config = Wire(new AdvTimerConfigBus())
  val w_status = Wire(new AdvTimerStatusBus())
  val w_cnt = Wire(UInt(64.W))

  w_config := r_config
  w_status := r_status
  w_cnt := r_cnt

  r_config := w_config
  r_status := w_status
  r_cnt := w_cnt

  // ******************************
  //              READ
  // ******************************
  io.b_mmap.read.data := r_rdata

  r_rdata := 0.U
  switch (io.b_mmap.read.addr) {
    is (ADDR.CONFIG.U) {
      r_rdata := Cat( 0.U(8.W),
                      0.U(8.W), 
                      0.U(8.W),
                      0.U(7.W), r_config.en)
    }
    is (ADDR.STATUS.U) {
      r_rdata := Cat( 0.U(8.W),
                      0.U(8.W), 
                      0.U(8.W),
                      0.U(6.W), r_status.cco, r_status.over)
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
    is (ADDR.MODE.U) {
      r_rdata := r_config.mode
    }
    is (ADDR.CCD.U) {
      r_rdata := r_config.ccd
    }
    is (ADDR.CCDH.U) {
      r_rdata := r_config.ccd(63, 32)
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
      for (w <- 0 until p.nMMapDataByte) {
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
      for (w <- 0 until p.nMMapDataByte) {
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
    is (ADDR.MODE.U) {
      when (io.b_mmap.write.en(0)) {
        w_config.mode := io.b_mmap.write.data(MODE.NBIT - 1, 0)               
      }
    }
    is (ADDR.CCD.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_config.ccd.asTypeOf(w_wbyte)
      for (w <- 0 until p.nMMapDataByte) {
        when (io.b_mmap.write.en(w)) {
          w_wbyte(w) := io.b_mmap.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.ccd := w_wbyte.asTypeOf(w_config.ccd)
    }
    is (ADDR.CCDH.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_config.ccd.asTypeOf(w_wbyte)
      for (w <- 0 until 4) {
        when (io.b_mmap.write.en(w)) {
          w_wbyte(4 + w) := io.b_mmap.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.ccd := w_wbyte.asTypeOf(w_config.ccd)
    }
  }

  // ******************************
  //            TIMER
  // ******************************
  w_status.over := r_config.en & (r_cnt >= r_config.max)
  w_status.cco := r_config.en & (r_cnt === r_config.ccd)

  when (~io.b_mmap.write.en.asUInt.orR | ((io.b_mmap.write.addr =/= ADDR.CNT.U) & (io.b_mmap.write.addr =/= ADDR.CNTH.U))) {
    when (r_config.en) {
      when (w_status.over) {
        w_cnt := 0.U
        switch(r_config.mode) {
          is (MODE.LOW, MODE.PWML) {
            r_out := false.B
          }
          is (MODE.HIGH, MODE.PWMH) {
            r_out := true.B
          }
        }
      }.otherwise {
        w_cnt := r_cnt + 1.U
        when (w_status.cco) {
          switch(r_config.mode) {
            is (MODE.LOW, MODE.PWML) {
              r_out := true.B
            }
            is (MODE.HIGH, MODE.PWMH) {
              r_out := false.B
            }
          }
        }
      }      
    } 
  }

  // ******************************
  //              I/O
  // ******************************
  io.o_out := r_out 

  // ******************************
  //           INTERRUPT
  // ******************************
  io.o_irq := w_status.over

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    dontTouch(io.o_out)    
  }
}

object AdvTimer extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new AdvTimer(AdvTimerConfig.Default),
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