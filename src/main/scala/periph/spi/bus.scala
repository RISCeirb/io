/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-05-16 01:21:55 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.spi

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.bus._
import herd.common.gen._


// ******************************
//              SPI
// ******************************
class SpiIO (nSlave: Int) extends Bundle {
  val csn = Output(Vec(nSlave , Bool()))
  val sclk = Output(Bool())
  val data = new BiDirectIO(UInt(4.W))
}

// ******************************
//            CONTROL
// ******************************
class SpiStatusBus(p: SpiParams) extends Bundle {
  val idle = Bool()
  val full = Vec(4, Bool())
  val av = Vec(4, Bool())
}

class SpiConfigBus(p: SpiParams) extends Bundle {
  val en = Bool()
  val cpol = Bool()
  val cpha = Bool()
  val mode = UInt(MODE.NBIT.W)
  val cycle = UInt(32.W)
  val slave = UInt(log2Ceil(p.nSlave).W)
  val big = Bool()
  val irq = UInt(IRQ.NBIT.W)
}

class SpiCtrlBus extends Bundle {
  val mb = Bool()
  val mode = UInt(MODE.NBIT.W)
  val cmd = UInt(CMD.NBIT.W)
}

// ******************************
//              PORT
// ******************************
class SpiPortIO(p: GenParams, nDataByte: Int) extends Bundle {  
  val creq = Vec(nDataByte, Flipped(new GenRVIO(p, new SpiCtrlBus(), UInt(0.W))))
  val dreq = Vec(nDataByte, Flipped(new GenRVIO(p, UInt(0.W), UInt(8.W))))
  val read = Vec(nDataByte, new GenRVIO(p, UInt(0.W), UInt(8.W)))
}