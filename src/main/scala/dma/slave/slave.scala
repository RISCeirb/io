/*
 * File: slave.scala                                                           *
 * Created Date: 2023-04-23 06:02:58 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-21 11:09:08 am                                       *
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


class DmaSlave (p: DmaParams) extends Module {
  val io = IO( new Bundle {
    val b_hw = if (p.useHw) Some(new GenHwIO(p.pGen)) else None
    val i_prnd = if (p.usePRnd) Some(Input(UInt(p.nPRndBit.W))) else None

    val o_idle = Output(Bool())
    val i_idle = Input(Bool())
    val i_wait = Input(Bool())
    val i_status = Input(new DmaStatusBus(p))
    val i_config = Input(new DmaConfigBus(p))

    val b_milk = new MilkIO(p.pMilk) 

    val b_master = new DmaSync(p)
  })

  val m_milk = Module(new DmaSlaveMilk(p))

  // ******************************
  //             MILK
  // ******************************
  if (p.useHw) m_milk.io.b_hw.get <> io.b_hw.get
  if (p.usePRnd) m_milk.io.i_prnd.get := io.i_prnd.get

  m_milk.io.i_idle := io.i_idle
  m_milk.io.i_wait := io.i_wait
  m_milk.io.i_status := io.i_status
  m_milk.io.i_config := io.i_config
  m_milk.io.i_config.start := io.i_config.start & (io.i_config.smode === SMODE.MILK)

  m_milk.io.b_port <> io.b_milk

  // ******************************
  //            MASTER
  // ******************************
  io.b_master.send := DontCare
  io.b_master.send.valid := false.B
  io.b_master.req.ready := false.B
  io.b_master.data.ready := false.B

  m_milk.io.b_master.send.ready := false.B
  m_milk.io.b_master.req := DontCare
  m_milk.io.b_master.req.valid := false.B
  m_milk.io.b_master.data := DontCare
  m_milk.io.b_master.data.valid := false.B

  switch (io.i_config.smode) {
    // ------------------------------
    //             MILK
    // ------------------------------
    is (SMODE.MILK) {
      io.b_master <> m_milk.io.b_master 
    }
  }

  // ******************************
  //              I/O
  // ******************************
  io.o_idle := true.B
  switch (io.i_config.smode) {
    is (SMODE.MILK) {
      io.o_idle := m_milk.io.o_idle
    } 
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

object DmaSlave extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new DmaSlave(DmaConfig.Default),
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
