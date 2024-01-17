/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-01-17 05:06:29 pm                                       *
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

import herd.common.gen._
import herd.common.mem.milk._
import herd.io.core.clint._
import herd.io.core.hpm._
import herd.io.periph.timer._


trait IOCoreParams extends MilkMemParams 
                    with GenParams
                    with ClintParams
                    with HpmParams {
  def pPort: Array[MilkParams]

  def isSim: Boolean  

  def nHart: Int
  def nByte: String = "00020000"
  def nAddrBit: Int
  def nAddrBase: String
  def nDataByte: Int = pPort(0).nDataByte
  def nDataBit: Int = nDataByte * 8
  def readOnly: Boolean = pPort(0).readOnly

  def useChamp: Boolean = pPort(0).useField
  def nChampTrapLvl: Int
  def useField: Boolean = pPort(0).useField
  def nField: Int = pPort(0).nField
  def multiField: Boolean = pPort(0).multiField
  def nPart: Int = pPort(0).nPart

  def useHw: Boolean

  def nBackPort: Int
  def nRrWait: Int
  def nMul: Int
  def nDiv: Int
  def nLsuPort: Int
  def nCommit: Int

  def nL1IPort: Int
  def nL1DPort: Int
  def nL2Port: Int

  def useReqReg: Boolean
  def nScratch: Int  
  def nCTimer: Int 
  def isHpmAct: Array[String]
  def hasHpmMap: Array[String]
  
  def pCTimer: TimerParams = new TimerConfig (
    isSim = true
  )
}

case class IOCoreConfig (
  pPort: Array[MilkParams],

  isSim: Boolean,
  
  nHart: Int,
  nAddrBit: Int,
  nAddrBase: String,

  nChampTrapLvl: Int,

  useHw: Boolean,
  
  nBackPort: Int,
  nRrWait: Int,
  nMul: Int,
  nDiv: Int,
  nLsuPort: Int,
  nCommit: Int,

  nL1IPort: Int,
  nL1DPort: Int,
  nL2Port: Int,

  useReqReg: Boolean,
  nScratch: Int,  
  nCTimer : Int,
  isHpmAct: Array[String],
  hasHpmMap: Array[String]
) extends IOCoreParams
