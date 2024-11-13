/*
 * File: bus.scala                                                             *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-06-21 10:05:35 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.d32

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.bus._
import herd.common.gen._


// ******************************
//            DATA 32
// ******************************
class D32IO extends Bundle {
  def p: GenParams = new GenConfig (
    isSim = false,
    nHart = 1,
    useHw = false,
    hasPlow = "NO"
  )

  val out = new GenRVIO(p, UInt(0.W), UInt(32.W))
  val in = Flipped(new GenRVIO(p, UInt(0.W), UInt(32.W)))
}