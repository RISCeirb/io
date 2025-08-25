/*
 * File: spi.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-22 08:27:09 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.spi

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.common.util.{Counter}
import herd.io.periph._


class SpiCtrl (p: SpiParams) extends Module {
  import herd.io.periph.spi.SpiFSM._

  val io = IO(new Bundle {
    val i_config = Input(new SpiConfigBus(p))
    val o_idle = Output(Bool())

    val b_req = Flipped(new GenRVIO(p.pGen, new SpiCtrlBus(), UInt(8.W)))
    val b_read = new GenRVIO(p.pGen, UInt(0.W), UInt(8.W))

    val b_spi = new SpiIO(p.nSlave)
  })

  val r_fsm = RegInit(s0IDLE)
  val r_config = Reg(new SpiConfigBus(p))
  val r_ctrl = Reg(new SpiCtrlBus())
  
  val r_csn = RegInit(VecInit(Seq.fill(p.nSlave)(true.B)))
  val r_sclk = RegInit(0.B)
  val r_rdata = Reg(UInt(8.W))
  val r_wdata = Reg(UInt(8.W))

  // ******************************
  //            COUNTERS
  // ******************************
  val m_ccnt = Module(new Counter(32))
  val m_bcnt = Module(new Counter(3))

  m_ccnt.io.i_limit := r_config.cycle
  m_ccnt.io.i_init := (r_fsm === s0IDLE) | (r_fsm === s3END)
  m_ccnt.io.i_en := (r_fsm =/= s0IDLE) & (r_fsm =/= s3END)

  m_bcnt.io.i_limit := 0.U
  m_bcnt.io.i_init := true.B
  m_bcnt.io.i_en := false.B

  // ******************************
  //             SCLK
  // ******************************
  val w_half = (m_ccnt.io.o_val === ((r_config.cycle >> 1.U) - 1.U))
  val w_full = (m_ccnt.io.o_val === (r_config.cycle - 1.U))

  when ((r_fsm =/= s0IDLE) & (r_fsm =/= s1SYNC) & (r_fsm =/= s4DELAY)) {
    when (w_half | w_full) {
      r_sclk := ~r_sclk
    }
  } .otherwise {
    r_sclk := 0.B
  }

  // ******************************
  //              FSM
  // ******************************
  switch (r_fsm){
    // ------------------------------
    //             IDLE
    // ------------------------------
    is (s0IDLE) {
      when (io.b_req.valid) {
        r_config := io.i_config
        r_ctrl := io.b_req.ctrl.get

        when (io.b_req.ctrl.get.cmd =/= CMD.NO) {
          r_fsm := s1SYNC
          r_csn(io.i_config.slave) := false.B  
        }.otherwise {
          r_fsm := s5SCLK

          r_csn(io.i_config.slave) := true.B  
        }
              
      }
    }

    // ------------------------------
    //          SYNCHRONIZE
    // ------------------------------
    is (s1SYNC) {
      when (m_ccnt.io.o_flag){
        r_fsm := s2DATA
      }
    }

    // ------------------------------
    //             DATA
    // ------------------------------
    is (s2DATA) {
      m_bcnt.io.i_init := false.B
      m_bcnt.io.i_en := false.B

      when (m_bcnt.io.o_val === 7.U) {
        when (m_ccnt.io.o_val === (r_config.cycle - 2.U)) {
          m_bcnt.io.i_init := true.B
          r_fsm := s3END
        }
      }.otherwise {
        when (m_ccnt.io.o_flag) {
          m_bcnt.io.i_en := true.B
        }
      }
    }

    // ------------------------------
    //             END
    // ------------------------------
    is (s3END) {
      when (io.b_req.valid & (io.i_config.slave === r_config.slave) & io.b_req.ctrl.get.mb) {
        r_fsm := s2DATA
        r_ctrl := io.b_req.ctrl.get
      }.elsewhen(io.b_req.valid & (io.i_config.slave =/= r_config.slave)) {
        r_fsm := s1SYNC
        r_config := io.i_config
        r_ctrl := io.b_req.ctrl.get

        r_csn(r_config.slave) := true.B
        r_csn(io.i_config.slave) := false.B
      }.otherwise {
        r_fsm := s4DELAY
        
        r_csn(r_config.slave) := true.B
      }
    }

    // ------------------------------
    //            DELAY
    // ------------------------------
    is (s4DELAY) {
      when (io.b_req.valid & (io.i_config.slave =/= r_config.slave)) {
        r_fsm := s1SYNC
        r_config := io.i_config
        r_ctrl := io.b_req.ctrl.get

        r_csn(r_config.slave) := true.B
        r_csn(io.i_config.slave) := false.B
      }.otherwise {
        when (m_ccnt.io.o_flag) {
          r_fsm := s0IDLE
        }
      }
    }

    // ------------------------------
    //             SCLK
    // ------------------------------
    is (s5SCLK) {
      m_bcnt.io.i_init := m_ccnt.io.o_flag & m_bcnt.io.o_flag
      m_bcnt.io.i_en := m_ccnt.io.o_flag    

      when (m_ccnt.io.o_flag & m_bcnt.io.o_flag) {
        r_fsm := s0IDLE        
      }
    }
  }

  // ******************************
  //              DATA
  // ******************************
  switch (r_fsm){
    // ------------------------------
    //             IDLE
    // ------------------------------
    is (s0IDLE) {
      when (io.b_req.valid) {
        when (io.i_config.big) {
          r_wdata := Reverse(io.b_req.data.get)
        }.otherwise {
          r_wdata := io.b_req.data.get
        }
        
      }
    }

    // ------------------------------
    //             DATA
    // ------------------------------
    is (s2DATA) {
      when (w_half) {
        switch (r_ctrl.mode) {
          is (MODE.BASE) {
            when (r_config.big) {
              r_rdata := Cat(r_rdata(6, 0), io.b_spi.data.in(1))
            }.otherwise {
              r_rdata := Cat(io.b_spi.data.in(0), r_rdata(7, 1))
            }            
          }
          is (MODE.DUAL) {
            when (r_config.big) {
              r_rdata := Cat(r_rdata(5, 0), io.b_spi.data.in(1, 0))
            }.otherwise {
              r_rdata := Cat(io.b_spi.data.in(1, 0), r_rdata(7, 2))
            }            
          }
          is (MODE.QUAD) {
            when (r_config.big) {
              r_rdata := Cat(r_rdata(3, 0), io.b_spi.data.in(3, 0))
            }.otherwise {
              r_rdata := Cat(io.b_spi.data.in(3, 0), r_rdata(7, 4))
            }            
          }
        }
      }

      when (w_full) {
        switch (r_ctrl.mode) {
          is (MODE.BASE) {  r_wdata := (r_wdata >> 1.U)}
          is (MODE.DUAL) {  r_wdata := (r_wdata >> 2.U)}
          is (MODE.QUAD) {  r_wdata := (r_wdata >> 4.U)}
        }
      }
    }

    // ------------------------------
    //             END
    // ------------------------------
    is (s3END) {
      when (io.b_req.valid & (((io.i_config.slave === r_config.slave) & io.b_req.ctrl.get.mb) | (io.i_config.slave =/= r_config.slave))) {
        when (r_config.big) {
          r_wdata := Reverse(io.b_req.data.get)
        }.otherwise {
          r_wdata := io.b_req.data.get
        }
      }
    }

    // ------------------------------
    //            DELAY
    // ------------------------------
    is (s4DELAY) {
      when (io.b_req.valid & (io.i_config.slave === r_config.slave)) {
        when (io.i_config.big) {
          r_wdata := Reverse(io.b_req.data.get)
        }.otherwise {
          r_wdata := io.b_req.data.get
        }
      }
    }
  }

  // ******************************
  //              I/O
  // ******************************
  io.o_idle := false.B
  io.b_req.ready := false.B
  io.b_read.valid := false.B
  io.b_read.exec := 0.U.asTypeOf(io.b_read.exec)
  io.b_read.data.get := r_rdata

  switch (r_fsm){
    // ------------------------------
    //             IDLE
    // ------------------------------
    is (s0IDLE) {
      io.o_idle := true.B
      io.b_req.ready := true.B
    }

    // ------------------------------
    //             END
    // ------------------------------
    is (s3END) {
      io.b_req.ready := ((io.i_config.slave === r_config.slave) & io.b_req.ctrl.get.mb) | (io.i_config.slave =/= r_config.slave)
      io.b_read.valid := (r_ctrl.cmd === CMD.R) | (r_ctrl.cmd === CMD.RW)
    }

    // ------------------------------
    //            DELAY
    // ------------------------------
    is (s4DELAY) {
      io.b_req.ready := (io.i_config.slave =/= r_config.slave)
    }
  }

  io.b_spi.csn := r_csn
  io.b_spi.sclk := r_sclk
  io.b_spi.data.eno := 0.U
  io.b_spi.data.out := r_wdata
  switch (r_ctrl.mode) {
    is (MODE.BASE) {  io.b_spi.data.eno := 1.U}
    is (MODE.DUAL) {  io.b_spi.data.eno := Mux(((r_ctrl.cmd === CMD.W) | (r_ctrl.cmd === CMD.RW)), 3.U,   0.U)}
    is (MODE.QUAD) {  io.b_spi.data.eno := Mux(((r_ctrl.cmd === CMD.W) | (r_ctrl.cmd === CMD.RW)), 15.U,  0.U)}
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {

  }
}

class Spi (p: SpiParams) extends Module {
  require((p.nSlave <= 8), "Only 8 SPI slaves can be connected to Spi.")
  
  val io = IO(new Bundle {
    val o_irq_req = if (p.useMMap) Some(Output(Bool())) else None
    val o_irq_read = if (p.useMMap) Some(Output(Bool())) else None

    val b_mmap = if (p.useMMap) Some(new PeriphMMapIO(p)) else None  

    val o_status = if (!p.useMMap) Some(Output(new SpiStatusBus(p))) else None
    val i_config = if (!p.useMMap) Some(Input(new SpiConfigBus(p))) else None

    val b_port = if (!p.useMMap) Some(new SpiPortIO(p.pGen, p.nDataByte)) else None

    val b_spi = new SpiIO(p.nSlave)
  })

  val m_creq = Module(new GenFifo(p.pGen, new SpiCtrlBus(), UInt(0.W), 3, p.nBufferDepth, p.nDataByte, 1, false))
  val m_dreq = Module(new GenFifo(p.pGen, UInt(0.W), UInt(8.W), 3, p.nBufferDepth, p.nDataByte, 1, false))
  val m_ctrl = Module(new SpiCtrl(p))
  val m_read = Module(new GenFifo(p.pGen, UInt(0.W), UInt(8.W), 3, p.nBufferDepth, 1, p.nDataByte, false))

  val init_config = Wire(new SpiConfigBus(p))
  val init_status = Wire(new SpiStatusBus(p))

  init_config := DontCare
  init_config.en := false.B
  init_status := DontCare

  val r_config = RegInit(init_config)
  val r_status = RegInit(init_status)
  val r_rdata = Reg(UInt(p.nMMapDataBit.W))

  val w_config = Wire(new SpiConfigBus(p))
  val w_status = Wire(new SpiStatusBus(p))

  w_config := r_config
  w_status := r_status
  w_status.idle := ~m_creq.io.b_out(0).valid & ~m_dreq.io.b_out(0).valid & m_ctrl.io.o_idle
  w_status.full(0) := ~m_creq.io.b_in(0).ready | ~m_dreq.io.b_in(0).ready
  w_status.full(1) := ~m_creq.io.b_in(1).ready | ~m_dreq.io.b_in(1).ready
  w_status.full(2) := ~m_creq.io.b_in(3).ready | ~m_dreq.io.b_in(3).ready
  if (p.nDataByte > 4) {
    w_status.full(3) := ~m_creq.io.b_in(7).ready | ~m_dreq.io.b_in(7).ready
  } else {
    w_status.full(3) := true.B
  }
  w_status.av(0) := m_read.io.o_fifo(0).valid
  w_status.av(1) := m_read.io.o_fifo(1).valid
  w_status.av(2) := m_read.io.o_fifo(3).valid
  if (p.nDataByte >= 4) {
    w_status.av(3) := m_read.io.o_fifo(7).valid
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
                        0.U(5.W), (r_config.slave + 0.U(3.W)), 
                        0.U(2.W), r_config.big, r_config.mode, r_config.cpha, r_config.cpol, r_config.en)
      }
      is (ADDR.CYCLE.U) {
        r_rdata := r_config.cycle
      }
      is (ADDR.STATUS.U) {
        r_rdata := Cat( 0.U(8.W),
                        0.U(4.W), w_status.av.asUInt,
                        0.U(4.W), w_status.full.asUInt,
                        0.U(7.W), w_status.idle)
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
          w_config.cpol := io.b_mmap.get.write.data(1)
          w_config.cpha := io.b_mmap.get.write.data(2)
          w_config.mode := io.b_mmap.get.write.data(4, 3)
          w_config.big := io.b_mmap.get.write.data(5)
          w_config.slave := io.b_mmap.get.write.data(10, 8)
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
    //         REQUEST COMMAND
    // ------------------------------
    for (b <- 0 until p.nMMapDataByte) {
      m_creq.io.b_in(b).valid := io.b_mmap.get.write.en(b) & (io.b_mmap.get.write.addr === ADDR.CREQ.U)
      m_creq.io.b_in(b).exec := 0.U.asTypeOf(m_creq.io.b_in(b).exec)
      m_creq.io.b_in(b).ctrl.get.mb := io.b_mmap.get.write.data(8 * b)
      m_creq.io.b_in(b).ctrl.get.mode := io.b_mmap.get.write.data(8 * b + 2, 8 * b + 1)
      m_creq.io.b_in(b).ctrl.get.cmd := io.b_mmap.get.write.data(8 * b + 5, 8 * b + 3)

      m_dreq.io.b_in(b).valid := io.b_mmap.get.write.en(b) & (io.b_mmap.get.write.addr === ADDR.DREQ.U)
      m_dreq.io.b_in(b).exec := 0.U.asTypeOf(m_dreq.io.b_in(b).exec)
      m_dreq.io.b_in(b).data.get := io.b_mmap.get.write.data(8 * (b + 1) - 1, 8 * b)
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
    io.o_irq_req.get := ~r_status.idle & m_ctrl.io.o_idle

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

    m_creq.io.b_in <> io.b_port.get.creq
    m_dreq.io.b_in <> io.b_port.get.dreq
    io.b_port.get.read <> m_read.io.b_out
  }

  // ******************************
  //         REQUEST COMMAND
  // ******************************
  val w_is_write = ((m_creq.io.b_out(0).ctrl.get.cmd === CMD.W) | (m_creq.io.b_out(0).ctrl.get.cmd === CMD.RW))

  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      m_creq.io.b_hw.get(h).init("Input")
    }    
  }
  if (p.usePRnd) m_creq.io.i_prnd.get := 0.U
  m_creq.io.i_flush := 0.U.asTypeOf(m_creq.io.i_flush)

  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      m_dreq.io.b_hw.get(h).init("Input")
    }     
  }
  if (p.usePRnd) m_dreq.io.i_prnd.get := 0.U
  m_dreq.io.i_flush := 0.U.asTypeOf(m_dreq.io.i_flush)

  m_creq.io.b_out(0).ready := m_ctrl.io.b_req.ready & (~w_is_write | m_dreq.io.b_out(0).valid)
  m_dreq.io.b_out(0).ready := m_ctrl.io.b_req.ready & m_creq.io.b_out(0).valid & w_is_write
  m_ctrl.io.b_req.valid := m_creq.io.b_out(0).valid & (~w_is_write | m_dreq.io.b_out(0).valid)
  m_ctrl.io.b_req.exec := m_creq.io.b_out(0).exec
  m_ctrl.io.b_req.ctrl.get := m_creq.io.b_out(0).ctrl.get
  when (m_creq.io.b_out(0).ctrl.get.mode === MODE.AUTO) {
    m_ctrl.io.b_req.ctrl.get.mode := r_config.mode
  }
  m_ctrl.io.b_req.data.get := m_dreq.io.b_out(0).data.get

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

  m_read.io.b_in(0) <> m_ctrl.io.b_read

  // ******************************
  //              I/O
  // ******************************
  m_ctrl.io.b_spi <> io.b_spi

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }  
}

object SpiCtrl extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new SpiCtrl(SpiConfig.Default),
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

object Spi extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Spi(SpiConfig.Default),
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

