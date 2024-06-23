/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2024-06-21 09:24:54 am                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2024 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.hpm

import chisel3._
import chisel3.util._
import Array._

import herd.io.periph._


trait HpmParams extends PeriphParams {
  def isSim: Boolean

  def nHart: Int
  def nDataByte: Int
  
  def useHw: Boolean = false
  def hasPlow: String = "NO"

  def useMMap: Boolean = true
  def nMMapByte: Int = ADDR.RANGE
  def isHpmAct: Array[String]
  def hasHpmMap: Array[String]
  def nHpmMap: Int = hasHpmMap.size
  def hasHpmList: Array[String] = {
    var list: Array[String] = Array()
    for (s <- isHpmAct) {
      list = list :+ s.toUpperCase()
    }
    for (s <- hasHpmMap) {
      list = list :+ s.toUpperCase()
    }    
    return list
  }

  def nBackPort: Int
  def nRrWait: Int
  def nMul: Int
  def nDiv: Int
  def nLsuPort: Int
  def nCommit: Int

  def nL1IPort: Int
  def nL1DPort: Int
  def nL2Port: Int
}

case class HpmConfig (
  isSim: Boolean,
  
  nHart: Int, 
  nDataByte: Int,

  isHpmAct: Array[String],
  hasHpmMap: Array[String],
  
  nBackPort: Int,
  nRrWait: Int,
  nMul: Int,
  nDiv: Int,
  nLsuPort: Int,
  nCommit: Int,

  nL1IPort: Int,
  nL1DPort: Int,
  nL2Port: Int
) extends HpmParams
