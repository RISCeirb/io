/*
 * File: keyboard.scala                                                        *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-22 08:27:56 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.ps2

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.common.util.{Counter}
import herd.io.periph._


class Ps2KeyboardCtrl (p: Ps2KeyboardParams) extends Module {
  import herd.io.periph.ps2.Ps2FSM._

  val io = IO(new Bundle {
    val o_idle = Output(Bool())
    val i_config = Input(new Ps2KeyboardConfigBus())

    val b_in = Flipped(new GenRVIO(p.pGen, UInt(0.W), UInt(8.W)))
    val b_out = new GenRVIO(p.pGen, Bool(), UInt(8.W))

    val b_ps2 = new Ps2IO()
  })

  val r_fsm = RegInit(s0IDLE)
  val r_config = Reg(new Ps2KeyboardConfigBus())
  
  val r_clk = RegInit(0.B)
  val r_clk_in = RegInit(0.B)
  val r_clk_old = RegInit(0.B)
  val r_eno = RegInit(0.B)
  val r_data = Reg(UInt(8.W))
  val r_error = Reg(Bool())
  val r_wdata = Reg(UInt(8.W))

  // ******************************
  //            COUNTERS
  // ******************************
  val m_ccnt = Module(new Counter(33))
  val m_bcnt = Module(new Counter(3))

  m_ccnt.io.i_limit := (r_config.cycle << 1.U)
  m_ccnt.io.i_init := (r_fsm === s0IDLE) | (r_fsm === s4REND)
  m_ccnt.io.i_en := (r_fsm =/= s0IDLE) & (r_fsm =/= s4REND)

  m_bcnt.io.i_limit := 0.U
  m_bcnt.io.i_init := true.B
  m_bcnt.io.i_en := false.B

  // ******************************
  //             SCLK
  // ******************************
  val w_fall = Wire(Bool())
  val w_rise = Wire(Bool())

  val w_half = (m_ccnt.io.o_val === ((r_config.cycle >> 1.U) - 1.U))
  val w_full = (m_ccnt.io.o_val === (r_config.cycle - 1.U))
  val w_double = (m_ccnt.io.o_val === ((r_config.cycle << 1.U) - 1.U))

  when (r_fsm =/= s0IDLE) {
    when (w_half | w_full) {
      r_clk := ~r_clk
    }
  } .otherwise {
    r_clk := 1.B
  }

  r_clk_in := io.b_ps2.clk.in
  r_clk_old := r_clk_in
  w_fall := r_clk_old & ~r_clk_in
  w_rise := ~r_clk_old & r_clk_in

  // ******************************
  //              FSM
  // ******************************
  switch (r_fsm) {
    // ------------------------------
    //             IDLE
    // ------------------------------
    is (s0IDLE) {
      when (io.b_in.valid) {
        r_fsm := s1SSTART   
        r_config := io.i_config
      }.elsewhen(w_fall & ~io.b_ps2.data.in) {
        r_fsm := s1RDATA
        r_config := io.i_config
      }
    }

    // ------------------------------
    //              REC
    // ------------------------------
    // ..............................
    //             DATA
    // ..............................
    is (s1RDATA) {
      m_bcnt.io.i_init := false.B
      m_bcnt.io.i_en := false.B

      when (w_fall) {
        m_ccnt.io.i_init := true.B
        when (m_bcnt.io.o_flag) {
          r_fsm := s2RPARITY
          m_bcnt.io.i_init := true.B
        }.otherwise {
          m_bcnt.io.i_en := true.B
        }
      }
    }

    // ..............................
    //            PARITY
    // ..............................
    is (s2RPARITY) {
      when (w_fall) {
        r_fsm := s3RSTOP
        m_ccnt.io.i_init := true.B
      }
    }

    // ..............................
    //             STOP
    // ..............................
    is (s3RSTOP) {
      when (w_fall) {
        r_fsm := s4REND
        m_ccnt.io.i_init := true.B
      }
    }

    // ..............................
    //             END
    // ..............................
    is (s4REND) {
      r_fsm := s0IDLE      
    }
  }

  // Reset when incomplete
  when (w_double) {
    r_fsm := s0IDLE           
  }

  // ******************************
  //             DATA
  // ******************************
  switch (r_fsm) {
    // ..............................
    //             DATA
    // ..............................
    is (s1RDATA) {
      when (w_fall) {
        r_data := Cat(io.b_ps2.data.in, r_data(7, 1))
      }
    }

    // ..............................
    //            PARITY
    // ..............................
    is (s2RPARITY) {
      when (w_fall) {
        r_error := (r_data.xorR ^ io.b_ps2.data.in)
      }
    }
  }

  // ******************************
  //              I/O
  // ******************************
  io.o_idle := false.B 
  io.b_in.ready := false.B 
  io.b_out.valid := false.B 
  io.b_out.exec := 0.U.asTypeOf(io.b_out.exec)
  io.b_out.ctrl.get := r_error
  io.b_out.data.get := r_data

  switch (r_fsm) {
    // ------------------------------
    //             IDLE
    // ------------------------------
    is (s0IDLE) {
      io.o_idle := true.B
      io.b_in.ready := true.B
      when (io.b_in.valid) {
        r_eno := true.B  
      }.elsewhen(w_fall) {
        r_eno := false.B
      }
    }

    // ------------------------------
    //            REC END
    // ------------------------------
    is (s4REND) {
      io.b_out.valid := true.B
      when (w_fall) {
        r_eno := false.B
      }
    }
  }

  io.b_ps2.clk.eno := r_eno
  io.b_ps2.clk.out := r_clk
  io.b_ps2.data.eno := r_eno
  io.b_ps2.data.out := r_data(0)


  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {

  }
}

class Ps2Keyboard (p: Ps2KeyboardParams) extends Module {  
  val io = IO(new Bundle {
    val o_irq_idle = if (p.useMMap) Some(Output(Bool())) else None
    val o_irq_read = if (p.useMMap) Some(Output(Bool())) else None  

    val b_mmap = if (p.useMMap) Some(new PeriphMMapIO(p)) else None  

    val o_status = if (!p.useMMap) Some(Output(new Ps2KeyboardStatusBus())) else None
    val i_config = if (!p.useMMap) Some(Input(new Ps2KeyboardConfigBus())) else None

    val b_port = if (!p.useMMap) Some(new Ps2PortIO(p.pGen, p.nDataByte)) else None

    val b_ps2 = new Ps2IO()
  })

  val m_write = Module(new GenFifo(p.pGen, UInt(0.W), UInt(8.W), 4, p.nBufferDepth, p.nDataByte, 1, false))
  val m_ctrl = Module(new Ps2KeyboardCtrl(p))
  val m_read = Module(new GenFifo(p.pGen, Bool(), UInt(8.W), 4, p.nBufferDepth, 1, p.nDataByte, false))

  val init_status = Wire(new Ps2KeyboardStatusBus())
  val init_config = Wire(new Ps2KeyboardConfigBus())

  init_status := DontCare
  init_config := DontCare
  init_config.en := false.B

  val r_status = RegInit(init_status)
  val r_config = RegInit(init_config)
  val r_rdata = Reg(UInt(p.nMMapDataBit.W))

  val w_status = Wire(new Ps2KeyboardStatusBus())
  val w_config = Wire(new Ps2KeyboardConfigBus())

  w_status := r_status
  w_status.idle := ~m_write.io.b_out(0).valid & m_ctrl.io.o_idle
  w_status.full(0) := ~m_write.io.b_in(0).ready
  w_status.full(1) := ~m_write.io.b_in(1).ready
  w_status.full(2) := ~m_write.io.b_in(3).ready
  if (p.nDataByte > 4) {
    w_status.full(3) := ~m_write.io.b_in(7).ready
  } else {
    w_status.full(3) := true.B
  }

  w_status.av(0) := m_read.io.o_fifo(0).valid
  w_status.av(1) := m_read.io.o_fifo(1).valid
  w_status.av(2) := m_read.io.o_fifo(3).valid
  if (p.nDataByte >= 4) {
    w_status.av(3) := m_read.io.o_fifo(7).valid
  } else {
    w_status.av(3) := false.B
  }
  w_config := r_config

  r_status := w_status
  r_config := w_config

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
      is (ADDR.STATUS.U) {
        r_rdata := Cat( 0.U(8.W),
                        0.U(4.W), w_status.full.asUInt,
                        0.U(4.W), w_status.av.asUInt,
                        0.U(7.W), w_status.idle)
      }
      is (ADDR.CONFIG.U) {
        r_rdata := Cat( 0.U((8 - IRQ.NBIT).W), r_config.irq,
                        0.U(8.W),
                        0.U(8.W),
                        0.U(7.W), r_config.en)
      }
      is (ADDR.READ.U) {
        val w_rbyte = Wire(Vec(p.nMMapDataByte, UInt(8.W)))

        w_rbyte := 0.U.asTypeOf(w_rbyte)
        for (r <- 0 until p.nMMapDataByte) {
          when (io.b_mmap.get.read.en(r)) {
            w_rbyte(r) := m_read.io.b_out(r).data.get              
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
    }

    // ------------------------------
    //           WRITE BYTE
    // ------------------------------
    for (b <- 0 until p.nMMapDataByte) {
      m_write.io.b_in(b).valid := io.b_mmap.get.write.en(b) & (io.b_mmap.get.write.addr === ADDR.WRITE.U)
      m_write.io.b_in(b).exec := 0.U.asTypeOf(m_write.io.b_in(b).exec)
      m_write.io.b_in(b).data.get := io.b_mmap.get.write.data(8 * (b + 1) - 1, 8 * b)
    }

    // ------------------------------
    //           READ BYTE
    // ------------------------------  
    for (b <- 0 until p.nMMapDataByte) {
      m_read.io.b_out(b).ready := io.b_mmap.get.read.en(b) & (io.b_mmap.get.read.addr === ADDR.READ.U)
    }

    // ------------------------------
    //           INTERRUPT
    // ------------------------------
    io.o_irq_idle.get := ~r_status.idle & m_ctrl.io.o_idle

    io.o_irq_read.get := false.B
    switch (w_config.irq) {
      is (IRQ.B1)   { io.o_irq_read.get := m_read.io.o_fifo(0).valid}
      is (IRQ.B2)   { io.o_irq_read.get := m_read.io.o_fifo(1).valid}
      is (IRQ.B4)   { io.o_irq_read.get := m_read.io.o_fifo(3).valid}
      is (IRQ.B8)   {
        if (p.nMMapDataByte >= 8) {
                      io.o_irq_read.get := m_read.io.o_fifo(7).valid
        }      
      }
    }

  // ******************************
  //            EXTERNAL
  // ******************************
  } else {
    m_ctrl.io.i_config := io.i_config.get
    io.o_status.get := w_status

    m_write.io.b_in <> io.b_port.get.write
    io.b_port.get.read <> m_read.io.b_out
  }

  // ******************************
  //           WRITE BYTE
  // ******************************
  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      m_write.io.b_hw.get(h).init("Input")
    }
  }
  if (p.usePRnd) m_write.io.i_prnd.get := 0.U
  m_write.io.i_flush := 0.U.asTypeOf(m_write.io.i_flush)

  m_ctrl.io.b_in <> m_write.io.b_out(0)

  // ******************************
  //           READ BYTE
  // ******************************
  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      m_read.io.b_hw.get(h).init("Input")
    }
  }
  if (p.usePRnd) m_read.io.i_prnd.get := 0.U
  m_read.io.i_flush := 0.U.asTypeOf(m_read.io.i_flush)

  m_read.io.b_in(0) <> m_ctrl.io.b_out

  // ******************************
  //              I/O
  // ******************************
  m_ctrl.io.b_ps2 <> io.b_ps2

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }  
}

object Ps2KeyboardCtrl extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Ps2KeyboardCtrl(Ps2KeyboardConfig.Default),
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

object Ps2Keyboard extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Ps2Keyboard(Ps2KeyboardConfig.Default),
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

