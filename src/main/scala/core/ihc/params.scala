/*
 * File: params.scala                                                          *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-02-28 04:30:52 pm                                       *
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


trait IhcParams extends PeriphParams {
  def isSim: Boolean

  def nIdHart: Array[String]
  def nHart: Int = nIdHart.size
  def nDataByte: Int

  def useMMap: Boolean = true
  def nMMapOffset: String = ""
  def nMMapByte: Int = ADDR.RANGE

  def hasIn: Array[Array[IhcLinkParams]]
  def nIn: Array[Int] = {
    var n: Array[Int] = Array.fill(nHart)(0)
    for (h <- 0 until nHart) {
      n(h) = hasIn(h).size
    }
    n
  }
  def nInIdHart: Array[String] = {
    var id: Array[String] = Array() 
     
    for (h <- 0 until nHart) {
      id = id :+ "h00000000"
      var num: Int = 0

      for (l <- hasIn(h)) {
        if (BigInt(l.nIdHart.substring(1), 16).toInt > num) {
          num = BigInt(l.nIdHart.substring(1), 16).toInt
          id(h) = l.nIdHart
        }
      }
    }

    id
  }
  def nInHart: Array[Int] = {
    var n: Array[Int] = Array()

    for (h <- 0 until nHart) {
      n = n :+ BigInt(nInIdHart(h).substring(1), 16).toInt + 1
    }

    n
  }
  def pIn: Array[Array[IhcLinkParams]] = {
    var a0: Array[Array[IhcLinkParams]] = Array()

    for (h0 <- 0 until nHart) {
      var a1: Array[IhcLinkParams] = Array()

      for (h1 <- 0 until nInHart(h0)) {
        var has: Boolean = false

        for (l <- hasIn(h0)) {
          if (!has && BigInt(l.nIdHart.substring(1), 16).toInt == h1) {
            has = true
            a1 = a1 :+ l
          }
        }

        if (!has) {
          a1 = a1 :+ IhcLinkConfig(
            nDataByte = nDataByte,
            nIdHart = "h" + h1.toString,
            nDepth = 0
          )
        }
      }
      a0 = a0 :+ a1
    }

    a0
  }

  def hasOut: Array[Array[IhcLinkParams]]
  def nOut: Array[Int] = {
    var n: Array[Int] = Array.fill(nHart)(0)
    for (h <- 0 until nHart) {
      n(h) = hasOut(h).size
    }
    n
  }
  def nOutHartId: Array[String] = {
    var id: Array[String] = Array() 
     
    for (h <- 0 until nHart) {
      id = id :+ "h00000000"
      var num: Int = 0

      for (l <- hasOut(h)) {
        if (BigInt(l.nIdHart.substring(1), 16).toInt > num) {
          num = BigInt(l.nIdHart.substring(1), 16).toInt
          id(h) = l.nIdHart
        }
      }
    }

    id
  }
  def nOutHart: Array[Int] = {
    var n: Array[Int] = Array()

    for (h <- 0 until nHart) {
      n = n :+ BigInt(nOutHartId(h).substring(1), 16).toInt + 1
    }

    n
  }
  def pOut: Array[Array[IhcLinkParams]] = {
    var a0: Array[Array[IhcLinkParams]] = Array()

    for (h0 <- 0 until nHart) {
      var a1: Array[IhcLinkParams] = Array()

      for (h1 <- 0 until nOutHart(h0)) {
        var has: Boolean = false

        for (l <- hasOut(h0)) {
          if (!has && BigInt(l.nIdHart.substring(1), 16).toInt == h1) {
            has = true
            a1 = a1 :+ l
          }
        }

        if (!has) {
          a1 = a1 :+ IhcLinkConfig(
            nDataByte = nDataByte,
            nIdHart = "h" + h1.toString,
            nDepth = 0
          )
        }
      }
      a0 = a0 :+ a1
    }

    a0
  }
}

case class IhcConfig (
  isSim: Boolean,
  
  nIdHart: Array[String],
  nDataByte: Int,
  
  hasIn: Array[Array[IhcLinkParams]],
  hasOut: Array[Array[IhcLinkParams]]
) extends IhcParams
