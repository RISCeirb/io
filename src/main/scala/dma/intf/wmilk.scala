/*
 * File: wmilk.scala                                                           *
 * Created Date: 2023-04-23 05:03:17 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-22 08:36:04 am                                       *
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


class WMilkFSM(p: DmaParams) extends ChiselEnum {
  val s0IDLE, s1WRITE, s2WAIT = Value
}

class DmaIntfWMilkReq (p: DmaParams) extends Module {
  val f_fsm = new WMilkFSM(p)

  val io = IO( new Bundle {
    val i_config = Input(new DmaConfigBus(p))
    val i_status = Input(new DmaStatusBus(p))
    val i_rw = Input(Bool())
    val o_idle = Output(Bool())
    val i_idle = Input(Bool())

    val b_in = Flipped(new GenRVIO(p.pGen, UInt(0.W), UInt(0.W)))

    val b_port = new MilkReqIO(p.pWMilk)

    val b_ack = new GenRVIO(p.pGen, Bool(), UInt(0.W))
  })

  val r_fsm = RegInit(f_fsm.s0IDLE)
  val r_addr = Reg(UInt(p.nAddrBit.W))

  val w_last = Wire(Bool())

  // ******************************
  //              FSM
  // ******************************
  w_last := (r_addr + SIZE.toByte(io.i_config.size)) >= (io.i_config.waddr + io.i_config.offset)

  io.o_idle := (r_fsm === f_fsm.s0IDLE) | (r_fsm === f_fsm.s2WAIT)

  switch (r_fsm) {
    is (f_fsm.s0IDLE) {
      when (io.i_config.start & ~io.i_status.error) {
        when (io.i_rw) {
          r_fsm := f_fsm.s1WRITE
          r_addr := io.i_config.waddr
        }
      }
    }

    is (f_fsm.s1WRITE) {
      when (io.b_port.ready & io.b_ack.ready & io.b_in.valid) {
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
  io.b_port.valid := (r_fsm === f_fsm.s1WRITE) & io.b_in.valid & io.b_ack.ready
  io.b_port.exec := io.i_status.exec
  io.b_port.ctrl.op := OP.W
  io.b_port.ctrl.size := io.i_config.size
  io.b_port.ctrl.addr := r_addr
  io.b_port.ctrl.cache := true.B

  // ******************************
  //            IN / OUT
  // ******************************
  io.b_in.ready := (r_fsm === f_fsm.s1WRITE) & io.b_port.ready & io.b_ack.ready

  io.b_ack.valid := (r_fsm === f_fsm.s1WRITE) & io.b_in.valid & io.b_port.ready
  io.b_ack.exec := io.i_status.exec
  io.b_ack.ctrl.get := w_last
  
  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

class DmaIntfWMilkAck (p: DmaParams) extends Module {
  val f_fsm = new WMilkFSM(p)

  val io = IO( new Bundle {
    val i_config = Input(new DmaConfigBus(p))
    val i_status = Input(new DmaStatusBus(p))
    val i_rw = Input(Bool())
    val o_idle = Output(Bool())
    val i_idle = Input(Bool())

    val b_req = Flipped(new GenRVIO(p.pGen, Bool(), UInt(0.W)))

    val b_in = Flipped(new GenRVIO(p.pGen, UInt(0.W), UInt(p.nDataBit.W)))

    val b_port = new MilkAckIO(p.pWMilk)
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
        when (io.i_rw) {
          r_fsm := f_fsm.s1WRITE
        }
      }
    }

    is (f_fsm.s1WRITE) {
      when (io.b_req.valid & io.b_port.write.ready & io.b_in.valid) {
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
  io.b_port.read.ready := true.B

  io.b_port.write.valid := (r_fsm === f_fsm.s1WRITE) & io.b_req.valid & io.b_in.valid
  io.b_port.write.exec := io.i_status.exec
  io.b_port.write.data := io.b_in.data.get

  // ******************************
  //            IN / OUT
  // ******************************
  io.b_req.ready := (r_fsm === f_fsm.s1WRITE) & io.b_in.valid & io.b_port.write.ready

  io.b_in.ready := (r_fsm === f_fsm.s1WRITE) & io.b_req.valid & io.b_port.write.ready

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

class DmaIntfWMilk (p: DmaParams) extends Module {
  val io = IO(new Bundle {
    val b_hw = if (p.useHw) Some(Vec(p.nHart, new GenHwIO(p.pGen))) else None
    val i_prnd = if (p.usePRnd) Some(Input(UInt(p.nPRndBit.W))) else None

    val i_config = Input(new DmaConfigBus(p))
    val i_status = Input(new DmaStatusBus(p))
    val i_rw = Input(Bool())
    val o_idle = Output(Bool())
    val i_idle = Input(Bool())

    val b_in = new Bundle {
      val req = Flipped(new GenRVIO(p.pGen, UInt(0.W), UInt(0.W)))
      val ack = Flipped(new GenRVIO(p.pGen, UInt(0.W), UInt(p.nDataBit.W)))
    }

    val b_port = new MilkIO(p.pWMilk)
  })

  val m_req = Module(new DmaIntfWMilkReq(p))
  val m_buf = Module(new GenFifo(p.pGen, Bool(), UInt(0.W), 4, p.nMilkDepth, 1, 1, false))
  val m_ack = Module(new DmaIntfWMilkAck(p))

  io.o_idle := m_req.io.o_idle & m_ack.io.o_idle
  
  // ******************************
  //              REQ
  // ******************************
  m_req.io.i_config := io.i_config
  m_req.io.i_status := io.i_status
  m_req.io.i_rw := io.i_rw
  m_req.io.i_idle := io.i_idle

  m_req.io.b_in <> io.b_in.req
  m_req.io.b_port <> io.b_port.req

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
  m_ack.io.b_in <> io.b_in.ack
  m_ack.io.b_port.read <> io.b_port.read
  m_ack.io.b_port.write <> io.b_port.write

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

object DmaIntfWMilkReq extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new DmaIntfWMilkReq(DmaConfig.Default),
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

object DmaIntfWMilkAck extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new DmaIntfWMilkAck(DmaConfig.Default),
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

object DmaIntfWMilk extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new DmaIntfWMilk(DmaConfig.Default),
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