/*
 * File: rorng.scala                                                           *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-03-16 09:29:40 am                                       *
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
  val r_rdata = Reg(UInt(p.nDataBit.W))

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
//  m_rnd.io.i_en := r_config.en
  m_rnd.io.i_en := 1.B

  w_status.av := (~(io.b_mmap.read.en(0) & (io.b_mmap.read.addr === ADDR.RANDOM.U)) & r_status.av) | m_rnd.io.o_valid

  when (m_rnd.io.o_valid) {
    r_rnd := m_rnd.io.o_data
  }.elsewhen (io.b_mmap.read.en(0) & (io.b_mmap.read.addr === ADDR.RANDOM.U)) {
    r_rnd := 0.U
  }


//   def nRORngInv: Int = 5
//   def nRORngCell: Int = 3
//   val m_ro = Seq.tabulate(nRORngCell) { s =>
//     val m_ro = Module(new ROSv(nRORngInv + s * 2))
//     m_ro
//   }
// 
//   val w_cell = Wire(Vec(nRORngCell, Bool()))
//   val w_bit = Wire(Bool())
// 
//   for (c <- 0 until nRORngCell) {
//     m_ro(c).io.clock := clock
//     m_ro(c).io.reset := reset
// 
//     m_ro(c).io.i_en := 1.B
//     w_cell(c) := m_ro(c).io.o_bit
//   }
// 
//   w_bit := w_cell.asUInt.xorR 
// 
// //  val m_ro = Module(new ROSv(3))
// //
// //  dontTouch(m_ro.io)
// //
// //  m_ro.io.clock := clock
// //  m_ro.io.reset := reset
// //
// //  m_ro.io.i_en := 1.B
// //  
// //  val w_bit = Wire(Bool())
// //
// //  w_bit := m_ro.io.o_bit
// 
//   dontTouch(w_bit)
// 
//   when (r_config.en) {
// 
//   }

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
    new RORng(RORngConfigBase),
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

