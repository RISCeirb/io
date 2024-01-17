/*
 * File: pwm.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-17 05:09:48 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.pwm

import chisel3._
import chisel3.util._


class Pwm(p: PwmParams) extends Module {
  val io = IO(new Bundle {
    val o_irq_high = Output(Bool())
    val o_irq_low = Output(Bool())

    val b_mmap = new PwmMMapIO()    

    val o_pwm = Output(Bool())
  })

  val init_config = Wire(new PwmConfigBus())
  init_config := DontCare
  init_config.en := false.B

  val r_status = Reg(new PwmStatusBus())
  val r_config = RegInit(init_config)
  val r_pre = RegInit(0.U(32.W))
  val r_cnt = RegInit(0.U(32.W))
  val r_period = RegInit(0.B)
  val r_inv = RegInit(0.B)
  val r_pwm = RegInit(0.B)

  val w_status = Wire(new PwmStatusBus())
  val w_config = Wire(new PwmConfigBus())
  val w_period = Wire(Bool())
  val w_inv = Wire(Bool())
  val w_inc = Wire(Bool())

  // ******************************
  //            STATUS
  // ******************************
  w_status := r_status
  w_status.inv := w_inv

  // ------------------------------
  //             READ
  // ------------------------------ 
  io.b_mmap.status := Cat(  0.U(8.W),
                            0.U(8.W), 
                            0.U(8.W),
                            0.U(7.W), r_inv)

  // ------------------------------
  //             WRITE
  // ------------------------------ 

  // ******************************
  //            CONFIG
  // ******************************
  w_config := r_config

  // ------------------------------
  //             READ
  // ------------------------------ 
  io.b_mmap.config := Cat(  0.U(8.W),
                            0.U(8.W), 
                            0.U(8.W),
                            0.U(7.W), r_config.en)
  io.b_mmap.pre := r_config.pre
  io.b_mmap.inv := r_config.inv
  io.b_mmap.period := r_config.period

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  when (io.b_mmap.wen(1)) {
    r_config.en := io.b_mmap.wdata(0)
  }
  when (io.b_mmap.wen(2)) {
    r_config.pre := io.b_mmap.wdata
  }
  when (io.b_mmap.wen(3)) {
    r_config.inv := io.b_mmap.wdata
  }
  when (io.b_mmap.wen(4)) {
    r_config.period := io.b_mmap.wdata
  }

  // ******************************
  //            COUNTER
  // ******************************
  // ------------------------------
  //             READ
  // ------------------------------  
  io.b_mmap.cnt := r_cnt

  // ------------------------------
  //             WRITE
  // ------------------------------   
  when (io.b_mmap.wen(5)) {
    r_pre := 0.U
    r_cnt := io.b_mmap.wdata
  }

  // ******************************
  //             PWM
  // ******************************
  w_period := (r_cnt >= r_config.period)
  w_inv := (r_cnt >= r_config.inv)
  w_inc := (r_pre >= r_config.pre)
  r_period := w_period
  r_inv := w_inv

  when (r_config.en) {
    when (w_inc) {
      r_pre := 0.U
      when (w_period) {
        r_cnt := 0.U
        r_pwm := true.B
      }.otherwise {
        r_cnt := r_cnt + 1.U
        when (w_inv) {
          r_pwm := false.B
        }
      }      
    }.otherwise {
      r_pre := r_pre + 1.U
    }
  }.otherwise {
    r_pwm := io.b_mmap.wen(1) & io.b_mmap.wdata(0)
    r_pre := 0.U
    r_cnt := 0.U
  }

  // ******************************
  //             I/Os
  // ******************************
  io.o_pwm := r_pwm 
  io.o_irq_high := ~r_period & w_period
  io.o_irq_low := ~r_inv & w_inv

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    dontTouch(io.o_pwm)
  }
}

object Pwm extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Pwm(PwmConfigBase),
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