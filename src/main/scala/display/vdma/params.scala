/*
 * File: params.scala                                                          *
 * Created Date: 2023-09-12 11:42:16 am
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2024-11-07 11:55:47 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2024 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.display.vdma

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._
import herd.common.mem.milk._


trait VdmaParams extends GenParams {
  def pMilk: MilkParams

  def isSim: Boolean = pMilk.isSim

  def nHart: Int = 1
  def nAddrBit: Int = pMilk.nAddrBit
  def nDataByte: Int = pMilk.nDataByte
  def nDataBit: Int = nDataByte * 8

  def useHw: Boolean = false
  def hasPlow: String = "NO"
  
  def nMemFifoDepth: Int
  def nPxMax: Int
  def nPxDataCeil: Int = (ceil(nDataBit / 12.0)).toInt
  def nPxDataFull: Int = (nDataBit/12).toInt
  def n16Data: Int = (nDataByte / 2)
}

case class VdmaConfig (
  pMilk: MilkParams, 

  nMemFifoDepth: Int,
  nPxMax: Int
) extends VdmaParams