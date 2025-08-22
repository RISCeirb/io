/*
 * File: rx.scala                                                              *
 * Created Date: 2023-06-29 09:18:42 am                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-21 12:15:03 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._
import herd.common.mem.ram._
import herd.common.mem.milk.{SIZE}
import herd.common.util.{Counter}


class EthMacRxIntf (p: EthMacParams) extends Module {  
  require((p.hasMii || p.hasRmii || p.hasRgmii), "At least one valid Ethernet MAC/PHY format must be specified.")
  
  val io = IO(new Bundle {
    val i_config = Input(new EthMacRxConfigBus(p))

//    val clk_rx = Input(Clock())
//    val rst_rx = Input(Bool())
    val b_rx = new EthMiiRxIO()
    val i_col = Input(Bool())
    val i_crs = Input(Bool())

    val b_frame = new GenRVIO(p.pGen, new EthMaxRxFrameBus(), UInt(8.W))

    val o_dbg_intf = Output(new EthMacRxIntfDebug())
  })  

  val m_dcnt = Module(new Counter(3))
  val m_ecnt = Module(new Counter(8))
  val m_fifo = Module(new GenFifo(p.pGen, new EthMaxRxFrameBus(), UInt(8.W), 4, 2, 1, 1, false))
//  val m_afifo = Module(new GenAFifo(p.pGen, new EthMaxRxFrameBus(), UInt(8.W), 8, 2))

  val r_config = Reg(new EthMacRxConfigBus(p))
  val r_rx_frame = RegInit(0.B)
  val r_rx_valid = RegInit(0.B)
  val r_rx_err = Reg(Bool())
  val r_rx_data = Reg(UInt(8.W))
  val r_end = RegInit(false.B)
  val r_ipg = RegInit(true.B)

  val w_valid = Wire(Bool())
  val w_ipg = Wire(Bool())
  val w_rx_limit = Wire(UInt(4.W))
  val w_rx_shift = Wire(UInt(4.W))

  // ******************************
  //             INPUT
  // ******************************
  // ------------------------------
  //             CONFIG
  // ------------------------------
  when (~io.b_rx.valid) {
    r_config := io.i_config
  }

  // ------------------------------
  //             FORMAT
  // ------------------------------
  val w_use_mii = Wire(Bool())
  val w_use_rmii = Wire(Bool())
  val w_use_rgmii = Wire(Bool())

  w_use_mii := p.hasMii.B & (r_config.format === FORMAT.MII)
  w_use_rmii := p.hasRmii.B & (r_config.format === FORMAT.RMII)
  w_use_rgmii := p.hasRgmii.B & (r_config.format === FORMAT.RGMII)

  when (w_use_mii) {
    w_rx_limit := 2.U
    w_rx_shift := 4.U
  }.elsewhen(w_use_rmii) {
    w_rx_limit := 4.U
    w_rx_shift := 2.U
  }.elsewhen(w_use_rgmii) {
    w_rx_limit := 1.U
    w_rx_shift := 8.U
  }.otherwise {
    if (p.hasMii) {
      w_rx_limit := 2.U
      w_rx_shift := 4.U
    } else if (p.hasRmii) {
      w_rx_limit := 4.U
      w_rx_shift := 2.U
    } else if (p.hasRgmii) {
      w_rx_limit := 1.U
      w_rx_shift := 8.U
    } else {
      w_rx_limit := 2.U
      w_rx_shift := 4.U      
    }
  }

  // ------------------------------
  //              RX
  // ------------------------------  
  w_valid := io.b_rx.valid & (r_rx_frame | (io.b_rx.data(1, 0) === 1.U))

  m_dcnt.io.i_limit := Mux(~io.b_rx.valid, r_config.ipg, w_rx_limit)
  m_dcnt.io.i_init := ~r_config.en
  m_dcnt.io.i_en := r_config.en & w_valid

  m_ecnt.io.i_limit := io.i_config.ipg
  m_ecnt.io.i_init := ~r_config.en | r_ipg | io.b_rx.valid
  m_ecnt.io.i_en := ~io.b_rx.valid
  
  w_ipg := ~r_ipg & m_ecnt.io.o_flag & ~io.b_rx.valid

  r_rx_frame := r_config.en & w_valid & (r_ipg | r_rx_frame)
  r_rx_valid := r_config.en & m_dcnt.io.o_flag & w_valid
  r_rx_err := Mux((m_dcnt.io.o_val === 0.U), io.b_rx.err, (r_rx_err | io.b_rx.err))

  when (w_rx_shift === 8.U) {
    r_rx_data := io.b_rx.data
  }.otherwise {
    for (s <- 1 until 8) {
      when (s.U === w_rx_shift) {
        r_rx_data := Cat(io.b_rx.data, r_rx_data(7, s))
      }
    } 
  }

  r_end := r_rx_frame & ~w_valid
  r_ipg := (r_ipg & ~w_valid) | w_ipg

  // ------------------------------
  //              FIFO             
  // ------------------------------
  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      m_fifo.io.b_hw.get(h).init("Input")
    }
  }
  if (p.usePRnd) m_fifo.io.i_prnd.get := 0.U
  m_fifo.io.i_flush := 0.U.asTypeOf(m_fifo.io.i_flush)

  m_fifo.io.b_in(0).valid := r_rx_valid | w_ipg | r_end
  m_fifo.io.b_in(0).exec := 0.U.asTypeOf(m_fifo.io.b_in(0).exec)
  m_fifo.io.b_in(0).ctrl.get.err := r_rx_err
  m_fifo.io.b_in(0).ctrl.get.end := r_end
  m_fifo.io.b_in(0).ctrl.get.ipg := w_ipg
  m_fifo.io.b_in(0).data.get := r_rx_data  

  // ******************************
  //            OUTPUT
  // ******************************
  io.b_frame <> m_fifo.io.b_out(0)

  // ******************************
  //           SIMULATION
  // ******************************
  io.o_dbg_intf.en := r_config.en
  io.o_dbg_intf.cnt := m_dcnt.io.o_val
  io.o_dbg_intf.format := Cat(w_use_rgmii, w_use_rmii, w_use_mii)
  io.o_dbg_intf.valid := r_rx_valid | w_ipg | r_end
  io.o_dbg_intf.data := r_rx_data

  if (p.isSim) {
    dontTouch(w_use_mii)
    dontTouch(w_use_rmii)
    dontTouch(w_use_rgmii)
    dontTouch(w_rx_limit)
    dontTouch(w_rx_shift)
  }
}

class EthMacRxCtrl (p: EthMacParams) extends Module {
  import herd.io.periph.eth.EthMacRxFSM._
  
  val io = IO(new Bundle {
    val o_status = Output(new EthMacRxStatusBus(p))
    val i_config = Input(new EthMacRxConfigBus(p))

    val b_frame = Flipped(new GenRVIO(p.pGen, new EthMaxRxFrameBus(), UInt(8.W)))

    val b_flow = new GenRVIO(p.pGen, UInt(0.W), UInt(8.W))
    val b_buf = if (p.nRxBuffer > 0) Some(Flipped(new BufferIO(log2Ceil(p.nRxBufferData), p.nDataByte))) else None

    val o_dbg_ctrl = Output(new EthMacRxCtrlDebug())
  })  

  val m_fcs = Module(new EthCrc32(8))
  val m_bcnt = Module(new Counter(16))

  val r_fsm = RegInit(s0IDLE)
  val r_config = Reg(new EthMacRxConfigBus(p))
  val r_wslct = RegInit(0.U(log2Ceil(p.nRxBuffer + 1).W))
  val r_wcnt = Reg(UInt(log2Ceil(p.nRxBufferByte + 1).W))
  val r_wstart = Reg(UInt(log2Ceil(p.nRxBufferByte).W))
  val r_waddr = RegInit(0.U(log2Ceil(p.nRxBufferByte).W))
  val r_end = RegInit(false.B)
  val r_cut = RegInit(false.B)
  val r_filter = RegInit(false.B)
  val r_err = RegInit(false.B)
  val r_mac = Reg(Bool())
  val r_broad = Reg(Bool())

  val w_full = Wire(Bool())
  val w_fcs = Wire(UInt(32.W))
  val w_frame_valid = Wire(Bool())
  val w_buf_ready = Wire(Bool())
  val w_buf_valid = Wire(Bool())
  val w_buf_full = Wire(Bool())
  val w_buf_free = Wire(Bool())

  // ******************************
  //          BUFFER STATE
  // ****************************** 
  w_buf_free := (io.i_config.buf_state(r_wslct(log2Ceil(p.nRxBuffer) - 1, 0)) === RXSTATE.FREE)
  w_buf_full := (r_wcnt >= p.nRxBufferByte.U)
  for (rb <- 0 until p.nRxBuffer) {
    when ((rb.U =/= r_wslct) & (r_waddr === io.i_config.buf_start(rb)) & (io.i_config.buf_state(rb) =/= RXSTATE.FREE)) {
      when (io.i_config.buf_state(rb) =/= RXSTATE.FREE) {
        w_buf_full := true.B
      }
    }
  }

  // ******************************
  //              FSM
  // ******************************
  // ------------------------------
  //            DEFAULT
  // ------------------------------
  r_fsm := s0IDLE

  m_bcnt.io.i_limit := 0.U
  m_bcnt.io.i_init := true.B
  m_bcnt.io.i_en := false.B

  io.o_status := DontCare
  io.o_status.idle := (r_fsm === s0IDLE)
  io.o_status.cut := r_cut
  io.o_status.err := r_err
  io.o_status.filter := r_filter
  io.o_status.end := r_end
  io.o_status.buf_wslct := r_wslct
  io.o_status.buf_wstart := r_wstart
  io.o_status.buf_wcnt := r_wcnt

  io.b_frame.ready := (r_fsm =/= s0IDLE) & ((~r_config.buf & io.b_flow.ready) | (r_config.buf & ~w_buf_full)) | (r_fsm === s5IPG)
  w_frame_valid := io.b_frame.valid & ~io.b_frame.ctrl.get.ipg & ~io.b_frame.ctrl.get.end

  io.b_flow := DontCare
  io.b_flow.valid := ((r_fsm === s2DST) | (r_fsm === s3BYTE) | (r_fsm === s4RAW)) & ~r_config.buf & w_frame_valid
  io.b_flow.exec := 0.U.asTypeOf(io.b_flow.exec)
  io.b_flow.data.get := io.b_frame.data.get

  if (p.nRxBuffer > 0) {
    w_buf_valid := ((r_fsm === s2DST) | (r_fsm === s3BYTE) | (r_fsm === s4RAW)) & r_config.buf & w_frame_valid & ~w_buf_full
    w_buf_ready := true.B

    io.b_buf.get.en := w_buf_valid 
    io.b_buf.get.wen := SIZE.toMask(p.nDataByte, SIZE.B1.U) << r_waddr(log2Ceil(p.nDataByte) - 1, 0)
    io.b_buf.get.addr := (r_waddr >> log2Ceil(p.nDataByte).U)
    io.b_buf.get.wdata := io.b_frame.data.get << (r_waddr(log2Ceil(p.nDataByte) - 1, 0) << 3.U)
  } else {
    w_buf_valid := false.B
    w_buf_ready := false.B
  }

  w_full := (~r_config.buf & ~io.b_flow.ready) | (r_config.buf & w_buf_full)
    
  switch (r_fsm) {
    // ------------------------------
    //             INIT
    // ------------------------------
    is (s0IDLE) {
      r_end := false.B
      r_cut := false.B
      r_filter := false.B
      r_err := false.B
      r_mac := true.B
      r_broad := true.B
      r_wstart := r_waddr
      r_wcnt := 0.U
      
      when (io.i_config.en & io.b_frame.valid) {
        r_config := io.i_config

        when (~w_full & w_frame_valid) {
          when (~io.i_config.raw) { 
            r_fsm := s1PRE
          }.otherwise {   
            r_fsm := s4RAW    
          }
        }.otherwise {
          r_fsm := s5IPG
        }
      }
    }

    // ------------------------------
    //           PREAMBLE
    // ------------------------------
    is (s1PRE) {
      r_fsm := s1PRE

      when (io.b_frame.valid) {
        when (io.b_frame.ctrl.get.ipg | io.b_frame.ctrl.get.end) {
          r_fsm := Mux(io.b_frame.ctrl.get.ipg, s0IDLE, s5IPG)
          r_end := true.B
          r_cut := true.B
          r_waddr := r_wstart
        }.otherwise {
          r_fsm := s5IPG
          r_err := true.B

          switch (io.b_frame.data.get) {
            is ("h55".U) {
              r_fsm := s1PRE
              r_cut := false.B
              r_err := false.B
            }
            is ("hd5".U) {
              r_fsm := s2DST
              r_cut := false.B
              r_err := false.B
            }
          }
        }
      }         
    }

    // ------------------------------
    //        MAC DESTINATION
    // ------------------------------
    is (s2DST) {
      r_fsm := s2DST

      m_bcnt.io.i_limit := 6.U
      m_bcnt.io.i_init := false.B
      m_bcnt.io.i_en := false.B

      when (io.b_frame.valid) {
        when (io.b_frame.ctrl.get.ipg | io.b_frame.ctrl.get.end) {
          r_fsm := Mux(io.b_frame.ctrl.get.ipg, s0IDLE, s5IPG)
          r_end := true.B
          r_cut := true.B
          when (r_config.filter_cut) {
            r_filter := true.B
            r_waddr := r_wstart
          }.otherwise {
            when (r_wslct === (p.nRxBuffer - 1).U) {
              r_wslct := 0.U
            }.otherwise {
              r_wslct := r_wslct + 1.U
            }
          }
        }.otherwise {
          when (~w_full) {
            m_bcnt.io.i_en := true.B
            if (p.nRxBuffer > 0) {
              when (r_config.buf) {
                r_waddr := r_waddr + 1.U
                r_wcnt := r_wcnt + 1.U              
              }
            }  

            r_mac := r_mac & (io.b_frame.data.get === r_config.mac((5.U - m_bcnt.io.o_val)(2, 0)))
            r_broad := r_broad & (io.b_frame.data.get === "hff".U)

            when(m_bcnt.io.o_flag) {
              when (r_config.filter_mac & (~r_mac | (io.b_frame.data.get =/= r_config.mac((5.U - m_bcnt.io.o_val)(2, 0)))) & (~r_broad | (io.b_frame.data.get =/= "hff".U))) {
                r_fsm := s5IPG
                r_filter := true.B
                r_waddr := r_wstart
              }.elsewhen (r_config.filter_broad & (~r_mac | (io.b_frame.data.get =/= r_config.mac((5.U - m_bcnt.io.o_val)(2, 0))))) {
                r_fsm := s5IPG
                r_filter := true.B
                r_waddr := r_wstart
              }.otherwise {
                r_fsm := s3BYTE
              }
            }
          }.otherwise {
            r_fsm := s5IPG
            r_end := true.B
            r_cut := true.B
            when (r_config.filter_cut) {
              r_waddr := r_wstart
            }
          }
        }
      }     
    }

    // ------------------------------
    //         BYTE RECEPTION
    // ------------------------------
    is (s3BYTE) {
      r_fsm := s3BYTE

      m_bcnt.io.i_limit := 0.U
      m_bcnt.io.i_init := false.B
      m_bcnt.io.i_en := false.B

      when (io.b_frame.valid) {
        when (io.b_frame.ctrl.get.ipg | (io.b_frame.ctrl.get.end & (r_wcnt < 64.U))) {
          r_fsm := Mux(io.b_frame.ctrl.get.ipg, s0IDLE, s5IPG)
          r_end := true.B
          r_cut := true.B
          when (r_config.filter_cut) {
            r_filter := true.B
            r_waddr := r_wstart
          }
        }.otherwise {
          when (io.b_frame.ctrl.get.end) {
            r_fsm := s5IPG
            r_end := true.B
            when (r_config.filter_fcs & (w_fcs =/= r_config.fcs_cmp)) {
              r_err := true.B
              r_filter := true.B
              r_waddr := r_wstart
            }.otherwise {
              when (r_wslct === (p.nRxBuffer - 1).U) {
                r_wslct := 0.U
              }.otherwise {
                r_wslct := r_wslct + 1.U
              }
            }
          }.otherwise {
            when (~w_full) {
              m_bcnt.io.i_en := true.B
              if (p.nRxBuffer > 0) {
                when (r_config.buf) {
                  r_waddr := r_waddr + 1.U
                  r_wcnt := r_wcnt + 1.U              
                }
              } 
            }.otherwise {
              r_fsm := s5IPG
              r_end := true.B
              r_cut := true.B
              when (r_config.filter_cut) {
                r_waddr := r_wstart
              }
            }             
          }
        }
      } 
    }

    // ------------------------------
    //              RAW
    // ------------------------------
    is (s4RAW) {
      r_fsm := s4RAW

      m_bcnt.io.i_limit := 0.U
      m_bcnt.io.i_init := false.B
      m_bcnt.io.i_en := false.B

      when (io.b_frame.valid) {
        when (io.b_frame.ctrl.get.ipg) {
          r_fsm := Mux(io.b_frame.ctrl.get.ipg, s0IDLE, s5IPG)
          r_end := true.B
          r_cut := true.B
          when (r_wslct === (p.nRxBuffer - 1).U) {
            r_wslct := 0.U
          }.otherwise {
            r_wslct := r_wslct + 1.U
          }          
        }.otherwise {
          when (~w_full) {            
            m_bcnt.io.i_en := true.B
            if (p.nRxBuffer > 0) {
              when (r_config.buf) {
                r_waddr := r_waddr + 1.U
                r_wcnt := r_wcnt + 1.U              
              }
            }  

            when (io.b_frame.ctrl.get.end) {
              r_fsm := s5IPG
              r_end := true.B
              when (r_wslct === (p.nRxBuffer - 1).U) {
                r_wslct := 0.U
              }.otherwise {
                r_wslct := r_wslct + 1.U
              } 
            }
          }.otherwise {
            r_fsm := s5IPG
            r_end := true.B
            r_cut := true.B
            when (r_config.filter_cut) {
              r_waddr := r_wstart
            }           
          } 
        }
      }    
    }

    // ------------------------------
    //     INTERPACKET GAP (IPG)
    // ------------------------------
    is (s5IPG) {
      r_fsm := s5IPG

      when (io.b_frame.valid & io.b_frame.ctrl.get.ipg) {
        r_fsm := s0IDLE
        r_end := false.B
        r_cut := false.B
        r_filter := false.B
        r_err := false.B
        r_mac := true.B
        r_broad := true.B
        r_wstart := r_waddr
        r_wcnt := 0.U
      }
    }
  }

  // ******************************
  //              FCS
  // ******************************
  m_fcs.io.i_init := r_config.fcs_init
  m_fcs.io.i_poly := r_config.fcs_poly

  m_fcs.io.i_en := w_frame_valid & ((~r_config.buf & io.b_flow.ready) | (r_config.buf & ~w_buf_full))
  m_fcs.io.i_first := (m_bcnt.io.o_val === 0.U) & (r_fsm === s2DST)  
  m_fcs.io.i_bits := io.b_frame.data.get

  w_fcs := m_fcs.io.o_crc
  
  // ******************************
  //           SIMULATION
  // ******************************
  io.o_dbg_ctrl.fsm := r_fsm.asUInt
  io.o_dbg_ctrl.ready := (r_fsm =/= s0IDLE) & ((~r_config.buf & io.b_flow.ready) | (r_config.buf & ~w_buf_full)) | (r_fsm === s5IPG)
  io.o_dbg_ctrl.valid := io.b_frame.valid
  io.o_dbg_ctrl.ipg := io.b_frame.ctrl.get.ipg
  io.o_dbg_ctrl.end := io.b_frame.ctrl.get.end
  io.o_dbg_ctrl.data := io.b_frame.data.get
  io.o_dbg_ctrl.full := w_full
  io.o_dbg_ctrl.wslct := r_wslct
  io.o_dbg_ctrl.wcnt := r_wcnt
  io.o_dbg_ctrl.wstart := r_wstart

  if (p.isSim) {
    dontTouch(w_buf_free)
    dontTouch(w_buf_full)
  }  
}

class EthMacRx (p: EthMacParams) extends Module {
  val io = IO(new Bundle {
    val i_config = Input(new EthMacRxConfigBus(p))
    val o_status = Output(new EthMacRxStatusBus(p))

    val clk_rx = Input(Clock())
    val rst_rx = Input(Bool())
    val b_rx = new EthMiiRxIO()
    val i_col = Input(Bool())
    val i_crs = Input(Bool())

    val b_flow = Vec(p.nDataByte, new GenRVIO(p.pGen, UInt(0.W), UInt(8.W)))
    val b_buf = if (p.nRxBuffer > 0) Some(new BufferIO(log2Ceil(p.nRxBufferData), p.nDataByte)) else None

    val o_dbg_ctrl = Output(new EthMacRxCtrlDebug())
    val o_dbg_intf = Output(new EthMacRxIntfDebug())
  })  

  val m_status = Module(new GenSyncFF(p.pGen, new EthMacRxStatusBus(p), UInt(0.W), 2))
  val m_config = Module(new GenSyncFF(p.pGen, new EthMacRxConfigBus(p), UInt(0.W), 2))
  val m_intf = withClockAndReset(io.clk_rx, io.rst_rx) {Module(new EthMacRxIntf(p))}
  val m_ctrl = withClockAndReset(io.clk_rx, io.rst_rx) {Module(new EthMacRxCtrl(p))}
  val m_flow_in = withClockAndReset(io.clk_rx, io.rst_rx) {Module(new GenFifo(p.pGen, UInt(0.W), UInt(8.W), 4, (p.nDataByte * 2), 1, 1, false))}
  val m_flow = Module(new GenAFifo(p.pGen, UInt(0.W), UInt(8.W), (p.nDataByte * 2), 2))
  val m_flow_out = Module(new GenFifo(p.pGen, UInt(0.W), UInt(8.W), 4, p.nRxFlowDepth, 1, p.nDataByte, false))
  val m_buf = if (p.nRxBuffer > 0) Some(Module(new Byte2ClkRam("", p.nRxBufferData, p.nDataByte))) else None

  // ******************************
  //             STATUS
  // ****************************** 
  m_status.io.clk_in := io.clk_rx
  m_status.io.rst_in := io.rst_rx

  m_status.io.b_in.exec := 0.U.asTypeOf(m_status.io.b_in.exec)
  m_status.io.b_in.ctrl.get := m_ctrl.io.o_status

  m_status.io.clk_out := clock
  m_status.io.rst_out := reset.asBool
  io.o_status := m_status.io.b_out.ctrl.get
  io.o_status.flow_depth := p.nRxFlowDepth.U
  for (db <- 0 until 4) {
    if ((pow(2, db).toInt) <= p.nDataByte) {
      io.o_status.flow_av(db) := m_flow_out.io.b_out(pow(2, db).toInt - 1).ready
    } else {
      io.o_status.flow_av(db) := true.B
    }
  }
  io.o_status.buf_depth := p.nRxBufferDepth.U
  
  // ******************************
  //             CONFIG
  // ****************************** 
  m_config.io.clk_in := clock
  m_config.io.rst_in := reset.asBool

  m_config.io.b_in.exec := 0.U.asTypeOf(m_config.io.b_in.exec)
  m_config.io.b_in.ctrl.get := io.i_config

  m_config.io.clk_out := io.clk_rx
  m_config.io.rst_out := io.rst_rx

  // ******************************
  //             FRAME
  // ****************************** 
  m_intf.io.i_config := m_config.io.b_out.ctrl.get
  m_intf.io.b_rx <> io.b_rx
  m_intf.io.i_col := io.i_col
  m_intf.io.i_crs := io.i_crs

  m_ctrl.io.i_config := m_config.io.b_out.ctrl.get
  m_ctrl.io.b_frame <> m_intf.io.b_frame

  // ******************************
  //              FLOW
  // ****************************** 
  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      m_flow_in.io.b_hw.get(h).init("Input")
    }
  }
  if (p.usePRnd) m_flow_in.io.i_prnd.get := 0.U
  m_flow_in.io.i_flush := 0.U.asTypeOf(m_flow_in.io.i_flush)

  if (p.useHw) {
    for (h <- 0 until p.nHart) {
      m_flow_out.io.b_hw.get(h).init("Input")
    }
  }
  if (p.usePRnd) m_flow_out.io.i_prnd.get := 0.U
  m_flow_out.io.i_flush := 0.U.asTypeOf(m_flow_out.io.i_flush)

  m_flow_in.io.b_in(0) <> m_ctrl.io.b_flow

  m_flow.io.clk_in := clock
  m_flow.io.rst_in := reset.asBool
  m_flow.io.b_in <> m_flow_in.io.b_out(0)

  m_flow.io.clk_out := io.clk_rx
  m_flow.io.rst_out := io.rst_rx
  m_flow_out.io.b_in(0) <> m_flow.io.b_out  

  io.b_flow <> m_flow_out.io.b_out

  // ******************************
  //             BUFFER
  // ******************************
  if (p.nTxBuffer > 0) {
    m_buf.get.io.b_port(0).clk := io.clk_rx
    m_buf.get.io.b_port(0).rst := io.rst_rx
    m_buf.get.io.b_port(0).en := m_ctrl.io.b_buf.get.en
    m_buf.get.io.b_port(0).wen := m_ctrl.io.b_buf.get.wen
    m_buf.get.io.b_port(0).addr := m_ctrl.io.b_buf.get.addr
    m_buf.get.io.b_port(0).wdata := m_ctrl.io.b_buf.get.wdata
    m_ctrl.io.b_buf.get.rdata := DontCare

    m_buf.get.io.b_port(1).clk := clock
    m_buf.get.io.b_port(1).rst := reset.asBool
    m_buf.get.io.b_port(1).en := io.b_buf.get.en
    m_buf.get.io.b_port(1).wen := io.b_buf.get.wen
    m_buf.get.io.b_port(1).addr := io.b_buf.get.addr
    m_buf.get.io.b_port(1).wdata := io.b_buf.get.wdata
    io.b_buf.get.rdata := m_buf.get.io.b_port(1).rdata
  }
  
  // ******************************
  //           SIMULATION
  // ******************************
  io.o_dbg_intf := m_intf.io.o_dbg_intf
  io.o_dbg_ctrl := m_ctrl.io.o_dbg_ctrl
}

object EthMacRxIntf extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new EthMacRxIntf(EthMacConfig.Default),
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

object EthMacRxCtrl extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new EthMacRxCtrl(EthMacConfig.Default),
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

object EthMacRx extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new EthMacRx(EthMacConfig.Default),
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