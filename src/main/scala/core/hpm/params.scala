/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-14 09:39:14 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.hpm

import chisel3._
import chisel3.util._
import Array._

import herd.io.periph._


// ******************************
//           PARAMETERS
// ******************************
trait HpmParams extends PeriphParams {
  def isSim: Boolean

  def nHart: Int
  def nDataByte: Int
  
  def useHw: Boolean = false
  def usePlow: Boolean = false
  def hasPlowExec: Boolean = false
  def hasPlowHard: String = ""
  def usePlowRnd: Boolean = false

  def useMMap: Boolean = true
  def nMMapOffset: String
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

// ******************************
//             CONFIG
// ******************************
case class HpmConfig (
  isSim: Boolean,
  
  nHart: Int, 
  nDataByte: Int,

  nMMapOffset: String,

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

case class HpmAbs (
  nMMapOffset: String,

  isHpmAct: Array[String],
  hasHpmMap: Array[String]
) extends PeriphAbs {
  def name: String = "Hpm"
}

// ******************************
//             OBJECT
// ******************************
object HpmConfig {
  def apply(
    isSim: Boolean = true,

    nHart: Int = 1,
    nDataByte: Int = 4,

    nMMapOffset: String = "h00000000",

    isHpmAct: Array[String] = Array("ALL"),
    hasHpmMap: Array[String] = Array(),

    nBackPort: Int = 1,
    nRrWait: Int = 1,
    nMul: Int = 1,
    nDiv: Int = 1,
    nLsuPort: Int = 1,
    nCommit: Int = 1,

    nL1IPort: Int = 1,
    nL1DPort: Int = 1,
    nL2Port: Int = 1
  ): HpmConfig = new HpmConfig(
    isSim = isSim,

    nHart = nHart, 
    nDataByte = nDataByte,

    nMMapOffset = nMMapOffset,

    isHpmAct = isHpmAct,
    hasHpmMap = hasHpmMap,

    nBackPort = nBackPort,
    nRrWait = nRrWait,
    nMul = nMul,
    nDiv = nDiv,
    nLsuPort = nLsuPort,
    nCommit = nCommit,

    nL1IPort = nL1IPort,
    nL1DPort = nL1DPort,
    nL2Port = nL2Port
  )

  def apply(
    isSim: Boolean,

    nHart: Int,
    nDataByte: Int,

    nBackPort: Int,
    nRrWait: Int,
    nMul: Int,
    nDiv: Int,
    nLsuPort: Int,
    nCommit: Int,

    nL1IPort: Int,
    nL1DPort: Int,
    nL2Port: Int,

    pAbs: HpmAbs
  ): HpmConfig = new HpmConfig(
    isSim = isSim,

    nHart = nHart,
    nDataByte = nDataByte,

    nMMapOffset = pAbs.nMMapOffset,

    isHpmAct = pAbs.isHpmAct,
    hasHpmMap = pAbs.hasHpmMap,

    nBackPort = nBackPort,
    nRrWait = nRrWait,
    nMul = nMul,
    nDiv = nDiv,
    nLsuPort = nLsuPort,
    nCommit = nCommit,

    nL1IPort = nL1IPort,
    nL1DPort = nL1DPort,
    nL2Port = nL2Port
  )

  def Default: HpmParams = HpmConfig()
}