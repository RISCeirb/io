/*
 * File: uart.scala                                                            *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-08-22 10:21:54 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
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
  
  val io = IO(new Bundle {
    val o_irq_tx = if (p.useMMap) Some(Output(Bool())) else None
    val o_irq_rx = if (p.useMMap) Some(Output(Bool())) else None

    val b_mmap = if (p.useMMap) Some(new PeriphMMapIO(p)) else None

    val o_status = if (!p.useMMap) Some(Output(new UartStatusBus())) else None
    val i_config = if (!p.useMMap) Some(Input(new UartConfigBus())) else None

    val b_port = if (!p.useMMap) Some(new UartPortIO(p, p.nDataByte)) else None

    val b_uart = new UartIO()
  })

  val m_ctrl = Module(new UartCtrl(p))

  val init_config = Wire(new UartConfigBus())
  val init_status = Wire(new UartStatusBus())

  init_config := DontCare
  init_config.en := false.B
  init_status := DontCare

  val r_config = RegInit(init_config)
  val r_status = RegInit(init_status)
  val r_rdata = Reg(UInt(p.nDataBit.W))

  val w_config = Wire(new UartConfigBus())
  val w_status = Wire(new UartStatusBus())

  w_config := r_config
  w_status := m_ctrl.io.o_status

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
        r_rdata := Cat( 0.U(3.W), r_config.irq_tx, 0.U(1.W), r_config.irq_rx,
                        0.U(8.W),
                        0.U(8.W),
                        0.U(3.W), r_config.stop, r_config.parity, r_config.d8, r_config.en)
      }
      is (ADDR.CYCLE.U) {
        r_rdata := r_config.cycle
      }
      is (ADDR.STATUS.U) {
        r_rdata := Cat( 0.U(8.W),
                        0.U(4.W), m_ctrl.io.o_status.full.asUInt,
                        0.U(4.W), m_ctrl.io.o_status.av.asUInt,
                        0.U(6.W), m_ctrl.io.o_status.tx_idle, m_ctrl.io.o_status.rx_idle)
      }
      is (ADDR.RX_DATA.U) {
        val w_rbyte = Wire(Vec(p.nDataByte, UInt(8.W)))

        w_rbyte := 0.U.asTypeOf(w_rbyte)
        for (r <- 0 until p.nDataByte) {
          when (io.b_mmap.get.read.en(r)) {
            w_rbyte(r) := m_ctrl.io.b_port.rx(r).data.get              
          }
        }
        r_rdata := w_rbyte.asTypeOf(r_rdata)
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
          w_config.irq_rx := io.b_mmap.get.write.data(24 + IRQ.NBIT - 1, 24)   
          w_config.irq_tx := io.b_mmap.get.write.data(28)             
        }        
      }
      is (ADDR.CYCLE.U) {
        when (io.b_mmap.get.write.en(0) & io.b_mmap.get.write.en(3)) {
          w_config.cycle := io.b_mmap.get.write.data           
        }        
      }
    }

    // ------------------------------
    //               RX
    // ------------------------------
    for (b <- 0 until p.nDataByte) {
      m_ctrl.io.b_port.rx(b).ready := io.b_mmap.get.read.en(b) & (io.b_mmap.get.read.addr === ADDR.RX_DATA.U)
    }

    // ------------------------------
    //               TX
    // ------------------------------
    for (b <- 0 until p.nDataByte) {
      m_ctrl.io.b_port.tx(b).valid := io.b_mmap.get.write.en(b) & (io.b_mmap.get.write.addr === ADDR.TX_DATA.U)
      m_ctrl.io.b_port.tx(b).hart := 0.U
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
        if (p.nDataByte >= 8) {
                      io.o_irq_rx.get := m_ctrl.io.b_port.rx(7).valid
        }      
      }
    }

  // ******************************
  //            EXTERNAL
  // ******************************
  } else {
    io.o_status.get := m_ctrl.io.o_status
    m_ctrl.io.i_config := io.i_config.get

    m_ctrl.io.b_port <> io.b_port.get
  }

  // ******************************
  //              I/O
  // ******************************
  m_ctrl.io.b_uart <> io.b_uart

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    
  }
}

object Uart extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Uart(UartConfigBase),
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
