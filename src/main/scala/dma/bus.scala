/*
 * File: bus.scala                                                             *
 * Created Date: 2023-04-23 04:19:45 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-20 07:53:25 am                                       *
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
class DmaStatusBus (p: DmaParams) extends Bundle {
  val idle = Bool()
  val error = Bool()
  val end = Bool()
  val size = UInt(SIZE.NBIT.W)
  val hart = UInt(64.W)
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
  val cmd = Vec(2, UInt(32.W))
}

// ******************************
//       MASTER/SLAVE SYNC
// ******************************
class DmaSync (p: DmaParams) extends Bundle {
  val send = new GenRVIO(p.pGen, UInt(0.W), UInt(p.nDataBit.W))

  val req = Flipped(new GenRVIO(p.pGen, Bool(), UInt(0.W)))
  val data = Flipped(new GenRVIO(p.pGen, UInt(0.W), UInt(p.nDataBit.W)))
}
