/*
 * File: rmilk.scala                                                           *
 * Created Date: 2023-04-23 05:03:17 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-22 08:36:03 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.dma

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.common.mem.milk._


class RMilkFSM(p: DmaParams) extends ChiselEnum {
  val s0IDLE, s1READ, s2WAIT = Value
}

class DmaIntfRMilkReq (p: DmaParams) extends Module {
  val f_fsm = new RMilkFSM(p)

  val io = IO( new Bundle {
    val i_config = Input(new DmaConfigBus(p))
    val i_status = Input(new DmaStatusBus(p))
    val i_rw = Input(Bool())
    val o_idle = Output(Bool())
    val i_idle = Input(Bool())

    val b_port = new MilkReqIO(p.pRMilk)

    val b_out = new GenRVIO(p.pGen, UInt(0.W), UInt(0.W)) 

    val b_ack = new GenRVIO(p.pGen, Bool(), UInt(0.W))
  })

  val r_fsm = RegInit(f_fsm.s0IDLE)
  val r_addr = Reg(UInt(p.nAddrBit.W))

  val w_last = Wire(Bool())

  // ******************************
  //              FSM
  // ******************************
  w_last := (r_addr + SIZE.toByte(io.i_config.size)) >= (io.i_config.raddr + io.i_config.offset)

  io.o_idle := (r_fsm === f_fsm.s0IDLE) | (r_fsm === f_fsm.s2WAIT)

  switch (r_fsm) {
    is (f_fsm.s0IDLE) {
      when (io.i_config.start & ~io.i_status.error) {
        when (~io.i_rw) {
          r_fsm := f_fsm.s1READ
          r_addr := io.i_config.raddr
        }
      }
    }

    is (f_fsm.s1READ) {
      when (io.b_port.ready & io.b_ack.ready & io.b_out.ready) {
        r_addr := r_addr + SIZE.toByte(io.i_config.size)

        when (w_last) {
          r_fsm := f_fsm.s2WAIT
        }
      }
    }

    is (f_fsm.s2WAIT) {
      when (io.i_idle) {
        r_fsm := f_fsm.s0IDLE
      }
    }
  }

  // ******************************
  //              PORT
  // ******************************
  io.b_port.valid := (r_fsm === f_fsm.s1READ) & io.b_ack.ready & io.b_out.ready
  io.b_port.exec := io.i_status.exec
  io.b_port.ctrl.op := OP.R
  io.b_port.ctrl.size := io.i_config.size
  io.b_port.ctrl.addr := r_addr
  io.b_port.ctrl.cache := true.B

  // ******************************
  //            IN / OUT
  // ******************************
  io.b_out.valid := (r_fsm === f_fsm.s1READ) & io.b_port.ready & io.b_ack.ready
  io.b_out.exec := io.i_status.exec

  io.b_ack.valid := (r_fsm === f_fsm.s1READ) & io.b_out.ready & io.b_port.ready
  io.b_ack.exec := io.i_status.exec
  io.b_ack.ctrl.get := w_last
  
  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

class DmaIntfRMilkAck (p: DmaParams) extends Module {
  val f_fsm = new RMilkFSM(p)

  val io = IO( new Bundle {
    val i_config = Input(new DmaConfigBus(p))
    val i_status = Input(new DmaStatusBus(p))
    val i_rw = Input(Bool())
    val o_idle = Output(Bool())
    val i_idle = Input(Bool())

    val b_req = Flipped(new GenRVIO(p.pGen, Bool(), UInt(0.W)))

    val b_port = new MilkAckIO(p.pRMilk)

    val b_out = new GenRVIO(p.pGen, UInt(0.W), UInt(p.nDataBit.W)) 
  })

  val r_fsm = RegInit(f_fsm.s0IDLE)

  val w_last = Wire(Bool())

  // ******************************
  //              FSM
  // ******************************  
  w_last := io.b_req.ctrl.get

  io.o_idle := (r_fsm === f_fsm.s0IDLE) | (r_fsm === f_fsm.s2WAIT)

  switch (r_fsm) {
    is (f_fsm.s0IDLE) {
      when (io.i_config.start & ~io.i_status.error) {
        when (~io.i_rw) {
          r_fsm := f_fsm.s1READ
        }
      }
    }

    is (f_fsm.s1READ) {
      when (io.b_req.valid & io.b_port.read.valid & io.b_out.ready) {
        when (w_last) {
          r_fsm := f_fsm.s2WAIT
        }
      }
    }

    is (f_fsm.s2WAIT) {
      when (io.i_idle) {
        r_fsm := f_fsm.s0IDLE
      }
    }
  }

  // ******************************
  //              PORT
  // ******************************
  io.b_port.read.ready := (r_fsm === f_fsm.s1READ) & io.b_req.valid & io.b_out.ready

  io.b_port.write := DontCare
  io.b_port.write.valid := false.B

  // ******************************
  //            IN / OUT
  // ******************************
  io.b_req.ready := (r_fsm === f_fsm.s1READ) & io.b_out.ready & io.b_port.read.valid

  io.b_out.valid := (r_fsm === f_fsm.s1READ) & io.b_req.valid & io.b_port.read.valid
  io.b_out.exec := io.i_status.exec
  io.b_out.data.get := io.b_port.read.data

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

class DmaIntfRMilk (p: DmaParams) extends Module {
  val io = IO(new Bundle {
    val b_hw = if (p.useHw) Some(Vec(p.nHart, new GenHwIO(p.pGen))) else None
    val i_prnd = if (p.usePRnd) Some(Input(UInt(p.nPRndBit.W))) else None

    val i_config = Input(new DmaConfigBus(p))
    val i_status = Input(new DmaStatusBus(p))
    val i_rw = Input(Bool())
    val o_idle = Output(Bool())
    val i_idle = Input(Bool())

    val b_port = new MilkIO(p.pRMilk)

    val b_out = new Bundle {
      val req = new GenRVIO(p.pGen, UInt(0.W), UInt(0.W))
      val ack = new GenRVIO(p.pGen, UInt(0.W), UInt(p.nDataBit.W))
    }
  })

  val m_req = Module(new DmaIntfRMilkReq(p))
  val m_buf = Module(new GenFifo(p.pGen, Bool(), UInt(0.W), 4, p.nMilkDepth, 1, 1, false))
  val m_ack = Module(new DmaIntfRMilkAck(p))

  io.o_idle := m_req.io.o_idle & m_ack.io.o_idle
  
  // ******************************
  //              REQ
  // ******************************
  m_req.io.i_config := io.i_config
  m_req.io.i_status := io.i_status
  m_req.io.i_rw := io.i_rw
  m_req.io.i_idle := io.i_idle

  m_req.io.b_port <> io.b_port.req
  io.b_out.req <> m_req.io.b_out

  // ******************************
  //             BUFFER
  // ******************************
  if (p.useHw) m_buf.io.b_hw.get <> io.b_hw.get
  if (p.usePRnd) m_buf.io.i_prnd.get := io.i_prnd.get
  m_buf.io.i_flush := 0.U.asTypeOf(m_buf.io.i_flush) 
  
  m_buf.io.b_in(0) <> m_req.io.b_ack

  // ******************************
  //              ACK
  // ******************************
  m_ack.io.i_config := io.i_config
  m_ack.io.i_status := io.i_status
  m_ack.io.i_rw := io.i_rw
  m_ack.io.i_idle := io.i_idle

  m_ack.io.b_req <> m_buf.io.b_out(0)
  m_ack.io.b_port.read <> io.b_port.read
  m_ack.io.b_port.write <> io.b_port.write
  io.b_out.ack <> m_ack.io.b_out

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

object DmaIntfRMilkReq extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new DmaIntfRMilkReq(DmaConfig.Default),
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

object DmaIntfRMilkAck extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new DmaIntfRMilkAck(DmaConfig.Default),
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

object DmaIntfRMilk extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new DmaIntfRMilk(DmaConfig.Default),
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