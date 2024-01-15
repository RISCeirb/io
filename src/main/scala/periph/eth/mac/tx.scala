/*
 * File: tx.scala                                                              *
 * Created Date: 2023-06-16 03:22:10 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2024-01-15 08:54:13 am                                       *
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
import herd.common.tools.{Counter}


class EthMacTxCtrl (p: EthMacParams) extends Module {
  import herd.io.periph.eth.EthMacTxFSM._
  
  val io = IO(new Bundle {
    val i_config = Input(new EthMacTxCtrlConfigBus())

    val b_port = Flipped(new GenRVIO(p, UInt(0.W), UInt(8.W)))

    val o_idle = Output(Bool())

    val b_frame = new GenRVIO(p, Bool(), UInt(8.W))
  })  

  val m_fcs = Module(new EthCrc32(8))
  val m_bcnt = Module(new Counter(16))

  val r_fsm = RegInit(s0IDLE)
  val r_pad = Reg(UInt(6.W))
  val r_config = Reg(new EthMacTxCtrlConfigBus())

  val w_fcs = Wire(Vec(4, UInt(8.W)))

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

  io.b_port.ready := false.B
  m_fcs.io.i_bits := DontCare

  io.o_idle := (r_fsm === s0IDLE)
  
  io.b_frame.valid := (r_fsm =/= s0IDLE)
  io.b_frame.hart := 0.U
  io.b_frame.ctrl.get := false.B
  io.b_frame.data.get := DontCare

  switch(r_fsm) {
    // ------------------------------
    //             INIT
    // ------------------------------
    is (s0IDLE) {
      when (io.i_config.en & io.b_port.valid) {
        when (~io.i_config.raw) { 
          r_fsm := s1PRE
          r_config := io.i_config
          for (m <- 0 until 6) {
            r_config.mac(m) := io.i_config.mac(6 - 1 - m)
          }
          r_pad := Mux((io.i_config.dlen >= 46.U), 0.U, (46.U - io.i_config.dlen))     
        }.otherwise {   
          r_fsm := s10RAW
          r_config := io.i_config       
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
      io.b_frame.ctrl.get := true.B
      io.b_frame.data.get := "h55".U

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

      io.b_frame.ctrl.get := true.B
      io.b_frame.data.get := "hd5".U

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
      m_fcs.io.i_bits := io.b_port.data.get
      io.b_frame.ctrl.get := true.B
      io.b_frame.data.get := io.b_port.data.get

      when (io.b_frame.ready) {        
        io.b_port.ready := true.B

        when (io.b_port.valid) {
          m_bcnt.io.i_en := true.B 
          when (m_bcnt.io.o_flag) {
            r_fsm := s4SRC
          } 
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
      m_fcs.io.i_bits := r_config.mac(m_bcnt.io.o_val)
      io.b_frame.ctrl.get := true.B
      io.b_frame.data.get := r_config.mac(m_bcnt.io.o_val)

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
      m_fcs.io.i_bits := io.b_port.data.get
      io.b_frame.ctrl.get := true.B
      io.b_frame.data.get := io.b_port.data.get

      when (io.b_frame.ready) {   
        io.b_port.ready := true.B

        when (io.b_port.valid) {
          m_bcnt.io.i_en := true.B 
          when (m_bcnt.io.o_flag) {
            r_fsm := s6DATA
          } 
        } 
      }
    }

    // ------------------------------
    //             DATA
    // ------------------------------
    is (s6DATA) {
      r_fsm := s6DATA

      m_bcnt.io.i_limit := r_config.dlen
      m_bcnt.io.i_init := false.B
      m_fcs.io.i_bits := io.b_port.data.get
      io.b_frame.ctrl.get := true.B
      io.b_frame.data.get := io.b_port.data.get

      when (io.b_frame.ready) {
        io.b_port.ready := true.B

        when (io.b_port.valid) {
          m_bcnt.io.i_en := true.B 
          when (m_bcnt.io.o_flag) {
            when (r_pad === 0.U) {
              r_fsm := s8FCS
            }.otherwise {
              r_fsm := s7PAD
            }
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
      m_fcs.io.i_bits := r_config.dpad
      io.b_frame.ctrl.get := true.B
      io.b_frame.data.get := r_config.dpad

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
      io.b_frame.ctrl.get := true.B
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

      io.b_frame.ctrl.get := true.B
      io.b_frame.data.get := io.b_port.data.get

      when (io.b_frame.ready) {
        when (~io.b_port.valid) {
          r_fsm := s9IPG
        }
      }
    }

    // ------------------------------
    //     INTERPACKET GAP (IPG)
    // ------------------------------
    is (s9IPG) {
      r_fsm := s9IPG

      m_bcnt.io.i_limit := r_config.ipg
      m_bcnt.io.i_init := false.B   

      io.b_frame.ctrl.get := false.B
      io.b_frame.data.get := 0.U

      when (io.b_frame.ready) {      
        m_bcnt.io.i_en := true.B  

        when (m_bcnt.io.o_flag) {
          r_fsm := s0IDLE        
        }        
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

  for (f <- 0 until 4) {
    w_fcs(f) := m_fcs.io.o_crc((f + 1) * 8 - 1, f * 8)
  }  
}

class EthMacTxIntf (p: EthMacParams) extends Module {  
  val io = IO(new Bundle {
    val i_config = Input(new EthMacTxIntfConfigBus())

    val b_frame = Flipped(new GenRVIO(p, Bool(), UInt(8.W)))

    val clk_tx = Input(Clock())
    val rst_tx = Input(Bool())
    val b_tx = new EthMiiTxIO()
  })  

  val m_afifo = Module(new GenAFifo(p, Bool(), UInt(8.W), 8, 2))
  val m_dcnt = withClockAndReset(io.clk_tx, io.rst_tx) {Module(new Counter(3))}

  val r_tx_valid = withClockAndReset(io.clk_tx, io.rst_tx) {RegInit(false.B)}
  val r_tx_data = withClockAndReset(io.clk_tx, io.rst_tx) {Reg(UInt(8.W))}

  val w_tx_limit = Wire(UInt(3.W))
  val w_tx_shift = Wire(UInt(3.W))

  // ******************************
  //             INPUT
  // ******************************
  m_afifo.io.clk_in := clock
  m_afifo.io.rst_in := reset.asBool

  m_afifo.io.b_in <> io.b_frame

  // ******************************
  //            OUTPUT
  // ******************************
  // ------------------------------
  //             FORMAT
  // ------------------------------
  val w_use_mii = Wire(Bool())
  val w_use_rmii = Wire(Bool())

  w_use_mii := p.hasMii.B & (io.i_config.format === FORMAT.MII)
  w_use_rmii := p.hasRmii.B & (io.i_config.format === FORMAT.RMII)

  when (w_use_mii) {
    w_tx_limit := 2.U
    w_tx_shift := 4.U
  }.elsewhen(w_use_rmii) {
    w_tx_limit := 4.U
    w_tx_shift := 2.U
  }.otherwise {
    w_tx_limit := 2.U
    w_tx_shift := 4.U
  }

  // ------------------------------
  //           ASYNC FIFO
  // ------------------------------
  m_afifo.io.clk_out := io.clk_tx
  m_afifo.io.rst_out := io.rst_tx

  m_afifo.io.b_out.ready := ~r_tx_valid | m_dcnt.io.o_flag

  // ------------------------------
  //              TX
  // ------------------------------
  m_dcnt.io.i_limit := w_tx_limit
  m_dcnt.io.i_init := ~r_tx_valid
  m_dcnt.io.i_en := r_tx_valid

  when (~r_tx_valid | m_dcnt.io.o_flag) {
    r_tx_valid := m_afifo.io.b_out.valid & m_afifo.io.b_out.ctrl.get
    r_tx_data := m_afifo.io.b_out.data.get
  }.otherwise {
    r_tx_data := (r_tx_data >> w_tx_shift)
  }

  io.b_tx.valid := r_tx_valid
  io.b_tx.data := r_tx_data      
}

class EthMacTx (p: EthMacParams) extends Module {
  val io = IO(new Bundle {
    val i_config = Input(new EthMacTxConfigBus())
    val o_status = Output(new EthMacTxStatusBus())

    val b_port = Vec(p.nDataByte, Flipped(new GenRVIO(p, UInt(0.W), UInt(8.W))))

    val clk_tx = Input(Clock())
    val rst_tx = Input(Bool())
    val b_tx = new EthMiiTxIO()
  })  

  val m_config = Module(new GenAFifo(p, new EthMacTxIntfConfigBus(), UInt(0.W), 4, 2))
  val m_buf = Module(new GenFifo(p, UInt(0.W), UInt(8.W), 4, p.nTxBufferDepth, p.nDataByte, 1, false))
  val m_ctrl = Module(new EthMacTxCtrl(p))
  val m_intf = Module(new EthMacTxIntf(p))

  val r_config = Reg(new EthMacTxIntfConfigBus())

  m_config.io.clk_in := clock
  m_config.io.rst_in := reset.asBool
  m_config.io.b_in.valid := true.B 
  m_config.io.b_in.hart := 0.U
  m_config.io.b_in.ctrl.get := io.i_config.intf
   
  m_config.io.clk_out := io.clk_tx
  m_config.io.rst_out := io.rst_tx.asBool
  m_config.io.b_out.ready := true.B
  when (m_config.io.b_out.valid) {
    r_config := m_config.io.b_out.ctrl.get
  }

  m_buf.io.i_flush(0) := false.B
  m_buf.io.b_in <> io.b_port
  
  m_ctrl.io.i_config := io.i_config.ctrl
  m_ctrl.io.b_port <> m_buf.io.b_out(0)

  m_intf.io.i_config := r_config
  m_intf.io.b_frame <> m_ctrl.io.b_frame
  m_intf.io.clk_tx := io.clk_tx
  m_intf.io.rst_tx := io.rst_tx
  m_intf.io.b_tx <> io.b_tx

  io.o_status.idle := m_ctrl.io.o_idle
  io.o_status.deep := (p.nRxBufferDepth >= 1518).B
  for (db <- 0 until 4) {
    if ((pow(2, db).toInt) <= p.nDataByte) {
      io.o_status.full(db) := ~m_buf.io.b_in(pow(2, db).toInt - 1).ready
    } else {
      io.o_status.full(db) := true.B
    }
  }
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