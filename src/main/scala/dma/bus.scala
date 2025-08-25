/*
 * File: bus.scala                                                             *
 * Created Date: 2023-04-23 04:19:45 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-21 05:33:12 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.dma

import chisel3._
import chisel3.util._

import herd.common.gen._
import herd.common.mem.milk._


// ******************************
//            CONTROL
// ******************************
class DmaConfigBus (p: DmaParams) extends Bundle {
  val start = Bool()
  val size = UInt(SIZE.NBIT.W)
  val rintf = UInt(INTF.NBIT.W)
  val wintf = UInt(INTF.NBIT.W)
  val raddr = UInt(64.W)
  val waddr = UInt(64.W)
  val offset = UInt(64.W)
  val data = UInt(256.W)
}

class DmaStatusBus (p: DmaParams) extends Bundle {
  val idle = Bool()
  val error = Bool()
  val end = Bool()
  val own = Bool()
  val exec = new GenExecBus(p.pGen)
}

// ******************************
//           INTERFACE
// ******************************
class DmaIntfIO(p: DmaParams) extends Bundle {
  val b_in = new Bundle {
    val req = Flipped(new GenRVIO(p.pGen, UInt(0.W), UInt(0.W)))
    val ack = Flipped(new GenRVIO(p.pGen, UInt(0.W), UInt(p.nDataBit.W)))
  }

  val b_out = new Bundle {
    val req = new GenRVIO(p.pGen, UInt(0.W), UInt(0.W))
    val ack = new GenRVIO(p.pGen, UInt(0.W), UInt(p.nDataBit.W))
  }
}

// ******************************
//       MEMORY MAPPED BUS
// ******************************
class PeriphMMapReadIO (pGen: GenParams, nAddrBit: Int, nDataByte: Int) extends Bundle {
  val en = Input(UInt(nDataByte.W))
  val exec = Input(new GenExecBus(pGen))
  val addr = Input(UInt(nAddrBit.W))
  val data = Output(UInt((nDataByte * 8).W)) 
}

class PeriphMMapWriteIO (pGen: GenParams, nAddrBit: Int, nDataByte: Int) extends Bundle {
  val en = Input(UInt(nDataByte.W))
  val exec = Input(new GenExecBus(pGen))
  val addr = Input(UInt(nAddrBit.W))
  val data = Input(UInt((nDataByte * 8).W))
}

class PeriphMMapIO (pGen: GenParams, nAddrBit: Int, nDataByte: Int) extends Bundle {
  val read = new PeriphMMapReadIO(pGen, nAddrBit, nDataByte)
  val write = new PeriphMMapWriteIO(pGen, nAddrBit, nDataByte)
}