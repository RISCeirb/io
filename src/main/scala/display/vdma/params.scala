/*
 * File: params.scala                                                          *
 * Created Date: 2023-09-12 11:42:16 am
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2025-08-14 09:41:26 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2025 HerdWare                                                 *
 * -----
 * Description: 
 */


package herd.io.display.vdma

import chisel3._
import chisel3.util._
import scala.math._

import herd.common.gen._
import herd.common.mem.milk._

// ******************************
//           PARAMETERS
// ******************************
trait VdmaParams extends GenParams {
  def pMilk: MilkParams

  def isSim: Boolean = pMilk.isSim

  def nHart: Int = 1
  def nAddrBit: Int = pMilk.nAddrBit
  def nDataByte: Int = pMilk.nDataByte
  def nDataBit: Int = nDataByte * 8
  
  def useHw: Boolean = false
  def usePlow: Boolean = false
  def hasPlowExec: Boolean = false
  def hasPlowHard: String = ""
  def usePlowRnd: Boolean = false
  
  def nMemFifoDepth: Int
  def nPxMax: Int
  def nPxDataCeil: Int = (ceil(nDataBit / 12.0)).toInt
  def nPxDataFull: Int = (nDataBit/12).toInt
  def n16Data: Int = (nDataByte / 2)
}

// ******************************
//             CONFIG
// ******************************
case class VdmaConfig (
  pMilk: MilkParams, 

  nMemFifoDepth: Int,
  nPxMax: Int
) extends VdmaParams

// ******************************
//             OBJECT
// ******************************
object VdmaConfig {
  def apply(
    pMilk: MilkParams = new MilkConfig(
      isSim = true,  

      readOnly = false,
      nHart = 1,
      nAddrBit = 32,
      useAmo = false,
      nDataByte = 16,

      useHw = false,
      usePlow = false,
      hasPlowExec = false,
      hasPlowHard = "",
      usePlowRnd = false
    ),

    nMemFifoDepth: Int = 4,
    nPxMax: Int = 480000
  ): VdmaConfig = new VdmaConfig(
    pMilk = pMilk,

    nMemFifoDepth = nMemFifoDepth,
    nPxMax = nPxMax
  )

  def Default: VdmaConfig = VdmaConfig()
}