/*
 * File: io.scala                                                              *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-21 11:07:30 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.pltf

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.common.bus._
import herd.common.mem.milk._
import herd.io.pltf.plic._
import herd.io.pltf.swirq._
import herd.io.periph.advtimer._
import herd.io.periph.timer._
import herd.io.periph.gpio32._
import herd.io.periph.gpio32.{MODE => GPIO32MODE}
import herd.io.periph.spi._
import herd.io.periph.uart._
import herd.io.periph.i2c._
import herd.io.periph.scan7s._
import herd.io.periph.prng._
import herd.io.periph.ps2._
import herd.io.periph.rorng._
import herd.io.periph.memreg._
import herd.io.periph.eth._
import herd.io.periph.d32._


class IOPltf (p: IOPltfParams) extends Module {
  require((p.pPort.size == 1), "Only one port is available for IOPltf.")
  require(((p.nDataBit == 32) || (p.nDataBit == 64)), "IOPltf must have 32 or 64 data bits.")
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
    val i_prnd = if (p.usePRnd) Some(Input(UInt(p.nPRndBit.W))) else None
    val o_prnd = if (p.usePRnd && (p.nPPRng > 0)) Some(Output(UInt(p.nPRndBit.W))) else None

    val b_port  = Flipped(new MilkIO(p.pPort(0)))

    val o_irq_sw = if (p.useSwIrq) Some(Output(UInt(p.nContext.W))) else None
    val o_irq_bus = Output(Vec(p.nIrqBusBit, Bool()))
    val i_irq_bus = if (p.usePlic) Some(Input(Vec(p.nIrqBusBit, Bool()))) else None
    val o_irq_ext = if (p.usePlic) Some(Output(UInt(p.nContext.W))) else None

    val o_pwm = Vec(p.nPAdvTimer, Output(Bool()))
    val b_gpio32 = Vec(p.nGpio32, new BiDirectIO(UInt(32.W)))
    val b_spi = MixedVec((0 until p.nSpi) map {
      s => new SpiIO(p.pSpi(s).nSlave)
    })
    val b_uart = Vec(p.nUart, new UartIO())
    val b_i2c = MixedVec((0 until p.nI2c) map {
      i => Vec(p.pI2c(i).nChannel, new I2cIO())
    })
    val o_seg7 = Vec(p.nScan7s, Output(Vec(8, Output(UInt(9.W)))))
    val b_ps2_kb = Vec(p.nPs2Keyboard, new Ps2IO())

    val clk_mii_mdio = Input(Vec(p.nEthMac, Clock()))
    val rst_mii_mdio = Input(Vec(p.nEthMac, Bool()))
    val clk_mii_rx = Input(Vec(p.nEthMac, Clock()))
    val rst_mii_rx = Input(Vec(p.nEthMac, Bool()))
    val clk_mii_tx = Input(Vec(p.nEthMac, Clock()))
    val rst_mii_tx = Input(Vec(p.nEthMac, Bool()))
    val b_mii = Vec(p.nEthMac, new EthMiiIO())
    
    val b_d32 = Vec(p.nD32, new D32IO())

    val o_dbg = if (p.nEthMac > 0) Some(Output(new EthMacDebug())) else None
  })

  // ******************************
  //            MODULE
  // ******************************
  val m_mmap = Module(new MMap(p))
  val m_plic = if (p.usePlic) Some(Module(new Plic(p.pPlic))) else None
  val m_swirq = if (p.useSwIrq) Some(Module(new SwIrq(p.pSwIrq))) else None 
  val m_padvtimer = Seq.tabulate(p.nPAdvTimer) { pat =>
    val m_padvtimer = Module(new AdvTimer(p.pPAdvTimer(pat)))
    m_padvtimer
  }
  val m_ptimer = Seq.tabulate(p.nPTimer) { pt =>
    val m_ptimer = Module(new Timer(p.pPTimer(pt)))
    m_ptimer
  } 
  val m_gpio32 = Seq.tabulate(p.nGpio32) { g32 =>
    val m_gpio32 = Module(new Gpio32(p.pGpio32(g32)))
    m_gpio32
  }
  val m_spi = Seq.tabulate(p.nSpi) { s =>
    val m_spi = Module(new Spi(p.pSpi(s)))
    m_spi
  } 
  val m_uart = Seq.tabulate(p.nUart) { u =>
    val m_uart = Module(new Uart(p.pUart(u)))
    m_uart
  }
  val m_i2c = Seq.tabulate(p.nI2c) { i =>
    val m_i2c = Module(new I2c(p.pI2c(i)))
    m_i2c
  }
  val m_scan7s = Seq.tabulate(p.nScan7s) { s7 =>
    val m_scan7s = Module(new Scan7s(p.pScan7s(s7)))
    m_scan7s
  }
  val m_ps2_kb = Seq.tabulate(p.nPs2Keyboard) { pk =>
    val m_ps2_kb = Module(new Ps2Keyboard(p.pPs2Keyboard(pk)))
    m_ps2_kb
  }
  val m_eth_mac = Seq.tabulate(p.nEthMac) { em =>
    val m_eth_mac = Module(new EthMac(p.pEthMac(em)))
    m_eth_mac
  }
  val m_rorng = Seq.tabulate(p.nRORng) { ro =>
    val m_rorng = Module(new RORng(p.pRORng(ro)))
    m_rorng
  } 
  val m_pprng = Seq.tabulate(p.aPPRng.size) { pr =>
    val m_pprng = Module(new PRng(p.pPPRng(pr)))
    m_pprng
  }
  val m_pmemreg = Seq.tabulate(p.aPMemReg.size) { pmr =>
    val m_pmemreg = Module(new MemReg(p.pPMemReg(pmr)))
    m_pmemreg
  }
  val m_d32 = Seq.tabulate(p.nD32) { d32 =>
    val m_d32 = Module(new D32(p.pD32(d32)))
    m_d32
  }

  io.o_irq_bus := 0.U.asTypeOf(io.o_irq_bus)

  // ******************************
  //             MMAP 
  // ******************************
  if (p.useHw) m_mmap.io.b_hw.get <> io.b_hw.get
  if (p.usePRnd) m_mmap.io.i_prnd.get := io.i_prnd.get

  m_mmap.io.b_port <> io.b_port 

  // ******************************
  //           PLIC / IRQ
  // ******************************
  if (p.useSwIrq) {
    m_swirq.get.io.b_mmap <> m_mmap.io.b_swirq.get

    io.o_irq_sw.get := m_swirq.get.io.o_irq
  }

  if (p.usePlic) {
    m_plic.get.io.b_mmap <> m_mmap.io.b_plic.get

    m_plic.get.io.i_irq := io.i_irq_bus.get

    io.o_irq_ext.get := m_plic.get.io.o_irq
  }

  // ******************************
  //             TIMER
  // ******************************
  for (pat <- 0 until p.nPAdvTimer) {
    m_padvtimer(pat).io.b_mmap <> m_mmap.io.b_padvtimer(pat)
    io.o_pwm(pat) := m_padvtimer(pat).io.o_out

    if ((p.pPAdvTimer(pat).nIrqMap > 0) && (p.pPAdvTimer(pat).nIrqMap < p.nIrqBusBit)) {
      io.o_irq_bus(p.pPAdvTimer(pat).nIrqMap) := m_padvtimer(pat).io.o_irq
    }
  }

  for (pt <- 0 until p.nPTimer) {
    m_ptimer(pt).io.b_mmap <> m_mmap.io.b_ptimer(pt)

    if ((p.pPTimer(pt).nIrqMap > 0) && (p.pPTimer(pt).nIrqMap < p.nIrqBusBit)) {
      io.o_irq_bus(p.pPTimer(pt).nIrqMap) := m_ptimer(pt).io.o_irq
    }
  }
  
  // ******************************
  //            GPIO 32
  // ******************************
  for (g32 <- 0 until p.nGpio32) {
    val w_eno = Wire(Vec(32, Bool()))

    m_gpio32(g32).io.b_mmap <> m_mmap.io.b_gpio32(g32)

    for (g <- 0 until 32) {
      w_eno(g) := (m_gpio32(g32).io.b_gpio.mode(g) === GPIO32MODE.OUT)
    }

    io.b_gpio32(g32).eno := w_eno.asUInt
    io.b_gpio32(g32).out := m_gpio32(g32).io.b_gpio.dout
    m_gpio32(g32).io.b_gpio.din := io.b_gpio32(g32).in
  }   

  // ******************************
  //              SPI
  // ******************************
  for (s <- 0 until p.nSpi) {
    m_spi(s).io.b_mmap.get <> m_mmap.io.b_spi(s)
    m_spi(s).io.b_spi <> io.b_spi(s)
  }

  // ******************************
  //              UART
  // ******************************
  for (u <- 0 until p.nUart) {
    m_uart(u).io.b_mmap.get <> m_mmap.io.b_uart(u)
    m_uart(u).io.b_uart <> io.b_uart(u)
  }

  // ******************************
  //              I2C
  // ******************************
  for (i <- 0 until p.nI2c) {
    m_i2c(i).io.b_mmap.get <> m_mmap.io.b_i2c(i)
    m_i2c(i).io.b_i2c <> io.b_i2c(i)
  }

  // ******************************
  //             SCAN7S             
  // ******************************
  for (s7 <- 0 until p.nScan7s) {
    m_scan7s(s7).io.b_mmap <> m_mmap.io.b_scan7s(s7)
    io.o_seg7(s7) := m_scan7s(s7).io.o_seg7
  }

  // ******************************
  //         PS/2 KEYBOARD
  // ******************************
  for (pk <- 0 until p.nPs2Keyboard) {
    m_ps2_kb(pk).io.b_mmap.get <> m_mmap.io.b_ps2_kb(pk)
    m_ps2_kb(pk).io.b_ps2 <> io.b_ps2_kb(pk)
  }  

  // ******************************
  //             RO RNG
  // ******************************
  for (ro <- 0 until p.nRORng) {
    m_rorng(ro).io.b_mmap <> m_mmap.io.b_rorng(ro)
  } 
  
  // ******************************
  //              PRNG
  // ******************************
  for (pr <- 0 until p.aPPRng.size) {
    m_pprng(pr).io.b_mmap <> m_mmap.io.b_pprng(pr)
  }

  if (p.usePRnd && (p.nPPRng > 0)) {
    io.o_prnd.get := m_pprng(0).io.o_prnd
  }

  // ******************************
  //        MEMORY REGISTER
  // ******************************
  for (pmr <- 0 until p.aPMemReg.size) {
    m_pmemreg(pmr).io.b_mmap <> m_mmap.io.b_pmemreg(pmr)
  }

  // ******************************
  //         ETHERNET MAC
  // ******************************
  for (em <- 0 until p.nEthMac) {
    m_eth_mac(em).io.b_mmap <> m_mmap.io.b_eth_mac(em)

    m_eth_mac(em).io.clk_mdio := io.clk_mii_mdio(em)
    m_eth_mac(em).io.rst_mdio := io.rst_mii_mdio(em)
    m_eth_mac(em).io.clk_rx := io.clk_mii_rx(em)  
    m_eth_mac(em).io.rst_rx := io.rst_mii_rx(em)  
    m_eth_mac(em).io.clk_tx := io.clk_mii_tx(em)  
    m_eth_mac(em).io.rst_tx := io.rst_mii_tx(em)  

    m_eth_mac(em).io.b_mii <> io.b_mii(em)
  }

  // ******************************
  //              D32
  // ******************************
  for (d32 <- 0 until p.nD32) {
    m_d32(d32).io.b_mmap <> m_mmap.io.b_d32(d32)
    m_d32(d32).io.b_d32 <> io.b_d32(d32)
  }

  // ******************************
  //             REPORT
  // ******************************
  def report(niop: Int): Unit = {
    println("------------------------------")
    println("Memory: PLATFORM I/O " + niop)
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
  if (p.nEthMac > 0) io.o_dbg.get := m_eth_mac(0).io.o_dbg
  if (p.isSim) {
    
  } 
}

object IOPltf extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new IOPltf(IOPltfConfig.Default),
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