/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-11-04 10:30:40 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core

import chisel3._
import chisel3.util._

import herd.common.mem.milk._
import herd.io.core.mmap._
import herd.io.core.clint._
import herd.io.core.hpm._
import herd.io.periph.timer._


trait IOCoreParams extends MMapParams
                    with ClintParams
                    with HpmParams {
  def pPort: Array[MilkParams]

  def debug: Boolean  
  def nHart: Int
  def nAddrBase: String
  def nAddrBit: Int

  def nChampTrapLvl: Int

  def nBackPort: Int
  def nRrWait: Int
  def nCommit: Int

  def useReqReg: Boolean
  def nScratch: Int  
  def nCTimer: Int 
  def isHpmAct: Array[String]
  def hasHpmMap: Array[String]
  
  def pCTimer: TimerParams = new TimerConfig (
    debug = true
  )
}

case class IOCoreConfig (
  pPort: Array[MilkParams],

  debug: Boolean,
  nHart: Int,
  nAddrBit: Int,
  nAddrBase: String,

  nChampTrapLvl: Int,
  
  nBackPort: Int,
  nRrWait: Int,
  nCommit: Int,

  useReqReg: Boolean,
  nScratch: Int,  
  nCTimer : Int,
  isHpmAct: Array[String],
  hasHpmMap: Array[String]
) extends IOCoreParams
