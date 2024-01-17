/*
 * File: mac.scala
 * Created Date: 2023-06-16 03:22:10 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2023-10-20 02:03:10 pm
 * Modified By: Mathieu Escouteloup
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2023 HerdWare
 * -----
 * Description: 
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._

import herd.common.gen._ 


class EthMac (p: EthMacParams) extends Module {
  val io = IO(new Bundle {
    val b_mmap = if (p.useMMap) Some(new EthMacMMapIO(p, p.nDataByte)) else None    

    val o_status = if (!p.useMMap) Some(Output(new EthMacStatusBus())) else None
    val i_config = if (!p.useMMap) Some(Input(new EthMacConfigBus())) else None
    val b_port = if (!p.useMMap) Some(new EthMacPortIO(p, p.nDataByte)) else None

    val clk_mdio = Input(Clock())
    val rst_mdio = Input(Bool())

    val clk_rx = Input(Clock())
    val rst_rx = Input(Bool())

    val clk_tx = Input(Clock())
    val rst_tx = Input(Bool())

    val b_mii = new EthMiiIO()
  })  

  val m_mdio = Module(new EthMacMdio(p))
  val m_rx = Module(new EthMacRx(p))
  val m_tx = Module(new EthMacTx(p))

//  val r_status = Reg(new EthMacStatusBus())
  val r_config = Reg(new EthMacConfigBus())
//
//  val w_status = Wire(new EthMacStatusBus())
  val w_config = Wire(new EthMacConfigBus())

  // ******************************
  //             MDIO
  // ******************************
  // ------------------------------
  //             READ
  // ------------------------------ 
  if (p.useMMap) {
    io.b_mmap.get.mdio_status := Cat( 0.U(8.W),
                                        0.U(7.W), m_mdio.io.o_status.av,
                                        0.U(7.W), m_mdio.io.o_status.full,
                                        0.U(7.W), m_mdio.io.o_status.idle)
    io.b_mmap.get.mdio_config := Cat( 0.U(8.W),
                                        0.U(8.W),
                                        0.U(8.W), 
                                        0.U(7.W), r_config.mdio.en)
  } else {
    io.o_status.get.mdio := m_mdio.io.o_status
  }

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  if (p.useMMap) {
    when (io.b_mmap.get.wen(1)) {
      r_config.mdio.en := io.b_mmap.get.wdata(0)
    }    

    w_config.mdio := r_config.mdio
  } else {
    w_config.mdio := io.i_config.get.mdio
  }

  // ------------------------------
  //             PORT
  // ------------------------------ 
  if (p.useMMap) {
    m_mdio.io.b_port.creq <> io.b_mmap.get.mdio_creq
    m_mdio.io.b_port.dreq <> io.b_mmap.get.mdio_dreq
    m_mdio.io.b_port.read <> io.b_mmap.get.mdio_read
  } else {
    m_mdio.io.b_port <> io.b_port.get.mdio
  }

  m_mdio.io.clk_mdio := io.clk_mdio
  m_mdio.io.rst_mdio := io.rst_mdio  
  io.b_mii.mdio <> m_mdio.io.b_mdio

  // ******************************
  //              MAC
  // ******************************
  // ------------------------------
  //             READ
  // ------------------------------
  if (p.useMMap) {
    io.b_mmap.get.mac := r_config.mac
  }

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  if (p.useMMap) {
    when (io.b_mmap.get.wen(2)) {
      r_config.mac := Cat(0.U(16.W), r_config.mac(47, 32), io.b_mmap.get.wdata(31, 0))
    }   
    when (io.b_mmap.get.wen(3)) {
      r_config.mac := Cat(0.U(16.W), io.b_mmap.get.wdata(15, 0), r_config.mac(31, 0))
    } 
    if (p.nDataByte >= 8) {
      when (io.b_mmap.get.wen(2) & io.b_mmap.get.wen(3)) {
        r_config.mac := Cat(0.U(16.W), io.b_mmap.get.wdata(47, 0))
      }
    }    

    w_config.mac := r_config.mac
  } else {
    w_config.mac := Cat(0.U(16.W), io.i_config.get.mac(47, 0))
  }

  // ******************************
  //              FCS
  // ******************************
  // ------------------------------
  //             READ
  // ------------------------------ 
  if (p.useMMap) {
    io.b_mmap.get.fcs_init := r_config.fcs_init
    io.b_mmap.get.fcs_poly := r_config.fcs_poly
    io.b_mmap.get.fcs_cmp := r_config.fcs_cmp
  }

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  if (p.useMMap) {
    when (io.b_mmap.get.wen(4)) {
      r_config.fcs_init := io.b_mmap.get.wdata(31, 0)
    }  
    when (io.b_mmap.get.wen(5)) {
      r_config.fcs_poly := io.b_mmap.get.wdata(31, 0)
    }  
    when (io.b_mmap.get.wen(6)) {
      r_config.fcs_cmp := io.b_mmap.get.wdata(31, 0)
    }  

    w_config.fcs_init := r_config.fcs_init
    w_config.fcs_poly := r_config.fcs_poly
    w_config.fcs_cmp := r_config.fcs_cmp
  } else {
    w_config.fcs_init := io.i_config.get.fcs_init
    w_config.fcs_poly := io.i_config.get.fcs_poly
    w_config.fcs_cmp := io.i_config.get.fcs_cmp
  }

  // ******************************
  //            FORMAT
  // ******************************
  // ------------------------------
  //             READ
  // ------------------------------ 
  if (p.useMMap) {
    io.b_mmap.get.format := r_config.format
  }

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  if (p.useMMap) {
    when (io.b_mmap.get.wen(7)) {
      r_config.format := io.b_mmap.get.wdata
    }

    w_config.format := r_config.format
  } else {
    w_config.format := io.i_config.get.format
  }

  io.b_mii.format := w_config.format

  // ******************************
  //              RX
  // ******************************
  // ------------------------------
  //             READ
  // ------------------------------ 
  if (p.useMMap) {
    io.b_mmap.get.rx_status := Cat( 0.U(8.W),
                                    0.U(8.W),
                                    0.U(4.W), m_rx.io.o_status.av.asUInt,
                                    0.U(3.W), m_rx.io.o_status.deep, m_rx.io.o_status.err, m_rx.io.o_status.cut, m_rx.io.o_status.end, m_rx.io.o_status.idle)
    io.b_mmap.get.rx_config := Cat( 0.U(8.W),
                                    0.U(8.W),
                                    r_config.rx.intf.ipg, 
                                    0.U(7.W), r_config.rx.ctrl.raw, r_config.rx.ctrl.en)
    io.b_mmap.get.rx_depth := p.nRxBufferDepth.U
  } else {
    io.o_status.get.rx := m_rx.io.o_status
  }

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  if (p.useMMap) {
    when (io.b_mmap.get.wen(9)) {
      r_config.rx.ctrl.en := io.b_mmap.get.wdata(0)
      r_config.rx.ctrl.raw := io.b_mmap.get.wdata(1)
      r_config.rx.intf.ipg := io.b_mmap.get.wdata(15, 8)
    }    

    w_config.rx := r_config.rx
    for (b <- 0 until 6) {
      w_config.rx.ctrl.mac(b) := r_config.mac((b + 1) * 8 - 1, b * 8)
    }    
    w_config.rx.ctrl.fcs_init := r_config.fcs_init
    w_config.rx.ctrl.fcs_poly := r_config.fcs_poly
    w_config.rx.ctrl.fcs_cmp := r_config.fcs_cmp
    w_config.rx.intf.format := r_config.format
  } else {
    w_config.rx := io.i_config.get.rx
  }

  // ------------------------------
  //             PORT
  // ------------------------------ 
  if (p.useMMap) {
    m_rx.io.b_port <> io.b_mmap.get.rx_frame
  } else {
    m_rx.io.b_port <> io.b_port.get.rx
  }

  m_rx.io.i_config := w_config.rx

  m_rx.io.clk_rx := io.clk_rx
  m_rx.io.rst_rx := io.rst_rx
  m_rx.io.b_rx <> io.b_mii.rx
  m_rx.io.i_crs := io.b_mii.crs
  m_rx.io.i_col := io.b_mii.col

  // ******************************
  //              TX
  // ******************************
  // ------------------------------
  //             READ
  // ------------------------------ 
  if (p.useMMap) {
    io.b_mmap.get.tx_status := Cat( 0.U(8.W),
                                    0.U(8.W),
                                    0.U(4.W), m_tx.io.o_status.full.asUInt,
                                    0.U(6.W), m_tx.io.o_status.deep, m_tx.io.o_status.idle)
    io.b_mmap.get.tx_config := Cat( 0.U(8.W),
                                    r_config.tx.ctrl.dpad,
                                    r_config.tx.ctrl.ipg, 
                                    0.U(6.W), r_config.tx.ctrl.raw, r_config.tx.ctrl.en)
    io.b_mmap.get.tx_depth := p.nTxBufferDepth.U
    io.b_mmap.get.tx_dlen := r_config.tx.ctrl.dlen
  } else {
    io.o_status.get.tx := m_tx.io.o_status
  }

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  if (p.useMMap) {
    when (io.b_mmap.get.wen(11)) {
      r_config.tx.ctrl.en := io.b_mmap.get.wdata(0)
      r_config.tx.ctrl.raw := io.b_mmap.get.wdata(1)
      r_config.tx.ctrl.ipg := io.b_mmap.get.wdata(15, 8)
      r_config.tx.ctrl.dpad := io.b_mmap.get.wdata(24, 16)
    }    
    when (io.b_mmap.get.wen(12)) {
      r_config.tx.ctrl.dlen := io.b_mmap.get.wdata
    }

    w_config.tx := r_config.tx
    for (b <- 0 until 6) {
      w_config.tx.ctrl.mac(b) := r_config.mac((b + 1) * 8 - 1, b * 8)
    }
    w_config.tx.ctrl.ipg := r_config.tx.ctrl.ipg
    w_config.tx.ctrl.dpad := r_config.tx.ctrl.dpad
    w_config.tx.ctrl.dlen := r_config.tx.ctrl.dlen
    w_config.tx.ctrl.fcs_init := r_config.fcs_init
    w_config.tx.ctrl.fcs_poly := r_config.fcs_poly
    w_config.tx.intf.format := r_config.format
  } else {
    w_config.tx := io.i_config.get.tx
  }

  // ------------------------------
  //             PORT
  // ------------------------------ 
  if (p.useMMap) {
    m_tx.io.b_port <> io.b_mmap.get.tx_frame
  } else {
    m_tx.io.b_port <> io.b_port.get.tx
  }

  m_tx.io.i_config := w_config.tx

  m_tx.io.clk_tx := io.clk_tx
  m_tx.io.rst_tx := io.rst_tx
  m_tx.io.b_tx <> io.b_mii.tx  

  // ******************************
  //           SIMULATION
  // ******************************
  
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