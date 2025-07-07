/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-02-15 02:24:11 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 - 2025 HerdWare                                          *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.uart

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._


// ******************************
//              I/O
// ******************************
class UartIO extends Bundle {
  val rx = Input(Bool())
  val tx = Output(Bool())
}

// ******************************
//            CONTROL
// ******************************
class UartConfigBus extends Bundle {
  val en = Bool()
  val d8 = Bool()
  val parity = Bool()
  val stop = UInt(2.W)
  val loop = Bool()
  val filter_en = Bool()
  val filter_size = UInt(4.W)
  val irq_rx = UInt(IRQ.NBIT.W)
  val irq_tx = Bool()
  val irq_filter = Bool()
  val cycle = UInt(32.W)
  val filter_data = Vec(16, UInt(8.W))
}

class UartStatusBus extends Bundle {
  val rx_idle = Bool()
  val tx_idle = Bool()
  val full = Vec(4, Bool())
  val av = Vec(4, Bool())
  val filter_cnt = UInt(4.W)
  val filter_av = Bool()
}

// ******************************
//              PORT
// ******************************
class UartPortIO(p: GenParams, nDataByte: Int) extends Bundle {  
  val rx = Vec(nDataByte, new GenRVIO(p, Bool(), UInt(8.W)))
  val tx = Vec(nDataByte, Flipped(new GenRVIO(p, UInt(0.W), UInt(8.W))))
}
