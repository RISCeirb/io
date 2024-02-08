/*
 * File: io.scala                                                              *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-02-08 09:34:58 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.common.core.{HpcPipelineBus,HpcMemoryBus}
import herd.common.mem.milk._
import herd.common.isa.riscv.{IRQ => RISCVIRQ}
import herd.common.isa.custom.{IRQ => CUSTOMIRQ}
import herd.io.core.clint.{Clint,ClintIO}
import herd.io.core.hpm.{Hpm}
import herd.io.periph.timer._


class IOCore (p: IOCoreParams) extends Module {
  require((p.pPort.size == 1), "Only one port is available for IOCore.")
  require(((p.nDataBit == 32) || (p.nDataBit == 64)), "IOCore must have 32 or 64 data bits.")
  require(((p.nDataBit == 64) || (p.nCTimer <= 4)), "IOCore must have only 4 or less CTimer in 32 bits.")

  val io = IO(new Bundle {    
    val b_hw = if (p.useHw) Some(Vec(p.nHart, new GenHwIO(p))) else None

    val b_port = Flipped(new MilkIO(p.pPort(0)))

    val b_clint = new ClintIO(p.nDataBit)
    val i_hpc_pipe = Input(Vec(p.nHart, new HpcPipelineBus(p.nBackPort, p.nRrWait, p.nMul, p.nDiv, p.nLsuPort, p.nCommit)))
    val i_hpc_mem = Input(Vec(p.nHart, new HpcMemoryBus(p.nL1IPort, p.nL1DPort, p.nL2Port)))
    val o_hpm = Output(Vec(p.nHart, Vec(32, UInt(64.W))))
    
    val i_irq_mei = Input(Bool())
    val i_irq_msi = Input(Bool())

    val o_sim = if (p.isSim) Some(Output(new IOCoreSimBus(p))) else None
  })

  // ******************************
  //            MODULE
  // ******************************
  val m_mmap = Module(new MMap(p))
  val m_mtimer = Module(new Timer(p.pCTimer))
  val m_ctimer = Seq.fill(p.nCTimer){Module(new Timer(p.pCTimer))}
  val m_clint = Module(new Clint(p))
  val m_hpm = Module(new Hpm(p))

  // ******************************
  //             MMAP 
  // ******************************
  if (p.useHw) m_mmap.io.b_hw.get <> io.b_hw.get

  m_mmap.io.b_port <> io.b_port

  m_mmap.io.i_hpc := m_hpm.io.o_hpc(0)

  // ******************************
  //             CLINT
  // ******************************
  // Default
  m_clint.io.b_core <> io.b_clint
  for (b <- 0 until p.nDataBit) {
    m_clint.io.i_irq(b) := false.B
  }

  // Machine level
  m_clint.io.i_irq(RISCVIRQ.MEI) := io.i_irq_mei
  m_clint.io.i_irq(RISCVIRQ.MSI) := io.i_irq_msi
  m_clint.io.i_irq(RISCVIRQ.MTI) := m_mtimer.io.o_irq

  // Custom timers
  if (p.nCTimer >= 1) m_clint.io.i_irq(CUSTOMIRQ.CTIMER0) := m_ctimer(0).io.o_irq
  if (p.nCTimer >= 2) m_clint.io.i_irq(CUSTOMIRQ.CTIMER1) := m_ctimer(1).io.o_irq
  if (p.nCTimer >= 3) m_clint.io.i_irq(CUSTOMIRQ.CTIMER2) := m_ctimer(2).io.o_irq
  if (p.nCTimer >= 4) m_clint.io.i_irq(CUSTOMIRQ.CTIMER3) := m_ctimer(3).io.o_irq  

  // ******************************
  //            TIMERS
  // ******************************
  for (c <- 0 until p.nCTimer) {
    m_ctimer(c).io.b_mmap <> m_mmap.io.b_ctimer.get(c)
  }

  m_mtimer.io.b_mmap <> m_mmap.io.b_mtimer  

  // ******************************
  //              HPM
  // ******************************
  m_hpm.io.i_pipe := io.i_hpc_pipe
  m_hpm.io.i_mem := io.i_hpc_mem
  m_hpm.io.i_rdcycle := m_mmap.io.o_rdcycle
  io.o_hpm := m_hpm.io.o_csr
  
  // ******************************
  //            REPORT
  // ******************************
  def report(): Unit = {
    println("------------------------------")
    println("Memory: CORE I/Os")
    println("Address base: 0x" + p.nAddrBase)
    println("Memory size:  0x" + p.nByte)
    println("Data size: " + p.nDataBit)
    println("------------------------------")
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    io.o_sim.get.hpc := m_hpm.io.o_hpc
  } 
}

object IOCore extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new IOCore(IOCoreConfigBase),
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


