/*
 * File: gpio32.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-20 03:40:28 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.gpio32

import chisel3._
import chisel3.util._

import herd.common.bus._
import herd.io.periph._


class Gpio32 (p: Gpio32Params) extends Module {
  val io = IO(new Bundle {
    val b_mmap = new PeriphMMapIO(p)

    val b_gpio = new GpioIO(32)
  })

  val init_status = Wire(new Gpio32StatusBus(p))
  val init_config = Wire(new Gpio32ConfigBus(p))

  init_status.din := 0.U
  for (g <- 0 until 32) {
    init_config.mode(g) := MODE.IN
  }
  init_config.dout := 0.U
  
  val r_status = RegInit(init_status)
  val r_config = RegInit(init_config)
  val r_rdata = Reg(UInt(p.nMMapDataBit.W))

  val w_status = Wire(new Gpio32StatusBus(p))
  val w_config = Wire(new Gpio32ConfigBus(p))
  val w_mode = Wire(Vec(2, Vec(16, UInt(MODE.NBIT.W))))

  w_status := r_status
  w_config := r_config
  w_mode := r_config.mode.asTypeOf(w_mode)

  r_status := w_status
  r_config := w_config

  // ******************************
  //              READ
  // ******************************
  io.b_mmap.read.data := r_rdata

  r_rdata := 0.U
  switch (io.b_mmap.read.addr) {
    is (ADDR.MODE0.U) {
      r_rdata := w_mode.asUInt
    }
    is (ADDR.MODE1.U) {
      r_rdata := w_mode(1).asUInt
    }
    is (ADDR.DIN.U) {
      r_rdata := r_status.din.asUInt
    }
    is (ADDR.DOUT.U) {
      r_rdata := r_config.dout.asUInt
    }
  }

  // ******************************
  //             WRITE
  // ******************************
  switch (io.b_mmap.write.addr) {
    is (ADDR.MODE0.U) {
      for (w <- 0 until p.nMMapDataByte) {
        when (io.b_mmap.write.en(w)) {
          for (b2 <- 0 until (8 / MODE.NBIT).toInt) {
            w_config.mode(w * (8 / MODE.NBIT).toInt + b2) := io.b_mmap.write.data((w * 8) + ((b2 + 1) * MODE.NBIT - 1), (w * 8) + (b2 * MODE.NBIT))
          }                 
        }
      }
    }
    is (ADDR.MODE1.U) {
      for (w <- 0 until 4) {
        when (io.b_mmap.write.en(w)) {
          for (b2 <- 0 until (8 / MODE.NBIT).toInt) {
            w_config.mode((w + 4) * (8 / MODE.NBIT).toInt + b2) := io.b_mmap.write.data((w * 8) + ((b2 + 1) * MODE.NBIT - 1), (w * 8) + (b2 * MODE.NBIT))
          }                 
        }
      }
    }   
    is (ADDR.DOUT.U) {
      val w_wbyte = Wire(Vec(p.nMMapDataByte, UInt(8.W)))

      w_wbyte := r_config.dout.asTypeOf(w_wbyte)
      for (w <- 0 until p.nMMapDataByte) {
        when (io.b_mmap.write.en(w)) {
          w_wbyte(w) := io.b_mmap.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.dout := w_wbyte.asTypeOf(w_config.dout)
    }  
    is (ADDR.DSET.U) {
      val w_wbyte = Wire(Vec(p.nMMapDataByte, UInt(8.W)))

      w_wbyte := r_config.dout.asTypeOf(w_wbyte)
      for (w <- 0 until 4) {
        when (io.b_mmap.write.en(w)) {
          w_wbyte(w) := r_config.dout(8 * (w + 1) - 1, 8 * w) | io.b_mmap.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.dout := w_wbyte.asTypeOf(w_config.dout)
    }  
    is (ADDR.DRST.U) {
      val w_wbyte = Wire(Vec(p.nMMapDataByte, UInt(8.W)))

      w_wbyte := r_config.dout.asTypeOf(w_wbyte)
      for (w <- 0 until 4) {
        when (io.b_mmap.write.en(w)) {
          w_wbyte(w) := r_config.dout(8 * (w + 1) - 1, 8 * w) & ~io.b_mmap.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.dout := w_wbyte.asTypeOf(w_config.dout)
    } 
  }
  
  // ******************************
  //              GPIO
  // ******************************   
  io.b_gpio.mode := r_config.mode   
  io.b_gpio.dout := r_config.dout
  r_status.din := io.b_gpio.din

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

object Gpio32 extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Gpio32(Gpio32Config.Default),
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