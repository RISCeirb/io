/*
 * File: ihc.scala                                                             *
 * Created Date: 2025-02-27 08:29:08 am                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-20 03:34:38 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * Email: mathieu.escouteloup@ims-bordeaux.com                                 *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.ihc

import chisel3._
import chisel3.util._

import herd.common.gen._ 
import herd.io.periph._


class Ihc (p: IhcParams) extends Module {  
  val io = IO(new Bundle {
    val b_mmap = new PeriphMMapIO(p)

    val b_in = MixedVec((0 until p.nHart) map { 
      h0 => MixedVec((0 until p.nInHart(h0)) map { 
        h1 => Flipped(new GenRVIO(p.pGen, UInt(0.W), UInt((p.pIn(h0)(h1).nDataByte * 8).W))) 
      })
    })
    val b_out = MixedVec((0 until p.nHart) map { 
      h0 => MixedVec((0 until p.nOutHart(h0)) map { 
        h1 => new GenRVIO(p.pGen, UInt(0.W), UInt((p.pOut(h0)(h1).nDataByte * 8).W)) 
      })
    })
  })

  val r_rdata = Reg(UInt(p.nMMapDataBit.W))

  val m_in = Seq.tabulate(p.nHart) {
    h0 => Seq.tabulate(p.nInHart(h0)) {
      h1 => Module(new IhcBuffer(p.pGen, p.pIn(h0)(h1).nDataByte, p.pIn(h0)(h1).nDepth))
    }
  }

  val m_out = Seq.tabulate(p.nHart) {
    h0 => Seq.tabulate(p.nOutHart(h0)) {
      h1 => Module(new IhcBuffer(p.pGen, p.pOut(h0)(h1).nDataByte, p.pOut(h0)(h1).nDepth))
    }
  }
  
  // Input default
  for (h00 <- 0 until p.nHart) {
    for (h01 <- 0 until p.nInHart(h00)) {
      if (h01 == BigInt(p.nIdHart(h00).substring(1), 16).toInt) {
        m_in(h00)(h01).io.b_in := DontCare
        m_in(h00)(h01).io.b_in.valid := false.B
        io.b_in(h00)(h01).ready := false.B
      } else {
        m_in(h00)(h01).io.b_in <> io.b_in(h00)(h01)    
      }    
      m_in(h00)(h01).io.b_out.ready := false.B  
    }
  }

  // Output default
  for (h00 <- 0 until p.nHart) {
    for (h01 <- 0 until p.nOutHart(h00)) {
      if (h01 == BigInt(p.nIdHart(h00).substring(1), 16).toInt) {
        m_out(h00)(h01).io.b_out.ready := false.B
        io.b_out(h00)(h01) := DontCare
        io.b_out(h00)(h01).valid := false.B
      } else {
        m_out(h00)(h01).io.b_out <> io.b_out(h00)(h01)
      }      

      m_out(h00)(h01).io.b_in := DontCare
      m_out(h00)(h01).io.b_in.valid := false.B
    }
  }

  // Internal
  for (h00 <- 0 until p.nHart) {
    for (h01 <- 0 until p.nInHart(h00)) {
      for (h10 <- 0 until p.nHart) {
        for (h11 <- 0 until p.nOutHart(h10)) {
          if ((p.nIdHart(h10) == p.pIn(h00)(h01).nIdHart) && (p.nIdHart(h00) == p.pOut(h10)(h11).nIdHart)) {
            m_in(h00)(h01).io.b_in <> m_out(h10)(h11).io.b_out
          }
        }
      }
    }
  }

  // ******************************
  //              READ             
  // ******************************
  io.b_mmap.read.data := r_rdata

  r_rdata := 0.U
  for (h <- 0 until p.nHart) {
    for (l <- 0 until p.hasIn(h).size) {
      val i: Int = BigInt(p.hasIn(h)(l).nIdHart.substring(1), 16).toInt

      if (p.nIdHart(h) != p.hasIn(h)(l).nIdHart) {
        when (h.U === io.b_mmap.read.exec.hart) {
          when (io.b_mmap.read.addr === (i * 0x40).U(p.nMMapAddrBit.W) + ADDR.VALID.U(p.nMMapAddrBit.W)) {
            r_rdata := m_in(h)(i).io.b_out.valid
          }
          when (io.b_mmap.read.addr === (i * 0x40).U(p.nMMapAddrBit.W) + ADDR.DIN.U(p.nMMapAddrBit.W)) {
            m_in(h)(i).io.b_out.ready := io.b_mmap.read.en(0)
            r_rdata := m_in(h)(i).io.b_out.data.get
          }
        }        
      }      
    }
    for (l <- 0 until p.hasOut(h).size) {
      val i: Int = BigInt(p.hasOut(h)(l).nIdHart.substring(1), 16).toInt

      if (p.nIdHart(h) != p.hasOut(h)(l).nIdHart) {
        when (h.U === io.b_mmap.read.exec.hart) {
          when (io.b_mmap.read.addr === (i * 0x40).U(p.nMMapAddrBit.W) + ADDR.READY.U(p.nMMapAddrBit.W)) {
            r_rdata := m_out(h)(i).io.b_in.ready
          }
        }
      }
    }
  }

  // ******************************
  //             WRITE             
  // ******************************
  for (h <- 0 until p.nHart) {
    for (l <- 0 until p.hasOut(h).size) {
      val i: Int = BigInt(p.hasOut(h)(l).nIdHart.substring(1), 16).toInt

      if (p.nIdHart(h) != p.hasOut(h)(l).nIdHart) {
        when (h.U === io.b_mmap.write.exec.hart) {
          when (io.b_mmap.write.addr === (i * 0x40).U(p.nMMapAddrBit.W) + ADDR.DOUT.U(p.nMMapAddrBit.W)) {
            m_out(h)(i).io.b_in.valid := io.b_mmap.write.en(0)
            m_out(h)(i).io.b_in.data.get := io.b_mmap.write.data
          }
        }
      }      
    }
  }

  // ******************************
  //           SIMULATION
  // ******************************
  if (p.isSim) {
    val w_hart = Wire(Vec(p.nHart, UInt(32.W)))
    for (h <- 0 until p.nHart) {
      w_hart(h) := p.nIdHart(h).U
    }

    var v_con: Int = 0
    for (i <- p.hasIn) {
      v_con = v_con + i.size
    }
    for (i <- p.hasOut) {
      v_con = v_con + i.size
    }
    if (v_con > 0) {
      dontTouch(w_hart)
    }    

//    println("Hart: " + p.nIdHart(0))
//    println("Input link size (real):" + p.hasIn(0).size)
//    println("Input link size (full):" + p.pIn(0).size)
//    for (lh <- p.pIn){
//      for (l <- lh){
//        println(l.nIdHart)
//      }
//    }
//    println("Output link size (real):" + p.hasOut(0).size)
//    println("Output link size (full):" + p.pOut(0).size)
//    for (lh <- p.pOut){
//      for (l <- lh){
//        println(l.nIdHart)
//      }
//    }
  }
}

object Ihc extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new Ihc(IhcConfig.Default),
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