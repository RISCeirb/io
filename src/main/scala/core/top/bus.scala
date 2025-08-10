/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-07-29 04:31:06 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core

import chisel3._
import chisel3.util._

import herd.common.core.{HpcBus}


// ******************************
//           SIMULATION
// ******************************
class IOCoreSimBus(p: IOCoreParams)  extends Bundle {
  val hpc = Vec(p.nHart, new HpcBus())
  val cmemreg = Vec(p.nCMemReg, UInt(32.W))
}