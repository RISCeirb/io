/*
 * File: mac.scala
 * Created Date: 2023-06-16 03:22:10 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2024-04-27 07:24:47 pm
 * Modified By: Mathieu Escouteloup
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2024 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._ 


class EthMac (p: EthMacParams) extends Module {
  val io = IO(new Bundle {
    val b_mmap = new EthMacMMapIO(p, p.nDataByte, p.nTxBuffer, p.nRxBuffer)

    val clk_mdio = Input(Clock())
    val rst_mdio = Input(Bool())

    val clk_rx = Input(Clock())
    val rst_rx = Input(Bool())

    val clk_tx = Input(Clock())
    val rst_tx = Input(Bool())

    val b_mii = new EthMiiIO()

    val o_dbg = Output(new EthMacDebug())
  })  

  val m_mdio = Module(new EthMacMdio(p))
  val m_tx = Module(new EthMacTx(p))
  val m_rx = Module(new EthMacRx(p))
  val m_loop = Module(new GenAFifo(p, UInt(0.W), UInt(8.W), 8, 2))

  // ******************************
  //              INIT
  // ******************************
  val init_config = Wire(new EthMacConfigBus(p))

  init_config := DontCare
  init_config.en := false.B
  init_config.mdio_en := false.B
  init_config.tx_en := false.B
  init_config.tx_buf := false.B
  for (tb <- 0 until p.nTxBuffer) {
    init_config.tx_buf_state(tb) := TXSTATE.FREE
    init_config.tx_buf_start(tb) := ((p.nTxBufferByte / p.nTxBuffer).toInt * tb).U
  }

  val r_status = Reg(new EthMacStatusBus(p))
  val r_config = RegInit(init_config)

  val w_status = Wire(new EthMacStatusBus(p))
  val w_config = Wire(new EthMacConfigBus(p))

  w_status := r_status
  w_config := r_config

  r_status := w_status
  r_config := w_config

  // ******************************
  //              MAC
  // ******************************
  // ------------------------------
  //             READ
  // ------------------------------
  io.b_mmap.status := 0.U
  io.b_mmap.config := Cat(  0.U(8.W),
                            0.U((8 - SPEED.NBIT).W), r_config.speed,
                            0.U((8 - FORMAT.NBIT).W), r_config.format,
                            0.U(7.W), r_config.loop, r_config.en)
  io.b_mmap.mac := r_config.mac.asUInt
  io.b_mmap.fcs_init := r_config.fcs_init
  io.b_mmap.fcs_poly := r_config.fcs_poly
  io.b_mmap.fcs_cmp := r_config.fcs_cmp
  io.b_mmap.ipg := r_config.ipg

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  when (io.b_mmap.wen(WEN.CONFIG)) {
    w_config.en := io.b_mmap.wdata(0)
    w_config.loop := io.b_mmap.wdata(1)
    w_config.format := io.b_mmap.wdata(8 + FORMAT.NBIT - 1, 8)
    w_config.speed := io.b_mmap.wdata(16 + SPEED.NBIT - 1, 16)
  }   
  when (io.b_mmap.wen(WEN.MAC0)) {
    for (m <- 0 until 4) {
      w_config.mac(m) := io.b_mmap.wdata(((m + 1) * 8) - 1, m * 8)
    }
  }   
  when (io.b_mmap.wen(WEN.MAC1)) {
    for (m <- 0 until 2) {
      w_config.mac(m + 4) := io.b_mmap.wdata(((m + 1) * 8) - 1, m * 8)
    }
  } 
  if (p.nDataByte >= 8) {
    when (io.b_mmap.wen(WEN.MAC0) & io.b_mmap.wen(WEN.MAC1)) {
      for (m <- 0 until 6) {
        w_config.mac(m) := io.b_mmap.wdata(((m + 1) * 8) - 1, m * 8)
      }
    }
  }    
  when (io.b_mmap.wen(WEN.FCS_INIT)) {
    w_config.fcs_init := io.b_mmap.wdata(31, 0)
  }  
  when (io.b_mmap.wen(WEN.FCS_POLY)) {
    w_config.fcs_poly := io.b_mmap.wdata(31, 0)
  }  
  when (io.b_mmap.wen(WEN.FCS_CMP)) {
    w_config.fcs_cmp := io.b_mmap.wdata(31, 0)
  }    
  when (io.b_mmap.wen(WEN.IPG)) {
    w_config.ipg := io.b_mmap.wdata(31, 0)
  }  

  // ------------------------------
  //              I/Os
  // ------------------------------ 
  io.b_mii.format := r_config.format
  io.b_mii.speed := r_config.speed

  // ******************************
  //             MDIO
  // ******************************
  // ------------------------------
  //             READ
  // ------------------------------ 
  io.b_mmap.mdio_status := Cat( 0.U(8.W),
                                0.U(7.W), m_mdio.io.o_status.av,
                                0.U(7.W), m_mdio.io.o_status.full,
                                0.U(7.W), m_mdio.io.o_status.idle)
  io.b_mmap.mdio_config := Cat( 0.U(8.W),
                                0.U(8.W),
                                0.U(8.W), 
                                0.U(7.W), r_config.mdio_en)

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  when (io.b_mmap.wen(WEN.MDIO_CONFIG)) {
    w_config.mdio_en := io.b_mmap.wdata(0)
  }    

  // ------------------------------
  //             MODULE
  // ------------------------------ 
  m_mdio.io.b_port.creq <> io.b_mmap.mdio_creq
  m_mdio.io.b_port.dreq <> io.b_mmap.mdio_dreq
  m_mdio.io.b_port.read <> io.b_mmap.mdio_read

  m_mdio.io.clk_mdio := io.clk_mdio
  m_mdio.io.rst_mdio := io.rst_mdio  
  io.b_mii.mdio <> m_mdio.io.b_mdio

  // ******************************
  //              TX
  // ******************************
  val w_tx_buf_state = Wire(UInt(64.W))

  w_tx_buf_state := r_config.tx_buf_state.asUInt

  // ------------------------------
  //             READ
  // ------------------------------ 
  io.b_mmap.tx_status := Cat( 0.U(8.W),
                              0.U(8.W),
                              0.U(4.W), m_tx.io.o_status.flow_full.asUInt,
                              r_status.tx_buf_full, 0.U(4.W), m_tx.io.o_status.cut, m_tx.io.o_status.end, m_tx.io.o_status.idle)
  io.b_mmap.tx_config := Cat( 0.U(8.W),
                              0.U(8.W),
                              0.U(8.W),
                              0.U(5.W), r_config.tx_raw, r_config.tx_buf, r_config.tx_en)
  io.b_mmap.tx_dpad := r_config.tx_dpad                           
  io.b_mmap.tx_flow_depth := p.nTxFlowDepth.U
  io.b_mmap.tx_flow_size := r_config.tx_flow_size
                  
  if (p.nTxBuffer > 0) {
    io.b_mmap.tx_buf_depth := p.nTxBufferDepth.U
    io.b_mmap.tx_buf_rslct := m_tx.io.o_status.buf_rslct
    io.b_mmap.tx_buf_rcnt := m_tx.io.o_status.buf_rcnt
    io.b_mmap.tx_buf_wslct := r_status.tx_buf_wslct
    io.b_mmap.tx_buf_state(0) := w_tx_buf_state(31, 0)
    io.b_mmap.tx_buf_state(1) := w_tx_buf_state(63, 31)  
    io.b_mmap.tx_buf_start := 0.U.asTypeOf(io.b_mmap.tx_buf_start)
    io.b_mmap.tx_buf_size := 0.U.asTypeOf(io.b_mmap.tx_buf_size)
    for (tb <- 0 until p.nTxBuffer) {
      io.b_mmap.tx_buf_start(tb) := r_config.tx_buf_start(tb)
      io.b_mmap.tx_buf_size(tb) := r_config.tx_buf_size(tb)
    }
  } else {
    io.b_mmap.tx_buf_depth := 0.U
    io.b_mmap.tx_buf_rslct := 0.U
    io.b_mmap.tx_buf_rcnt := 0.U
    io.b_mmap.tx_buf_state(0) := 0.U
    io.b_mmap.tx_buf_state(1) := 0.U
    io.b_mmap.tx_buf_start := 0.U.asTypeOf(io.b_mmap.tx_buf_start)
    io.b_mmap.tx_buf_size := 0.U.asTypeOf(io.b_mmap.tx_buf_size)
  }

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  when (io.b_mmap.wen(WEN.TX_CONFIG)) {
    w_config.tx_en := io.b_mmap.wdata(0)
    w_config.tx_buf := io.b_mmap.wdata(1)
    w_config.tx_raw := io.b_mmap.wdata(2)
  }    
  when (io.b_mmap.wen(WEN.TX_DPAD)) {
    w_config.tx_dpad := io.b_mmap.wdata
  }    
  when (io.b_mmap.wen(WEN.TX_FLOW_SIZE)) {
    w_config.tx_flow_size := io.b_mmap.wdata
  }  
  when (io.b_mmap.wen(WEN.TX_BUF_STATE0)) {
    for (tb <- 0 until min(32, p.nTxBuffer)) {
      w_config.tx_buf_state(tb) := io.b_mmap.wdata(((tb + 1) * 2) - 1, tb * 2)
    }      
  }
  when (io.b_mmap.wen(WEN.TX_BUF_STATE1)) {
    for (tb <- 0 until (p.nTxBuffer - 32)) {
      r_config.tx_buf_state(32 + tb) := io.b_mmap.wdata(((tb + 1) * 2) - 1, tb * 2)
    }      
  }

  for (tb <- 0 until p.nTxBuffer) {
    when (r_config.en & r_config.tx_en & r_config.tx_buf & (r_config.tx_buf_state(tb) === TXSTATE.WAIT) & (m_tx.io.o_status.buf_rslct === tb.U)) {
      w_config.tx_buf_state(tb) := TXSTATE.FIRE
    }

    when (r_config.en & r_config.tx_en & r_config.tx_buf & (r_config.tx_buf_state(tb) === TXSTATE.FIRE) & (m_tx.io.o_status.buf_rslct === tb.U) & m_tx.io.o_status.end) {
      w_config.tx_buf_state(tb) := TXSTATE.FREE
    }
  }

  w_status.tx_buf_full := true.B
  w_status.tx_buf_wslct := 0.U
  for (tb <- (p.nTxBuffer - 1) to 0 by -1) {
    when (w_config.tx_buf_state(tb) === TXSTATE.FREE) {
      w_status.tx_buf_full := false.B
      w_status.tx_buf_wslct := tb.U
    }
  }

  for (tb <- 0 until p.nTxBuffer) {
    when (io.b_mmap.wen(WEN.TX_BUF_START + tb)) {
      w_config.tx_buf_start(tb) := io.b_mmap.wdata
    }
  }

  for (tb <- 0 until p.nTxBuffer) {
    when (io.b_mmap.wen(WEN.TX_BUF_SIZE + tb)) {
      w_config.tx_buf_size(tb) := io.b_mmap.wdata
    }
  }

  // ------------------------------
  //             MODULE
  // ------------------------------ 
  m_tx.io.b_flow <> io.b_mmap.tx_flow_data
  if (p.nTxBuffer > 0) m_tx.io.b_buf.get <> io.b_mmap.tx_buf_data.get

  m_tx.io.i_config.en := r_config.en & r_config.tx_en
  m_tx.io.i_config.format := r_config.format
  m_tx.io.i_config.speed := r_config.speed
  m_tx.io.i_config.buf := r_config.tx_buf
  m_tx.io.i_config.raw := r_config.tx_raw
  m_tx.io.i_config.ipg := r_config.ipg
  m_tx.io.i_config.mac := r_config.mac  
  m_tx.io.i_config.dpad := r_config.tx_dpad
  m_tx.io.i_config.fcs_init := r_config.fcs_init
  m_tx.io.i_config.fcs_poly := r_config.fcs_poly
  m_tx.io.i_config.fcs_init := r_config.fcs_init
  m_tx.io.i_config.flow_size := r_config.tx_flow_size
  m_tx.io.i_config.buf_state := r_config.tx_buf_state
  m_tx.io.i_config.buf_start := r_config.tx_buf_start
  m_tx.io.i_config.buf_size := r_config.tx_buf_size  

  m_tx.io.clk_tx := io.clk_tx
  m_tx.io.rst_tx := io.rst_tx
  m_tx.io.b_tx <> io.b_mii.tx 

  // ******************************
  //              RX
  // ******************************
  val w_rx_buf_state = Wire(UInt(64.W))

  w_rx_buf_state := r_config.rx_buf_state.asUInt

  // ------------------------------
  //             READ
  // ------------------------------ 
  io.b_mmap.rx_status := Cat( 0.U(8.W),
                              0.U(8.W),
                              0.U(4.W), m_rx.io.o_status.flow_av.asUInt,
                              r_status.rx_buf_av, 0.U(2.W), m_rx.io.o_status.err, m_rx.io.o_status.filter, m_rx.io.o_status.cut, m_rx.io.o_status.end, m_rx.io.o_status.idle)
  io.b_mmap.rx_config := Cat( 0.U(4.W), r_config.rx_filter_fcs, r_config.rx_filter_broad, r_config.rx_filter_mac, r_config.rx_filter_cut,  
                              0.U(8.W),
                              0.U(8.W),
                              0.U(5.W), r_config.rx_raw, r_config.rx_buf, r_config.rx_en)                      
  io.b_mmap.rx_flow_depth := p.nRxFlowDepth.U
  io.b_mmap.rx_flow_size := r_config.rx_flow_size
                  
  if (p.nRxBuffer > 0) {
    io.b_mmap.rx_buf_depth := p.nRxBufferDepth.U
    io.b_mmap.rx_buf_wslct := m_rx.io.o_status.buf_wslct
    io.b_mmap.rx_buf_wcnt := m_rx.io.o_status.buf_wcnt
    io.b_mmap.rx_buf_rslct := r_status.rx_buf_rslct
    io.b_mmap.rx_buf_state(0) := w_rx_buf_state(31, 0)
    io.b_mmap.rx_buf_state(1) := w_rx_buf_state(63, 31)  
    io.b_mmap.rx_buf_start := 0.U.asTypeOf(io.b_mmap.rx_buf_start)
    io.b_mmap.rx_buf_size := 0.U.asTypeOf(io.b_mmap.rx_buf_size)
    for (tb <- 0 until p.nRxBuffer) {
      io.b_mmap.rx_buf_start(tb) := r_config.rx_buf_start(tb)
      io.b_mmap.rx_buf_size(tb) := r_config.rx_buf_size(tb)
    }
  } else {
    io.b_mmap.rx_buf_depth := 0.U
    io.b_mmap.rx_buf_wslct := 0.U
    io.b_mmap.rx_buf_wcnt := 0.U
    io.b_mmap.rx_buf_state(0) := 0.U
    io.b_mmap.rx_buf_state(1) := 0.U
    io.b_mmap.rx_buf_start := 0.U.asTypeOf(io.b_mmap.rx_buf_start)
    io.b_mmap.rx_buf_size := 0.U.asTypeOf(io.b_mmap.rx_buf_size)
  }

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  r_status.rx_idle := m_rx.io.o_status.idle
  r_status.rx_buf_wslct := m_rx.io.o_status.buf_wslct

  when (io.b_mmap.wen(WEN.RX_CONFIG)) {
    w_config.rx_en := io.b_mmap.wdata(0)
    w_config.rx_buf := io.b_mmap.wdata(1)
    w_config.rx_raw := io.b_mmap.wdata(2)
    w_config.rx_filter_cut := io.b_mmap.wdata(24)
    w_config.rx_filter_mac := io.b_mmap.wdata(25)
    w_config.rx_filter_broad := io.b_mmap.wdata(26)
    w_config.rx_filter_fcs := io.b_mmap.wdata(27)
  }   
  when (io.b_mmap.wen(WEN.RX_BUF_STATE0)) {
    for (rb <- 0 until min(32, p.nRxBuffer)) {
      w_config.rx_buf_state(rb) := io.b_mmap.wdata(((rb + 1) * 2) - 1, rb * 2)
    }      
  }
  when (io.b_mmap.wen(WEN.RX_BUF_STATE1)) {
    for (rb <- 0 until (p.nRxBuffer - 32)) {
      w_config.rx_buf_state(32 + rb) := io.b_mmap.wdata(((rb + 1) * 2) - 1, rb * 2)
    }      
  }

  for (rb <- 0 until p.nRxBuffer) {
    when (r_config.en & r_config.rx_en & r_config.rx_buf & r_status.rx_idle & ~m_rx.io.o_status.idle & (r_config.rx_buf_state(rb) === RXSTATE.FREE) & (r_status.rx_buf_wslct === rb.U)) {
      w_config.rx_buf_state(rb) := RXSTATE.WRITE
      w_config.rx_buf_start(rb) := m_rx.io.o_status.buf_wstart
    }

    when (r_config.en & r_config.rx_en & r_config.rx_buf & m_rx.io.o_status.end & (r_config.rx_buf_state(rb) === RXSTATE.WRITE) & (r_status.rx_buf_wslct === rb.U)) {
      w_config.rx_buf_state(rb) := RXSTATE.WAIT
      w_config.rx_buf_size(rb) := m_rx.io.o_status.buf_wcnt
    }

    when (r_config.en & r_config.rx_en & r_config.rx_buf & m_rx.io.o_status.filter & (r_config.rx_buf_state(rb) === RXSTATE.WRITE) & (r_status.rx_buf_wslct === rb.U)) {
      w_config.rx_buf_state(rb) := RXSTATE.FREE
      w_config.rx_buf_size(rb) := 0.U
    }
  }

  w_status.rx_buf_av := false.B
  w_status.rx_buf_rslct := 0.U
  for (rb <- (p.nRxBuffer - 1) to 0 by -1) {
    when (w_config.rx_buf_state(rb) === RXSTATE.WAIT) {
      w_status.rx_buf_av := true.B
      w_status.rx_buf_rslct := rb.U
    }
  }

  // ------------------------------
  //             MODULE
  // ------------------------------ 
  m_rx.io.b_flow <> io.b_mmap.rx_flow_data
  if (p.nRxBuffer > 0) m_rx.io.b_buf.get <> io.b_mmap.rx_buf_data.get

  m_rx.io.i_config.en := r_config.en & r_config.rx_en
  m_rx.io.i_config.format := r_config.format
  m_rx.io.i_config.speed := r_config.speed
  m_rx.io.i_config.buf := r_config.rx_buf
  m_rx.io.i_config.raw := r_config.rx_raw
  m_rx.io.i_config.filter_cut := r_config.rx_filter_cut
  m_rx.io.i_config.filter_mac := r_config.rx_filter_mac
  m_rx.io.i_config.filter_broad := r_config.rx_filter_broad
  m_rx.io.i_config.filter_fcs := r_config.rx_filter_fcs
  m_rx.io.i_config.ipg := r_config.ipg
  m_rx.io.i_config.mac := r_config.mac  
  m_rx.io.i_config.fcs_init := r_config.fcs_init
  m_rx.io.i_config.fcs_poly := r_config.fcs_poly
  m_rx.io.i_config.fcs_cmp := r_config.fcs_cmp
  m_rx.io.i_config.buf_state := r_config.rx_buf_state
  m_rx.io.i_config.buf_start := r_config.rx_buf_start
  m_rx.io.i_config.buf_size := r_config.rx_buf_size  

  m_rx.io.clk_rx := io.clk_rx
  m_rx.io.rst_rx := io.rst_rx
  m_rx.io.b_rx <> io.b_mii.rx 
  m_rx.io.i_crs := io.b_mii.crs
  m_rx.io.i_col := io.b_mii.col 

  // ******************************
  //              LOOP
  // ******************************
  m_loop.io.clk_in := io.clk_tx
  m_loop.io.rst_in := io.rst_tx
  m_loop.io.b_in.valid := r_config.loop & m_tx.io.b_tx.valid
  m_loop.io.b_in.hart := 0.U
  m_loop.io.b_in.data.get := m_tx.io.b_tx.data

  m_loop.io.clk_out := io.clk_rx
  m_loop.io.rst_out := io.rst_rx
  m_loop.io.b_out.ready := r_config.loop

  when (r_config.loop) {
    io.b_mii.tx.valid := false.B
    m_rx.io.b_rx.valid := m_loop.io.b_out.valid
    m_rx.io.b_rx.data := m_loop.io.b_out.data.get
    m_rx.io.b_rx.err := false.B
    m_rx.io.i_crs := false.B
    m_rx.io.i_col := false.B
  }

  // ******************************
  //           SIMULATION
  // ******************************
  io.o_dbg.rx_ctrl := m_rx.io.o_dbg_ctrl
  io.o_dbg.rx_intf := m_rx.io.o_dbg_intf
  for (rb <- 0 until 2) {
    io.o_dbg.rx_state(rb) := r_config.rx_buf_state(rb)
    io.o_dbg.rx_size(rb) := r_config.rx_buf_size(rb)
    io.o_dbg.rx_start(rb) := r_config.rx_buf_start(rb)
  }
  if (p.isSim) {

  }  
}

object EthMac extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new EthMac(EthMacConfigBase),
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