/*
 * File: rclock.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-07-24 08:19:09 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.rclock

import chisel3._
import chisel3.util._

import herd.common.gen._ 
import herd.io.periph._


class RClock (p: RClockParams) extends Module {  
  val io = IO(new Bundle {
    val b_mmap = new PeriphMMapIO(p)
  })

  val init_config = Wire(new RClockConfigBus())

  init_config := DontCare
  init_config.en := false.B

  val r_config = RegInit(init_config)
  val r_time = Reg(new RClockTimeBus())
  val r_rdata = Reg(UInt(p.nMMapDataBit.W))

  val w_config = Wire(new RClockConfigBus())
  val w_time = Wire(new RClockTimeBus())

  w_config := r_config
  w_time := r_time

  r_config := w_config
  r_time := w_time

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
    is (ADDR.CYCLE.U) {
      r_rdata := r_config.cycle
    }
    is (ADDR.YEAR.U) {
      r_rdata := r_time.year
    }
    is (ADDR.YEARH.U) {
      r_rdata := r_time.year(63, 32)
    }
    is (ADDR.DAY.U) {
      r_rdata := r_time.day
    }
    is (ADDR.HOUR.U) {
      r_rdata := r_time.hour
    }
    is (ADDR.MIN.U) {
      r_rdata := r_time.min
    }
    is (ADDR.SEC.U) {
      r_rdata := r_time.sec
    }
    is (ADDR.MILL.U) {
      r_rdata := r_time.mill
    }
    is (ADDR.COUNT.U) {
      r_rdata := r_time.count
    }
    is (ADDR.TSC.U) {
      r_rdata := r_time.tsc
    }
    is (ADDR.TSCH.U) {
      r_rdata := r_time.tsc(63, 32)
    }
  }

  // ******************************
  //           REAL CLOCK
  // ******************************
  when (r_config.en) {
    when (r_time.count === (r_config.cycle - 1.U)) {
      w_time.count := 0.U
      when (r_time.mill === 999999.U) {
        w_time.mill := 0.U
        when (r_time.sec === 59.U) {
          w_time.sec := 0.U
          w_time.tsc := r_time.tsc + 1.U
          when (r_time.min === 59.U) {
            w_time.min := 0.U
            when (r_time.hour === 23.U) {
              w_time.hour := 0.U
              when (((r_time.day === 365.U) & (r_time.year(1, 0) === 0.U)) | ((r_time.day === 364.U) & (r_time.year(1, 0) =/= 0.U)))  {
                w_time.day := 0.U
                w_time.year := r_time.year + 1.U                
              }.otherwise {
                w_time.day := r_time.day + 1.U
              }
            }.otherwise {
              w_time.hour := r_time.hour + 1.U
            }
          }.otherwise {
            w_time.min := r_time.min + 1.U
          }
        }.otherwise {
          w_time.sec := r_time.sec + 1.U
        }
      }.otherwise {
        w_time.mill := r_time.mill + 1.U
      }
    }.otherwise {
      w_time.count := r_time.count + 1.U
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
    is (ADDR.CYCLE.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_config.cycle := io.b_mmap.write.data
      }        
    }
    is (ADDR.YEAR.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_time.year := Cat(r_time.year(63, 32), io.b_mmap.write.data(31, 0))
      } 
      if (p.nMMapDataBit >= 64) {
        when (io.b_mmap.write.en(0) & io.b_mmap.write.en(7)) {
          w_time.year := io.b_mmap.write.data
        } 
      }       
    }
    is (ADDR.YEARH.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_time.year := Cat(io.b_mmap.write.data(31, 0), r_time.year(31, 0))
      }       
    }
    is (ADDR.DAY.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_time.day := io.b_mmap.write.data
      }       
    }
    is (ADDR.HOUR.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_time.hour := io.b_mmap.write.data
      }       
    }
    is (ADDR.MIN.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_time.min := io.b_mmap.write.data
      }       
    }
    is (ADDR.SEC.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_time.sec := io.b_mmap.write.data
      }       
    }
    is (ADDR.MILL.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_time.mill := io.b_mmap.write.data
      }       
    }
    is (ADDR.COUNT.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_time.count := io.b_mmap.write.data
      }       
    }
    is (ADDR.TSC.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_time.tsc := Cat(r_time.tsc(63, 32), io.b_mmap.write.data(31, 0))
      } 
      if (p.nMMapDataBit >= 64) {
        when (io.b_mmap.write.en(0) & io.b_mmap.write.en(7)) {
          w_time.tsc := io.b_mmap.write.data
        } 
      }       
    }
    is (ADDR.TSCH.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_time.tsc := Cat(io.b_mmap.write.data(31, 0), r_time.tsc(31, 0))
      }       
    }
  }
}

object RClock extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new RClock(RClockConfig.Default),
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

