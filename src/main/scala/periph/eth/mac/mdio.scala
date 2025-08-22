/*
 * File: mdio.scala                                                            *
 * Created Date: 2023-06-18 10:27:18 am
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2025-08-20 07:56:10 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2025 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.bus._
import herd.common.gen._
import herd.common.util.{Counter}


class EthMacMdioCtrl (p: EthMacParams) extends Module {
  import herd.io.periph.eth.EthMacMdioFSM._ 

  val io = IO(new Bundle {
    val o_idle = Output(Bool())

    val b_in = Flipped(new GenRVIO(p.pGen, new EthMacMdioCmdBus(), UInt(16.W)))
    val b_out = new GenRVIO(p.pGen, UInt(0.W), UInt(16.W))
    
    val b_mdio = new BiDirectIO(Bool())
  })  

  val m_bcnt = Module(new Counter(5))

  val r_fsm = RegInit(s0INIT)
  val r_cmd = Reg(new GenBus(p.pGen, new EthMacMdioCmdBus(), UInt(16.W)))
  val r_data = Reg(UInt(16.W))
  val r_eno = RegInit(0.B)

  // ******************************
  //              FSM
  // ******************************
  // ------------------------------
  //            DEFAULT
  // ------------------------------
  r_fsm := s0INIT
  r_data := (r_data >> 1.U)

  m_bcnt.io.i_limit := 0.U
  m_bcnt.io.i_init := true.B
  m_bcnt.io.i_en := false.B

  io.b_in.ready := false.B

  switch (r_fsm) {
    // ------------------------------
    //             INIT
    // ------------------------------
    is (s0INIT) {
      m_bcnt.io.i_limit := 0.U
      m_bcnt.io.i_init := false.B
      m_bcnt.io.i_en := true.B

      io.b_in.ready := false.B

      when (m_bcnt.io.o_flag) {
        r_fsm := s1IDLE       
      }
    }

    // ------------------------------
    //             IDLE
    // ------------------------------
    is (s1IDLE) {
      r_fsm := s1IDLE

      io.b_in.ready := true.B

      when (io.b_in.valid) {
        r_fsm := s2START        
        
        r_cmd.exec := io.b_in.exec
        r_cmd.ctrl.get := io.b_in.ctrl.get
        r_cmd.data.get := io.b_in.data.get
        r_data := MDIO.START
        r_eno := true.B
      }
    }

    // ------------------------------
    //             START
    // ------------------------------
    is (s2START) {
      r_fsm := s2START
      m_bcnt.io.i_limit := 2.U
      m_bcnt.io.i_init := false.B
      m_bcnt.io.i_en := true.B

      when (m_bcnt.io.o_flag) {
        r_fsm := s3CODE
        m_bcnt.io.i_init := true.B
        
        when (r_cmd.ctrl.get.rw) {
          r_data := MDIO.WRITE
        }.otherwise {
          r_data := MDIO.READ
        }
      }
    }

    // ------------------------------
    //            OPCODE
    // ------------------------------
    is (s3CODE) {
      r_fsm := s3CODE
      m_bcnt.io.i_limit := 2.U
      m_bcnt.io.i_init := false.B
      m_bcnt.io.i_en := true.B

      when (m_bcnt.io.o_flag) {
        r_fsm := s4PHY
        m_bcnt.io.i_init := true.B        
       
        r_data := Reverse(r_cmd.ctrl.get.phy)
      }
    }

    // ------------------------------
    //             PHY
    // ------------------------------
    is (s4PHY) {
      r_fsm := s4PHY
      m_bcnt.io.i_limit := 5.U
      m_bcnt.io.i_init := false.B
      m_bcnt.io.i_en := true.B

      when (m_bcnt.io.o_flag) {
        r_fsm := s5REG
        m_bcnt.io.i_init := true.B        
       
        r_data := Reverse(r_cmd.ctrl.get.reg)
      }
    }

    // ------------------------------
    //             REG
    // ------------------------------
    is (s5REG) {
      r_fsm := s5REG
      m_bcnt.io.i_limit := 5.U
      m_bcnt.io.i_init := false.B
      m_bcnt.io.i_en := true.B

      when (m_bcnt.io.o_flag) {
        m_bcnt.io.i_init := true.B  

        when (r_cmd.ctrl.get.rw) {
          r_fsm := s9WRITE
          r_data := Reverse(r_cmd.data.get)
        }.otherwise {
          r_fsm := s6TURN
          r_eno := false.B
        }  
      }
    }

    // ------------------------------
    //             TURN
    // ------------------------------
    is (s6TURN) {
      r_fsm := s6TURN
      m_bcnt.io.i_limit := 2.U
      m_bcnt.io.i_init := false.B
      m_bcnt.io.i_en := true.B

      when (m_bcnt.io.o_flag) {
        r_fsm := s7READ
        m_bcnt.io.i_init := true.B             
      }
    }

    // ------------------------------
    //             READ
    // ------------------------------
    is (s7READ) {
      r_fsm := s7READ
      r_data := (r_data << 1.U) | io.b_mdio.in
      m_bcnt.io.i_limit := 16.U
      m_bcnt.io.i_init := false.B
      m_bcnt.io.i_en := true.B

      when (m_bcnt.io.o_flag) {
        r_fsm := s8SEND
        m_bcnt.io.i_init := true.B             
      }
    }

    // ------------------------------
    //             SEND
    // ------------------------------
    is (s8SEND) {
      r_fsm := s1IDLE
    }

    // ------------------------------
    //             WRITE
    // ------------------------------
    is (s9WRITE) {
      r_fsm := s9WRITE
      m_bcnt.io.i_limit := 16.U
      m_bcnt.io.i_init := false.B
      m_bcnt.io.i_en := true.B

      when (m_bcnt.io.o_flag) {
        r_fsm := s1IDLE
        r_eno := false.B
        m_bcnt.io.i_init := true.B             
      }
    }
  }

  // ******************************
  //              I/O
  // ******************************
  io.b_mdio.eno := r_eno
  io.b_mdio.out := r_data(0)

  io.o_idle := (r_fsm === s1IDLE)

  io.b_out.valid := (r_fsm === s8SEND)
  io.b_out.exec := 0.U.asTypeOf(io.b_out.exec)
  io.b_out.data.get := r_data
}

class EthMacMdio (p: EthMacParams) extends Module {
  val io = IO(new Bundle {
    val o_status = Output(new EthMacMdioStatusBus())

    val b_port = new EthMacMdioPortIO(p.pGen)

    val clk_mdio = Input(Clock())
    val rst_mdio = Input(Bool())    
    val b_mdio = new BiDirectIO(Bool())
  })  

  val m_status = Module(new GenSyncFF(p.pGen, new EthMacMdioStatusBus(), UInt(0.W), 2))
  val m_cmd = Module(new GenAFifo(p.pGen, new EthMacMdioCmdBus(), UInt(0.W), 4, 2))
  val m_tx = Module(new GenAFifo(p.pGen, UInt(0.W), UInt(16.W), 4, 2))
  val m_ctrl = withClockAndReset(io.clk_mdio, io.rst_mdio) {Module(new EthMacMdioCtrl(p))}
  val m_rx = Module(new GenAFifo(p.pGen, UInt(0.W), UInt(16.W), 4, 2))

  // ******************************
  //             STATUS
  // ******************************  
  m_status.io.clk_in := io.clk_mdio
  m_status.io.rst_in := io.rst_mdio.asBool

  m_status.io.b_in.exec := 0.U.asTypeOf(m_status.io.b_in.exec)
  m_status.io.b_in.ctrl.get := DontCare
  m_status.io.b_in.ctrl.get.idle := m_ctrl.io.o_idle & ~m_cmd.io.b_out.valid & ~m_tx.io.b_out.valid
   
  m_status.io.clk_out := clock
  m_status.io.rst_out := reset.asBool

  io.o_status := m_status.io.b_out.ctrl.get
  io.o_status.full := ~m_cmd.io.b_in.ready | ~m_tx.io.b_in.ready
  io.o_status.av := m_rx.io.b_out.valid

  // ******************************
  //            REQUEST
  // ******************************
  // ------------------------------
  //            COMMAND
  // ------------------------------
  m_cmd.io.clk_in := clock
  m_cmd.io.rst_in := reset.asBool

  io.b_port.cmd.ready := m_cmd.io.b_in.ready
  m_cmd.io.b_in.valid := io.b_port.cmd.valid
  m_cmd.io.b_in.exec := io.b_port.cmd.exec
  m_cmd.io.b_in.ctrl.get.rw := io.b_port.cmd.ctrl.get(0)
  m_cmd.io.b_in.ctrl.get.phy := io.b_port.cmd.ctrl.get(5, 1)
  m_cmd.io.b_in.ctrl.get.reg := io.b_port.cmd.ctrl.get(10, 6)
  
  m_cmd.io.clk_out := io.clk_mdio
  m_cmd.io.rst_out := io.rst_mdio

  m_cmd.io.b_out.ready := m_ctrl.io.b_in.ready & (~m_cmd.io.b_out.ctrl.get.rw | (m_cmd.io.b_out.ctrl.get.rw & m_tx.io.b_out.valid))

  // ------------------------------
  //               TX
  // ------------------------------
  m_tx.io.clk_in := clock
  m_tx.io.rst_in := reset.asBool

  m_tx.io.b_in <> io.b_port.tx

  m_tx.io.clk_out := io.clk_mdio
  m_tx.io.rst_out := io.rst_mdio

  m_tx.io.b_out.ready := m_ctrl.io.b_in.ready & m_cmd.io.b_out.valid & m_cmd.io.b_out.ctrl.get.rw

  // ------------------------------
  //            CONTROL
  // ------------------------------
  withClockAndReset(io.clk_mdio, io.rst_mdio) {
    m_ctrl.io.b_in.valid := m_cmd.io.b_out.valid & (~m_cmd.io.b_out.ctrl.get.rw | (m_cmd.io.b_out.ctrl.get.rw & m_tx.io.b_out.valid))
    m_ctrl.io.b_in.exec := m_cmd.io.b_out.exec
    m_ctrl.io.b_in.ctrl.get := m_cmd.io.b_out.ctrl.get
    m_ctrl.io.b_in.data.get := m_tx.io.b_out.data.get

    m_ctrl.io.b_mdio <> io.b_mdio
  }

  // ******************************
  //              READ
  // ******************************
  m_rx.io.clk_in := io.clk_mdio
  m_rx.io.rst_in := io.rst_mdio.asBool

  m_rx.io.b_in <> m_ctrl.io.b_out

  m_rx.io.clk_out := clock
  m_rx.io.rst_out := reset.asBool
  
  io.b_port.rx <> m_rx.io.b_out
}

object EthMacMdioCtrl extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new EthMacMdioCtrl(EthMacConfig.Default),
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

object EthMacMdio extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new EthMacMdio(EthMacConfig.Default),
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

