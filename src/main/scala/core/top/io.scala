/*
 * File: io.scala                                                              *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-21 11:07:57 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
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
import herd.io.core.ihc.{Ihc}
import herd.io.core.pma.{Pma, PmaIO}
import herd.io.periph.advtimer._
import herd.io.periph.memreg._
import herd.io.periph.timer._
import herd.io.periph.prng._


class IOCore (p: IOCoreParams) extends Module {
  require((p.pPort.size == 1), "Only one port is available for IOCore.")
  require(((p.nDataBit == 32) || (p.nDataBit == 64)), "IOCore must have 32 or 64 data bits.")
  require((!p.usePRnd || (p.nCPRng > 0)), "At least one CPRng is necessary for random overwrite.")
  for (ps0 <- 0 until p.nPeriphRange.size) {
    for (ps1 <- 0 until p.nPeriphRange.size) {
      if (ps0 != ps1) {
        require((p.nPeriphRange(ps0)(0) < p.nPeriphRange(ps1)(0)) || (p.nPeriphRange(ps0)(0) >= (p.nPeriphRange(ps1)(0) + p.nPeriphRange(ps1)(1))), "Some peripheral memory ranges overlap: " + p.nPeriphName(ps0) + " and " + p.nPeriphName(ps1))
        require((p.nPeriphRange(ps1)(0) < p.nPeriphRange(ps0)(0)) || (p.nPeriphRange(ps1)(0) >= (p.nPeriphRange(ps0)(0) + p.nPeriphRange(ps0)(1))), "Some peripheral memory ranges overlap: " + p.nPeriphName(ps0) + " and " + p.nPeriphName(ps1))
      }       
    }
  }

  val io = IO(new Bundle {    
    val b_hw = if (p.useHw) Some(Vec(p.nHart, new GenHwIO(p.pGen))) else None
    val o_prnd = if (p.usePRnd) Some(Output(UInt(p.nPRndBit.W))) else None

    val b_port = Flipped(new MilkIO(p.pPort(0)))

    val b_clint = new ClintIO(p.nDataBit)
    val b_pma = Vec(p.nPmaPort, new PmaIO(p.nAddrBit))
    val i_hpc_pipe = Input(Vec(p.nHart, new HpcPipelineBus(p.nBackPort, p.nRrWait, p.nMul, p.nDiv, p.nLsuPort, p.nCommit)))
    val i_hpc_mem = Input(Vec(p.nHart, new HpcMemoryBus(p.nL1IPort, p.nL1DPort, p.nL2Port)))
    val o_hpm = Output(Vec(p.nHart, Vec(32, UInt(64.W))))
    val b_ihc_in = MixedVec((0 until p.nHart) map { 
      h0 => MixedVec((0 until p.nIhcInHart(h0)) map { 
        h1 => Flipped(new GenRVIO(p.pGen, UInt(0.W), UInt((p.pIhcIn(h0)(h1).nDataByte * 8).W))) 
      })
    })
    val b_ihc_out = MixedVec((0 until p.nHart) map { 
      h0 => MixedVec((0 until p.nIhcOutHart(h0)) map { 
        h1 => new GenRVIO(p.pGen, UInt(0.W), UInt((p.pIhcOut(h0)(h1).nDataByte * 8).W)) 
      })
    })
    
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
  val m_mtimer = if (p.useMTimer) Some(Module(new Timer(p.pMTimer))) else None
  val m_cadvtimer = Seq.tabulate(p.nCAdvTimer) { cat =>
    val m_cadvtimer = Module(new AdvTimer(p.pCAdvTimer(cat)))
    m_cadvtimer
  }
  val m_ctimer = Seq.tabulate(p.nCTimer) { ct =>
    val m_ctimer = Module(new Timer(p.pCTimer(ct)))
    m_ctimer
  }
  val m_hpm = if (p.useHpm) Some(Module(new Hpm(p.pHpm))) else None
  val m_pma = if (p.usePma) Some(Module(new Pma(p.pPma))) else None
  val m_cmemreg = Seq.tabulate(p.aCMemReg.size) { cmr =>
    val m_cmemreg = Module(new MemReg(p.pCMemReg(cmr)))
    m_cmemreg
  }
  val m_cprng = Seq.tabulate(p.aCPRng.size) { pr =>
    val m_cprng = Module(new PRng(p.pCPRng(pr)))
    m_cprng
  }
  val m_ihc = if (p.useIhc) Some(Module(new Ihc(p.pIhc))) else None

  // ******************************
  //             MMAP 
  // ******************************
  if (p.useHw) m_mmap.io.b_hw.get <> io.b_hw.get
  if (p.usePRnd) m_mmap.io.i_prnd.get := m_cprng(0).io.o_prnd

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
  if (p.useMTimer) m_clint.io.i_irq(PRIVIRQ.MTI) := m_mtimer.get.io.o_irq

  // Custom timers
  for (cat <- 0 until p.nCAdvTimer) {
    if (p.pCAdvTimer(cat).nIrqMap > 0) {
      m_clint.io.i_irq(p.pCAdvTimer(cat).nIrqMap) := m_cadvtimer(cat).io.o_irq
    }    
  }

  for (ct <- 0 until p.nCTimer) {
    if (p.pCTimer(ct).nIrqMap > 0) {
      m_clint.io.i_irq(p.pCTimer(ct).nIrqMap) := m_ctimer(ct).io.o_irq
    }    
  }

  // Platform
  for (pm <- 0 until p.nIrqBusMap.size) {
    m_clint.io.i_irq(p.nIrqBusMap(pm)) := io.i_irq_bus(pm)   
  }

  // ******************************
  //            TIMERS
  // ******************************
  if (p.useMTimer) m_mtimer.get.io.b_mmap <> m_mmap.io.b_mtimer.get

  for (cat <- 0 until p.nCAdvTimer) {
    m_cadvtimer(cat).io.b_mmap <> m_mmap.io.b_cadvtimer(cat)
  }

  for (ct <- 0 until p.nCTimer) {
    m_ctimer(ct).io.b_mmap <> m_mmap.io.b_ctimer(ct)
  }

  // ******************************
  //              PMA
  // ******************************
  if (p.usePma) {
    m_pma.get.io.b_mmap <> m_mmap.io.b_pma.get

    m_pma.get.io.b_port <> io.b_pma
  } else {
    for (n <- 0 until p.nPmaPort) {
      io.b_pma(n).cache := true.B
    }
  }

  // ******************************
  //              HPM
  // ******************************
  if (p.useHpm) {
    m_hpm.get.io.b_mmap <> m_mmap.io.b_hpm.get

    m_hpm.get.io.i_pipe := io.i_hpc_pipe
    m_hpm.get.io.i_mem := io.i_hpc_mem
    io.o_hpm := m_hpm.get.io.o_csr
  } else {
    io.o_hpm := 0.U.asTypeOf(io.o_hpm)
  }

  // ******************************
  //             MEMREG
  // ******************************
  for (cmr <- 0 until p.aCMemReg.size) {
    m_cmemreg(cmr).io.b_mmap <> m_mmap.io.b_cmemreg(cmr)
  }
  
  // ******************************
  //              PRNG
  // ******************************
  for (pr <- 0 until p.nCPRng) {
    m_cprng(pr).io.b_mmap <> m_mmap.io.b_cprng(pr)
  }

  if (p.usePRnd) {
    io.o_prnd.get := m_cprng(0).io.o_prnd
  }

  // ******************************
  //              IHC
  // ******************************
  if (p.useIhc) {
    m_ihc.get.io.b_mmap <> m_mmap.io.b_ihc.get
  
    m_ihc.get.io.b_in <> io.b_ihc_in
    m_ihc.get.io.b_out <> io.b_ihc_out
  } else {
    for (h0 <- 0 until p.nHart) {
      for (h1 <- 0 until p.nIhcInHart(h0)) {
        io.b_ihc_in(h0)(h1).ready := true.B
      }
    }

    for (h0 <- 0 until p.nHart) {
      for (h1 <- 0 until p.nIhcOutHart(h0)) {
        io.b_ihc_out(h0)(h1).valid := false.B
        io.b_ihc_out(h0)(h1).exec := DontCare
        io.b_ihc_out(h0)(h1).exec.hart := h0.U
        io.b_ihc_out(h0)(h1).data.get := DontCare
      }
    }
  }
  
  // ******************************
  //            REPORT
  // ******************************
  def report(): Unit = {
    println("------------------------------")
    println("Memory: CORE I/O")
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
      println("  - " + "0x%08x".format(BigInt(p.nAddrBase.substring(1), 16) + p.nPeriphRange(num)(0)) + " -> " + "0x%08x".format(BigInt(p.nAddrBase.substring(1), 16) + p.nPeriphRange(num)(0) + p.nPeriphRange(num)(1)) + ": " + p.nPeriphName(num))
      threshold = p.nPeriphRange(num)(0) + p.nPeriphRange(num)(1)
    }
    if (p.useIhc) println("Inter Hart Connect (IHC):")
    for (h <- 0 until p.nHart) {
      for (i <- p.hasIhcIn(h)) {
        println("  - (Hart " + h + " / ID 0x" + p.nIdHart(h).substring(1) + ") IN:  0x" + i.nIdHart.substring(1))
      }
      for (i <- p.hasIhcOut(h)) {
        println("  - (Hart " + h + " / ID 0x" + p.nIdHart(h).substring(1) + ") OUT: 0x" + i.nIdHart.substring(1))
      }
    }
    println("------------------------------")
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    if (p.useHpm) {
      io.o_sim.get.hpc := m_hpm.get.io.o_sim.get
    } else {
      io.o_sim.get.hpc := 0.U.asTypeOf(io.o_sim.get.hpc)
    }
    
    var v_cmr: Int = 0
    for (cmr0 <- 0 until p.aCMemReg.size) {
      for (cmr1 <- 0 until p.aCMemReg(cmr0).nReg) {
        io.o_sim.get.cmemreg(v_cmr) := m_cmemreg(cmr0).io.o_sim.get(cmr1)
        v_cmr = v_cmr + 1
      }
    }    
  } 
}

object IOCore extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new IOCore(IOCoreConfig.Default),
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
