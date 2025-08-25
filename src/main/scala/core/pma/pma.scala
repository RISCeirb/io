/*
 * File: pma.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-20 03:34:47 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.pma

import chisel3._
import chisel3.util._
import Array._

import herd.io.periph._


class Pma(p: PmaParams) extends Module {  
  val io = IO( new Bundle {
    val b_mmap = new PeriphMMapIO(p)

    val b_port = Vec(p.nPmaPort, new PmaIO(p.nAddrBit))
  })

  val init_pma = Wire(Vec(p.nPma, new PmaBus()))

  init_pma := DontCare
  for (n <- 0 until p.nPma) {
    if (n < p.pPmaInit.size) {
      init_pma(n).min := p.pPmaInit(n).nBase.U(64.W)
      init_pma(n).max := p.pPmaInit(n).nBase.U(64.W) + p.pPmaInit(n).nByte.U(64.W)
      init_pma(n).en := true.B
      init_pma(n).cache := p.pPmaInit(n).useCache.B
    } else {
      init_pma(n).en := false.B
    }
  }

  val r_pma = RegInit(init_pma)
  val r_rdata = Reg(UInt(p.nMMapDataBit.W))

  val w_rpma = Wire(Vec(p.nPma, new PmaBus()))
  val w_wpma = Wire(Vec(p.nPma, new PmaBus()))

  for (n <- 0 until p.nPma) {
    if (n < p.pPmaInit.size) {
      if (p.pPmaInit(n).isFixed) {
        w_rpma(n) := init_pma(n)
      } else {
        w_rpma(n) := r_pma(n)
      }
    } else {
      w_rpma(n) := r_pma(n)
    }
  }

  w_wpma := w_rpma
  r_pma := w_wpma

  // ******************************
  //              READ
  // ******************************
  io.b_mmap.read.data := r_rdata
  
  for (n <- 0 until p.nPma) {
    when (io.b_mmap.read.addr === (ADDR.PMA_MIN.U + (n * 0x20).U)) {
      r_rdata := w_rpma(n).min(p.nAddrBit - 1, 0)
    }
    when (io.b_mmap.read.addr === (ADDR.PMA_MAX.U + (n * 0x20).U)) {
      r_rdata := w_rpma(n).max(p.nAddrBit - 1, 0)
    }
    when (io.b_mmap.read.addr === (ADDR.PMA_ATT.U + (n * 0x20).U)) {
      r_rdata := Cat(
        w_rpma(n).atomic,
        w_rpma(n).buffer,
        w_rpma(n).cache,
        w_rpma(n).main,
        w_rpma(n).en
      )
    }
  }

  // ******************************
  //             WRITE
  // ******************************
  for (n <- 0 until p.nPma) {
    when (io.b_mmap.write.en(0) & io.b_mmap.write.en(3)) {
      when (io.b_mmap.write.addr === (ADDR.PMA_MIN.U + (n * 0x20).U)) {
        w_wpma(n).min := Cat(w_rpma(n).min(63, 32), io.b_mmap.write.data(31, p.nPmaLowBit), 0.U(p.nPmaLowBit.W))
      }
      when (io.b_mmap.write.addr === (ADDR.PMA_MIN.U + (n * 0x20).U)) {
        w_wpma(n).max := Cat(w_rpma(n).max(63, 32), io.b_mmap.write.data(31, p.nPmaLowBit), 0.U(p.nPmaLowBit.W))
      }
      when (io.b_mmap.write.addr === (ADDR.PMA_ATT.U + (n * 0x20).U)) {
        w_wpma(n).en := io.b_mmap.write.data(0)
        w_wpma(n).cache := io.b_mmap.write.data(2)
      }
    }

    if (p.nAddrBit > 32) {
      when (io.b_mmap.write.en(0) & io.b_mmap.write.en(7)) {
        when (io.b_mmap.write.addr === (ADDR.PMA_MIN.U + (n * 0x20).U)) {
          if (p.nAddrBit == 64) {
            w_wpma(n).min := Cat(io.b_mmap.write.data(63, p.nPmaLowBit), 0.U(p.nPmaLowBit.W))
          } else {
            w_wpma(n).min := Cat(0.U((64 - p.nAddrBit).W), io.b_mmap.write.data(p.nAddrBit - 1, p.nPmaLowBit), 0.U(p.nPmaLowBit.W))
          }          
        }
        when (io.b_mmap.write.addr === (ADDR.PMA_MAX.U + (n * 0x20).U)) {
          if (p.nAddrBit == 64) {
            w_wpma(n).max := Cat(io.b_mmap.write.data(63, p.nPmaLowBit), 0.U(p.nPmaLowBit.W))
          } else {
            w_wpma(n).max := Cat(0.U((64 - p.nAddrBit).W), io.b_mmap.write.data(p.nAddrBit - 1, p.nPmaLowBit), 0.U(p.nPmaLowBit.W))
          }          
        }
      }
    }
  }

  // ******************************
  //            ATTRIBUTE
  // ******************************
  for (n0 <- 0 until p.nPmaPort) {    
    io.b_port(n0).cache := true.B

    for (n1 <- (p.nPma - 1) to 0 by -1) {
      when (w_rpma(n1).en & (io.b_port(n0).addr(p.nAddrBit - 1, p.nPmaLowBit) >= w_rpma(n1).min(p.nAddrBit - 1, p.nPmaLowBit)) & (io.b_port(n0).addr(p.nAddrBit - 1, p.nPmaLowBit) < w_rpma(n1).max(p.nAddrBit - 1, p.nPmaLowBit))) {
        io.b_port(n0).cache := w_rpma(n1).cache
      }
    }
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    dontTouch(r_pma)
  }
}

object Pma extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Pma(PmaConfig.Default),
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