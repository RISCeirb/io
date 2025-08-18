/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-08-14 10:07:01 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.core.ihc

import chisel3._
import chisel3.util._

import herd.common.core._
import herd.common.gen._
import herd.io.periph._

// ******************************
//           PARAMETERS
// ******************************
trait IhcParams extends PeriphParams {
  def isSim: Boolean

  def nIdHart: Array[String]
  def nHart: Int = nIdHart.size
  def nDataByte: Int
  
  def useHw: Boolean = false
  def usePlow: Boolean = false
  def hasPlowExec: Boolean = false
  def hasPlowHard: String = ""
  def usePlowRnd: Boolean = false

  def useMMap: Boolean = true
  def nMMapOffset: String
  def nMMapByte: Int = ADDR.RANGE

  def hasIn: Array[Array[IhcLinkParams]]
  def nIn: Array[Int] = {
    var v_n: Array[Int] = Array.fill(nHart)(0)
    for (h <- 0 until nHart) {
      v_n(h) = hasIn(h).size
    }
    v_n
  }
  def nInIdHart: Array[String] = {
    var v_id: Array[String] = Array() 
     
    for (h <- 0 until nHart) {
      v_id = v_id :+ "h00000000"
      var v_num: Int = 0

      for (l <- hasIn(h)) {
        if (BigInt(l.nIdHart.substring(1), 16).toInt > v_num) {
          v_num = BigInt(l.nIdHart.substring(1), 16).toInt
          v_id(h) = l.nIdHart
        }
      }
    }

    v_id
  }
  def nInHart: Array[Int] = {
    var v_n: Array[Int] = Array()

    for (h <- 0 until nHart) {
      v_n = v_n :+ BigInt(nInIdHart(h).substring(1), 16).toInt + 1
    }

    v_n
  }
  def pIn: Array[Array[IhcLinkParams]] = {
    var v_a0: Array[Array[IhcLinkParams]] = Array()

    for (h0 <- 0 until nHart) {
      var v_a1: Array[IhcLinkParams] = Array()

      for (h1 <- 0 until nInHart(h0)) {
        var v_has: Boolean = false

        for (l <- hasIn(h0)) {
          if (!v_has && BigInt(l.nIdHart.substring(1), 16).toInt == h1) {
            v_has = true
            v_a1 = v_a1 :+ l
          }
        }

        if (!v_has) {
          v_a1 = v_a1 :+ IhcLinkConfig(
            nDataByte = nDataByte,
            nIdHart = "h" + h1.toString,
            nDepth = 0
          )
        }
      }
      v_a0 = v_a0 :+ v_a1
    }

    v_a0
  }

  def hasOut: Array[Array[IhcLinkParams]]
  def nOut: Array[Int] = {
    var v_n: Array[Int] = Array.fill(nHart)(0)
    for (h <- 0 until nHart) {
      v_n(h) = hasOut(h).size
    }
    v_n
  }
  def nOutIdHart: Array[String] = {
    var v_id: Array[String] = Array()

    for (h <- 0 until nHart) {
      v_id = v_id :+ "h00000000"
      var v_num: Int = 0

      for (l <- hasOut(h)) {
        if (BigInt(l.nIdHart.substring(1), 16).toInt > v_num) {
          v_num = BigInt(l.nIdHart.substring(1), 16).toInt
          v_id(h) = l.nIdHart
        }
      }
    }

    v_id
  }
  def nOutHart: Array[Int] = {
    var v_n: Array[Int] = Array()

    for (h <- 0 until nHart) {
      v_n = v_n :+ BigInt(nOutIdHart(h).substring(1), 16).toInt + 1
    }

    v_n
  }
  def pOut: Array[Array[IhcLinkParams]] = {
    var v_a0: Array[Array[IhcLinkParams]] = Array()

    for (h0 <- 0 until nHart) {
      var v_a1: Array[IhcLinkParams] = Array()

      for (h1 <- 0 until nOutHart(h0)) {
        var v_has: Boolean = false

        for (l <- hasOut(h0)) {
          if (!v_has && BigInt(l.nIdHart.substring(1), 16).toInt == h1) {
            v_has = true
            v_a1 = v_a1 :+ l
          }
        }

        if (!v_has) {
          v_a1 = v_a1 :+ IhcLinkConfig(
            nDataByte = nDataByte,
            nIdHart = "h" + h1.toString,
            nDepth = 0
          )
        }
      }
      v_a0 = v_a0 :+ v_a1
    }

    v_a0
  }
}

// ******************************
//             CONFIG
// ******************************
case class IhcConfig (
  isSim: Boolean,
  
  nIdHart: Array[String],
  nDataByte: Int,

  nMMapOffset: String,

  hasIn: Array[Array[IhcLinkParams]],
  hasOut: Array[Array[IhcLinkParams]]
) extends IhcParams

case class IhcAbs (
  nMMapOffset: String,

  hasIn: Array[Array[IhcLinkParams]],
  hasOut: Array[Array[IhcLinkParams]]
) extends PeriphAbs {
  def name: String = "Ihc"
}

// ******************************
//             OBJECT
// ******************************
object IhcConfig {
  def apply(
    isSim: Boolean = false,

    nIdHart: Array[String] = Array("h00000000"),

    nDataByte: Int = 4,

    nMMapOffset: String = "h00000000",

    hasIn: Array[Array[IhcLinkParams]] = Array(Array(
      IhcLinkConfig(
        nDataByte = 4,
        nIdHart = "h00000001",
        nDepth = 4
      ),
      IhcLinkConfig(
        nDataByte = 1,
        nIdHart = "h00000002",
        nDepth = 2
      )
    )),
    hasOut: Array[Array[IhcLinkParams]] = Array(Array(
      IhcLinkConfig(
        nDataByte = 8,
        nIdHart = "h00000001",
        nDepth = 4
      ),
      IhcLinkConfig(
        nDataByte = 8,
        nIdHart = "h00000003",
        nDepth = 4
      )
    ))
  ): IhcConfig = new IhcConfig(
    isSim = isSim,

    nIdHart = nIdHart,

    nDataByte = nDataByte,

    nMMapOffset = nMMapOffset,

    hasIn = hasIn,
    hasOut = hasOut
  )

  def apply(
    isSim: Boolean,

    nIdHart: Array[String],

    nDataByte: Int,

    pAbs: IhcAbs
  ): IhcConfig = new IhcConfig(
    isSim = isSim,

    nIdHart = nIdHart,

    nDataByte = nDataByte,

    nMMapOffset = pAbs.nMMapOffset,

    hasIn = pAbs.hasIn,
    hasOut = pAbs.hasOut
  )

  def Default: IhcParams = IhcConfig()
}
