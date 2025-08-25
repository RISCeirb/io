/*
 * File: uart.scala                                                            *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-20 03:41:15 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.uart

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._
import herd.io.periph._


class Uart(p: UartParams) extends Module {
  require ((p.nDataByte <= 8), "Uart allows to simultaneously read or write only 8 or less bytes.")
  require ((p.nFilter <= 16), "Uart allows to implement only 16 filter bytes.")
  
  val io = IO(new Bundle {
    val o_irq_tx = if (p.useMMap) Some(Output(Bool())) else None
    val o_irq_rx = if (p.useMMap) Some(Output(Bool())) else None
    val o_irq_filter = if (p.useMMap) Some(Output(Bool())) else None

    val b_mmap = if (p.useMMap) Some(new PeriphMMapIO(p)) else None

    val o_status = if (!p.useMMap) Some(Output(new UartStatusBus())) else None
    val i_config = if (!p.useMMap) Some(Input(new UartConfigBus())) else None

    val b_port = if (!p.useMMap) Some(new UartPortIO(p.pGen, p.nDataByte)) else None

    val b_uart = new UartIO()
  })

  val m_ctrl = Module(new UartCtrl(p))

  val init_config = Wire(new UartConfigBus())
  val init_status = Wire(new UartStatusBus())

  init_config := DontCare
  init_config.en := false.B
  init_config.filter_en := false.B
  init_status := DontCare
  init_status.filter_cnt := 0.U
  init_status.filter_av := false.B

  val r_config = RegInit(init_config)
  val r_status = RegInit(init_status)
  val r_rdata = Reg(UInt(p.nMMapDataBit.W))

  val w_config = Wire(new UartConfigBus())
  val w_status = Wire(new UartStatusBus())

  w_config := r_config
  w_status := m_ctrl.io.o_status
  w_status.filter_cnt := r_status.filter_cnt
  w_status.filter_av := r_status.filter_av

  r_config := w_config
  r_status := w_status

  // ******************************
  //       MEMORY MAPPED BUS
  // ******************************
  if (p.useMMap) {
    m_ctrl.io.i_config := r_config
    
    // ------------------------------
    //              READ
    // ------------------------------
    io.b_mmap.get.read.data := r_rdata

    r_rdata := 0.U
    switch (io.b_mmap.get.read.addr) {
      is (ADDR.CONFIG.U) {
        r_rdata := Cat( 0.U(2.W), w_config.irq_filter, r_config.irq_tx, 0.U(1.W), r_config.irq_rx,
                        w_config.filter_size, 0.U(3.W), w_config.filter_en,
                        0.U(8.W),
                        0.U(2.W), r_config.loop, r_config.stop, r_config.parity, r_config.d8, r_config.en)
      }
      is (ADDR.CYCLE.U) {
        r_rdata := r_config.cycle
      }
      is (ADDR.STATUS.U) {
        r_rdata := Cat( 0.U(3.W), r_status.filter_av, r_status.filter_cnt,
                        0.U(4.W), m_ctrl.io.o_status.full.asUInt,
                        0.U(4.W), m_ctrl.io.o_status.av.asUInt,
                        0.U(6.W), m_ctrl.io.o_status.tx_idle, m_ctrl.io.o_status.rx_idle)
      }
      is (ADDR.RX_DATA.U) {
        val w_rbyte = Wire(Vec(p.nMMapDataByte, UInt(8.W)))

        w_rbyte := 0.U.asTypeOf(w_rbyte)
        for (r <- 0 until p.nMMapDataByte) {
          when (io.b_mmap.get.read.en(r)) {
            w_rbyte(r) := m_ctrl.io.b_port.rx(r).data.get              
          }
        }
        r_rdata := w_rbyte.asTypeOf(r_rdata)
      }
    }

    for (f <- 0 until p.nFilter) {
      when (io.b_mmap.get.read.addr === (ADDR.FILTER.U + f.U)) {
        r_rdata := r_config.filter_data(f)
      }
    }

    // ------------------------------
    //             WRITE
    // ------------------------------
    switch (io.b_mmap.get.write.addr) {
      is (ADDR.CONFIG.U) {
        when (io.b_mmap.get.write.en(0) & io.b_mmap.get.write.en(3)) {
          w_config.en := io.b_mmap.get.write.data(0)
          w_config.d8 := io.b_mmap.get.write.data(1)
          w_config.parity := io.b_mmap.get.write.data(2)
          w_config.stop := io.b_mmap.get.write.data(4, 3)
          w_config.loop := io.b_mmap.get.write.data(5)
          if (p.nFilter > 0) {
            w_config.filter_en := io.b_mmap.get.write.data(16)
            w_config.filter_size := io.b_mmap.get.write.data(23, 20)
          }
          w_config.irq_rx := io.b_mmap.get.write.data(24 + IRQ.NBIT - 1, 24)   
          w_config.irq_tx := io.b_mmap.get.write.data(28)
          if (p.nFilter > 0) {
            w_config.irq_filter := io.b_mmap.get.write.data(29)
          }             
        }        
      }
      is (ADDR.CYCLE.U) {
        when (io.b_mmap.get.write.en(0) & io.b_mmap.get.write.en(3)) {
          w_config.cycle := io.b_mmap.get.write.data           
        }        
      }
    }

    for (f <- 0 until p.nFilter) {
      when (io.b_mmap.get.write.en(0) & (io.b_mmap.get.write.addr === (ADDR.FILTER.U + f.U))) {
        w_config.filter_data(f) := io.b_mmap.get.write.data
      }
    }

    // ------------------------------
    //               RX
    // ------------------------------
    for (b <- 0 until p.nMMapDataByte) {
      m_ctrl.io.b_port.rx(b).ready := io.b_mmap.get.read.en(b) & (io.b_mmap.get.read.addr === ADDR.RX_DATA.U)
    }

    // ------------------------------
    //               TX
    // ------------------------------
    for (b <- 0 until p.nMMapDataByte) {
      m_ctrl.io.b_port.tx(b).valid := io.b_mmap.get.write.en(b) & (io.b_mmap.get.write.addr === ADDR.TX_DATA.U)
      m_ctrl.io.b_port.tx(b).exec := 0.U.asTypeOf(m_ctrl.io.b_port.tx(b).exec)
      m_ctrl.io.b_port.tx(b).data.get := io.b_mmap.get.write.data(8 * (b + 1) - 1, 8 * b)
    }

    // ------------------------------
    //           INTERRUPTS
    // ------------------------------
    io.o_irq_tx.get := w_config.irq_tx & ~r_status.tx_idle & m_ctrl.io.o_status.tx_idle

    io.o_irq_rx.get := false.B
    switch (w_config.irq_rx) {
      is (IRQ.B0)   { io.o_irq_rx.get := false.B}
      is (IRQ.B1)   { io.o_irq_rx.get := m_ctrl.io.b_port.rx(0).valid}
      is (IRQ.B2)   { io.o_irq_rx.get := m_ctrl.io.b_port.rx(1).valid}
      is (IRQ.B4)   { io.o_irq_rx.get := m_ctrl.io.b_port.rx(3).valid}
      is (IRQ.B8)   {
        if (p.nMMapDataByte >= 8) {
                      io.o_irq_rx.get := m_ctrl.io.b_port.rx(7).valid
        }      
      }
    }

    io.o_irq_filter.get := w_config.irq_filter & r_status.filter_av

  // ******************************
  //            EXTERNAL
  // ******************************
  } else {
    io.o_status.get := m_ctrl.io.o_status
    m_ctrl.io.i_config := io.i_config.get

    m_ctrl.io.b_port <> io.b_port.get
  }

  // ******************************
  //             FILTER
  // ******************************
  if (p.nFilter > 0) {
    w_status.filter_av := false.B
    when (m_ctrl.io.o_rx_valid) {
      when (m_ctrl.io.o_rx_data === r_config.filter_data(r_status.filter_cnt)) {
        when (r_status.filter_cnt === r_config.filter_size) {
          w_status.filter_cnt := 0.U
          w_status.filter_av := true.B
        }.otherwise {
          w_status.filter_cnt := r_status.filter_cnt + 1.U
        }
      }.elsewhen (m_ctrl.io.o_rx_data === r_config.filter_data(0)) {
        when (r_config.filter_size === 0.U) {
          w_status.filter_cnt := 0.U
          w_status.filter_av := true.B
        }.otherwise {
          w_status.filter_cnt := 1.U
        }
      }.otherwise {
        w_status.filter_cnt := 0.U
      }
    }
  }

  // ******************************
  //              I/O
  // ******************************
  when (r_config.loop) {
    m_ctrl.io.b_uart.rx := m_ctrl.io.b_uart.tx
    io.b_uart.tx := BIT.IDLE.U
  }.otherwise {
    m_ctrl.io.b_uart.rx := io.b_uart.rx
    io.b_uart.tx := m_ctrl.io.b_uart.tx
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

object Uart extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Uart(UartConfig.Default),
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