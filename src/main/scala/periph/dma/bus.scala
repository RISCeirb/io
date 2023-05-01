/*
 * File: bus.scala                                                             *
 * Created Date: 2023-04-23 04:19:45 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-04-30 08:36:51 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.dma

import chisel3._
import chisel3.experimental.IO
import chisel3.util._

import herd.common.gen._
import herd.common.mem.mb4s._


// ******************************
//            CONTROL
// ******************************
class DmaStatusBus (p: DmaParams) extends Bundle {
  val idle = Bool()
  val error = Bool()
  val size = UInt(SIZE.NBIT.W)
  val field = if (p.useField) Some(UInt(log2Ceil(p.nField).W)) else None
  val hart = UInt(32.W)
}

class DmaConfigBus (p: DmaParams) extends Bundle {
  val start = Bool()
  val rw = Bool()
  val size = UInt(SIZE.NBIT.W)
  val mmode = UInt(MMODE.NBIT.W)
  val smode = UInt(SMODE.NBIT.W)
  val maddr = UInt(64.W)
  val saddr = UInt(64.W)
  val offset = UInt(64.W)
  val data = UInt(256.W)
}

// ******************************
//        MEMORY REGISTER
// ******************************
class DmaRegMemIO(p: GenParams) extends Bundle {
  val wen = Input(Vec(18, Bool()))
  val wdata = Input(UInt(64.W))
  val whart = Input(UInt(32.W))
  val wfield = if (p.useField) Some(Input(UInt(log2Ceil(p.nField).W))) else None

  val status = Output(UInt(32.W))
  val config = Output(UInt(32.W))
  val hart = Output(UInt(64.W))
  val maddr = Output(UInt(64.W))
  val saddr = Output(UInt(64.W))
  val offset = Output(UInt(64.W))
  val data = Output(UInt(256.W))
}

// ******************************
//       MASTER/SLAVE SYNC
// ******************************
class DmaSync (p: DmaParams) extends Bundle {
  val send = new GenRVIO(p, UInt(0.W), UInt(p.nDataBit.W))
  
  val req = Flipped(new GenRVIO(p, Bool(), UInt(0.W)))
  val data = Flipped(new GenRVIO(p, UInt(0.W), UInt(p.nDataBit.W)))
}
