/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-11 09:05:03 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.gpio

import chisel3._
import chisel3.util._

import herd.common.gen._


trait GpioParams extends GenParams {
  def debug: Boolean
  def nHart: Int = 0

  def useField: Boolean = false
  def nField: Int = 1
  def multiField: Boolean = false
  def nPart: Int = 1

  def useHw: Boolean = false

  def nGpio: Int
  def nGpio32b: Int = (nGpio + 32 - 1) / 32 
}

case class GpioConfig (
  debug: Boolean,
  nGpio: Int
) extends GpioParams
