/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2023-11-04 02:56:00 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2023 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.hpm

import chisel3._
import chisel3.util._
import Array._


trait HpmParams {
  def debug: Boolean
  def nHart: Int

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
  def nCommit: Int
}

case class HpmConfig (
  debug: Boolean,
  nHart: Int, 

  isHpmAct: Array[String],
  hasHpmMap: Array[String],
  
  nBackPort: Int,
  nRrWait: Int,
  nCommit: Int
) extends HpmParams
