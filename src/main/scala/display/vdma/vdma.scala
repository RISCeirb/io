/*
 * File: vdma.scala                                                            *
 * Created Date: 2023-09-14 07:57:29 am
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2025-08-20 06:57:43 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2025 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.display.vdma

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.common.mem.milk._


class Vdma (p: VdmaParams) extends Module {  
  val io = IO(new Bundle {
    val b_milk = new MilkIO(p.pMilk)

    val i_config = Input(new VdmaConfigBus(p))    
    val o_cpx = Output(UInt(log2Ceil(p.nPxMax + 1).W))

    val b_out = new GenRVIO(p.pGen, new PxCtrlBus(p.nPxDataCeil), Vec(p.nPxDataCeil, UInt(12.W)))
  })

  val m_mem = Module(new VdmaMem(p))
  val m_r12 = Module(new Resize12(p))
  
  m_mem.io.b_milk <> io.b_milk
  m_mem.io.i_config := io.i_config  

  m_r12.io.b_in <> m_mem.io.b_out
  m_r12.io.i_config := io.i_config
  io.o_cpx := m_r12.io.o_cpx
  io.b_out <> m_r12.io.b_out
}

object Vdma extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Vdma(VdmaConfig.Default),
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