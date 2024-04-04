/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-04-04 08:15:29 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.scan7s

import chisel3._
import chisel3.util._

import herd.common.gen._


trait Scan7sParams extends GenParams {
  def isSim: Boolean

  def nHart: Int = 1

  def useHw: Boolean = false

  def useMMap: Boolean
}

case class Scan7sConfig (
  isSim: Boolean,

  useMMap: Boolean
) extends Scan7sParams
