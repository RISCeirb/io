/*
 * File: milk.scala                                                            *
 * Created Date: 2023-04-23 05:03:17 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-21 11:09:06 am                                       *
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


class DmaSlaveMilkReq (p: DmaParams) extends Module {
  import herd.io.dma.DmaMilkFSM._

  val io = IO( new Bundle {
    val o_idle = Output(Bool())
    val i_idle = Input(Bool())
    val i_wait = Input(Bool())
    val i_status = Input(new DmaStatusBus(p))
    val i_config = Input(new DmaConfigBus(p))

    val b_master = Flipped(new GenRVIO(p.pGen, Bool(), UInt(0.W)))

    val b_req = new MilkReqIO(p.pMilk)
    val b_ack = new GenRVIO(p.pGen, Bool(), UInt(0.W))    
  })

  val r_fsm = RegInit(s0IDLE)
  val r_addr = Reg(UInt(p.nAddrBit.W))

  val w_last = Wire(Bool())

  // ******************************
  //              FSM
  // ******************************
  w_last := (r_addr + SIZE.toByte(io.i_status.size)) >= (io.i_config.saddr + io.i_config.offset)

  switch (r_fsm) {
    is (s0IDLE) {
      when (io.i_config.start & ~io.i_status.error) {
        r_addr := io.i_config.saddr
        when (io.i_config.rw) {
          r_fsm := s2WRITE 
        }.otherwise {
          r_fsm := s1READ
        }
      }
    }

    is (s1READ) {
      when (io.b_ack.ready & io.b_req.ready & ~io.i_wait) {        
        when (w_last) {
          r_fsm := s3WAIT
        }.otherwise {
          r_addr := r_addr + SIZE.toByte(io.i_status.size)
        }
      }
    }

    is (s2WRITE) {
      when (io.b_ack.ready & io.b_req.ready & io.b_master.valid) {        
        when (w_last) {
          r_fsm := s3WAIT
        }.otherwise {
          r_addr := r_addr + SIZE.toByte(io.i_status.size)
        }
      }
    }

    is (s3WAIT) {
      when (io.i_idle) {
        r_fsm := s0IDLE
      }
    }
  }

  // ******************************
  //         MEMORY REQUEST
  // ******************************
  io.b_req.valid := io.b_ack.ready & (((r_fsm === s1READ) & ~io.i_wait) | ((r_fsm === s2WRITE) & io.b_master.valid))
  io.b_req.exec := DontCare
  io.b_req.exec.hart := io.i_status.hart
  io.b_req.ctrl.op := (r_fsm === s2WRITE)
  io.b_req.ctrl.size := io.i_status.size
  io.b_req.ctrl.addr := r_addr
  io.b_req.ctrl.cache := true.B

  // ******************************
  //        ACK, SLAVE & I/O
  // ******************************
  io.b_master.ready := io.b_req.ready & (r_fsm === s2WRITE) & io.b_ack.ready
  io.b_ack.valid := io.b_req.ready & (((r_fsm === s1READ) & ~io.i_wait) | ((r_fsm === s2WRITE) & io.b_master.valid))
  io.b_ack.exec := DontCare
  io.b_ack.exec.hart := io.i_status.hart
  io.b_ack.ctrl.get := w_last

  io.o_idle := (r_fsm === s0IDLE) | (r_fsm === s3WAIT)

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

class DmaSlaveMilkAck (p: DmaParams) extends Module {
  import herd.io.dma.DmaMilkFSM._

  val io = IO( new Bundle {
    val o_idle = Output(Bool())
    val i_idle = Input(Bool())
    val i_status = Input(new DmaStatusBus(p))
    val i_config = Input(new DmaConfigBus(p))

    val b_req = Flipped(new GenRVIO(p.pGen, Bool(), UInt(0.W)))

    val b_ack = new MilkAckIO(p.pMilk) 

    val b_send = new GenRVIO(p.pGen, UInt(0.W), UInt(p.nDataBit.W))
    val b_data = Flipped(new GenRVIO(p.pGen, UInt(0.W), UInt(p.nDataBit.W)))
  })

  val r_fsm = RegInit(s0IDLE)

  val w_last = Wire(Bool())

  // ******************************
  //              FSM
  // ******************************  
  w_last := io.b_req.ctrl.get

  switch (r_fsm) {
    is (s0IDLE) {
      when (io.i_config.start & ~io.i_status.error) {
        when (io.i_config.rw) {
          r_fsm := s2WRITE
        }.otherwise {
          r_fsm := s1READ
        }
      }
    }

    is (s1READ) {
      when (io.b_req.valid & io.b_ack.read.valid & io.b_send.ready) {
        when (w_last) {
          r_fsm := s3WAIT
        }
      }
    }

    is (s2WRITE) {
      when (io.b_req.valid & io.b_ack.write.ready & io.b_data.valid) {        
        when (w_last) {
          r_fsm := s3WAIT
        }
      }
    }

    is (s3WAIT) {
      when (io.i_idle) {
        r_fsm := s0IDLE
      }
    }
  }

  // ******************************
  //     MEMORY ACKNOWLEDGEMENT
  // ******************************
  io.b_ack.read.ready := (r_fsm === s1READ) & io.b_req.valid & io.b_send.ready

  io.b_ack.write.valid := (r_fsm === s2WRITE) & io.b_req.valid & io.b_data.valid
  io.b_ack.write.exec := DontCare
  io.b_ack.write.exec.hart := io.i_status.hart
  io.b_ack.write.data := io.b_data.data.get

  // ******************************
  //        ACK, SLAVE & I/O
  // ******************************
  io.b_req.ready := ((r_fsm === s1READ) & io.b_ack.read.valid & io.b_send.ready) | ((r_fsm === s2WRITE) & io.b_ack.write.ready & io.b_data.valid)

  io.b_send.valid := (r_fsm === s1READ) & io.b_ack.read.valid & io.b_req.valid
  io.b_send.exec := DontCare
  io.b_send.exec.hart := io.i_status.hart
  io.b_send.data.get := io.b_ack.read.data

  io.b_data.ready := (r_fsm === s2WRITE) & io.b_ack.write.ready & io.b_req.valid

  io.o_idle := (r_fsm === s0IDLE) | (r_fsm === s3WAIT)

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

class DmaSlaveMilk (p: DmaParams) extends Module {
  val io = IO( new Bundle {
    val b_hw = if (p.useHw) Some(new GenHwIO(p.pGen)) else None
    val i_prnd = if (p.usePRnd) Some(Input(UInt(p.nPRndBit.W))) else None

    val o_idle = Output(Bool())
    val i_idle = Input(Bool())
    val i_wait = Input(Bool())
    val i_status = Input(new DmaStatusBus(p))
    val i_config = Input(new DmaConfigBus(p))

    val b_port = new MilkIO(p.pMilk) 

    val b_master = new DmaSync(p)
  })

  val m_req = Module(new DmaSlaveMilkReq(p))
  val m_buf = Module(new GenFifo(p.pGen, Bool(), UInt(0.W), 4, p.nMilkDepth, 1, 1, false))
  val m_ack = Module(new DmaSlaveMilkAck(p))

  // ******************************
  //            REQUEST
  // ******************************
  m_req.io.i_idle := io.i_idle
  m_req.io.i_wait := io.i_wait
  m_req.io.i_status := io.i_status
  m_req.io.i_config := io.i_config

  m_req.io.b_req <> io.b_port.req
  m_req.io.b_master <> io.b_master.req

  // ******************************
  //             BUFFER
  // ******************************
  if (p.useHw) m_buf.io.b_hw.get(0) <> io.b_hw.get
  if (p.usePRnd) m_buf.io.i_prnd.get := io.i_prnd.get
  m_buf.io.i_flush(0) := false.B

  m_buf.io.b_in(0) <> m_req.io.b_ack
  m_buf.io.b_out(0) <> m_ack.io.b_req

  // ******************************
  //        ACKNOWLEDGEMENT
  // ******************************
  m_ack.io.i_idle := io.i_idle & m_req.io.o_idle
  m_ack.io.i_status := io.i_status
  m_ack.io.i_config := io.i_config

  m_ack.io.b_ack.read <> io.b_port.read
  m_ack.io.b_ack.write <> io.b_port.write
  m_ack.io.b_data <> io.b_master.data
  m_ack.io.b_send <> io.b_master.send

  // ******************************
  //              I/O
  // ******************************
  io.o_idle := m_req.io.o_idle & m_ack.io.o_idle

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

object DmaSlaveMilkReq extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new DmaSlaveMilkReq(DmaConfig.Default),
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

object DmaSlaveMilkAck extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new DmaSlaveMilkAck(DmaConfig.Default),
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

object DmaSlaveMilk extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new DmaSlaveMilk(DmaConfig.Default),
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