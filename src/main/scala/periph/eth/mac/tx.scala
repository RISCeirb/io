/*
 * File: tx.scala                                                              *
 * Created Date: 2023-06-16 03:22:10 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2024-04-25 03:50:15 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2024 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._
import herd.common.mem.ram._
import herd.common.tools.{Counter}


class EthMacTxCtrl (p: EthMacParams) extends Module {
  import herd.io.periph.eth.EthMacTxFSM._
  
  val io = IO(new Bundle {
    val o_status = Output(new EthMacTxStatusBus(p))
    val i_config = Input(new EthMacTxConfigBus(p))

    val b_flow = Flipped(new GenRVIO(p, UInt(0.W), UInt(8.W)))
    val b_buf = if (p.nTxBuffer > 0) Some(Flipped(new BufferIO(log2Ceil(p.nTxBufferData), p.nDataByte))) else None

    val b_frame = new GenRVIO(p, new EthMaxTxFrameBus(), UInt(8.W))
  })  

  val m_fcs = Module(new EthCrc32(8))
  val m_bcnt = Module(new Counter(16))

  val r_fsm = RegInit(s0IDLE)
  val r_config = Reg(new EthMacTxConfigBus(p))
  val r_pad = Reg(UInt(6.W))
  val r_rslct = Reg(UInt(log2Ceil(p.nTxBuffer + 1).W))
  val r_rsize = Reg(UInt(log2Ceil(p.nTxBufferByte + 1).W))
  val r_rcnt = Reg(UInt(log2Ceil(p.nTxBufferByte + 1).W))
  val r_raddr = Reg(UInt(log2Ceil(p.nTxBufferByte).W))
  val r_end = Reg(Bool())
  val r_cut = Reg(Bool())

  val w_byte = Wire(UInt(8.W))
  val w_fcs = Wire(Vec(4, UInt(8.W)))
  val w_buf_fire = Wire(Vec(p.nTxBuffer, Bool()))
  val w_buf_slct = Wire(UInt(log2Ceil(p.nTxBuffer + 1).W))
  val w_raddr = Wire(UInt(log2Ceil(p.nTxBufferByte).W))

  // ******************************
  //          BUFFER STATE
  // ****************************** 
  for (tb <- 0 until p.nTxBuffer) {
    w_buf_fire(tb) := (io.i_config.buf_state(tb) === TXSTATE.WAIT) & (io.i_config.buf_size(tb) > 0.U)
  }
  w_buf_slct := PriorityEncoder(w_buf_fire.asUInt)  

  // ******************************
  //              FSM
  // ******************************
  // ------------------------------
  //            DEFAULT
  // ------------------------------
  r_fsm := s0IDLE

  m_bcnt.io.i_limit := 0.U
  m_bcnt.io.i_init := true.B
  m_bcnt.io.i_en := false.B

  io.o_status := DontCare
  io.o_status.idle := (r_fsm === s0IDLE)
  io.o_status.cut := r_cut
  io.o_status.end := r_end
  io.o_status.buf_rslct := r_rslct
  io.o_status.buf_rcnt := r_rcnt

  io.b_flow.ready := false.B
  
  io.b_frame.valid := (r_fsm =/= s0IDLE)
  io.b_frame.hart := 0.U
  io.b_frame.ctrl.get.start := false.B
  io.b_frame.ctrl.get.ipg := false.B
  if (p.nTxBuffer > 0) {
    when (r_config.buf) {
      w_byte := io.b_buf.get.rdata >> (r_raddr(log2Ceil(p.nDataByte) - 1, 0) << 3.U)
    }.otherwise {
      w_byte := io.b_flow.data.get
    }   
  } else { 
    w_byte := io.b_flow.data.get
  }
  io.b_frame.data.get := w_byte

  w_raddr := r_raddr
  r_raddr := w_raddr
  if (p.nTxBuffer > 0) {
    io.b_buf.get.en := true.B 
    io.b_buf.get.wen := 0.U
    io.b_buf.get.addr := (w_raddr >> log2Ceil(p.nDataByte).U)
    io.b_buf.get.wdata := DontCare
  }

  switch(r_fsm) {
    // ------------------------------
    //             INIT
    // ------------------------------
    is (s0IDLE) {
      r_cut := false.B
      when (io.i_config.en & ((~io.i_config.buf & io.b_flow.valid) | (io.i_config.buf & w_buf_fire.asUInt.orR))) {
        r_config := io.i_config
        r_rslct := w_buf_slct
        when (io.i_config.raw) {
          r_rsize := io.i_config.buf_size(w_buf_slct)
        }.otherwise {
          r_rsize := io.i_config.buf_size(w_buf_slct) - 8.U
        }        
        r_rcnt := 0.U
        w_raddr := io.i_config.buf_start(w_buf_slct)
        when (~io.i_config.raw) { 
          r_fsm := s1PRE
          for (m <- 0 until 6) {
            r_config.mac(m) := io.i_config.mac(6 - 1 - m)
          }
          if (p.nTxBuffer > 0) {
            when (io.i_config.buf) {
              r_pad := Mux((io.i_config.buf_size(w_buf_slct) >= (46 + 8).U), 0.U, ((46 + 8).U - io.i_config.buf_size(w_buf_slct)))  
            }.otherwise {
              r_pad := Mux((io.i_config.flow_size >= 46.U), 0.U, (46.U - io.i_config.flow_size))  
            }            
          } else {
            r_pad := Mux((io.i_config.flow_size >= 46.U), 0.U, (46.U - io.i_config.flow_size))  
          }             
        }.otherwise {   
          r_fsm := s10RAW   
        }
      }
    }

    // ------------------------------
    //           PREAMBLE
    // ------------------------------
    is (s1PRE) {
      r_fsm := s1PRE

      m_bcnt.io.i_limit := 7.U
      m_bcnt.io.i_init := false.B
      io.b_frame.ctrl.get.start := (m_bcnt.io.o_val === 0.U)
      w_byte := "h55".U

      when (io.b_frame.ready) {
        m_bcnt.io.i_en := true.B    

        when (m_bcnt.io.o_flag) {
          r_fsm := s2SFD
        }
      }      
    }

    // ------------------------------
    //           PREAMBLE
    // ------------------------------
    is (s2SFD) {
      r_fsm := s2SFD

      w_byte := "hd5".U

      when (io.b_frame.ready) {
        r_fsm := s3DST
      }      
    }

    // ------------------------------
    //        MAC DESTINATION
    // ------------------------------
    is (s3DST) {
      r_fsm := s3DST

      m_bcnt.io.i_limit := 6.U
      m_bcnt.io.i_init := false.B

      when (io.b_frame.ready) {     
        r_cut := r_cut | ~io.b_flow.valid  
        io.b_flow.ready := ~r_config.buf
        m_bcnt.io.i_en := true.B 

        if (p.nTxBuffer > 0) {
          w_raddr := r_raddr + 1.U
          r_rcnt := r_rcnt + 1.U
        }

        when (m_bcnt.io.o_flag) {
          r_fsm := s4SRC
        } 
      }      
    }

    // ------------------------------
    //           MAC SOURCE
    // ------------------------------
    is (s4SRC) {
      r_fsm := s4SRC

      m_bcnt.io.i_limit := 6.U
      m_bcnt.io.i_init := false.B
      w_byte := r_config.mac(m_bcnt.io.o_val)

      when (io.b_frame.ready) {
        m_bcnt.io.i_en := true.B  

        when (m_bcnt.io.o_flag) {
          r_fsm := s5TYPE
        }      
      }
    }

    // ------------------------------
    //         TYPE / LENGTH
    // ------------------------------
    is (s5TYPE) {
      r_fsm := s5TYPE

      m_bcnt.io.i_limit := 2.U
      m_bcnt.io.i_init := false.B

      when (io.b_frame.ready) {   
        r_cut := r_cut | ~io.b_flow.valid 
        io.b_flow.ready := ~r_config.buf
        m_bcnt.io.i_en := true.B 

        if (p.nTxBuffer > 0) {
          w_raddr := r_raddr + 1.U
          r_rcnt := r_rcnt + 1.U
        }

        when (m_bcnt.io.o_flag) {
          r_fsm := s6DATA
        }          
      }
    }

    // ------------------------------
    //             DATA
    // ------------------------------
    is (s6DATA) {
      r_fsm := s6DATA

      if (p.nTxBuffer > 0) {
        when (r_config.buf) {
          m_bcnt.io.i_limit := r_rsize
        }.otherwise {
          m_bcnt.io.i_limit := r_config.flow_size
        }        
      } else {
        m_bcnt.io.i_limit := r_config.flow_size
      }
      
      m_bcnt.io.i_init := false.B

      when (io.b_frame.ready) {
        r_cut := r_cut | ~io.b_flow.valid 
        io.b_flow.ready := ~r_config.buf
        m_bcnt.io.i_en := true.B 

        if (p.nTxBuffer > 0) {
          w_raddr := r_raddr + 1.U
          r_rcnt := r_rcnt + 1.U
        }

        when (m_bcnt.io.o_flag) {
          r_end := 1.B
          when (r_pad === 0.U) {
            r_fsm := s8FCS
          }.otherwise {
            r_fsm := s7PAD
          }
        }              
      }
    }

    // ------------------------------
    //            PADDING
    // ------------------------------
    is (s7PAD) {
      r_fsm := s7PAD

      m_bcnt.io.i_limit := r_pad
      m_bcnt.io.i_init := false.B
      w_byte := r_config.dpad      

      when (io.b_frame.ready) {
        m_bcnt.io.i_en := true.B  

        when (m_bcnt.io.o_flag) {
          r_fsm := s8FCS
        }     
      }
    }

    // ------------------------------
    //             FCS
    // ------------------------------
    is (s8FCS) {
      r_fsm := s8FCS

      m_bcnt.io.i_limit := 4.U
      m_bcnt.io.i_init := false.B   
      io.b_frame.data.get := w_fcs(m_bcnt.io.o_val)

      when (io.b_frame.ready) {
        m_bcnt.io.i_en := true.B  

        when (m_bcnt.io.o_flag) {
          r_fsm := s9IPG
        }      
      }
    }

    // ------------------------------
    //              RAW
    // ------------------------------
    is (s10RAW) {
      r_fsm := s10RAW

      when (io.b_frame.ready) {
        if (p.nTxBuffer > 0) {
          when ((~io.i_config.buf & ~io.b_flow.valid) | (io.i_config.buf & (r_rcnt === (r_rsize - 1.U)))) {
            r_fsm := s9IPG
          }
          w_raddr := r_raddr + 1.U
          r_rcnt := r_rcnt + 1.U
          r_end := 1.B
        } else {
          when (~io.b_flow.valid) {
            r_fsm := s9IPG
            r_end := 1.B
          }
        }
      }
    }

    // ------------------------------
    //     INTERPACKET GAP (IPG)
    // ------------------------------
    is (s9IPG) {
      r_fsm := s9IPG

      io.b_frame.ctrl.get.ipg := true.B
      io.b_frame.data.get := 0.U

      when (io.b_frame.ready) {    
        r_fsm := s0IDLE       
        r_end := 0.B       
      }
    }
  }

  // ******************************
  //              FCS
  // ******************************
  m_fcs.io.i_init := r_config.fcs_init
  m_fcs.io.i_poly := r_config.fcs_poly

  m_fcs.io.i_en := (r_fsm =/= s0IDLE) & (r_fsm =/= s8FCS) & io.b_frame.ready
  m_fcs.io.i_first := (m_bcnt.io.o_val === 0.U) & (r_fsm === s3DST)  
  m_fcs.io.i_bits := w_byte

  for (f <- 0 until 4) {
    w_fcs(f) := m_fcs.io.o_crc((f + 1) * 8 - 1, f * 8)
  }  

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    if (p.nTxBuffer > 0) {
      dontTouch(io.b_buf.get)
    }
  } 
}

class EthMacTxIntf (p: EthMacParams) extends Module {  
  require((p.hasMii || p.hasRmii || p.hasRgmii), "At least one valid Ethernet MAC/PHY format must be specified.")
  
  val io = IO(new Bundle {
    val i_config = Input(new EthMacTxConfigBus(p))

    val b_frame = Flipped(new GenRVIO(p, new EthMaxTxFrameBus(), UInt(8.W)))
    
//    val clk_tx = Input(Clock())
//    val rst_tx = Input(Bool())
    val b_tx = new EthMiiTxIO()
  })  

//  val m_fifo = Module(new GenAFifo(p, new EthMaxTxFrameBus(), UInt(8.W), 8, 2))
  val m_fifo = Module(new GenFifo(p, new EthMaxTxFrameBus(), UInt(8.W), 4, 2, 1, 1, false))
  val m_dcnt = Module(new Counter(8))

//  val r_config = withClockAndReset(io.clk_tx, io.rst_tx) {Reg(new EthMacTxConfigBus(p))}
//  val r_tx_valid = withClockAndReset(io.clk_tx, io.rst_tx) {RegInit(false.B)}
//  val r_tx_data = withClockAndReset(io.clk_tx, io.rst_tx) {Reg(UInt(8.W))}
  val r_config = Reg(new EthMacTxConfigBus(p))
  val r_tx_valid = RegInit(false.B)
  val r_tx_data = Reg(UInt(8.W))

  val w_config = Wire(new EthMacTxConfigBus(p))
  val w_tx_limit = Wire(UInt(4.W))
  val w_tx_shift = Wire(UInt(4.W))
  
  // ******************************
  //             INPUT
  // ******************************
  m_fifo.io.i_flush(0) := false.B
//  m_fifo.io.clk_in := clock
//  m_fifo.io.rst_in := reset.asBool
  m_fifo.io.b_in(0) <> io.b_frame

  // ******************************
  //             OUTPUT
  // ******************************
  // ------------------------------
  //             FIFO
  // ------------------------------
//  m_fifo.io.clk_out := io.clk_tx
//  m_fifo.io.rst_out := io.rst_tx
  m_fifo.io.b_out(0).ready := (~r_tx_valid & ~m_fifo.io.b_out(0).ctrl.get.ipg) | m_dcnt.io.o_flag

  // ------------------------------
  //             CONFIG
  // ------------------------------
  when (m_fifo.io.b_out(0).valid & m_fifo.io.b_out(0).ctrl.get.start) {
    r_config := io.i_config
    w_config := io.i_config
  }.otherwise {
    w_config := r_config
  }

  // ------------------------------
  //             FORMAT
  // ------------------------------
  val w_use_mii = Wire(Bool())
  val w_use_rmii = Wire(Bool())
  val w_use_rgmii = Wire(Bool())

  w_use_mii := p.hasMii.B & (r_config.format === FORMAT.MII)
  w_use_rmii := p.hasRmii.B & (r_config.format === FORMAT.RMII)
  w_use_rgmii := p.hasRgmii.B & (r_config.format === FORMAT.RGMII)

  when (w_use_mii) {
    w_tx_limit := 2.U
    w_tx_shift := 4.U
  }.elsewhen(w_use_rmii) {
    w_tx_limit := 4.U
    w_tx_shift := 2.U
  }.elsewhen(w_use_rgmii) {
    w_tx_limit := 1.U
    w_tx_shift := 8.U
  }.otherwise {
    if (p.hasMii) {
      w_tx_limit := 2.U
      w_tx_shift := 4.U
    } else if (p.hasRmii) {
      w_tx_limit := 4.U
      w_tx_shift := 2.U
    } else if (p.hasRgmii) {
      w_tx_limit := 1.U
      w_tx_shift := 8.U
    } else {
      w_tx_limit := 2.U
      w_tx_shift := 4.U      
    }
  }

  // ------------------------------
  //              TX
  // ------------------------------
  m_dcnt.io.i_limit := Mux(~r_tx_valid & m_fifo.io.b_out(0).ctrl.get.ipg, r_config.ipg, w_tx_limit)
  m_dcnt.io.i_init := ~r_tx_valid & ~m_fifo.io.b_out(0).ctrl.get.ipg
  m_dcnt.io.i_en := r_tx_valid | m_fifo.io.b_out(0).ctrl.get.ipg

  when (~r_tx_valid | m_dcnt.io.o_flag) {
    r_tx_valid := m_fifo.io.b_out(0).valid & ~m_fifo.io.b_out(0).ctrl.get.ipg
    r_tx_data := Mux(m_fifo.io.b_out(0).ctrl.get.ipg, 0.U, m_fifo.io.b_out(0).data.get)
  }.otherwise {
    r_tx_data := (r_tx_data >> w_tx_shift)
  }

  io.b_tx.valid := r_tx_valid
  io.b_tx.data := r_tx_data    
  
  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    dontTouch(w_use_mii)
    dontTouch(w_use_rmii)
    dontTouch(w_use_rgmii)
    dontTouch(w_tx_limit)
    dontTouch(w_tx_shift)
  }  
}

class EthMacTx (p: EthMacParams) extends Module {
  val io = IO(new Bundle {
    val o_status = Output(new EthMacTxStatusBus(p))
    val i_config = Input(new EthMacTxConfigBus(p))

    val b_flow = Vec(p.nDataByte, Flipped(new GenRVIO(p, UInt(0.W), UInt(8.W))))
    val b_buf = if (p.nTxBuffer > 0) Some(new BufferIO(log2Ceil(p.nTxBufferData), p.nDataByte)) else None

    val clk_tx = Input(Clock())
    val rst_tx = Input(Bool())
    val b_tx = new EthMiiTxIO()
  })  

  val m_status = Module(new SyncFF(p, new EthMacTxStatusBus(p), UInt(0.W), 2))
  val m_config = Module(new SyncFF(p, new EthMacTxConfigBus(p), UInt(0.W), 2))
  val m_flow_in = Module(new GenFifo(p, UInt(0.W), UInt(8.W), 4, (p.nDataByte * 2), p.nDataByte, 1, false))
  val m_flow = Module(new GenAFifo(p, UInt(0.W), UInt(8.W), (p.nDataByte * 2), 2))
  val m_flow_out = withClockAndReset(io.clk_tx, io.rst_tx) {Module(new GenFifo(p, UInt(0.W), UInt(8.W), 4, p.nTxFlowDepth, 1, 1, false))}
//  val m_buf = if (p.nTxBuffer > 0) Some(Module(new DataRam("", p.nTxBufferData, p.nDataByte))) else None
  val m_buf = if (p.nTxBuffer > 0) Some(Module(new Data2ClkRam("", p.nTxBufferData, p.nDataByte))) else None
  val m_ctrl = withClockAndReset(io.clk_tx, io.rst_tx) {Module(new EthMacTxCtrl(p))}
  val m_intf = withClockAndReset(io.clk_tx, io.rst_tx) {Module(new EthMacTxIntf(p))}
//  val m_ctrl = Module(new EthMacTxCtrl(p))
//  val m_intf = Module(new EthMacTxIntf(p))

  // ******************************
  //             STATUS
  // ****************************** 
  m_status.io.clk_in := io.clk_tx
  m_status.io.rst_in := io.rst_tx

  m_status.io.b_in.hart := 0.U
  m_status.io.b_in.ctrl.get := m_ctrl.io.o_status

  m_status.io.clk_out := clock
  m_status.io.rst_out := reset.asBool
  io.o_status := m_status.io.b_out.ctrl.get
  io.o_status.flow_depth := p.nTxFlowDepth.U
  for (db <- 0 until 4) {
    if ((pow(2, db).toInt) <= p.nDataByte) {
      io.o_status.flow_full(db) := ~m_flow_in.io.b_in(pow(2, db).toInt - 1).ready
    } else {
      io.o_status.flow_full(db) := true.B
    }
  }
  io.o_status.buf_depth := p.nTxBufferDepth.U

//  io.o_status.idle := m_ctrl.io.o_idle
//  io.o_status.cut := m_ctrl.io.o_cut
//  io.o_status.end := m_ctrl.io.o_end
//  io.o_status.flow_depth := p.nTxFlowDepth.U
//  for (db <- 0 until 4) {
//    if ((pow(2, db).toInt) <= p.nDataByte) {
//      io.o_status.flow_full(db) := ~m_flow.io.b_in(pow(2, db).toInt - 1).ready
//    } else {
//      io.o_status.flow_full(db) := true.B
//    }
//  }
//  io.o_status.buf_depth := p.nTxBufferDepth.U
//  io.o_status.buf_rslct :=  m_ctrl.io.o_rslct
//  io.o_status.buf_rcnt :=  m_ctrl.io.o_rcnt
  
  // ******************************
  //             CONFIG
  // ****************************** 
  m_config.io.clk_in := clock
  m_config.io.rst_in := reset.asBool

  m_config.io.b_in.hart := 0.U
  m_config.io.b_in.ctrl.get := io.i_config

  m_config.io.clk_out := io.clk_tx
  m_config.io.rst_out := io.rst_tx
  
  // ******************************
  //              FLOW
  // ****************************** 
  m_flow_in.io.i_flush(0) := false.B
  m_flow_out.io.i_flush(0) := false.B

  m_flow_in.io.b_in <> io.b_flow

  m_flow.io.clk_in := clock
  m_flow.io.rst_in := reset.asBool
  m_flow.io.b_in <> m_flow_in.io.b_out(0)

  m_flow.io.clk_out := io.clk_tx
  m_flow.io.rst_out := io.rst_tx
  m_flow_out.io.b_in(0) <> m_flow.io.b_out  

  // ******************************
  //             BUFFER
  // ******************************
  if (p.nTxBuffer > 0) {
    m_buf.get.io.b_port(0).clk := clock
    m_buf.get.io.b_port(0).rst := reset.asBool
    m_buf.get.io.b_port(0).en := io.b_buf.get.en
    m_buf.get.io.b_port(0).wen := io.b_buf.get.wen
    m_buf.get.io.b_port(0).addr := io.b_buf.get.addr
    m_buf.get.io.b_port(0).wdata := io.b_buf.get.wdata
    io.b_buf.get.rdata := m_buf.get.io.b_port(0).rdata

    m_buf.get.io.b_port(1).clk := io.clk_tx
    m_buf.get.io.b_port(1).rst := io.rst_tx
    m_buf.get.io.b_port(1).en := m_ctrl.io.b_buf.get.en
    m_buf.get.io.b_port(1).wen := m_ctrl.io.b_buf.get.wen
    m_buf.get.io.b_port(1).addr := m_ctrl.io.b_buf.get.addr
    m_buf.get.io.b_port(1).wdata := DontCare
    m_ctrl.io.b_buf.get.rdata := m_buf.get.io.b_port(1).rdata
  }

  // ******************************
  //             FRAME
  // ****************************** 
  m_ctrl.io.i_config := m_config.io.b_out.ctrl.get
  m_ctrl.io.b_flow <> m_flow_out.io.b_out(0)

  m_intf.io.i_config := m_config.io.b_out.ctrl.get
  m_intf.io.b_frame <> m_ctrl.io.b_frame

//  m_intf.io.clk_tx := io.clk_tx
//  m_intf.io.rst_tx := io.rst_tx
  io.b_tx <> m_intf.io.b_tx
}

object EthMacTxCtrl extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new EthMacTxCtrl(EthMacConfigBase),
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

object EthMacTxIntf extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new EthMacTxIntf(EthMacConfigBase),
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

object EthMacTx extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new EthMacTx(EthMacConfigBase),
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