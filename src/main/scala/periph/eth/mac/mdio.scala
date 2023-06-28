/*
 * File: mdio.scala
 * Created Date: 2023-06-18 10:27:18 am
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2023-06-27 02:26:25 pm
 * Modified By: Mathieu Escouteloup
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2023 HerdWare
 * -----
 * Description: 
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._

import herd.common.bus._
import herd.common.gen._
import herd.common.tools.{Counter}


class EthMacMdio (p: EthMacParams) extends Module {
  import herd.io.periph.eth.EthMacMdioFSM._ 

  val io = IO(new Bundle {
    val b_port = new EthMacMdioPortIO(p)
    
    val b_mdio = new BiDirectIO(Bool())
  })  

  val m_bcnt = Module(new Counter(5))

  val r_fsm = RegInit(s0INIT)
  val r_cmd = Reg(new GenBus(p, new EthMacMdioCmdBus(), UInt(16.W)))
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

  io.b_port.cmd.ready := false.B

  switch (r_fsm) {
    // ------------------------------
    //             INIT
    // ------------------------------
    is (s0INIT) {
      m_bcnt.io.i_limit := 0.U
      m_bcnt.io.i_init := false.B
      m_bcnt.io.i_en := true.B

      io.b_port.cmd.ready := true.B

      when (m_bcnt.io.o_flag) {
        r_fsm := s1IDLE       
      }
    }

    // ------------------------------
    //             IDLE
    // ------------------------------
    is (s1IDLE) {
      r_fsm := s1IDLE

      when (io.b_port.cmd.valid) {
        r_fsm := s2START        
        
        r_cmd.ctrl.get := io.b_port.cmd.ctrl.get
        r_cmd.data.get := io.b_port.cmd.data.get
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

  io.b_port.read.valid := (r_fsm === s8SEND)
  io.b_port.read.data.get := r_data
}

object EthMacMdio extends App {
  (new chisel3.stage.ChiselStage).emitVerilog(new EthMacMdio(EthMacConfigBase), args)
}

