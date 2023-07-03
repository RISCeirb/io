/*
 * File: mac.scala                                                             *
 * Created Date: 2023-06-16 03:22:10 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2023-07-03 02:44:24 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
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
    val b_regmem = if (p.useRegMem) Some(new EthMacRegMemIO(p, p.nDataByte)) else None    

    val o_status = if (!p.useRegMem) Some(Output(new EthMacStatusBus())) else None
    val i_config = if (!p.useRegMem) Some(Input(new EthMacConfigBus(p))) else None
    val b_port = if (!p.useRegMem) Some(new EthMacPortIO(p, p.nDataByte)) else None

    val clk_mdio = Input(Clock())
    val rst_mdio = Input(Bool())

    val clk_rx = Input(Clock())
    val rst_rx = Input(Bool())

    val clk_tx = Input(Clock())
    val rst_tx = Input(Bool())

    val b_phy = new EthMiiIO()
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
  if (p.useRegMem) {
    io.b_regmem.get.mdio_status := Cat( 0.U(8.W),
                                        0.U(4.W), m_mdio.io.o_status.av.asUInt,
                                        0.U(4.W), m_mdio.io.o_status.full.asUInt,
                                        0.U(7.W), m_mdio.io.o_status.idle)
    io.b_regmem.get.mdio_config := Cat( 0.U(8.W),
                                        0.U(8.W),
                                        0.U(8.W), 
                                        0.U(7.W), r_config.en)
  } else {
    io.o_status.get.mdio_status := m_mdio.io.o_status
  }

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  if (p.useRegMem) {
    when (io.b_regmem.get.wen(1)) {
      r_config.mdio_config.en := io.b_regmem.get.wdata(0)
    }    

    w_config.mdio := r_config.mdio_config
  } else {
    w_config.mdio := io.i_config.mdio
  }

  // ------------------------------
  //             PORT
  // ------------------------------ 
  if (p.useRegMem) {
    m_mdio.io.b_port.get.cmd <> io.b_regmem.get.mdio_cmd
    m_mdio.io.b_port.get.read <> io.b_regmem.get.mdio_read
  } else {
    m_mdio.io.b_port.get <> io.b_port.get
  }

  // ******************************
  //              MAC
  // ******************************
  // ------------------------------
  //             READ
  // ------------------------------
  if (p.useRegMem) {
    io.b_regmem.get.mac_src := r_config.mac_src
    io.b_regmem.get.mac_dst := r_config.mac_dst
  }

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  if (p.useRegMem) {
    when (io.b_regmem.get.wen(2)) {
      r_config.mac_src := Cat(r_config.mac_src(63, 32), io.b_regmem.get.wdata(31, 0))
    }   
    when (io.b_regmem.get.wen(3)) {
      r_config.mac_src := Cat(io.b_regmem.get.wdata(31, 0), r_config.mac_src(31, 0))
    } 
    when (io.b_regmem.get.wen(2) & io.b_regmem.get.wen(3)) {
      r_config.mac_src := io.b_regmem.get.wdata
    }

    when (io.b_regmem.get.wen(4)) {
      r_config.mac_dst := Cat(r_config.mac_dst(63, 32), io.b_regmem.get.wdata(31, 0))
    }   
    when (io.b_regmem.get.wen(5)) {
      r_config.mac_dst := Cat(io.b_regmem.get.wdata(31, 0), r_config.mac_dst(31, 0))
    } 
    when (io.b_regmem.get.wen(4) & io.b_regmem.get.wen(5)) {
      r_config.mac_dst := io.b_regmem.get.wdata
    }

    w_config.mac_src := r_config.mac_src
    w_config.mac_dst := r_config.mac_dst
  } else {
    w_config.mac_src := io.i_config.mac_src
    w_config.mac_dst := io.i_config.mac_dst
  }

  // ******************************
  //              FCS
  // ******************************
  // ------------------------------
  //             READ
  // ------------------------------ 
  // ------------------------------
  //             WRITE
  // ------------------------------ 

  // ******************************
  //               RX
  // ******************************
  // ------------------------------
  //             READ
  // ------------------------------ 
  // ------------------------------
  //             WRITE
  // ------------------------------ 
  // ------------------------------
  //             PORT
  // ------------------------------ 

  // ******************************
  //               TX
  // ******************************
  // ------------------------------
  //             READ
  // ------------------------------ 
  // ------------------------------
  //             WRITE
  // ------------------------------ 
  // ------------------------------
  //             PORT
  // ------------------------------ 






  // ******************************
  //            STATUS
  // ******************************
  
  w_status.rx := m_mdio.io.o_rx
  w_status.tx := m_mdio.io.o_tx

  // ------------------------------
  //             READ
  // ------------------------------ 
  if (p.useRegMem) {
    io.b_regmem.get.status := Cat(  0.U(8.W),
                                    0.U(4.W), w_status.av.asUInt,
                                    0.U(4.W), w_status.full.asUInt,
                                    0.U(7.W), w_status.idle)
  } else {
    io.o_status.get := r_status
  }

  // ------------------------------
  //             WRITE
  // ------------------------------ 
  r_status.idle := w_idle





  // ******************************
  //             MDIO
  // ******************************
  m_mdio.io.b_port <> io.b_mdio

  m_mdio.io.clk_mdio := io.clk_mdio
  m_mdio.io.rst_mdio := io.rst_mdio  
  io.b_phy.mdio <> m_mdio.io.b_mdio

  // ******************************
  //              RX
  // ******************************
  m_rx.io.i_config := io.i_config.rx

  m_rx.io.clk_rx := io.clk_rx
  m_rx.io.rst_rx := io.rst_rx
  m_rx.io.b_rx <> io.b_phy.rx

  io.b_rx <> m_rx.io.b_port

  // ******************************
  //              TX
  // ******************************
  m_tx.io.i_config := io.i_config.tx

  m_tx.io.b_port <> io.b_tx

  m_tx.io.clk_tx := io.clk_tx
  m_tx.io.rst_tx := io.rst_tx
  m_tx.io.b_tx <> io.b_phy.tx
}

object EthMac extends App {
  (new chisel3.stage.ChiselStage).emitVerilog(new EthMac(EthMacConfigBase), args)
}