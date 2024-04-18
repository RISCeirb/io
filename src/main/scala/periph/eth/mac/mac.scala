/*
 * File: mac.scala                                                             *
 * Created Date: 2023-06-16 03:22:10 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2024-04-18 02:31:15 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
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
    val b_mmap = new EthMacMMapIO(p, p.nDataByte, p.nTxBuffer)

    val clk_mdio = Input(Clock())
    val rst_mdio = Input(Bool())

    val clk_rx = Input(Clock())
    val rst_rx = Input(Bool())

    val clk_tx = Input(Clock())
    val rst_tx = Input(Bool())

    val b_mii = new EthMiiIO()
  })  

  val m_mdio = Module(new EthMacMdio(p))
//  val m_rx = Module(new EthMacRx(p))
  val m_tx = Module(new EthMacTx(p))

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
                            0.U(7.W), r_config.en)
  io.b_mmap.mac := r_config.mac.asUInt
  io.b_mmap.fcs_init := r_config.fcs_init
  io.b_mmap.fcs_poly := r_config.fcs_poly
  io.b_mmap.fcs_cmp := r_config.fcs_cmp
  io.b_mmap.ipg := r_config.ipg

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  when (io.b_mmap.wen(WEN.CONFIG)) {
    r_config.en := io.b_mmap.wdata(0)
    r_config.format := io.b_mmap.wdata(8 + FORMAT.NBIT - 1, 8)
    r_config.speed := io.b_mmap.wdata(16 + SPEED.NBIT - 1, 16)
  }   
  when (io.b_mmap.wen(WEN.MAC0)) {
    for (m <- 0 until 4) {
      r_config.mac(m) := io.b_mmap.wdata(((m + 1) * 8) - 1, m * 8)
    }
  }   
  when (io.b_mmap.wen(WEN.MAC1)) {
    for (m <- 0 until 2) {
      r_config.mac(m + 4) := io.b_mmap.wdata(((m + 1) * 8) - 1, m * 8)
    }
  } 
  if (p.nDataByte >= 8) {
    when (io.b_mmap.wen(WEN.MAC0) & io.b_mmap.wen(WEN.MAC1)) {
      for (m <- 0 until 6) {
        r_config.mac(m) := io.b_mmap.wdata(((m + 1) * 8) - 1, m * 8)
      }
    }
  }    
  when (io.b_mmap.wen(WEN.FCS_INIT)) {
    r_config.fcs_init := io.b_mmap.wdata(31, 0)
  }  
  when (io.b_mmap.wen(WEN.FCS_POLY)) {
    r_config.fcs_poly := io.b_mmap.wdata(31, 0)
  }  
  when (io.b_mmap.wen(WEN.FCS_CMP)) {
    r_config.fcs_cmp := io.b_mmap.wdata(31, 0)
  }    
  when (io.b_mmap.wen(WEN.IPG)) {
    r_config.ipg := io.b_mmap.wdata(31, 0)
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
    r_config.mdio_en := io.b_mmap.wdata(0)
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
                              0.U(5.W), m_tx.io.o_status.cut, m_tx.io.o_status.end, m_tx.io.o_status.idle)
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
    r_config.tx_en := io.b_mmap.wdata(0)
    r_config.tx_buf := io.b_mmap.wdata(1)
    r_config.tx_raw := io.b_mmap.wdata(2)
    r_config.tx_dpad := io.b_mmap.wdata(23, 16)
  }    
  when (io.b_mmap.wen(WEN.TX_DPAD)) {
    r_config.tx_dpad := io.b_mmap.wdata
  }    
  when (io.b_mmap.wen(WEN.TX_FLOW_SIZE)) {
    r_config.tx_flow_size := io.b_mmap.wdata
  }  
  when (io.b_mmap.wen(WEN.TX_BUF_STATE0)) {
    for (tb <- 0 until min(32, p.nTxBuffer)) {
      r_config.tx_buf_state(tb) := io.b_mmap.wdata(((tb + 1) * 2) - 1, tb * 2)
    }      
  }
  when (io.b_mmap.wen(WEN.TX_BUF_STATE1)) {
    for (tb <- 0 until (p.nTxBuffer - 32)) {
      r_config.tx_buf_state(32 + tb) := io.b_mmap.wdata(((tb + 1) * 2) - 1, tb * 2)
    }      
  }

  for (tb <- 0 until p.nTxBuffer) {
    when (r_config.en & r_config.tx_en & r_config.tx_buf & (r_config.tx_buf_state(tb) === TXSTATE.WAIT) & (m_tx.io.o_status.buf_rslct === tb.U)) {
      r_config.tx_buf_state(tb) := TXSTATE.FIRE
    }

    when (r_config.en & r_config.tx_en & r_config.tx_buf & (r_config.tx_buf_state(tb) === TXSTATE.FIRE) & (m_tx.io.o_status.buf_rslct === tb.U) & m_tx.io.o_status.end) {
      r_config.tx_buf_state(tb) := TXSTATE.FREE
    }
  }

  for (tb <- 0 until p.nTxBuffer) {
    when (io.b_mmap.wen(WEN.TX_BUF_START + tb)) {
      r_config.tx_buf_start(tb) := io.b_mmap.wdata
    }
  }

  for (tb <- 0 until p.nTxBuffer) {
    when (io.b_mmap.wen(WEN.TX_BUF_SIZE + tb)) {
      r_config.tx_buf_size(tb) := io.b_mmap.wdata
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

//  // ******************************
//  //              RX
//  // ******************************
//  // ------------------------------
//  //             READ
//  // ------------------------------ 
//  if (p.useMMap) {
//    io.b_mmap.rx_status := Cat( 0.U(8.W),
//                                    0.U(8.W),
//                                    0.U(4.W), m_rx.io.o_status.av.asUInt,
//                                    0.U(3.W), m_rx.io.o_status.deep, m_rx.io.o_status.err, m_rx.io.o_status.cut, m_rx.io.o_status.end, m_rx.io.o_status.idle)
//    io.b_mmap.rx_config := Cat( 0.U(8.W),
//                                    0.U(8.W),
//                                    r_config.rx.intf.ipg, 
//                                    0.U(7.W), r_config.rx.ctrl.raw, r_config.rx.ctrl.en)
//    io.b_mmap.rx_depth := p.nRxBufferDepth.U
//  } else {
//    io.o_status.get.rx := m_rx.io.o_status
//  }
//
//  // ------------------------------
//  //             WRITE
//  // ------------------------------ 
//  if (p.useMMap) {
//    when (io.b_mmap.wen(9)) {
//      r_config.rx.ctrl.en := io.b_mmap.wdata(0)
//      r_config.rx.ctrl.raw := io.b_mmap.wdata(1)
//      r_config.rx.intf.ipg := io.b_mmap.wdata(15, 8)
//    }    
//
//    w_config.rx := r_config.rx
//    for (b <- 0 until 6) {
//      w_config.rx.ctrl.mac(b) := r_config.mac((b + 1) * 8 - 1, b * 8)
//    }    
//    w_config.rx.ctrl.fcs_init := r_config.fcs_init
//    w_config.rx.ctrl.fcs_poly := r_config.fcs_poly
//    w_config.rx.ctrl.fcs_cmp := r_config.fcs_cmp
//    w_config.rx.intf.format := r_config.format
//  } else {
//    w_config.rx := io.i_config.get.rx
//  }
//
  // ------------------------------
  //             MODULE
  // ------------------------------ 
//  if (p.useMMap) {
//    m_rx.io.b_port <> io.b_mmap.rx_frame
//  } else {
//    m_rx.io.b_port <> io.b_port.get.rx
//  }
//
//  m_rx.io.i_config := w_config.rx
//
//  m_rx.io.clk_rx := io.clk_rx
//  m_rx.io.rst_rx := io.rst_rx
//  m_rx.io.b_rx <> io.b_mii.rx
//  m_rx.io.i_crs := io.b_mii.crs
//  m_rx.io.i_col := io.b_mii.col

  io.b_mii.rx <> DontCare

  // ******************************
  //           SIMULATION
  // ******************************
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