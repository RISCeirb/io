/*
 * File: dma.scala                                                             *
 * Created Date: 2023-04-24 08:53:56 am                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-22 08:45:37 am                                       *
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
import scala.math._ 

import herd.common.gen._
import herd.common.mem.milk._


class Dma (p: DmaParams, pPort: MilkParams) extends Module {
  require((p.nReqDepth > p.nMilkDepth), "Dma request buffer must be greater than internal interface buffers.")

  val io = IO( new Bundle {
    val b_hw = if (p.useHw) Some(Vec(p.nHart, new GenHwIO(p.pGen))) else None
    val i_prnd = if (p.usePRnd) Some(Input(UInt(p.nPRndBit.W))) else None
    
    val b_port = Flipped(new MilkIO(pPort))

    val o_irq = Output(Bool())

    val b_rmilk = new MilkIO(p.pRMilk) 
    val b_wmilk = new MilkIO(p.pWMilk) 
  })

  val m_mmap = Module(new MMap(p, pPort))
  val m_intf = Module(new DmaIntf(p))

  val init_config = Wire(new DmaConfigBus(p))
  val init_status = Wire(new DmaStatusBus(p))

  init_config := DontCare
  init_config.start := false.B
  init_status := DontCare

  val r_config = RegInit(init_config)
  val r_status = RegInit(init_status)
  val r_rdata = Reg(UInt(p.nDataBit.W))

  val w_config = Wire(new DmaConfigBus(p))
  val w_status = Wire(new DmaStatusBus(p))

  w_config := r_config
  w_status := r_status
  w_status.idle := m_intf.io.o_idle
  w_status.error := false.B
  when ((w_config.rintf =/= INTF.MILK) & (w_config.rintf =/= INTF.DATA))  {
    w_status.error := true.B
  }
  when (w_config.wintf =/= INTF.MILK) {
    w_status.error := true.B
  }
  w_status.end := ~r_status.idle & ~r_status.error & w_status.idle
  w_status.own := (r_status.exec.hart === m_mmap.io.b_dma.read.exec.hart)

  r_status := w_status
  r_config := w_config

  // ******************************
  //       MEMORY MAPPED BUS
  // ******************************
  if (p.useHw) m_mmap.io.b_hw.get <> io.b_hw.get
  if (p.usePRnd) m_mmap.io.i_prnd.get := io.i_prnd.get

  m_mmap.io.b_port <> io.b_port

  // ------------------------------
  //              READ
  // ------------------------------
  m_mmap.io.b_dma.read.data := r_rdata

  r_rdata := 0.U
  switch (m_mmap.io.b_dma.read.addr) {
    is (ADDR.STATUS.U) {
      r_rdata := Cat( 0.U(8.W),
                      0.U(8.W),
                      0.U(8.W), 
                      0.U(4.W), w_status.own, r_status.end, r_status.error, r_status.idle) 
    }
    is (ADDR.CONFIG.U) {
      r_rdata := Cat( 0.U((8 - INTF.NBIT).W), r_config.wintf,
                      0.U((8 - INTF.NBIT).W), r_config.rintf,
                      0.U((8 - SIZE.NBIT).W), r_config.size, 
                      0.U(7.W), r_config.start)
    }
    is (ADDR.RADDR.U) {
      r_rdata := r_config.raddr
    }
    is (ADDR.RADDRH.U) {
      r_rdata := r_config.raddr(63, 32)
    }
    is (ADDR.WADDR.U) {
      r_rdata := r_config.waddr
    }
    is (ADDR.WADDRH.U) {
      r_rdata := r_config.waddr(63, 32)
    }
    is (ADDR.OFFSET.U) {
      r_rdata := r_config.offset
    }
    is (ADDR.OFFSETH.U) {
      r_rdata := r_config.offset(63, 32)
    }
    is (ADDR.DATA0.U) {
      r_rdata := r_config.data(63, 0)
    }
    is (ADDR.DATA0H.U) {
      r_rdata := r_config.data(63, 32)
    }
    is (ADDR.DATA1.U) {
      r_rdata := r_config.data(127, 64)
    }
    is (ADDR.DATA1H.U) {
      r_rdata := r_config.data(127, 96)
    }
    is (ADDR.DATA2.U) {
      r_rdata := r_config.data(191, 128)
    }
    is (ADDR.DATA2H.U) {
      r_rdata := r_config.data(191, 160)
    }
    is (ADDR.DATA3.U) {
      r_rdata := r_config.data(255, 192)
    }
    is (ADDR.DATA3H.U) {
      r_rdata := r_config.data(255, 224)
    }
  }

  // ------------------------------
  //             WRITE
  // ------------------------------
  w_config.start := false.B

  switch (m_mmap.io.b_dma.write.addr) {
    is (ADDR.CONFIG.U) {
      when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(0) & m_mmap.io.b_dma.write.en(3)) {  
        w_config.start := m_mmap.io.b_dma.write.data(0)
        w_config.size := m_mmap.io.b_dma.write.data(8 + SIZE.NBIT - 1, 8)
        w_config.rintf := m_mmap.io.b_dma.write.data(16 + INTF.NBIT - 1, 16)
        w_config.wintf := m_mmap.io.b_dma.write.data(24 + INTF.NBIT - 1, 24)

        w_status.exec := m_mmap.io.b_dma.write.exec   
      }
    }
    is (ADDR.RADDR.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_config.raddr.asTypeOf(w_wbyte)
      for (w <- 0 until pPort.nDataByte) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.raddr := w_wbyte.asTypeOf(w_config.raddr)
    }
    is (ADDR.RADDRH.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_config.raddr.asTypeOf(w_wbyte)
      for (w <- 0 until 4) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(4 + w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.raddr := w_wbyte.asTypeOf(w_config.raddr)
    }
    is (ADDR.WADDR.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_config.waddr.asTypeOf(w_wbyte)
      for (w <- 0 until pPort.nDataByte) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.waddr := w_wbyte.asTypeOf(w_config.waddr)
    }
    is (ADDR.WADDRH.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_config.waddr.asTypeOf(w_wbyte)
      for (w <- 0 until 4) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(4 + w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.waddr := w_wbyte.asTypeOf(w_config.waddr)
    }
    is (ADDR.OFFSET.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_config.offset.asTypeOf(w_wbyte)
      for (w <- 0 until pPort.nDataByte) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.offset := w_wbyte.asTypeOf(w_config.offset)
    }
    is (ADDR.OFFSETH.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_config.offset.asTypeOf(w_wbyte)
      for (w <- 0 until 4) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(4 + w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.offset := w_wbyte.asTypeOf(w_config.offset)
    }
    is (ADDR.DATA0.U) {
      val w_wbyte = Wire(Vec(32, UInt(8.W)))

      w_wbyte := r_config.data.asTypeOf(w_wbyte)
      for (w <- 0 until pPort.nDataByte) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.data := w_wbyte.asTypeOf(w_config.data)
    }
    is (ADDR.DATA0H.U) {
      val w_wbyte = Wire(Vec(32, UInt(8.W)))

      w_wbyte := r_config.data.asTypeOf(w_wbyte)
      for (w <- 0 until 4) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(4 + w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.data := w_wbyte.asTypeOf(w_config.data)
    }
    is (ADDR.DATA1.U) {
      val w_wbyte = Wire(Vec(32, UInt(8.W)))

      w_wbyte := r_config.data.asTypeOf(w_wbyte)
      for (w <- 0 until pPort.nDataByte) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(8 + w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.data := w_wbyte.asTypeOf(w_config.data)
    }
    is (ADDR.DATA1H.U) {
      val w_wbyte = Wire(Vec(32, UInt(8.W)))

      w_wbyte := r_config.data.asTypeOf(w_wbyte)
      for (w <- 0 until 4) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(12 + w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.data := w_wbyte.asTypeOf(w_config.data)
    }
    is (ADDR.DATA2.U) {
      val w_wbyte = Wire(Vec(32, UInt(8.W)))

      w_wbyte := r_config.data.asTypeOf(w_wbyte)
      for (w <- 0 until pPort.nDataByte) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(16 + w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.data := w_wbyte.asTypeOf(w_config.data)
    }
    is (ADDR.DATA2H.U) {
      val w_wbyte = Wire(Vec(32, UInt(8.W)))

      w_wbyte := r_config.data.asTypeOf(w_wbyte)
      for (w <- 0 until 4) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(20 + w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.data := w_wbyte.asTypeOf(w_config.data)
    }
    is (ADDR.DATA3.U) {
      val w_wbyte = Wire(Vec(32, UInt(8.W)))

      w_wbyte := r_config.data.asTypeOf(w_wbyte)
      for (w <- 0 until pPort.nDataByte) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(24 + w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.data := w_wbyte.asTypeOf(w_config.data)
    }
    is (ADDR.DATA3H.U) {
      val w_wbyte = Wire(Vec(32, UInt(8.W)))

      w_wbyte := r_config.data.asTypeOf(w_wbyte)
      for (w <- 0 until 4) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(28 + w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.data := w_wbyte.asTypeOf(w_config.data)
    }
  }
  if (p.useHw) m_mmap.io.b_hw.get <> io.b_hw.get

  // ******************************
  //           INTERFACE
  // ******************************
  if (p.useHw) m_intf.io.b_hw.get <> io.b_hw.get
  if (p.usePRnd) m_intf.io.i_prnd.get := io.i_prnd.get
  m_intf.io.i_config := r_config
  m_intf.io.i_status := r_status

  m_intf.io.b_rmilk <> io.b_rmilk
  m_intf.io.b_wmilk <> io.b_wmilk

  // ******************************
  //           INTERRUPT
  // ******************************
  io.o_irq := w_status.end

  // ******************************
  //               HW
  // ******************************
  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      when (h.U === r_status.exec.hart) {
        io.b_hw.get(h).free := m_mmap.io.b_hw.get(h).free & m_intf.io.b_hw.get(h).free
      }.otherwise {
        io.b_hw.get(h).free := m_mmap.io.b_hw.get(h).free
      }
    }
  }

  // ******************************
  //             REPORT
  // ******************************
  def report(n: Int): Unit = {
    println("------------------------------")
    println("Controller: DMA " + n)
    println("Data size: " + p.nDataBit)
    println("Address base: 0x" + p.nAddrBase.substring(1))
    println("Memory size: 0x" + p.nByte.substring(1))
    println("------------------------------")
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

object Dma extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Dma(
      DmaConfig.Default,
      new MilkConfig(
        pGen = GenConfig.V0,
        
        nAddrBit = 32,
        readOnly = false,
        useAmo = false,
        nDataByte = 4
      )
    ),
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