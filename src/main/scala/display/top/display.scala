/*
 * File: display.scala                                                         *
 * Created Date: 2023-09-12 08:30:39 am
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2025-08-21 11:08:23 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2025 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.display

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.common.mem.milk._
import herd.io.display.vdma._
import herd.io.display.vga._


class Display (p: DisplayParams) extends Module {  
  val io = IO(new Bundle {
    val b_hw = if (p.useHw) Some(Vec(p.nHart, new GenHwIO(p.pGen))) else None
    val i_prnd = if (p.usePRnd) Some(Input(UInt(p.nPRndBit.W))) else None

    val b_port = Flipped(new MilkIO(p.pPort(0)))
    
    val clk_vdma = Input(Clock())
    val rst_vdma = Input(Bool())
    val b_milk = new MilkIO(p.pMilk)

    val clk_vga = Input(Clock())
    val rst_vga = Input(Bool())
    val o_vga_res = Output(UInt(RES.NBIT.W))
    val b_vga = new VgaIO()
  })

  val m_mmap = Module(new MMap(p))
  val m_vdma = withClockAndReset(io.clk_vdma, io.rst_vdma) {Module(new Vdma(p.pVdma))}
  val m_vga = Module(new Vga(p.pVga))

  val init_config = Wire(new DisplayConfigBus(p))
  val init_status = Wire(new DisplayStatusBus(p))

  init_config := DontCare
  init_config.en := false.B
  init_status := DontCare

  val r_config = RegInit(init_config)
  val r_status = RegInit(init_status)
  val r_rdata = Reg(UInt(p.nDataBit.W))

  val w_config = Wire(new DisplayConfigBus(p))
  val w_status = Wire(new DisplayStatusBus(p))

  w_status := r_status
  w_status.cpx := m_vdma.io.o_cpx
  w_config := r_config

  r_status := w_status
  r_config := w_config

  io.o_vga_res := r_config.res

  // ******************************
  //       MEMORY MAPPED BUS
  // ******************************
  if (p.useHw) m_mmap.io.b_hw.get <> io.b_hw.get
  if (p.usePRnd) m_mmap.io.i_prnd.get := io.i_prnd.get

  m_mmap.io.b_port <> io.b_port

  // ------------------------------
  //              READ
  // ------------------------------
  m_mmap.io.b_display.read.data := r_rdata

  r_rdata := 0.U
  switch (m_mmap.io.b_display.read.addr) {
    is (ADDR.CONFIG.U) {
      r_rdata := Cat( 0.U(8.W),
                      0.U(8.W),
                      0.U((8 - RES.NBIT).W), r_config.res,
                      0.U(6.W), r_config.align, r_config.en)
    }
    is (ADDR.STATUS.U) {
      r_rdata := 0.U
    }
    is (ADDR.ADDR.U) {
      r_rdata := r_config.addr
    }
    is (ADDR.OFFSET.U) {
      r_rdata := r_config.offset
    }
    is (ADDR.END.U) {
      r_rdata := r_config.end
    }
    is (ADDR.NPX.U) {
      r_rdata := r_config.npx
    }
    is (ADDR.CPX.U) {
      r_rdata := r_status.cpx
    }
  }

  // ------------------------------
  //             WRITE
  // ------------------------------
  switch (m_mmap.io.b_display.write.addr) {
    is (ADDR.CONFIG.U) {
      when (m_mmap.io.b_display.write.en(0) & m_mmap.io.b_display.write.en(3)) {
        w_config.en := m_mmap.io.b_display.write.data(0)
        w_config.align := m_mmap.io.b_display.write.data(1)
        w_config.res := m_mmap.io.b_display.write.data(8 + RES.NBIT - 1, 8)
        switch(m_mmap.io.b_display.write.data(8 + RES.NBIT - 1, 8)) {
          is (RES.P480) {
            w_config.npx := P480.NPX.U
          }
          is (RES.P600) {
            w_config.npx := P600.NPX.U
          }
          is (RES.P720) {
            w_config.npx := P720.NPX.U
          }
          is (RES.P1080) {
            w_config.npx := P1080.NPX.U
          }
        }
      }        
    }
    is (ADDR.ADDR.U) {
      when (m_mmap.io.b_display.write.en(0) & m_mmap.io.b_display.write.en(3)) {
        w_config.addr := m_mmap.io.b_display.write.data
        w_config.end := r_config.offset + m_mmap.io.b_display.write.data
      }        
    }
    is (ADDR.OFFSET.U) {
      when (m_mmap.io.b_display.write.en(0) & m_mmap.io.b_display.write.en(3)) {
        w_config.offset := m_mmap.io.b_display.write.data
        w_config.end := r_config.addr + m_mmap.io.b_display.write.data
      }        
    }
    is (ADDR.END.U) {
      when (m_mmap.io.b_display.write.en(0) & m_mmap.io.b_display.write.en(3)) {
        w_config.end := m_mmap.io.b_display.write.data
      }        
    }
  }

  // ******************************
  //              VDMA
  // ******************************  
  m_vdma.io.i_config.en := r_config.en
  m_vdma.io.i_config.align := r_config.align
  m_vdma.io.i_config.addr := r_config.addr
  m_vdma.io.i_config.offset := r_config.offset
  m_vdma.io.i_config.end := r_config.end
  m_vdma.io.i_config.npx := r_config.npx

  m_vdma.io.b_milk <> io.b_milk

  // ******************************
  //              VGA
  // ******************************  
  m_vga.io.i_config.en := r_config.en 
  m_vga.io.i_config.res := r_config.res 

  m_vga.io.clk_in := io.clk_vdma
  m_vga.io.rst_in := io.rst_vdma
  m_vga.io.b_in <> m_vdma.io.b_out

  m_vga.io.clk_vga := io.clk_vga
  m_vga.io.rst_vga := io.rst_vga

  io.b_vga <> m_vga.io.b_vga

  // ******************************
  //             REPORT
  // ******************************
  def report(): Unit = {
    println("------------------------------")
    println("Controller: Display")
    println("Data size: " + p.nDataBit)
    println("Address base: 0x" + p.nAddrBase.substring(1))
    println("Memory size: 0x" + p.nByte.substring(1))
    println("------------------------------")
  }

  // ******************************
  //           SIMULATION
  // ******************************  
  if (p.isSim) {
    dontTouch(m_mmap.io.b_display)
  }
}

object Display extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Display(DisplayConfig.Default),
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