/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-17 05:09:44 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.periph.pwm

import chisel3._
import chisel3.util._

import herd.common.gen._


trait PwmParams extends GenParams {
  def isSim: Boolean
  
  def nHart: Int = 1

  def useField: Boolean = false
  def nField: Int = 1
  def multiField: Boolean = false
  def nPart: Int = 1

  def useHw: Boolean = false
}

case class PwmConfig (
  isSim: Boolean
) extends PwmParams
