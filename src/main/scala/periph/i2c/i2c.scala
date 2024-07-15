/*
 * File: i2c.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-07-15 04:53:25 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.i2c

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.common.tools.{Counter}
import herd.io.periph._


class I2cCtrl (p: I2cParams) extends Module {
  import herd.io.periph.i2c.I2cFSM._

  val io = IO(new Bundle {
    val i_config = Input(new I2cConfigBus())
    val o_idle = Output(Bool())
    val o_err_aa = Output(Bool())
    val o_err_da = Output(Bool())

    val b_in = Flipped(new GenRVIO(p, new I2cCtrlBus(), UInt(8.W)))
    val b_out = new GenRVIO(p, UInt(0.W), UInt(8.W))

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
  val r_in = Reg(Bool())

  val w_same = Wire(Bool())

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

  when ((r_fsm =/= s0IDLE) & (r_fsm =/= s1START) & (r_fsm =/= s8STOP) & (r_fsm =/= s9DELAY)) {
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
  }.elsewhen (r_fsm === s8STOP) {
    when (w_half) {
      r_scl_out := 1.B
    }   
  }.otherwise {
    r_scl_out := 1.B
  }

  // ******************************
  //              FSM
  // ******************************
  w_same := io.b_in.valid & io.b_in.ctrl.get.mb & (r_ctrl.rw === io.b_in.ctrl.get.rw) & (r_config.addr === io.i_config.addr)

  switch (r_fsm) {
    // ------------------------------
    //             IDLE
    // ------------------------------
    is (s0IDLE) {
      when (io.b_in.valid) {
        r_fsm := s1START
        r_config := io.i_config
        r_addr := io.i_config.addr
        r_ctrl := io.b_in.ctrl.get    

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
        }.otherwise {
          m_bcnt.io.i_en := true.B
        }
      }
    }

    // ------------------------------
    //              RW
    // ------------------------------
    is (s3RW) {
      when (w_full) {
        r_fsm := s4AACK
      }
    }

    // ------------------------------
    //          ADDRESS ACK
    // ------------------------------
    is (s4AACK) {
      when (w_full) {
        when (~r_in) {
          r_fsm := s5DATA
        }.otherwise {
          r_fsm := s8STOP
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
        when (m_bcnt.io.o_flag) {
          r_fsm := s6DACK
          m_bcnt.io.i_init := true.B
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
        when (~r_ctrl.rw | ~r_in) {
          r_fsm := s7END
        }     
      }

      when (w_full) {
        r_fsm := s8STOP
        r_err_da := 1.B
      }
    }

    // ------------------------------
    //             END
    // ------------------------------
    is (s7END) {
      when (w_same & (r_ctrl.rw | (r_sda_out === BIT.ACK.B))) {
        r_fsm := s5DATA    
        r_addr := io.i_config.addr
      }.otherwise {
        r_fsm := s8STOP
      }
    }

    // ------------------------------
    //             STOP
    // ------------------------------
    is (s8STOP) {
      when (w_full) {
        r_fsm := s9DELAY
      }
    }

    // ------------------------------
    //             DELAY
    // ------------------------------
    is (s9DELAY) {
      when (w_full) {
        r_fsm := s0IDLE
      }
    }
  }

  // ******************************
  //              DATA
  // ******************************
  when (w_half) {
    r_in := io.b_i2c.sda.in
  }

  switch (r_fsm) {
    // ------------------------------
    //             IDLE
    // ------------------------------
    is (s0IDLE) {
      when (io.b_in.valid) {
        r_data := io.b_in.data.get
        r_scl_eno := true.B    
        r_sda_eno := true.B    
        r_sda_out := BIT.START.B    
      }
    }

    // ------------------------------
    //            START
    // ------------------------------
    is (s1START) {
      when (w_full) {
        r_addr := (r_addr << 1.U)
        r_sda_out := r_addr(6) 
      }
    }

    // ------------------------------
    //            ADDRESS
    // ------------------------------
    is (s2ADDR) {
      when (w_full) {
        when (m_bcnt.io.o_flag) {
          r_sda_out := ~r_ctrl.rw
        }.otherwise {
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
        r_sda_eno := false.B    
        r_sda_out := 1.B
      }
    }

    // ------------------------------
    //          ADDRESS ACK
    // ------------------------------
    is (s4AACK) {
      when (w_full) {
        when (~r_in) {
          r_data := (r_data << 1.U)  
          r_sda_eno := r_ctrl.rw    
          r_sda_out := r_data(7) 
        }.otherwise {
          r_scl_eno := true.B    
          r_sda_eno := true.B    
          r_sda_out := BIT.STOP.B
        }        
      }
    }

    // ------------------------------
    //             DATA
    // ------------------------------
    is (s5DATA) {
      when (w_half & ~r_ctrl.rw) {
        r_data := Cat(r_data(6, 0), io.b_i2c.sda.in)
      }

      when (w_full) {
        when (m_bcnt.io.o_flag) {
          when (r_ctrl.rw) {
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
        }.elsewhen(r_ctrl.rw) {
          r_data := (r_data << 1.U)
          r_sda_out := r_data(7) 
        }
      }
    }

    // ------------------------------
    //           DATA ACK
    // ------------------------------
    is (s6DACK) {
      when (w_full) {
        r_scl_eno := true.B    
        r_sda_eno := true.B    
        r_sda_out := BIT.STOP.B
      }
    }

    // ------------------------------
    //             END
    // ------------------------------
    is (s7END) {
      when (w_same & (r_ctrl.rw | (r_sda_out === BIT.ACK.B))) {
        r_data := (io.b_in.data.get << 1.U)
        r_sda_eno := r_ctrl.rw    
        r_sda_out := io.b_in.data.get(7) 
      }.otherwise {
        r_scl_eno := true.B    
        r_sda_eno := true.B    
        r_sda_out := BIT.STOP.B
      }
    }

    // ------------------------------
    //             STOP
    // ------------------------------
    is (s8STOP) {
      when (w_full) {
        r_scl_eno := false.B    
        r_sda_eno := false.B  
        r_sda_out := BIT.IDLE.B
      }
    }
  }

  // ******************************
  //             I/Os
  // ******************************
  io.o_idle := (r_fsm === s0IDLE)
  io.o_err_aa := r_err_aa
  io.o_err_da := r_err_da
  io.b_in.ready := false.B
  io.b_out.valid := false.B
  io.b_out.hart := 0.U
  io.b_out.data.get := r_data

  io.b_i2c.scl.eno := r_scl_eno
  io.b_i2c.scl.out := r_scl_out
  io.b_i2c.sda.eno := r_sda_eno
  io.b_i2c.sda.out := r_sda_out

  switch (r_fsm){
    // ------------------------------
    //             IDLE
    // ------------------------------
    is (s0IDLE) {
      io.b_in.ready := true.B
    }

    // ------------------------------
    //             END
    // ------------------------------
    is (s7END) {
      io.b_in.ready := io.b_in.ctrl.get.mb & (r_ctrl.rw === io.b_in.ctrl.get.rw) & (r_config.addr === io.i_config.addr)
      io.b_out.valid := ~r_ctrl.rw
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
    val o_irq_req = if (p.useMMap) Some(Output(Bool())) else None
    val o_irq_read = if (p.useMMap) Some(Output(Bool())) else None  

    val b_mmap = if (p.useMMap) Some(new PeriphMMapIO(p)) else None  

    val o_status = if (!p.useMMap) Some(Output(new I2cStatusBus())) else None
    val i_config = if (!p.useMMap) Some(Input(new I2cConfigBus())) else None

    val b_port = if (!p.useMMap) Some(new I2cPortIO(p, p.nDataByte)) else None

    val b_i2c = new I2cIO()
  })

  val m_cmd = Module(new GenFifo(p,new I2cCtrlBus(), UInt(0.W), 4, p.nBufferDepth, p.nDataByte, 1, false))
  val m_tx = Module(new GenFifo(p, UInt(0.W), UInt(8.W), 4, p.nBufferDepth, p.nDataByte, 1, false))
  val m_ctrl = Module(new I2cCtrl(p))
  val m_rx = Module(new GenFifo(p, UInt(0.W), UInt(8.W), 4, p.nBufferDepth, 1, p.nDataByte, false))

  val init_config = Wire(new I2cConfigBus())
  val init_status = Wire(new I2cStatusBus())

  init_config := DontCare
  init_config.en := false.B
  init_status := DontCare
  
  val r_config = Reg(new I2cConfigBus())
  val r_status = Reg(new I2cStatusBus())
  val r_rdata = Reg(UInt(p.nDataBit.W))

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
  w_status.av(0) := m_rx.io.o_val(0).valid
  w_status.av(1) := m_rx.io.o_val(1).valid
  w_status.av(2) := m_rx.io.o_val(3).valid
  if (p.nDataByte >= 4) {
    w_status.av(3) := m_rx.io.o_val(7).valid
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
        r_rdata := Cat( 0.U((8 - IRQ.NBIT).W), r_config.irq,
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
        val w_rbyte = Wire(Vec(p.nDataByte, UInt(8.W)))

        w_rbyte := 0.U.asTypeOf(w_rbyte)
        for (r <- 0 until p.nDataByte) {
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
          w_config.irq := io.b_mmap.get.write.data(24 + IRQ.NBIT - 1, 24)        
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
    for (b <- 0 until p.nDataByte) {
      m_cmd.io.b_in(b).valid := io.b_mmap.get.write.en(b) & (io.b_mmap.get.write.addr === ADDR.CMD.U)
      m_cmd.io.b_in(b).hart := 0.U
      m_cmd.io.b_in(b).ctrl.get.rw := io.b_mmap.get.write.data(8 * b)
      m_cmd.io.b_in(b).ctrl.get.mb := io.b_mmap.get.write.data(8 * b + 7)

      m_tx.io.b_in(b).valid := io.b_mmap.get.write.en(b) & (io.b_mmap.get.write.addr === ADDR.TX_DATA.U)
      m_tx.io.b_in(b).hart := 0.U
      m_tx.io.b_in(b).data.get := io.b_mmap.get.write.data(8 * (b + 1) - 1, 8 * b)
    }

    // ------------------------------
    //           READ BYTE
    // ------------------------------  
    for (b <- 0 until p.nDataByte) {
      m_rx.io.b_out(b).ready := io.b_mmap.get.read.en(b) & (io.b_mmap.get.read.addr === ADDR.RX_DATA.U)
    }

    // ------------------------------
    //           INTERRUPT
    // ------------------------------
    io.o_irq_req.get := ~r_status.idle & m_ctrl.io.o_idle

    io.o_irq_read.get := false.B
    switch (w_config.irq) {
      is (IRQ.B1)   { io.o_irq_read.get := m_rx.io.o_val(0).valid}
      is (IRQ.B2)   { io.o_irq_read.get := m_rx.io.o_val(1).valid}
      is (IRQ.B4)   { io.o_irq_read.get := m_rx.io.o_val(3).valid}
      is (IRQ.B8)   {
        if (p.nDataByte >= 8) {
                      io.o_irq_read.get := m_rx.io.o_val(7).valid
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
  val w_is_write = m_cmd.io.b_out(0).ctrl.get.rw

  m_cmd.io.i_flush(0) := false.B
  m_tx.io.i_flush(0) := false.B

  m_cmd.io.b_out(0).ready := m_ctrl.io.b_in.ready & (~w_is_write | m_tx.io.b_out(0).valid)
  m_tx.io.b_out(0).ready := m_ctrl.io.b_in.ready & m_cmd.io.b_out(0).valid & w_is_write
  m_ctrl.io.b_in.valid := m_cmd.io.b_out(0).valid & (~w_is_write | m_tx.io.b_out(0).valid)
  m_ctrl.io.b_in.hart := m_cmd.io.b_out(0).hart
  m_ctrl.io.b_in.ctrl.get := m_cmd.io.b_out(0).ctrl.get
  m_ctrl.io.b_in.data.get := m_tx.io.b_out(0).data.get

  // ******************************
  //           READ BYTE
  // ******************************  
  m_rx.io.i_flush(0) := false.B

  m_rx.io.b_in(0) <> m_ctrl.io.b_out

  // ******************************
  //              I/O
  // ******************************
  m_ctrl.io.b_i2c <> io.b_i2c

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
    new I2cCtrl(I2cConfigBase),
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
    new I2c(I2cConfigBase),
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