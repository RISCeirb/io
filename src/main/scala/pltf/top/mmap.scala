/*
 * File: mmap.scala                                                            *
 * Created Date: 2023-02-25 09:48:16 pm                                        *
 * Author: Mathieu Escouteloup                                                 *
 * -----                                                                       *
 * Last Modified: 2025-07-25 05:54:42 pm                                       *
 * Modified By: Mathieu Escouteloup                                            *
 * -----                                                                       *
 * License: See LICENSE.md                                                     *
 * Copyright (c) 2025 HerdWare                                                 *
 * -----                                                                       *
 * Description:                                                                *
 */


package herd.io.pltf

import chisel3._
import chisel3.util._

import herd.common.bus._
import herd.common.gen._
import herd.common.mem.milk._
import herd.common.mem.milk.{OP}
import herd.io.pltf.plic._
import herd.io.pltf.swirq._
import herd.io.periph._
import herd.io.periph.advtimer._
import herd.io.periph.timer._
import herd.io.periph.gpio32._
import herd.io.periph.uart._
import herd.io.periph.spi._
import herd.io.periph.i2c._
import herd.io.periph.scan7s._
import herd.io.periph.ps2._
import herd.io.periph.rorng._
import herd.io.periph.memreg._
import herd.io.periph.eth._
import herd.io.periph.d32._


class MMap (p: IOPltfParams) extends Module {
  require((p.pPort.size == 1), "Only one port is available for MMap.")
  require(((p.nDataBit == 32) || (p.nDataBit == 64)), "MMap must have 32 or 64 data bits.")

  val io = IO(new Bundle {        
    val b_port  = Flipped(new MilkIO(p.pPort(0)))

    val b_plic = if (p.usePlic) Some(Flipped(new PeriphMMapIO(p.pPlic))) else None
    val b_swirq = if (p.useSwIrq) Some(Flipped(new PeriphMMapIO(p.pSwIrq))) else None
    val b_padvtimer = MixedVec((0 until p.nPAdvTimer) map {
      pat => Flipped(new PeriphMMapIO(p.pPAdvTimer(pat)))
    })
    val b_ptimer = MixedVec((0 until p.nPTimer) map {
      pt => Flipped(new PeriphMMapIO(p.pPTimer(pt)))
    })
    val b_gpio32 = MixedVec((0 until p.nGpio32) map {
      g32 => Flipped(new PeriphMMapIO(p.pGpio32(g32)))
    })
    val b_uart = MixedVec((0 until p.nUart) map {
      u => Flipped(new PeriphMMapIO(p.pUart(u)))
    })
    val b_spi = MixedVec((0 until p.nSpi) map {
      s => Flipped(new PeriphMMapIO(p.pSpi(s)))
    })
    val b_i2c = MixedVec((0 until p.nI2c) map {
      i => Flipped(new PeriphMMapIO(p.pI2c(i)))
    })
    val b_scan7s = MixedVec((0 until p.nScan7s) map {
      s7 => Flipped(new PeriphMMapIO(p.pScan7s(s7)))
    })
    val b_ps2_kb = MixedVec((0 until p.nPs2Keyboard) map {
      pk => Flipped(new PeriphMMapIO(p.pPs2Keyboard(pk)))
    })
    val b_rorng = MixedVec((0 until p.nRORng) map {
      ro => Flipped(new PeriphMMapIO(p.pRORng(ro)))
    })
    val b_memreg = MixedVec((0 until p.nMemReg) map {
      mr => Flipped(new PeriphMMapIO(p.pMemReg(mr)))
    })
    val b_eth_mac = MixedVec((0 until p.nEthMac) map {
      em => Flipped(new PeriphMMapIO(p.pEthMac(em)))
    })
    val b_d32 = MixedVec((0 until p.nD32) map {
      d32 => Flipped(new PeriphMMapIO(p.pD32(d32)))
    })
  })

  // ******************************
  //     AUTO-CONNECT FUNCTIONS
  // ******************************
  def doDefault(mmapio: PeriphMMapIO): Unit = {
    mmapio.read.en := 0.U 
    mmapio.read.hart := w_req.hart
    mmapio.read.addr := w_req.ctrl.get.addr

    mmapio.write.en := 0.U
    mmapio.write.hart := w_ack.hart
    mmapio.write.addr := w_ack.ctrl.get.addr
    mmapio.write.data := w_wdata   
  }

  def doDefaultArray[T <: PeriphParams](pp: Array[T], mmapio: MixedVec[PeriphMMapIO]): Unit = {
    for (s <- 0 until pp.size) {
      mmapio(s).read.en := 0.U 
      mmapio(s).read.hart := w_req.hart
      mmapio(s).read.addr := w_req.ctrl.get.addr

      mmapio(s).write.en := 0.U
      mmapio(s).write.hart := w_ack.hart
      mmapio(s).write.addr := w_ack.ctrl.get.addr
      mmapio(s).write.data := w_wdata   
    }
  }

  def doReq(pp: PeriphParams, offset: String, mmapio: PeriphMMapIO): Unit = {
    val w_addr = Wire(UInt(p.nAddrBit.W))
    w_addr := p.nAddrBase.U + offset.U

    when (w_req.valid & w_req.ctrl.get.ra & w_req.ctrl.get.addr(p.nAddrBit - 1, pp.nMMapAddrBit) === w_addr(p.nAddrBit - 1, pp.nMMapAddrBit)) {
      mmapio.read.en := w_req_mask
    }       
  }

  def doReqArray[T <: PeriphParams](pp: Array[T], offset: Array[String], mmapio: MixedVec[PeriphMMapIO]): Unit = {
    for (s <- 0 until pp.size) {
      val w_addr = Wire(UInt(p.nAddrBit.W))
      w_addr := p.nAddrBase.U + offset(s).U

      when (w_req.valid & w_req.ctrl.get.ra & w_req.ctrl.get.addr(p.nAddrBit - 1, pp(s).nMMapAddrBit) === w_addr(p.nAddrBit - 1, pp(s).nMMapAddrBit)) {
        mmapio(s).read.en := w_req_mask
      }      
    }
  }

  def doReqArray2[T <: PeriphParams](pp: Array[T], mmapio: MixedVec[PeriphMMapIO]): Unit = {
    for (s <- 0 until pp.size) {
      val w_addr = Wire(UInt(p.nAddrBit.W))
      w_addr := p.nAddrBase.U + pp(s).nMMapOffset.U

      when (w_req.valid & w_req.ctrl.get.ra & w_req.ctrl.get.addr(p.nAddrBit - 1, pp(s).nMMapAddrBit) === w_addr(p.nAddrBit - 1, pp(s).nMMapAddrBit)) {
        mmapio(s).read.en := w_req_mask
      }      
    }
  }

  def doAck(pp: PeriphParams, offset: String, mmapio: PeriphMMapIO): Unit = {
    val w_addr = Wire(UInt(p.nAddrBit.W))
    w_addr := p.nAddrBase.U + offset.U

    when (w_ack.ctrl.get.addr(p.nAddrBit - 1, pp.nMMapAddrBit) === w_addr(p.nAddrBit - 1, pp.nMMapAddrBit)) {
      w_rdata := mmapio.read.data

      if (!p.readOnly) {
        when (w_ack.valid & ~w_ack_pwait & w_ack.ctrl.get.wa) {
          mmapio.write.en := w_ack_mask
        }
      }
    }   
  }

  def doAckArray[T <: PeriphParams](pp: Array[T], offset: Array[String], mmapio: MixedVec[PeriphMMapIO]): Unit = {
    for (s <- 0 until pp.size) {
      val w_addr = Wire(UInt(p.nAddrBit.W))
      w_addr := p.nAddrBase.U + offset(s).U

      when (w_ack.ctrl.get.addr(p.nAddrBit - 1, pp(s).nMMapAddrBit) === w_addr(p.nAddrBit - 1, pp(s).nMMapAddrBit)) {
        w_rdata := mmapio(s).read.data

        if (!p.readOnly) {
          when (w_ack.valid & ~w_ack_pwait & w_ack.ctrl.get.wa) {
            mmapio(s).write.en := w_ack_mask
          }
        }
      }      
    }
  }

  def doAckArray2[T <: PeriphParams](pp: Array[T], mmapio: MixedVec[PeriphMMapIO]): Unit = {
    for (s <- 0 until pp.size) {
      val w_addr = Wire(UInt(p.nAddrBit.W))
      w_addr := p.nAddrBase.U + pp(s).nMMapOffset.U

      when (w_ack.ctrl.get.addr(p.nAddrBit - 1, pp(s).nMMapAddrBit) === w_addr(p.nAddrBit - 1, pp(s).nMMapAddrBit)) {
        w_rdata := mmapio(s).read.data

        if (!p.readOnly) {
          when (w_ack.valid & ~w_ack_pwait & w_ack.ctrl.get.wa) {
            mmapio(s).write.en := w_ack_mask
          }
        }
      }      
    }
  }

  val m_req = Module(new MilkReqInBack(p.pPort(0), p.useReqReg))
  val m_ack = Module(new GenReg(p, new MilkReqBus(p.pPort(0)), UInt(p.nDataBit.W), true, false, false, true))

  val w_req = Wire(new GenVBus(p, new MilkReqBus(p.pPort(0)), UInt(0.W)))
  val w_ack = Wire(new GenVBus(p, new MilkReqBus(p.pPort(0)), UInt(p.nDataBit.W)))  

  val w_rdata = Wire(UInt(p.nDataBit.W))
  val w_wdata = Wire(UInt(p.nDataBit.W))  

  // ******************************
  //          DEFAULT I/Os
  // ******************************
  if (p.usePlic) {
    doDefault                       (                 io.b_plic.get   )
  }  
  if (p.useSwIrq) {
    doDefault                       (                 io.b_swirq.get   )
  }  
  doDefaultArray  [AdvTimerParams     ] (p.pPAdvTimer,    io.b_padvtimer  )
  doDefaultArray  [TimerParams        ] (p.pPTimer,       io.b_ptimer     )
  doDefaultArray  [Gpio32Params       ] (p.pGpio32,       io.b_gpio32     )
  doDefaultArray  [SpiParams          ] (p.pSpi,          io.b_spi        )
  doDefaultArray  [UartParams         ] (p.pUart,         io.b_uart       )
  doDefaultArray  [I2cParams          ] (p.pI2c,          io.b_i2c        )
  doDefaultArray  [Scan7sParams       ] (p.pScan7s,       io.b_scan7s     )
  doDefaultArray  [Ps2KeyboardParams  ] (p.pPs2Keyboard,  io.b_ps2_kb     )
  doDefaultArray  [RORngParams        ] (p.pRORng,        io.b_rorng      )
  doDefaultArray  [MemRegParams       ] (p.pMemReg,       io.b_memreg     )
  doDefaultArray  [EthMacParams       ] (p.pEthMac,       io.b_eth_mac    )
  doDefaultArray  [D32Params          ] (p.pD32,          io.b_d32        )

  // ******************************
  //              REQ
  // ******************************  
  val w_req_wait = Wire(Bool())  

  val w_req_wwait = Wire(Bool())
  val w_req_await = Wire(Bool())

  val w_req_mask = Wire(UInt(p.nDataByte.W))

  // ------------------------------
  //             PORT
  // ------------------------------
  m_req.io.b_port <> io.b_port.req

  m_req.io.b_out.ready := ~w_req_wait & ~w_req_await

  w_req.valid := m_req.io.b_out.valid
  w_req.hart := m_req.io.b_out.hart
  w_req.ctrl.get := m_req.io.b_out.ctrl.get
  if (p.readOnly) w_req.ctrl.get.op := OP.R
  w_req_mask := SIZE.toMask(p.nDataByte, w_req.ctrl.get.size)

  // ------------------------------
  //             WAIT
  // ------------------------------  
  if (p.readOnly) {
    w_req_wwait := false.B
  } else {
    w_req_wwait := m_ack.io.o_reg.valid & m_ack.io.o_reg.ctrl.get.wa & w_req.ctrl.get.ra 
  }  

  w_req_wait := w_req_wwait

  // ------------------------------
  //             READ
  // ------------------------------
  if (p.usePlic) {
    doReq                       (p.pPlic,         p.nPlicOffset,        io.b_plic.get   )
  }
  if (p.useSwIrq) {
    doReq                       (p.pSwIrq,        p.nSwIrqOffset,       io.b_swirq.get   )
  }
  doReqArray  [AdvTimerParams     ] (p.pPAdvTimer,    p.nPAdvTimerOffset,   io.b_padvtimer  )
  doReqArray  [TimerParams        ] (p.pPTimer,       p.nPTimerOffset,      io.b_ptimer     )
  doReqArray2 [Gpio32Params       ] (p.pGpio32,       io.b_gpio32     )
  doReqArray2 [SpiParams          ] (p.pSpi,          io.b_spi        )
  doReqArray2 [UartParams         ] (p.pUart,         io.b_uart       )
  doReqArray2 [I2cParams          ] (p.pI2c,          io.b_i2c        )
  doReqArray2 [Scan7sParams       ] (p.pScan7s,       io.b_scan7s     )
  doReqArray2 [Ps2KeyboardParams  ] (p.pPs2Keyboard,  io.b_ps2_kb     )
  doReqArray2 [RORngParams        ] (p.pRORng,        io.b_rorng      )
  doReqArray2 [MemRegParams       ] (p.pMemReg,       io.b_memreg     )
  doReqArray  [EthMacParams       ] (p.pEthMac,       p.nEthMacOffset,      io.b_eth_mac    )
  doReqArray2 [D32Params          ] (p.pD32,          io.b_d32        )

  // ******************************
  //             ACK
  // ******************************  
  val w_ack_pwait = Wire(Bool())
  val w_milk_wwait = Wire(Bool())
  val w_milk_rwait = Wire(Bool())

  val w_ack_mask = Wire(UInt(p.nDataByte.W))

  val r_ack_rdata_av = RegInit(false.B)
  val r_ack_rdata = Reg(UInt((p.nDataByte * 8).W))

  val w_ack_rdata_av = Wire(Bool())
  val w_ack_rdata = Wire(UInt((p.nDataByte * 8).W))

  w_ack_rdata_av := r_ack_rdata_av
  w_ack_rdata := r_ack_rdata
  
  // ------------------------------
  //           REGISTER
  // ------------------------------  
  for (h <- 0 until p.nHart) {
    m_ack.io.i_flush(h) := false.B
  }

  w_req_await := ~m_ack.io.b_in.ready
  m_ack.io.b_in.valid := w_req.valid & ~w_req_wait
  m_ack.io.b_in.hart := w_req.hart
  m_ack.io.b_in.ctrl.get := w_req.ctrl.get
  m_ack.io.b_in.data.get := w_rdata

  m_ack.io.b_out.ready := ~w_ack_pwait
  w_ack.valid := m_ack.io.b_out.valid
  w_ack.hart := m_ack.io.b_out.hart
  w_ack.ctrl.get := m_ack.io.b_out.ctrl.get
  w_ack.data.get := m_ack.io.b_out.data.get
  w_ack_mask := SIZE.toMask(p.nDataByte, w_ack.ctrl.get.size)

  // ------------------------------
  //             PORT
  // ------------------------------
  val m_wmilk = if (!p.readOnly) Some(Module(new MilkDataInBack(p.pPort(0), false))) else None
  
  // Write
  if (!p.readOnly) {
    m_wmilk.get.io.b_port <> io.b_port.write

    m_wmilk.get.io.b_out.ready := w_ack.valid & w_ack.ctrl.get.wa

    w_wdata := m_wmilk.get.io.b_out.data.get

  } else {
    io.b_port.write.ready := false.B    
    w_wdata := DontCare
  }

  // Read
  w_rdata := DontCare

  io.b_port.read.valid := w_ack.valid & w_ack.ctrl.get.ra
  io.b_port.read.hart := w_ack.hart 
  io.b_port.read.data := w_rdata 

  // ------------------------------
  //       READ DATA / WRITE
  // ------------------------------
  if (p.usePlic) {
    doAck                       (p.pPlic,         p.nPlicOffset,        io.b_plic.get   )
  }
  if (p.useSwIrq) {
    doAck                       (p.pSwIrq,        p.nSwIrqOffset,       io.b_swirq.get   )
  }
  doAckArray  [AdvTimerParams     ] (p.pPAdvTimer,    p.nPAdvTimerOffset,   io.b_padvtimer  )
  doAckArray  [TimerParams        ] (p.pPTimer,       p.nPTimerOffset,      io.b_ptimer     )
  doAckArray2 [Gpio32Params       ] (p.pGpio32,       io.b_gpio32     )
  doAckArray2 [SpiParams          ] (p.pSpi,          io.b_spi        )
  doAckArray2 [UartParams         ] (p.pUart,         io.b_uart       )
  doAckArray2 [I2cParams          ] (p.pI2c,          io.b_i2c        )
  doAckArray2 [Scan7sParams       ] (p.pScan7s,       io.b_scan7s     )
  doAckArray2 [Ps2KeyboardParams  ] (p.pPs2Keyboard,  io.b_ps2_kb     )
  doAckArray2 [RORngParams        ] (p.pRORng,        io.b_rorng      )
  doAckArray2 [MemRegParams       ] (p.pMemReg,       io.b_memreg     )
  doAckArray  [EthMacParams       ] (p.pEthMac,       p.nEthMacOffset,      io.b_eth_mac    )
  doAckArray2 [D32Params          ] (p.pD32,          io.b_d32        )

  when (r_ack_rdata_av) {
    r_ack_rdata_av := w_ack_pwait
    w_rdata := r_ack_rdata
  }

  // ------------------------------
  //             WAIT
  // ------------------------------
  if (!p.readOnly) w_milk_wwait := w_ack.ctrl.get.wa & ~m_wmilk.get.io.b_out.valid else w_milk_wwait := false.B
  w_milk_rwait := w_ack.ctrl.get.ra & ~io.b_port.read.ready

  w_ack_pwait := w_ack.valid & (w_milk_wwait | w_milk_rwait)

  // ******************************
  //           SIMULATION
  // ******************************  
  if (p.isSim) {
    dontTouch(io.b_port)
  } 
}

object MMap extends App {
  _root_.circt.stage.ChiselStage.emitSystemVerilog(
    new MMap(IOPltfConfig.Default),
    firtoolOpts = Array.concat(
      Array(
        "--disable-all-randomization",
        "--strip-debug-info",
        "--split-verilog"
      ),
      args
    )      
  )
}