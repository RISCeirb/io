/*
 * File: i2c.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-22 08:28:43 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.i2c

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.common.util.{Counter}
import herd.io.periph._


class I2cCtrl (p: I2cParams) extends Module {
  import herd.io.periph.i2c.I2cFSM._

  val io = IO(new Bundle {
    val i_config = Input(new I2cConfigBus())
    val o_idle = Output(Bool())
    val o_err_aa = Output(Bool())
    val o_err_da = Output(Bool())

    val b_in = Flipped(new GenRVIO(p.pGen, new I2cCtrlBus(), UInt(8.W)))
    val b_out = new GenRVIO(p.pGen, UInt(0.W), UInt(8.W))

    val b_i2c = new I2cIO()
  })

  val r_fsm = RegInit(s0IDLE)
  val r_config = Reg(new I2cConfigBus())
  val r_ctrl = Reg(new I2cCtrlBus())
  val r_err_aa = RegInit(0.B)
  val r_err_da = RegInit(0.B)
  
  val r_scl_eno = RegInit(0.B)
  val r_scl_out = RegInit(1.B)
  val r_sda_eno = RegInit(0.B)
  val r_sda_out = RegInit(1.B)

  val r_addr = Reg(UInt(7.W))
  val r_data = Reg(UInt(8.W))
  val r_sample = Reg(Bool())

  val w_same = Wire(Bool())
  val w_restart = Wire(Bool())

  // ******************************
  //            COUNTERS
  // ******************************
  val m_ccnt = Module(new Counter(32))
  val m_bcnt = Module(new Counter(3))

  m_ccnt.io.i_limit := r_config.cycle
  m_ccnt.io.i_init := (r_fsm === s0IDLE)
  m_ccnt.io.i_en := (r_fsm =/= s0IDLE)

  m_bcnt.io.i_limit := Mux((r_fsm === s2ADDR), 7.U, 0.U)
  m_bcnt.io.i_init := true.B
  m_bcnt.io.i_en := false.B

  // ******************************
  //             SCLK
  // ******************************
  val w_rise = (m_ccnt.io.o_val === ((r_config.cycle >> 2.U) - 1.U))
  val w_half = (m_ccnt.io.o_val === ((r_config.cycle >> 1.U) - 1.U))
  val w_fall = (m_ccnt.io.o_val === ((r_config.cycle >> 1.U) + (r_config.cycle >> 2.U) - 1.U))
  val w_full = (m_ccnt.io.o_val === (r_config.cycle - 1.U))

  when ((r_fsm =/= s0IDLE) & (r_fsm =/= s1START) & (r_fsm =/= s10STOP) & (r_fsm =/= s11DELAY) & (r_fsm =/= s8RESTART)) {
    when (w_rise) {
      r_scl_out := 1.B
    }
    when (w_fall) {
      r_scl_out := 0.B
    }
  }.elsewhen (r_fsm === s1START) {
    when (w_half) {
      r_scl_out := 0.B
    }    
  }.elsewhen ((r_fsm === s10STOP) | (r_fsm === s8RESTART)) {
    when (w_half) {
      r_scl_out := 1.B
    }   
  }.otherwise {
    r_scl_out := 1.B
  }

  // ******************************
  //              FSM
  // ******************************
  io.o_idle := (r_fsm === s0IDLE)
  io.o_err_aa := r_err_aa
  io.o_err_da := r_err_da

  io.b_in.ready := false.B
  io.b_out.valid := false.B
  io.b_out.exec := 0.U.asTypeOf(io.b_out.exec)
  io.b_out.data.get := r_data

  io.b_i2c.scl.eno := r_scl_eno
  io.b_i2c.scl.out := r_scl_out
  io.b_i2c.sda.eno := r_sda_eno
  io.b_i2c.sda.out := r_sda_out

  w_same := io.b_in.valid & io.b_in.ctrl.get.mb & (r_ctrl.op === io.b_in.ctrl.get.op) & (r_config.addr === io.i_config.addr)
  w_restart := io.b_in.valid & io.b_in.ctrl.get.re & (r_config.addr === io.i_config.addr)

  when (w_half) {
    r_sample := io.b_i2c.sda.in
  }

  switch (r_fsm) {
    // ------------------------------
    //             IDLE
    // ------------------------------
    is (s0IDLE) {
      io.b_in.ready := true.B

      when (io.b_in.valid) {
        r_fsm := s1START

        r_config := io.i_config
        r_addr := io.i_config.addr
        r_ctrl := io.b_in.ctrl.get  
        r_data := io.b_in.data.get  

        r_scl_eno := true.B    
        r_sda_eno := true.B    
        r_sda_out := BIT.START.B   

        r_err_aa := 0.B
        r_err_da := 0.B
      }
    }

    // ------------------------------
    //            START
    // ------------------------------
    is (s1START) {
      when (w_full) {
        r_fsm := s2ADDR

        r_addr := (r_addr << 1.U)

        r_sda_out := r_addr(6) 
      }
    }

    // ------------------------------
    //            ADDRESS
    // ------------------------------
    is (s2ADDR) {
      m_bcnt.io.i_init := false.B
      m_bcnt.io.i_en := false.B

      when (w_full) {
        when (m_bcnt.io.o_flag) {
          r_fsm := s3RW
          m_bcnt.io.i_init := true.B

          r_sda_out := ~r_ctrl.rw()
        }.otherwise {
          m_bcnt.io.i_en := true.B

          r_addr := (r_addr << 1.U)

          r_sda_out := r_addr(6) 
        }
      }
    }

    // ------------------------------
    //              RW
    // ------------------------------
    is (s3RW) {
      when (w_full) {
        r_fsm := s4AACK

        r_sda_eno := false.B    
        r_sda_out := 1.B
      }
    }

    // ------------------------------
    //          ADDRESS ACK
    // ------------------------------
    is (s4AACK) {
      when (m_ccnt.io.o_val === (r_config.cycle - 2.U)) {
        when (r_ctrl.op === OP.SCAN) {
          r_fsm := s9SCAN
          r_data := Mux(r_sample, 0.U, 1.U)
        }
      }.elsewhen (w_full) {
        when (~r_sample) {
          r_fsm := s5DATA

          r_data := (r_data << 1.U)  

          r_sda_eno := r_ctrl.rw()    
          r_sda_out := r_data(7) 
        }.otherwise {
          r_fsm := s10STOP

          r_scl_eno := true.B    
          r_sda_eno := true.B    
          r_sda_out := BIT.STOP.B

          r_err_aa := 1.B
        }              
      }
    }

    // ------------------------------
    //             DATA
    // ------------------------------
    is (s5DATA) {
      m_bcnt.io.i_init := false.B
      m_bcnt.io.i_en := false.B

      when (w_full) {
        r_data := Cat(r_data(6, 0), r_sample)  
          
        r_sda_out := r_data(7)       

        when (m_bcnt.io.o_flag) {
          r_fsm := s6DACK
          m_bcnt.io.i_init := true.B

          when (r_ctrl.rw()) {
            r_sda_eno := false.B
            r_sda_out := true.B
          }.otherwise {
            r_sda_eno := true.B
            when (w_same) {
              r_sda_out := BIT.ACK.B
            }.otherwise {
              r_sda_out := BIT.NACK.B
            }            
          }
        }.otherwise {
          m_bcnt.io.i_en := true.B
        }
      }
    }

    // ------------------------------
    //           DATA ACK
    // ------------------------------
    is (s6DACK) {
      when (m_ccnt.io.o_val === (r_config.cycle - 2.U)) {
        when (~r_ctrl.rw() | ~r_sample) {
          r_fsm := s7END
        }     
      }

      when (w_full) {
        r_fsm := s10STOP

        r_scl_eno := true.B    
        r_sda_eno := true.B    
        r_sda_out := BIT.STOP.B

        r_err_da := 1.B
      }
    }

    // ------------------------------
    //             END
    // ------------------------------
    is (s7END) {
      io.b_in.ready := w_same | w_restart
      io.b_out.valid := ~r_ctrl.rw()
      when (w_same) {
        r_fsm := s5DATA    

        r_data := (io.b_in.data.get << 1.U)

        r_sda_eno := r_ctrl.rw()    
        r_sda_out := io.b_in.data.get(7) 
      }.elsewhen (w_restart) {
        r_fsm := s8RESTART    

        r_addr := io.i_config.addr
        r_ctrl := io.b_in.ctrl.get   
        r_data := io.b_in.data.get   

        r_scl_eno := true.B    
        r_sda_eno := true.B    
        r_sda_out := BIT.IDLE.B
      }.otherwise {
        r_fsm := s10STOP

        r_scl_eno := true.B    
        r_sda_eno := true.B    
        r_sda_out := BIT.STOP.B
      }
    }

    // ------------------------------
    //            RESTART
    // ------------------------------
    is (s8RESTART) {
      when (w_full) {
        r_fsm := s1START

        r_scl_eno := true.B  
        r_sda_eno := true.B      
        r_sda_out := BIT.START.B    
      }
    }

    // ------------------------------
    //             SCAN
    // ------------------------------
    is (s9SCAN) {
      r_fsm := s10STOP
      
      io.b_out.valid := true.B

      r_scl_eno := true.B    
      r_sda_eno := true.B    
      r_sda_out := BIT.STOP.B      
    }

    // ------------------------------
    //             STOP
    // ------------------------------
    is (s10STOP) {
      when (w_full) {
        r_fsm := s11DELAY

        r_scl_eno := false.B    
        r_sda_eno := false.B  
        r_sda_out := BIT.IDLE.B
      }
    }

    // ------------------------------
    //             DELAY
    // ------------------------------
    is (s11DELAY) {
      when (w_full) {
        r_fsm := s0IDLE
      }
    }
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {

  }
}

class I2c (p: I2cParams) extends Module {  
  val io = IO(new Bundle {
    val o_irq = if (p.useMMap) Some(Output(Bool())) else None

    val b_mmap = if (p.useMMap) Some(new PeriphMMapIO(p)) else None  

    val o_status = if (!p.useMMap) Some(Output(new I2cStatusBus())) else None
    val i_config = if (!p.useMMap) Some(Input(new I2cConfigBus())) else None

    val b_port = if (!p.useMMap) Some(new I2cPortIO(p.pGen, p.nDataByte)) else None

    val b_i2c = Vec(p.nChannel, new I2cIO())
  })

  val m_cmd = Module(new GenFifo(p.pGen, new I2cCtrlBus(), UInt(0.W), 4, p.nBufferDepth, p.nDataByte, 1, false))
  val m_tx = Module(new GenFifo(p.pGen, UInt(0.W), UInt(8.W), 4, p.nBufferDepth, p.nDataByte, 1, false))
  val m_ctrl = Module(new I2cCtrl(p))
  val m_rx = Module(new GenFifo(p.pGen, UInt(0.W), UInt(8.W), 4, p.nBufferDepth, 1, p.nDataByte, false))

  val init_config = Wire(new I2cConfigBus())
  val init_status = Wire(new I2cStatusBus())

  init_config := DontCare
  init_config.en := false.B
  init_status := DontCare
  
  val r_config = Reg(new I2cConfigBus())
  val r_status = Reg(new I2cStatusBus())
  val r_rdata = Reg(UInt(p.nMMapDataBit.W))

  val w_config = Wire(new I2cConfigBus())
  val w_status = Wire(new I2cStatusBus())

  w_config := r_config
  w_status := r_status
  w_status.idle := ~m_cmd.io.b_out(0).valid & ~m_tx.io.b_out(0).valid & m_ctrl.io.o_idle
  w_status.full(0) := ~m_cmd.io.b_in(0).ready | ~m_tx.io.b_in(0).ready
  w_status.full(1) := ~m_cmd.io.b_in(1).ready | ~m_tx.io.b_in(1).ready
  w_status.full(2) := ~m_cmd.io.b_in(3).ready | ~m_tx.io.b_in(3).ready
  if (p.nDataByte > 4) {
    w_status.full(3) := ~m_cmd.io.b_in(7).ready | ~m_tx.io.b_in(7).ready
  } else {
    w_status.full(3) := true.B
  }
  w_status.av(0) := m_rx.io.o_fifo(0).valid
  w_status.av(1) := m_rx.io.o_fifo(1).valid
  w_status.av(2) := m_rx.io.o_fifo(3).valid
  if (p.nDataByte >= 4) {
    w_status.av(3) := m_rx.io.o_fifo(7).valid
  } else {
    w_status.av(3) := true.B
  }

  r_config := w_config
  r_status := w_status

  // ******************************
  //       MEMORY MAPPED BUS
  // ******************************
  if (p.useMMap) {  
    m_ctrl.io.i_config := r_config

    // ------------------------------
    //              READ
    // ------------------------------
    io.b_mmap.get.read.data := r_rdata

    r_rdata := 0.U
    switch (io.b_mmap.get.read.addr) {
      is (ADDR.CONFIG.U) {
        r_rdata := Cat( 0.U((6 - IRQ.NBIT).W), r_config.irq_read, r_config.irq_idle, r_config.irq_en,
                        0.U(8.W),
                        0.U(8.W), 
                        0.U(7.W), r_config.en)
      }
      is (ADDR.CYCLE.U) {
        r_rdata := r_config.cycle
      }
      is (ADDR.STATUS.U) {
        r_rdata := Cat( 0.U(8.W),
                        0.U(4.W), w_status.full.asUInt,
                        0.U(4.W), w_status.av.asUInt,
                        w_status.err_da, w_status.err_aa, 0.U(5.W), w_status.idle)
      }
      is (ADDR.ADDR.U) {
        r_rdata := r_config.addr
      }
      is (ADDR.RX_DATA.U) {
        val w_rbyte = Wire(Vec(p.nMMapDataByte, UInt(8.W)))

        w_rbyte := 0.U.asTypeOf(w_rbyte)
        for (r <- 0 until p.nMMapDataByte) {
          when (io.b_mmap.get.read.en(r)) {
            w_rbyte(r) := m_rx.io.b_out(r).data.get              
          }
        }
        r_rdata := w_rbyte.asTypeOf(r_rdata)
      }
    }

    // ------------------------------
    //             WRITE
    // ------------------------------
    switch (io.b_mmap.get.write.addr) {
      is (ADDR.CONFIG.U) {
        when (io.b_mmap.get.write.en(0) & io.b_mmap.get.write.en(3)) {
          w_config.en := io.b_mmap.get.write.data(0)
          w_config.irq_en := io.b_mmap.get.write.data(24)   
          w_config.irq_idle := io.b_mmap.get.write.data(25)     
          w_config.irq_read := io.b_mmap.get.write.data(26 + IRQ.NBIT - 1, 26)      
        }        
      }
      is (ADDR.CYCLE.U) {
        when (io.b_mmap.get.write.en(0) & io.b_mmap.get.write.en(3)) {
          w_config.cycle := io.b_mmap.get.write.data
        }        
      }
      is (ADDR.ADDR.U) {
        when (io.b_mmap.get.write.en(0) & io.b_mmap.get.write.en(3)) {
          w_config.addr := io.b_mmap.get.write.data
        }        
      }
    }

    // ------------------------------
    //         REQUEST COMMAND
    // ------------------------------
    for (b <- 0 until p.nMMapDataByte) {
      m_cmd.io.b_in(b).valid := io.b_mmap.get.write.en(b) & (io.b_mmap.get.write.addr === ADDR.CMD.U)
      m_cmd.io.b_in(b).exec := 0.U.asTypeOf(m_cmd.io.b_in(b).exec)
      m_cmd.io.b_in(b).ctrl.get.op := io.b_mmap.get.write.data(8 * b + 1, 8 * b)
      m_cmd.io.b_in(b).ctrl.get.re := io.b_mmap.get.write.data(8 * b + 6)
      m_cmd.io.b_in(b).ctrl.get.mb := io.b_mmap.get.write.data(8 * b + 7)

      m_tx.io.b_in(b).valid := io.b_mmap.get.write.en(b) & (io.b_mmap.get.write.addr === ADDR.TX_DATA.U)
      m_tx.io.b_in(b).exec := 0.U.asTypeOf(m_tx.io.b_in(b).exec)
      m_tx.io.b_in(b).data.get := io.b_mmap.get.write.data(8 * (b + 1) - 1, 8 * b)
    }

    // ------------------------------
    //           READ BYTE
    // ------------------------------  
    for (b <- 0 until p.nMMapDataByte) {
      m_rx.io.b_out(b).ready := io.b_mmap.get.read.en(b) & (io.b_mmap.get.read.addr === ADDR.RX_DATA.U)
    }

    // ------------------------------
    //           INTERRUPT
    // ------------------------------
    io.o_irq.get := false.B

    when (w_config.irq_en) {
      when (w_config.irq_idle & ~r_status.idle & m_ctrl.io.o_idle) {
        io.o_irq.get := true.B
      }

      switch (w_config.irq_read) {
        is (IRQ.B1)   {
          when (m_rx.io.o_fifo(0).valid) {
            io.o_irq.get := true.B
          }
        }
        is (IRQ.B2)   {
          when (m_rx.io.o_fifo(1).valid) {
            io.o_irq.get := true.B
          }
        }
        is (IRQ.B4)   {
          when (m_rx.io.o_fifo(3).valid) {
            io.o_irq.get := true.B
          }
        }
      }
    }

  // ******************************
  //            EXTERNAL
  // ******************************
  } else {
    m_ctrl.io.i_config := io.i_config.get
    io.o_status.get := w_status

    m_cmd.io.b_in <> io.b_port.get.creq
    m_tx.io.b_in <> io.b_port.get.dreq
    io.b_port.get.read <> m_rx.io.b_out
  }

  // ******************************
  //         REQUEST COMMAND
  // ******************************
  val w_is_write = m_cmd.io.b_out(0).ctrl.get.rw()

  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      m_cmd.io.b_hw.get(h).init("Input")
    }    
  }
  if (p.usePRnd) m_cmd.io.i_prnd.get := 0.U
  m_cmd.io.i_flush := 0.U.asTypeOf(m_cmd.io.i_flush)

  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      m_tx.io.b_hw.get(h).init("Input")
    }    
  }
  if (p.usePRnd) m_tx.io.i_prnd.get := 0.U
  m_tx.io.i_flush := 0.U.asTypeOf(m_tx.io.i_flush)

  m_cmd.io.b_out(0).ready := m_ctrl.io.b_in.ready & (~w_is_write | m_tx.io.b_out(0).valid)
  m_tx.io.b_out(0).ready := m_ctrl.io.b_in.ready & m_cmd.io.b_out(0).valid & w_is_write
  m_ctrl.io.b_in.valid := m_cmd.io.b_out(0).valid & (~w_is_write | m_tx.io.b_out(0).valid)
  m_ctrl.io.b_in.exec := m_cmd.io.b_out(0).exec
  m_ctrl.io.b_in.ctrl.get := m_cmd.io.b_out(0).ctrl.get
  m_ctrl.io.b_in.data.get := m_tx.io.b_out(0).data.get

  // ******************************
  //           READ BYTE
  // ******************************
  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      m_rx.io.b_hw.get(h).init("Input")
    }    
  }
  if (p.usePRnd) m_rx.io.i_prnd.get := 0.U
  m_rx.io.i_flush := 0.U.asTypeOf(m_rx.io.i_flush)

  m_rx.io.b_in(0) <> m_ctrl.io.b_out

  // ******************************
  //              I/O
  // ******************************
  val w_i2c_sda_in = Wire(Vec(p.nChannel + 1, Vec(p.nChannel, Bool())))

  for (c0 <- 0 until (p.nChannel + 1)) {
    for (c1 <- 0 until p.nChannel) {
      if (c1 == c0) {
        w_i2c_sda_in(c0)(c1) := 1.B
      } else {
        w_i2c_sda_in(c0)(c1) := io.b_i2c(c1).sda.in
      }
    }
  }

  m_ctrl.io.b_i2c.scl.in := 1.B
  m_ctrl.io.b_i2c.sda.in := w_i2c_sda_in(p.nChannel).asUInt.andR
  for (c <- 0 until p.nChannel) {
    io.b_i2c(c).scl.eno := m_ctrl.io.b_i2c.scl.eno
    io.b_i2c(c).scl.out := m_ctrl.io.b_i2c.scl.out
    io.b_i2c(c).sda.eno := m_ctrl.io.b_i2c.sda.eno
    io.b_i2c(c).sda.out := m_ctrl.io.b_i2c.sda.out
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    dontTouch(w_config)
    dontTouch(w_status)
  }  
}

object I2cCtrl extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new I2cCtrl(I2cConfig.Default),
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

object I2c extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new I2c(I2cConfig.Default),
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