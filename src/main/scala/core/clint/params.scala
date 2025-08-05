/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-04 01:35:54 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.clint

import chisel3._
import chisel3.util._


// ******************************
//           PARAMETERS
// ******************************
trait ClintParams {
  def nDataBit: Int

  def nClintPrio: Int = 8
}

// ******************************
//             CONFIG
// ******************************
case class ClintConfig (
  nDataBit: Int
) extends ClintParams

// ******************************
//             OBJECT
// ******************************
object ClintConfig {
  def apply(
    nDataBit: Int = 32
  ): ClintConfig = new ClintConfig(
    nDataBit = nDataBit
  )

  def Default: ClintParams = ClintConfig()
}