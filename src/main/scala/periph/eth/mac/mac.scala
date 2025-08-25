/*
 * File: mac.scala                                                             *
 * Created Date: 2023-06-16 03:22:10 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2025-08-20 03:40:14 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2025 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._ 
import herd.io.periph._

class EthMac (p: EthMacParams) extends Module {
  val io = IO(new Bundle {
    val b_mmap = new PeriphMMapIO(p)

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
  val m_loop = Module(new GenAFifo(p.pGen, UInt(0.W), UInt(8.W), 8, 2))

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

  val r_config = RegInit(init_config)
  val r_status = Reg(new EthMacStatusBus(p))
  val r_rmux = Reg(UInt(2.W))
  val r_raddr = Reg(UInt(p.nMMapAddrBit.W))
  val r_rdata = Reg(UInt(p.nMMapDataBit.W))

  val w_config = Wire(new EthMacConfigBus(p))
  val w_status = Wire(new EthMacStatusBus(p))
  val w_rx_buf_state = Wire(UInt(64.W))
  val w_tx_buf_state = Wire(UInt(64.W))

  w_config := r_config
  w_rx_buf_state := r_config.rx_buf_state.asUInt
  w_tx_buf_state := r_config.tx_buf_state.asUInt
  w_status := r_status

  r_config := w_config
  r_status := w_status

  // ******************************
  //       MEMORY MAPPED BUS
  // ******************************
  // ------------------------------
  //              READ
  // ------------------------------
  io.b_mmap.read.data := r_rdata
  switch(r_rmux) {
    is (RMUX.RDATA) {
      io.b_mmap.read.data := r_rdata
    }
    is (RMUX.RX_BUF) {
      if (p.nRxBuffer > 0) {
        io.b_mmap.read.data := m_rx.io.b_buf.get.rdata >> (r_raddr(log2Ceil(p.nMMapDataByte) - 1, 0) << 3.U)
      }        
    }
    is (RMUX.TX_BUF) {
      if (p.nTxBuffer > 0) {
        io.b_mmap.read.data := m_tx.io.b_buf.get.rdata >> (r_raddr(log2Ceil(p.nMMapDataByte) - 1, 0) << 3.U)
      }        
    }
  }

  r_rmux := RMUX.RDATA
  r_raddr := io.b_mmap.read.addr
  r_rdata := 0.U
  switch (io.b_mmap.read.addr) {
    is (ADDR.CONFIG.U) {
      r_rdata := Cat( 0.U(8.W),
                      0.U((8 - SPEED.NBIT).W), r_config.speed,
                      0.U((8 - FORMAT.NBIT).W), r_config.format,
                      0.U(7.W), r_config.loop, r_config.en)
    }
    is (ADDR.STATUS.U) {
      r_rdata := 0.U
    }
    is (ADDR.MAC0.U) {
      r_rdata := r_config.mac.asUInt
    }
    is (ADDR.MAC1.U) {
      r_rdata := (r_config.mac.asUInt >> 32.U)
    }
    is (ADDR.FCS_INIT.U) {
      r_rdata := r_config.fcs_init
    }
    is (ADDR.FCS_POLY.U) {
      r_rdata := r_config.fcs_poly
    }
    is (ADDR.FCS_CMP.U) {
      r_rdata := r_config.fcs_cmp
    }
    is (ADDR.IPG.U) {
      r_rdata := r_config.ipg
    }
  }

  switch (io.b_mmap.read.addr) {
    is (ADDR.MDIO_CONFIG.U) {
      r_rdata := Cat( 0.U(8.W),
                      0.U(8.W),
                      0.U(8.W), 
                      0.U(7.W), r_config.mdio_en)
    }
    is (ADDR.MDIO_STATUS.U) {
      r_rdata := Cat( 0.U(8.W),
                      0.U(7.W), m_mdio.io.o_status.av,
                      0.U(7.W), m_mdio.io.o_status.full,
                      0.U(7.W), m_mdio.io.o_status.idle)
    }
    is (ADDR.MDIO_RX.U) {
      r_rdata := m_mdio.io.b_port.rx.data.get
    }
  }

  switch (io.b_mmap.read.addr) {
    is (ADDR.RX_CONFIG.U) {
      r_rdata := Cat( 0.U(4.W), r_config.rx_filter_fcs, r_config.rx_filter_broad, r_config.rx_filter_mac, r_config.rx_filter_cut,  
                      0.U(8.W),
                      0.U(8.W),
                      0.U(5.W), r_config.rx_raw, r_config.rx_buf, r_config.rx_en)
    }
    is (ADDR.RX_STATUS.U) {
      r_rdata := Cat( 0.U(8.W),
                      0.U(8.W),
                      0.U(4.W), m_rx.io.o_status.flow_av.asUInt,
                      r_status.rx_buf_av, 0.U(2.W), m_rx.io.o_status.err, m_rx.io.o_status.filter, m_rx.io.o_status.cut, m_rx.io.o_status.end, m_rx.io.o_status.idle)
    }
    is (ADDR.RX_FLOW_DEPTH.U) {
      r_rdata := p.nRxFlowDepth.U
    }
    is (ADDR.RX_FLOW_SIZE.U) {
      r_rdata := r_config.rx_flow_size
    }
    is (ADDR.RX_FLOW_DATA.U) {
      val w_rbyte = Wire(Vec(p.nMMapDataByte, UInt(8.W)))

      w_rbyte := 0.U.asTypeOf(w_rbyte)
      for (r <- 0 until p.nMMapDataByte) {
        when (io.b_mmap.read.en(r)) {
          w_rbyte(r) := m_rx.io.b_flow(r).data.get              
        }
      }
      r_rdata := w_rbyte.asTypeOf(r_rdata)
    }
  }
  if (p.nRxBuffer > 0) {
    switch (io.b_mmap.read.addr) {
      is (ADDR.RX_BUF_DEPTH.U) {
        r_rdata := p.nRxBufferDepth.U
      }
      is (ADDR.RX_BUF_WSLCT.U) {
        r_rdata := m_rx.io.o_status.buf_wslct
      }
      is (ADDR.RX_BUF_WCNT.U) {
        r_rdata := m_rx.io.o_status.buf_wcnt
      }
      is (ADDR.RX_BUF_RSLCT.U) {
        r_rdata := r_status.rx_buf_rslct
      }
      is (ADDR.RX_BUF_STATE0.U) {
        r_rdata := w_rx_buf_state
      }
      is (ADDR.RX_BUF_STATE1.U) {
        r_rdata := w_rx_buf_state(63, 31)
      }
    }
    for (rb <- 0 until p.nRxBuffer) {
      when (io.b_mmap.read.addr === (ADDR.RX_BUF_START.U + (rb * 4).U)) {
        r_rdata := r_config.rx_buf_start(rb)
      }
      when (io.b_mmap.read.addr === (ADDR.RX_BUF_SIZE.U + (rb * 4).U)) {
        r_rdata := r_config.rx_buf_size(rb)        
      }
    }
    when ((io.b_mmap.read.addr >= ADDR.RX_BUF_DATA.U) & (io.b_mmap.read.addr < (ADDR.RX_BUF_DATA.U + p.nRxBufferByte.U))) {
      r_rmux := RMUX.RX_BUF
    }
  }

  switch (io.b_mmap.read.addr) {
    is (ADDR.TX_CONFIG.U) {
      r_rdata := Cat( 0.U(8.W),
                      0.U(8.W),
                      0.U(8.W),
                      0.U(5.W), r_config.tx_raw, r_config.tx_buf, r_config.tx_en)
    }
    is (ADDR.TX_STATUS.U) {
      r_rdata := Cat( 0.U(8.W),
                      0.U(8.W),
                      0.U(4.W), m_tx.io.o_status.flow_full.asUInt,
                      r_status.tx_buf_full, 0.U(4.W), m_tx.io.o_status.cut, m_tx.io.o_status.end, m_tx.io.o_status.idle)
    }
    is (ADDR.TX_DPAD.U) {
      r_rdata := r_config.tx_dpad
    }
    is (ADDR.TX_FLOW_DEPTH.U) {
      r_rdata := p.nTxFlowDepth.U
    }
    is (ADDR.TX_FLOW_SIZE.U) {
      r_rdata := r_config.tx_flow_size
    }
  }
  if (p.nTxBuffer > 0) {
    switch (io.b_mmap.read.addr) {
      is (ADDR.TX_BUF_DEPTH.U) {
        r_rdata := p.nTxBufferDepth.U
      }
      is (ADDR.TX_BUF_RSLCT.U) {
        r_rdata := m_tx.io.o_status.buf_rslct
      }
      is (ADDR.TX_BUF_RCNT.U) {
        r_rdata := m_tx.io.o_status.buf_rcnt
      }
      is (ADDR.TX_BUF_WSLCT.U) {
        r_rdata := r_status.tx_buf_wslct
      }
      is (ADDR.TX_BUF_STATE0.U) {
        r_rdata := w_tx_buf_state
      }
      is (ADDR.TX_BUF_STATE1.U) {
        r_rdata := w_tx_buf_state(63, 31)
      }
    }
    for (tb <- 0 until p.nTxBuffer) {
      when (io.b_mmap.read.addr === (ADDR.TX_BUF_START.U + (tb * 4).U)) {
        r_rdata := r_config.tx_buf_start(tb)
      } 
      when (io.b_mmap.read.addr === (ADDR.TX_BUF_SIZE.U + (tb * 4).U)) {
        r_rdata := r_config.tx_buf_size(tb)
      }
    }
    when ((io.b_mmap.read.addr >= ADDR.TX_BUF_DATA.U) & (io.b_mmap.read.addr < (ADDR.TX_BUF_DATA.U + p.nTxBufferByte.U))) {
      r_rmux := RMUX.TX_BUF
    }
  }

  // ------------------------------
  //             WRITE
  // ------------------------------
  switch (io.b_mmap.write.addr) {
    is (ADDR.CONFIG.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_config.en := io.b_mmap.write.data(0)
        w_config.loop := io.b_mmap.write.data(1)
        w_config.format := io.b_mmap.write.data(8 + FORMAT.NBIT - 1, 8)
        w_config.speed := io.b_mmap.write.data(16 + SPEED.NBIT - 1, 16)            
      }        
    }
    is (ADDR.MAC0.U) {
      for (w <- 0 until min(p.nMMapDataByte, 6)) {
        when (io.b_mmap.write.en(w)) {
          w_config.mac(w) := io.b_mmap.write.data(((w + 1) * 8) - 1, w * 8)
        }          
      }      
    }
    is (ADDR.MAC1.U) {
      for (w <- 0 until 2) {
        when (io.b_mmap.write.en(w)) {
          w_config.mac(4 + w) := io.b_mmap.write.data(((w + 1) * 8) - 1, w * 8)
        }          
      }      
    }
    is (ADDR.FCS_INIT.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_config.fcs_init := io.b_mmap.write.data
      }
    }
    is (ADDR.FCS_POLY.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_config.fcs_poly := io.b_mmap.write.data
      }
    }
    is (ADDR.FCS_CMP.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_config.fcs_cmp := io.b_mmap.write.data
      }
    }
    is (ADDR.IPG.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_config.ipg := io.b_mmap.write.data
      }
    }
  }

  switch (io.b_mmap.write.addr) {
    is (ADDR.MDIO_CONFIG.U) {
      when (io.b_mmap.write.en(0)) {
        w_config.mdio_en := io.b_mmap.write.data(0)
      }
    }
  }

  switch (io.b_mmap.write.addr) {
    is (ADDR.RX_CONFIG.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_config.rx_en := io.b_mmap.write.data(0)
        w_config.rx_buf := io.b_mmap.write.data(1)
        w_config.rx_raw := io.b_mmap.write.data(2)
        w_config.rx_filter_cut := io.b_mmap.write.data(24)
        w_config.rx_filter_mac := io.b_mmap.write.data(25)
        w_config.rx_filter_broad := io.b_mmap.write.data(26)
        w_config.rx_filter_fcs := io.b_mmap.write.data(27)
      }
    }
  }
  if (p.nRxBuffer > 0) {
    switch (io.b_mmap.write.addr) {
      is (ADDR.RX_BUF_STATE0.U) {
        when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
          for (rb <- 0 until p.nRxBuffer) {
            w_config.rx_buf_state(rb) := io.b_mmap.write.data(((rb + 1) * 2) - 1, rb * 2)
          }  
        }
        if (p.nMMapDataBit >= 64) {
          for (rb <- 16 until p.nRxBuffer) {
            w_config.rx_buf_state(16 + rb) := io.b_mmap.write.data(((rb + 17) * 2) - 1, (rb + 16) * 2)
          } 
        }
      }
      is (ADDR.RX_BUF_STATE1.U) {
        when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
          for (rb <- 16 until p.nRxBuffer) {
            w_config.rx_buf_state(16 + rb) := io.b_mmap.write.data(((rb + 1) * 2) - 1, rb * 2)
          }  
        }
      }
    }
  }

  switch (io.b_mmap.write.addr) {
    is (ADDR.TX_CONFIG.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_config.tx_en := io.b_mmap.write.data(0)
        w_config.tx_buf := io.b_mmap.write.data(1)
        w_config.tx_raw := io.b_mmap.write.data(2)
      }
    }
    is (ADDR.TX_DPAD.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_config.tx_dpad := io.b_mmap.write.data
      }
    }
    is (ADDR.TX_FLOW_SIZE.U) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        w_config.tx_flow_size := io.b_mmap.write.data
      }
    }
  }
  if (p.nTxBuffer > 0) {
    switch (io.b_mmap.write.addr) {
      is (ADDR.TX_BUF_STATE0.U) {
        when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
          for (tb <- 0 until p.nTxBuffer) {
            w_config.tx_buf_state(tb) := io.b_mmap.write.data(((tb + 1) * 2) - 1, tb * 2)
          }  
        }
        if (p.nMMapDataBit >= 64) {
          for (tb <- 16 until p.nTxBuffer) {
            w_config.tx_buf_state(16 + tb) := io.b_mmap.write.data(((tb + 17) * 2) - 1, (tb + 16) * 2)
          } 
        }
      }
      is (ADDR.TX_BUF_STATE1.U) {
        when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
          for (tb <- 16 until p.nTxBuffer) {
            w_config.tx_buf_state(16 + tb) := io.b_mmap.write.data(((tb + 1) * 2) - 1, tb * 2)
          }  
        }
      }
    }
    for (tb <- 0 until p.nTxBuffer) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
        when (io.b_mmap.write.addr === (ADDR.TX_BUF_START.U + (tb * 4).U)) {
          w_config.tx_buf_start(tb) := io.b_mmap.write.data
        }
        when (io.b_mmap.write.addr === (ADDR.TX_BUF_SIZE.U + (tb * 4).U)) {
          w_config.tx_buf_size(tb) := io.b_mmap.write.data
        }
      }
    }
  }

  // ******************************
  //              MAC
  // ******************************
  io.b_mii.format := r_config.format
  io.b_mii.speed := r_config.speed

  // ******************************
  //              MDIO
  // ******************************
  m_mdio.io.b_port.cmd.valid := io.b_mmap.write.en(0) & io.b_mmap.write.en(1) & (io.b_mmap.write.addr === ADDR.MDIO_CMD.U)
  m_mdio.io.b_port.cmd.exec := 0.U.asTypeOf(m_mdio.io.b_port.cmd.exec)
  m_mdio.io.b_port.cmd.ctrl.get := io.b_mmap.write.data

  m_mdio.io.b_port.tx.valid := io.b_mmap.write.en(0) & io.b_mmap.write.en(1) & (io.b_mmap.write.addr === ADDR.MDIO_TX.U)
  m_mdio.io.b_port.tx.exec := 0.U.asTypeOf(m_mdio.io.b_port.tx.exec)
  m_mdio.io.b_port.tx.data.get := io.b_mmap.write.data

  m_mdio.io.b_port.rx.ready := io.b_mmap.read.en(0) & io.b_mmap.read.en(1) & (io.b_mmap.write.addr === ADDR.MDIO_RX.U)

  m_mdio.io.clk_mdio := io.clk_mdio
  m_mdio.io.rst_mdio := io.rst_mdio  
  io.b_mii.mdio <> m_mdio.io.b_mdio

  // ******************************
  //               RX
  // ******************************
  // ------------------------------
  //             CONFIG
  // ------------------------------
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

  // ------------------------------
  //             STATUS
  // ------------------------------
  w_status.rx_idle := m_rx.io.o_status.idle
  w_status.rx_buf_wslct := m_rx.io.o_status.buf_wslct

  w_status.rx_buf_av := false.B
  w_status.rx_buf_rslct := 0.U
  for (rb <- (p.nRxBuffer - 1) to 0 by -1) {
    when (w_config.rx_buf_state(rb) === RXSTATE.WAIT) {
      w_status.rx_buf_av := true.B
      w_status.rx_buf_rslct := rb.U
    }
  }

  // ------------------------------
  //            CONNECT
  // ------------------------------
  for (r <- 0 until p.nMMapDataByte) {
    m_rx.io.b_flow(r).ready := io.b_mmap.read.en(r) & (io.b_mmap.read.addr === ADDR.RX_FLOW_DATA.U)
  }

  if (p.nRxBuffer > 0) {
    m_rx.io.b_buf.get.en := ((io.b_mmap.read.addr >= ADDR.RX_BUF_DATA.U(p.nMMapAddrBit.W)) & (io.b_mmap.read.addr < (ADDR.RX_BUF_DATA.U(p.nMMapAddrBit.W) + p.nTxBufferByte.U(p.nMMapAddrBit.W))))
    m_rx.io.b_buf.get.wen := 0.U
    m_rx.io.b_buf.get.addr := io.b_mmap.read.addr >> log2Ceil(p.nMMapDataByte).U
    m_rx.io.b_buf.get.wdata := DontCare
  } 

  m_rx.io.clk_rx := io.clk_rx
  m_rx.io.rst_rx := io.rst_rx
  m_rx.io.b_rx <> io.b_mii.rx 
  m_rx.io.i_crs := io.b_mii.crs
  m_rx.io.i_col := io.b_mii.col 

  // ******************************
  //               TX
  // ******************************
  // ------------------------------
  //             CONFIG
  // ------------------------------
  for (tb <- 0 until p.nTxBuffer) {
    when (r_config.en & r_config.tx_en & r_config.tx_buf & (r_config.tx_buf_state(tb) === TXSTATE.WAIT) & (m_tx.io.o_status.buf_rslct === tb.U)) {
      w_config.tx_buf_state(tb) := TXSTATE.FIRE
    }

    when (r_config.en & r_config.tx_en & r_config.tx_buf & (r_config.tx_buf_state(tb) === TXSTATE.FIRE) & (m_tx.io.o_status.buf_rslct === tb.U) & m_tx.io.o_status.end) {
      w_config.tx_buf_state(tb) := TXSTATE.FREE
    }
  }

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

  // ------------------------------
  //             STATUS
  // ------------------------------
  w_status.tx_idle := m_tx.io.o_status.idle
  w_status.tx_buf_rslct := m_tx.io.o_status.buf_rslct

  w_status.tx_buf_full := true.B
  w_status.tx_buf_wslct := 0.U
  for (tb <- (p.nTxBuffer - 1) to 0 by -1) {
    when (w_config.tx_buf_state(tb) === TXSTATE.FREE) {
      w_status.tx_buf_full := false.B
      w_status.tx_buf_wslct := tb.U
    }
  }

  // ------------------------------
  //            CONNECT
  // ------------------------------
  for (w <- 0 until p.nMMapDataByte) {
    m_tx.io.b_flow(w).valid := io.b_mmap.write.en(w) & (io.b_mmap.write.addr === ADDR.TX_FLOW_DATA.U)
    m_tx.io.b_flow(w).exec := 0.U.asTypeOf(m_tx.io.b_flow(w).exec)
    m_tx.io.b_flow(w).data.get := io.b_mmap.write.data((w + 1) * 8 - 1, w * 8)
  }

  if (p.nTxBuffer > 0) {
    m_tx.io.b_buf.get.en := ((io.b_mmap.write.addr >= ADDR.TX_BUF_DATA.U(p.nMMapAddrBit.W)) & (io.b_mmap.write.addr < (ADDR.TX_BUF_DATA.U(p.nMMapAddrBit.W) + p.nTxBufferByte.U(p.nMMapAddrBit.W))))
    m_tx.io.b_buf.get.wen := io.b_mmap.write.en << (io.b_mmap.write.addr(log2Ceil(p.nMMapDataByte) - 1, 0))
    m_tx.io.b_buf.get.addr := io.b_mmap.write.addr >> log2Ceil(p.nMMapDataByte).U
    m_tx.io.b_buf.get.wdata := io.b_mmap.write.data << (io.b_mmap.write.addr(log2Ceil(p.nMMapDataByte) - 1, 0) << 3.U)
  } 

  m_tx.io.clk_tx := io.clk_tx
  m_tx.io.rst_tx := io.rst_tx
  m_tx.io.b_tx <> io.b_mii.tx 

  // ******************************
  //              LOOP
  // ******************************
  m_loop.io.clk_in := io.clk_tx
  m_loop.io.rst_in := io.rst_tx
  
  m_loop.io.b_in.valid := r_config.loop & m_tx.io.b_tx.valid
  m_loop.io.b_in.exec := 0.U.asTypeOf(m_loop.io.b_in.exec)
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
    new EthMac(EthMacConfig.Default),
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