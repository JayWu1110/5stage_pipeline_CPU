package cpu

import chisel3._
import chisel3.util._

class PCHandle_io extends Bundle {
    /// TODO /// 
    val pc_next = Output(UInt(32.W))
    val to_branch = Input(Bool())
    val jump_addr = Input(UInt(32.W))
    val stall = Input(Bool())
}

class PCHandle extends Module {
    val io = IO(new PCHandle_io())  

    val pc = RegInit(UInt(32.W), 0.U) 
    
    /// TODO ///
    // calculate next PC
    val pc_next = Mux(io.to_branch, io.jump_addr + 4.U, pc + 4.U)

    // update pc register - don't update when stalling
    pc := Mux(io.stall, pc, pc_next)

    // output next pc value
    io.pc_next := Mux(io.to_branch, io.jump_addr, pc)

}
