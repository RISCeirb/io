/*
 * File: dma.scala                                                             *
 * Created Date: 2023-04-24 08:53:56 am                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-14 09:41:45 pm                                       *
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
  require((p.nBufferDepth > p.nMilkDepth), "Dma buffer must be greater than buffers in master and slave.")

  val io =  IO( new Bundle {
    val b_hw = if (p.useHw) Some(Vec(p.nHart, new GenHwIO(p))) else None
    val i_prnd = if (p.usePRnd) Some(Input(UInt(p.nPRndBit.W))) else None
    
    val b_port = Flipped(new MilkIO(pPort))

    val o_irq = Output(Bool())

    val b_mmilk = new MilkIO(p.pMilk) 
    val b_smilk = new MilkIO(p.pMilk) 
  })

  val m_mmap = Module(new MMap(p, pPort))
  val m_master = Module(new DmaMaster(p))
  val m_buf_req = Module(new GenFifo(p, Bool(), UInt(0.W), 4, p.nBufferDepth, 1, 1, false))
  val m_buf_data = Module(new GenFifo(p, UInt(0.W), UInt(p.nDataBit.W), 4, p.nBufferDepth, 1, 1, false))
  val m_slave = Module(new DmaSlave(p))

  val init_status = Wire(new DmaStatusBus(p))
  val init_config = Wire(new DmaConfigBus(p))

  init_status := DontCare
  init_config := DontCare
  init_config.start := false.B

  val r_status = RegInit(init_status)
  val r_config = RegInit(init_config)
  val r_rdata = Reg(UInt(p.nDataBit.W))

  val w_status = Wire(new DmaStatusBus(p))
  val w_config = Wire(new DmaConfigBus(p))

  w_status := r_status
  w_status.idle := ~r_config.start & m_master.io.o_idle & m_slave.io.o_idle & ~m_buf_req.io.o_fifo(0).valid & ~m_buf_data.io.o_fifo(0).valid
  w_status.error := false.B
  when ((r_config.mmode === MMODE.DATA) & (r_status.size =/= r_config.size)) {
    w_status.error := true.B
  }
  when ((r_config.smode === 0.U)) {
    w_status.error := true.B
  }
  when ((r_config.mmode >= 2.U) | (r_config.smode >= 3.U)) {
    w_status.error := true.B
  }
  w_status.end := ~r_status.idle & ~r_status.error & w_status.idle

  when (w_status.end) {
    w_status.hart := 0.U
  }
  w_config := r_config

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
                      0.U((8 - SIZE.NBIT).W), r_status.size, 
                      0.U(5.W), r_status.end, r_status.error, r_status.idle) 
    }
    is (ADDR.CONFIG.U) {
      r_rdata := Cat( 0.U(8.W),
                      0.U((8 - SMODE.NBIT).W), r_config.smode,
                      0.U((8 - MMODE.NBIT).W), r_config.mmode,
                      0.U((6 - SIZE.NBIT).W), r_config.size, r_config.rw, r_config.start)
    }
    is (ADDR.HART.U) {
      r_rdata := r_status.hart
    }
    is (ADDR.HARTH.U) {
      r_rdata := r_status.hart(63, 32)
    }
    is (ADDR.MADDR.U) {
      r_rdata := r_config.maddr
    }
    is (ADDR.MADDRH.U) {
      r_rdata := r_config.maddr(63, 32)
    }
    is (ADDR.SADDR.U) {
      r_rdata := r_config.saddr
    }
    is (ADDR.SADDRH.U) {
      r_rdata := r_config.saddr(63, 32)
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
    is (ADDR.CMD0.U) {
      r_rdata := r_config.cmd.asUInt
    }
    is (ADDR.CMD1.U) {
      r_rdata := r_config.cmd(1)
    }
  }

  // ------------------------------
  //             WRITE
  // ------------------------------
  w_config.start := false.B

  when (m_mmap.io.b_dma.write.en.orR & r_status.idle) {
    w_status.hart := m_mmap.io.b_dma.write.hart
    w_status.size := SIZE.B1.U
    for (b <- 1 to log2Ceil(p.nDataByte)) {
      when ((w_config.maddr(b - 1, 0) === 0.U) & (w_config.saddr(b - 1, 0) === 0.U)) {
        val w_size = Wire(UInt(SIZE.NBIT.W))

        w_size := (SIZE.toSize(pow(2,b).toInt)).U
        when ((w_config.size === SIZE.B0.U) | (w_config.size > w_size)) {
          w_status.size := w_size
        }
      }
    }
  }    

  switch (m_mmap.io.b_dma.write.addr) {
    is (ADDR.CONFIG.U) {
      when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(0) & m_mmap.io.b_dma.write.en(3)) {  
        w_config.start := m_mmap.io.b_dma.write.data(0)
        w_config.rw := m_mmap.io.b_dma.write.data(1)
        w_config.size := m_mmap.io.b_dma.write.data(2 + SIZE.NBIT - 1, 2)
        w_config.mmode := m_mmap.io.b_dma.write.data(8 + MMODE.NBIT - 1, 8)
        w_config.smode := m_mmap.io.b_dma.write.data(16 + SMODE.NBIT - 1, 16)  

        when (m_mmap.io.b_dma.write.en(0) & m_mmap.io.b_dma.write.en(3) & r_status.idle) {
          r_status.hart := m_mmap.io.b_dma.write.hart
          r_status.size := SIZE.B1.U
          for (b <- 1 to log2Ceil(p.nDataByte)) {
            when ((r_config.maddr(b - 1, 0) === 0.U) & (r_config.saddr(b - 1, 0) === 0.U)) {
              val w_size = Wire(UInt(SIZE.NBIT.W))

              w_size := (SIZE.toSize(pow(2,b).toInt)).U
              when ((r_config.size === SIZE.B0.U) | (r_config.size > w_size)) {
                r_status.size := w_size
              }
            }
          }
        }    
      }
    }
    is (ADDR.MADDR.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_config.maddr.asTypeOf(w_wbyte)
      for (w <- 0 until p.nDataByte) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.maddr := w_wbyte.asTypeOf(w_config.maddr)
    }
    is (ADDR.MADDRH.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_config.maddr.asTypeOf(w_wbyte)
      for (w <- 0 until 4) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(4 + w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.maddr := w_wbyte.asTypeOf(w_config.maddr)
    }
    is (ADDR.SADDR.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_config.saddr.asTypeOf(w_wbyte)
      for (w <- 0 until p.nDataByte) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.saddr := w_wbyte.asTypeOf(w_config.saddr)
    }
    is (ADDR.SADDRH.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_config.saddr.asTypeOf(w_wbyte)
      for (w <- 0 until 4) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(4 + w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.saddr := w_wbyte.asTypeOf(w_config.saddr)
    }
    is (ADDR.OFFSET.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_config.offset.asTypeOf(w_wbyte)
      for (w <- 0 until p.nDataByte) {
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
      for (w <- 0 until p.nDataByte) {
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
      for (w <- 0 until p.nDataByte) {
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
      for (w <- 0 until p.nDataByte) {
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
      for (w <- 0 until p.nDataByte) {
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
    is (ADDR.CMD0.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_config.cmd.asTypeOf(w_wbyte)
      for (w <- 0 until p.nDataByte) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.cmd := w_wbyte.asTypeOf(w_config.cmd)
    }
    is (ADDR.CMD1.U) {
      val w_wbyte = Wire(Vec(8, UInt(8.W)))

      w_wbyte := r_config.cmd.asTypeOf(w_wbyte)
      for (w <- 0 until 4) {
        when (~r_config.start & r_status.idle & m_mmap.io.b_dma.write.en(w)) {
          w_wbyte(4 + w) := m_mmap.io.b_dma.write.data(8 * (w + 1) - 1, 8 * w)               
        }
      }
      w_config.cmd := w_wbyte.asTypeOf(w_config.cmd)
    }
  }
  if (p.useHw) m_mmap.io.b_hw.get <> io.b_hw.get

  // ******************************
  //             MASTER
  // ******************************
  if (p.useHw) m_master.io.b_hw.get <> io.b_hw.get(r_status.hart)
  if (p.usePRnd) m_master.io.i_prnd.get := io.i_prnd.get
  
  m_master.io.i_idle := m_slave.io.o_idle & ~m_buf_req.io.o_fifo(0).valid & ~m_buf_data.io.o_fifo(0).valid
  m_master.io.i_wait := m_buf_req.io.o_fifo(p.nBufferDepth - p.nMilkDepth).valid | m_buf_data.io.o_fifo(p.nBufferDepth - p.nMilkDepth).valid 
  m_master.io.i_status := r_status 
  m_master.io.i_config := r_config 

  m_master.io.b_milk <> io.b_mmilk

  // ******************************
  //             SLAVE
  // ******************************
  if (p.useHw) m_slave.io.b_hw.get <> io.b_hw.get(r_status.hart)
  if (p.usePRnd) m_slave.io.i_prnd.get := io.i_prnd.get
  
  m_slave.io.i_idle := m_master.io.o_idle & ~m_buf_req.io.o_fifo(0).valid & ~m_buf_data.io.o_fifo(0).valid
  m_slave.io.i_wait := m_buf_req.io.o_fifo(p.nBufferDepth - p.nMilkDepth).valid | m_buf_data.io.o_fifo(p.nBufferDepth - p.nMilkDepth).valid 
  m_slave.io.i_status := r_status 
  m_slave.io.i_config := r_config 

  m_slave.io.b_milk <> io.b_smilk

  // ******************************
  //             BUFFER
  // ******************************
  if (p.useHw) m_buf_req.io.b_hw.get(0) <> io.b_hw.get(r_status.hart)
  if (p.usePRnd) m_buf_req.io.i_prnd.get := io.i_prnd.get
  m_buf_req.io.i_flush(0) := false.B
  if (p.useHw) m_buf_data.io.b_hw.get(0) <> io.b_hw.get(r_status.hart)
  if (p.usePRnd) m_buf_data.io.i_prnd.get := io.i_prnd.get
  m_buf_data.io.i_flush(0) := false.B
  m_buf_req.io.b_in(0).exec := DontCare
  m_buf_req.io.b_in(0).ctrl.get := DontCare

  when (r_config.rw) {
    m_slave.io.b_master.send.ready := false.B
    m_master.io.b_slave.req := DontCare
    m_master.io.b_slave.req.valid := false.B
    m_master.io.b_slave.data := DontCare
    m_master.io.b_slave.data.valid := false.B

    m_master.io.b_slave.send.ready := m_buf_req.io.b_in(0).ready & m_buf_data.io.b_in(0).ready
    m_buf_req.io.b_in(0).valid := m_master.io.b_slave.send.valid & m_buf_data.io.b_in(0).ready
    m_buf_req.io.b_in(0).exec := m_master.io.b_slave.send.exec
    m_buf_data.io.b_in(0).valid := m_master.io.b_slave.send.valid & m_buf_req.io.b_in(0).ready
    m_buf_data.io.b_in(0).exec := m_master.io.b_slave.send.exec
    m_buf_data.io.b_in(0).data.get := m_master.io.b_slave.send.data.get

    m_slave.io.b_master.req <> m_buf_req.io.b_out(0)
    m_slave.io.b_master.data <> m_buf_data.io.b_out(0)
  }.otherwise {
    m_master.io.b_slave.send.ready := false.B
    m_slave.io.b_master.req := DontCare
    m_slave.io.b_master.req.valid := false.B
    m_slave.io.b_master.data := DontCare
    m_slave.io.b_master.data.valid := false.B

    m_slave.io.b_master.send.ready := m_buf_req.io.b_in(0).ready & m_buf_data.io.b_in(0).ready
    m_buf_req.io.b_in(0).valid := m_slave.io.b_master.send.valid & m_buf_data.io.b_in(0).ready
    m_buf_req.io.b_in(0).exec := m_slave.io.b_master.send.exec
    m_buf_data.io.b_in(0).valid := m_slave.io.b_master.send.valid & m_buf_req.io.b_in(0).ready
    m_buf_data.io.b_in(0).exec := m_slave.io.b_master.send.exec
    m_buf_data.io.b_in(0).data.get := m_slave.io.b_master.send.data.get

    m_master.io.b_slave.req <> m_buf_req.io.b_out(0)
    m_master.io.b_slave.data <> m_buf_data.io.b_out(0)
  }

  // ******************************
  //           INTERRUPT
  // ******************************
  io.o_irq := w_status.end

  // ******************************
  //               HW
  // ******************************
  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      when (h.U === r_status.hart) {
        io.b_hw.get(h).free := m_mmap.io.b_hw.get(h).free & m_master.io.b_hw.get.free & m_slave.io.b_hw.get.free & m_buf_req.io.b_hw.get(0).free & m_buf_data.io.b_hw.get(0).free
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
        isSim = true,
        
        readOnly = false,
        nHart = 1,
        nAddrBit = 32,
        useAmo = false,
        nDataByte = 4,

        useHw = false,
        usePlow = false,
        hasPlowExec = false,
        hasPlowHard = "",
        usePlowRnd = false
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