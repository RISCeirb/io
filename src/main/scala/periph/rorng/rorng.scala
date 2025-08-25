/*
 * File: rorng.scala                                                           *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-07-20 10:38:31 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.rorng

import chisel3._
import chisel3.util._

import herd.common.gen._ 
import herd.io.periph._


class RORng (p: RORngParams) extends Module {  
  val io = IO(new Bundle {
    val b_mmap = new PeriphMMapIO(p)
  })

  val m_rnd = Module(new Random(5, 3, 64))

  val init_config = Wire(new RORngConfigBus())
  val init_status = Wire(new RORngStatusBus())

  init_config := DontCare
  init_config.en := false.B

  init_status := DontCare
  init_status.av := false.B

  val r_config = RegInit(init_config)
  val r_status = RegInit(init_status)
  val r_rnd = Reg(UInt(8.W))
  val r_rdata = Reg(UInt(p.nMMapDataBit.W))

  val w_config = Wire(new RORngConfigBus())
  val w_status = Wire(new RORngStatusBus())

  w_config := r_config
  w_status := r_status
  r_config := w_config
  r_status := w_status

  // ******************************
  //             READ             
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
                      0.U(7.W), r_status.av)
    }
    is (ADDR.RANDOM.U) {
      r_rdata := r_rnd
    }
  }

  // ******************************
  //             RANDOM
  // ******************************
  m_rnd.io.i_en := r_config.en

  w_status.av := (~(io.b_mmap.read.en(0) & (io.b_mmap.read.addr === ADDR.RANDOM.U)) & r_status.av) | m_rnd.io.o_valid

  when (m_rnd.io.o_valid) {
    r_rnd := m_rnd.io.o_data
  }.elsewhen (io.b_mmap.read.en(0) & (io.b_mmap.read.addr === ADDR.RANDOM.U)) {
    r_rnd := 0.U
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
  }
}

object RORng extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new RORng(RORngConfig.Default),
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

