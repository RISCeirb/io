/*
 * File: io.scala                                                              *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-12-11 04:53:08 pm                                       *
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
import herd.common.isa.priv.{IRQ => PRIVIRQ}
import herd.common.isa.custom.{IRQ => CUSTOMIRQ}
import herd.io.core.clint.{Clint,ClintIO}
import herd.io.core.hpm.{Hpm}
import herd.io.periph.scratch._
import herd.io.periph.timer._
import herd.io.periph.plow._


class IOCore (p: IOCoreParams) extends Module {
  require((p.pPort.size == 1), "Only one port is available for IOCore.")
  require(((p.nDataBit == 32) || (p.nDataBit == 64)), "IOCore must have 32 or 64 data bits.")
  for (ps0 <- 0 until p.nPeriphRange.size) {
    for (ps1 <- 0 until p.nPeriphRange.size) {
      if (ps0 != ps1) {
        require((p.nPeriphRange(ps0)(0) < p.nPeriphRange(ps1)(0)) || (p.nPeriphRange(ps0)(0) >= (p.nPeriphRange(ps1)(0) + p.nPeriphRange(ps1)(1))), "Some peripheral memory ranges overlap: " + p.nPeriphName(ps0) + " and " + p.nPeriphName(ps1))
        require((p.nPeriphRange(ps1)(0) < p.nPeriphRange(ps0)(0)) || (p.nPeriphRange(ps1)(0) >= (p.nPeriphRange(ps0)(0) + p.nPeriphRange(ps0)(1))), "Some peripheral memory ranges overlap: " + p.nPeriphName(ps0) + " and " + p.nPeriphName(ps1))
      }       
    }
  }

  val io = IO(new Bundle {    
    val b_hw = if (p.useHw) Some(Vec(p.nHart, new GenHwIO(p))) else None

    val b_port = Flipped(new MilkIO(p.pPort(0)))

    val b_clint = new ClintIO(p.nDataBit)
    val i_hpc_pipe = Input(Vec(p.nHart, new HpcPipelineBus(p.nBackPort, p.nRrWait, p.nMul, p.nDiv, p.nLsuPort, p.nCommit)))
    val i_hpc_mem = Input(Vec(p.nHart, new HpcMemoryBus(p.nL1IPort, p.nL1DPort, p.nL2Port)))
    val o_hpm = Output(Vec(p.nHart, Vec(32, UInt(64.W))))
    
    val i_irq_mext = Input(Bool())
    val i_irq_msw = Input(Bool())
    val i_irq_bus = Input(Vec(p.nIrqBusBit, Bool()))

    val o_sim = if (p.isSim) Some(Output(new IOCoreSimBus(p))) else None
  })

  // ******************************
  //            MODULE
  // ******************************
  val m_mmap = Module(new MMap(p))
  val m_clint = Module(new Clint(p))
  val m_mtimer = Module(new Timer(p.pMTimer))
  val m_ctimer = for (pct <- p.pCTimer) yield {
    val m_ctimer = Module(new Timer(pct))
    m_ctimer
  } 
  val m_hpm = Module(new Hpm(p.pHpm))
  val m_scratch = Module(new Scratch(p.pScratch))
  val m_plow = if (p.usePlow && p.usePlowRandom) Some(Module(new Plow(p.pPlow))) else None

  // ******************************
  //             MMAP 
  // ******************************
  if (p.useHw) m_mmap.io.b_hw.get <> io.b_hw.get

  m_mmap.io.b_port <> io.b_port

  // ******************************
  //             CLINT
  // ******************************
  // Default
  m_clint.io.b_core <> io.b_clint
  for (b <- 0 until p.nDataBit) {
    m_clint.io.i_irq(b) := false.B
  }

  // Machine level
  m_clint.io.i_irq(PRIVIRQ.MSI) := io.i_irq_msw
  m_clint.io.i_irq(PRIVIRQ.MEI) := io.i_irq_mext
  m_clint.io.i_irq(PRIVIRQ.MTI) := m_mtimer.io.o_irq

  // Custom timers
  for (ct <- 0 until p.nCTimer) {
    if (ct < p.nCTimerIrqMap.size) {
      m_clint.io.i_irq(p.nCTimerIrqMap(ct)) := m_ctimer(ct).io.o_irq
    }    
  }

  // Platform
  for (pm <- 0 until p.nIrqBusMap.size) {
    m_clint.io.i_irq(p.nIrqBusMap(pm)) := io.i_irq_bus(pm)   
  }

  // ******************************
  //            TIMERS
  // ******************************
  m_mtimer.io.b_mmap <> m_mmap.io.b_mtimer  

  for (ct <- 0 until p.nCTimer) {
    m_ctimer(ct).io.b_mmap <> m_mmap.io.b_ctimer(ct)
  }

  // ******************************
  //              HPM
  // ******************************
  m_hpm.io.b_mmap <> m_mmap.io.b_hpm  

  m_hpm.io.i_pipe := io.i_hpc_pipe
  m_hpm.io.i_mem := io.i_hpc_mem
  io.o_hpm := m_hpm.io.o_csr

  // ******************************
  //            SCRATCH
  // ******************************
  m_scratch.io.b_mmap <> m_mmap.io.b_scratch  

  // ******************************
  //              PLOW
  // ******************************
  if (p.usePlow && p.usePlowRandom) {
    m_plow.get.io.b_mmap <> m_mmap.io.b_plow.get
  }
    
  // ******************************
  //            REPORT
  // ******************************
  def report(): Unit = {
    println("------------------------------")
    println("Memory: CORE I/Os")
    println("Address range: 0x" + p.nAddrBase.substring(1) + " -> " + "0x%08x".format(BigInt(p.nAddrBase.substring(1), 16) + BigInt(p.nByte.substring(1), 16)))
    println("Memory size:  0x" + p.nByte.substring(1))
    println("Data size: " + p.nDataBit)
    println("Peripherals: " + p.nPeriphName.size)

    // Peripheral memory ranges
    var num: Int = 0
    var base: BigInt = p.nPeriphRange(0)(0)
    var threshold: BigInt = 0
    for (ps0 <- 0 until p.nPeriphRange.size) {
      var first: Boolean = true

      for (ps1 <- 0 until p.nPeriphRange.size) {
        if ((p.nPeriphRange(ps1)(0) >= threshold) && (first || (p.nPeriphRange(ps1)(0) < base))) {
          first = false
          num = ps1
          base = p.nPeriphRange(ps1)(0)
        }        
      }
      println("  -" + "0x%08x".format(BigInt(p.nAddrBase.substring(1), 16) + p.nPeriphRange(num)(0)) + " -> " + "0x%08x".format(BigInt(p.nAddrBase.substring(1), 16) + p.nPeriphRange(num)(0) + p.nPeriphRange(num)(1)) + ": " + p.nPeriphName(num))
      threshold = p.nPeriphRange(num)(0) + p.nPeriphRange(num)(1)
    }
    println("------------------------------")
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    io.o_sim.get.hpc := m_hpm.io.o_sim.get
    io.o_sim.get.scratch := m_scratch.io.o_sim.get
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
