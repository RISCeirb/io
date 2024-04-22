/*
 * File: rx.scala                                                              *
 * Created Date: 2023-06-29 09:18:42 am                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-04-22 10:46:22 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.eth

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._
import herd.common.tools.{Counter}


class EthMacRxIntf (p: EthMacParams) extends Module {  
  require((p.hasMii || p.hasRmii), "At least one valid Ethernet MAC/PHY format must be specified.")
  
  val io = IO(new Bundle {
    val i_config = Input(new EthMacRxConfigBus(p))

//    val clk_rx = Input(Clock())
//    val rst_rx = Input(Bool())
    val b_rx = new EthMiiRxIO()
    val i_col = Input(Bool())
    val i_crs = Input(Bool())

    val b_frame = new GenRVIO(p, new EthMaxRxFrameBus(), UInt(8.W))
  })  

  val m_dcnt = Module(new Counter(3))
  val m_ecnt = Module(new Counter(8))
  val m_fifo = Module(new GenFifo(p, new EthMaxRxFrameBus(), UInt(8.W), 4, 2, 1, 1, false))
//  val m_afifo = Module(new GenAFifo(p, new EthMaxRxFrameBus(), UInt(8.W), 8, 2))

  val r_config = Reg(new EthMacTxConfigBus(p))
  val r_rx_pend = RegInit(0.B)
  val r_rx_valid = RegInit(0.B)
  val r_rx_err = Reg(Bool())
  val r_rx_data = Reg(UInt(8.W))
  val r_ipg = RegInit(true.B)

  val w_ipg = Wire(Bool())
  val w_rx_valid = Wire(Bool())
  val w_rx_limit = Wire(UInt(3.W))
  val w_rx_shift = Wire(UInt(3.W))

  // ******************************
  //             INPUT
  // ******************************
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
  // Pending & valid
  when (w_use_mii) {
    w_rx_valid := io.b_rx.valid
    r_rx_pend := false.B
  }.elsewhen(w_use_rmii) {
    w_rx_valid := io.i_crs & (r_rx_pend | io.b_rx.data(1, 0).asUInt.orR)
    r_rx_pend := w_rx_valid
  }.elsewhen(w_use_rgmii) {
    w_rx_valid := io.b_rx.valid
    r_rx_pend := w_rx_valid
  }.otherwise {
    w_rx_valid := false.B
    r_rx_pend := false.B
  }

  // Data
  m_dcnt.io.i_limit := w_rx_limit
  m_dcnt.io.i_init := false.B
  m_dcnt.io.i_en := io.i_config.en & w_rx_valid

  m_ecnt.io.i_limit := io.i_config.ipg
  m_ecnt.io.i_init := r_ipg | w_rx_valid
  m_ecnt.io.i_en := ~w_rx_valid

  w_ipg := ~r_ipg & m_ecnt.io.o_flag & ~w_rx_valid

  r_rx_valid := m_dcnt.io.o_flag & w_rx_valid
  r_rx_err := Mux((m_dcnt.io.o_val === 0.U), io.b_rx.err, (r_rx_err | io.b_rx.err))
  for (s <- 1 until 8) {
    when (s.U === w_rx_shift) {
      r_rx_data := Cat(io.b_rx.data, r_rx_data(7, 8 - s))
    }
  } 

  r_ipg := (r_ipg & ~w_rx_valid) | w_ipg

  // ------------------------------
  //           ASYNC FIFO
  // ------------------------------
  m_fifo.io.b_in(0).valid := r_rx_valid | w_ipg
  m_fifo.io.b_in(0).hart := 0.U
  m_fifo.io.b_in(0).ctrl.get.err := r_rx_err
  m_fifo.io.b_in(0).ctrl.get.ipg := w_ipg
  m_fifo.io.b_in(0).data.get := r_rx_data  

  // ******************************
  //            OUTPUT
  // ******************************
  io.b_frame <> m_fifo.io.b_out(0)

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    dontTouch(w_use_mii)
    dontTouch(w_use_rmii)
    dontTouch(w_use_rgmii)
  }
}
/*
class EthMacRxCtrl (p: EthMacParams) extends Module {
  import herd.old.eth.EthMacRxFSM._
  
  val io = IO(new Bundle {
    val i_config = Input(new EthMacRxCtrlConfigBus())

    val b_frame = Flipped(new GenRVIO(p, new EthMaxRxFrameBus(), UInt(8.W)))

    val o_idle = Output(Bool())
    val o_end = Output(Bool())
    val o_cut = Output(Bool())
    val o_err = Output(Bool())

    val b_port = new GenRVIO(p, UInt(0.W), UInt(8.W))
  })  

  val m_fcs = Module(new EthCrc32(8))
  val m_bcnt = Module(new Counter(16))

  val r_fsm = RegInit(s0IDLE)
  val r_config = Reg(new EthMacRxCtrlConfigBus())
  val r_end = RegInit(false.B)
  val r_cut = RegInit(false.B)
  val r_err = RegInit(false.B)
  val r_broad = Reg(Bool())

  val w_fcs = Wire(UInt(32.W))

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

  io.o_idle := (r_fsm === s0IDLE)
  io.o_end := r_end
  io.o_cut := r_cut
  io.o_err := r_err
  io.b_port := DontCare
  io.b_port.valid := false.B
  io.b_port.hart := 0.U
  m_fcs.io.i_bits := DontCare
  
  io.b_frame.ready := io.b_port.ready & (r_fsm =/= s0IDLE)  

  switch (r_fsm) {
    // ------------------------------
    //             INIT
    // ------------------------------
    is (s0IDLE) {
      when (io.i_config.en & io.b_frame.valid) {
        r_end := false.B
        r_cut := false.B
        r_err := false.B
        when (~io.i_config.raw) { 
          r_fsm := s1PRE
          r_config := io.i_config
          for (m <- 0 until 6) {
            r_config.mac(m) := io.i_config.mac(6 - 1 - m)
          }
        }.otherwise {   
          r_fsm := s5RAW
          r_config := io.i_config       
        }
      }
    }

    // ------------------------------
    //           PREAMBLE
    // ------------------------------
    is (s1PRE) {
      r_fsm := s1PRE

      when (io.b_frame.valid & io.b_port.ready) {
        r_fsm := s4IPG
        r_cut := true.B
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

    // ------------------------------
    //        MAC DESTINATION
    // ------------------------------
    is (s2DST) {
      r_fsm := s2DST

      m_bcnt.io.i_limit := 6.U
      m_bcnt.io.i_init := false.B
      m_fcs.io.i_bits := io.b_frame.data.get
      io.b_port.valid := io.b_frame.valid & ~io.b_frame.ctrl.get.end
      io.b_port.data.get := io.b_frame.data.get      

      when (io.b_frame.valid & io.b_port.ready) {
        m_bcnt.io.i_en := true.B  

        when (io.b_frame.ctrl.get.end) {
          r_fsm := s4IPG
          r_cut := true.B
          r_err := true.B
        }.elsewhen (m_bcnt.io.o_val === 0.U) {
          r_broad := (io.b_frame.data.get === "hff".U)

          when ((io.b_frame.data.get =/= "hff".U) & (io.b_frame.data.get =/= r_config.mac(0))) {
            r_fsm := s4IPG
            r_cut := true.B
            r_err := true.B
          }
        }.otherwise {
          when (r_broad & (io.b_frame.data.get =/= "hff".U)) {
            r_fsm := s4IPG
            r_cut := true.B
            r_err := true.B
          }.elsewhen(~r_broad & (io.b_frame.data.get =/= r_config.mac(m_bcnt.io.o_val))) {
            r_fsm := s4IPG
            r_cut := true.B
            r_err := true.B
          }.elsewhen(m_bcnt.io.o_flag) {
            r_fsm := s3BYTE
          }
        }
      }      
    }

    // ------------------------------
    //         BYTE RECEPTION
    // ------------------------------
    is (s3BYTE) {
      r_fsm := s3BYTE

      m_bcnt.io.i_limit := 6.U
      m_bcnt.io.i_init := false.B
      m_fcs.io.i_bits := io.b_frame.data.get
      io.b_port.valid := io.b_frame.valid & ~io.b_frame.ctrl.get.end
      io.b_port.data.get := io.b_frame.data.get   

      when (io.b_frame.valid & io.b_port.ready) {
        m_bcnt.io.i_en := true.B  

        when (io.b_frame.ctrl.get.end) {
          r_fsm := s0IDLE
          r_end := true.B
          r_err := (w_fcs =/= r_config.fcs_cmp)
        }.elsewhen (m_bcnt.io.o_flag) {
          r_fsm := s3BYTE
        } 
      }
    }

    // ------------------------------
    //     INTERPACKET GAP (IPG)
    // ------------------------------
    is (s4IPG) {
      r_fsm := s4IPG

      when (io.b_frame.valid & io.b_frame.ctrl.get.end) {
        r_fsm := s0IDLE
      }
    }

    // ------------------------------
    //              RAW
    // ------------------------------
    is (s5RAW) {
      r_fsm := s5RAW

      io.b_port.valid := io.b_frame.valid & ~io.b_frame.ctrl.get.end
      io.b_port.data.get := io.b_frame.data.get

      when (io.b_frame.valid & io.b_frame.ctrl.get.end) {
        r_fsm := s0IDLE
      }      
    }
  }

  // ******************************
  //              FCS
  // ******************************
  m_fcs.io.i_init := r_config.fcs_init
  m_fcs.io.i_poly := r_config.fcs_poly

  m_fcs.io.i_en := io.b_frame.valid & ~io.b_frame.ctrl.get.end & io.b_port.ready
  m_fcs.io.i_first := (m_bcnt.io.o_val === 0.U) & (r_fsm === s2DST)  

  w_fcs := m_fcs.io.o_crc
}

class EthMacRx (p: EthMacParams) extends Module {
  val io = IO(new Bundle {
    val i_config = Input(new EthMacRxConfigBus())
    val o_status = Output(new EthMacRxStatusBus())

    val clk_rx = Input(Clock())
    val rst_rx = Input(Bool())
    val b_rx = new EthMiiRxIO()
    val i_col = Input(Bool())
    val i_crs = Input(Bool())

    val b_port = Vec(p.nDataByte, new GenRVIO(p, UInt(0.W), UInt(8.W)))
  })  

  val m_config = Module(new GenAFifo(p, new EthMacRxIntfConfigBus(), UInt(0.W), 4, 2))
  val m_intf = Module(new EthMacRxIntf(p))
  val m_ctrl = Module(new EthMacRxCtrl(p))
  val m_buf = Module(new GenFifo(p, UInt(0.W), UInt(8.W), 4, p.nRxBufferDepth, 1, p.nDataByte, false))

  val r_config = Reg(new EthMacRxIntfConfigBus())

  m_config.io.clk_in := clock
  m_config.io.rst_in := reset.asBool
  m_config.io.b_in.valid := true.B 
  m_config.io.b_in.hart := 0.U
  m_config.io.b_in.ctrl.get := io.i_config.intf
   
  m_config.io.clk_out := io.clk_rx
  m_config.io.rst_out := io.rst_rx.asBool
  m_config.io.b_out.ready := true.B
  when (m_config.io.b_out.valid) {
    r_config := m_config.io.b_out.ctrl.get
  }

  m_intf.io.i_config := r_config
  m_intf.io.clk_rx := io.clk_rx
  m_intf.io.rst_rx := io.rst_rx
  m_intf.io.b_rx <> io.b_rx
  m_intf.io.i_col := io.i_col
  m_intf.io.i_crs := io.i_crs

  m_ctrl.io.i_config := io.i_config.ctrl
  m_ctrl.io.b_frame <> m_intf.io.b_frame

  m_buf.io.i_flush(0) := m_ctrl.io.o_err
  m_buf.io.b_in(0) <> m_ctrl.io.b_port

  io.b_port <> m_buf.io.b_out
  
  io.o_status.idle := m_ctrl.io.o_idle
  io.o_status.end := m_ctrl.io.o_end
  io.o_status.cut := m_ctrl.io.o_cut
  io.o_status.err := m_ctrl.io.o_err
  io.o_status.deep := (p.nRxBufferDepth >= 1518).B
  for (db <- 0 until 4) {
    if ((pow(2, db).toInt) <= p.nDataByte) {
      io.o_status.av(db) := m_buf.io.o_val(pow(2, db).toInt - 1).valid
    } else {
      io.o_status.av(db) := false.B
    }
  }
}
*/
object EthMacRxIntf extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new EthMacRxIntf(EthMacConfigBase),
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
/*
object EthMacRxCtrl extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new EthMacRxCtrl(EthMacConfigBase),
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
    new EthMacRx(EthMacConfigBase),
    firtoolOpts = Array.concat(
      Array(
        "--disable-all-randomization",
        "--strip-debug-info",
        "--split-verilog"
      ),
      args
    )      
  )
}*/