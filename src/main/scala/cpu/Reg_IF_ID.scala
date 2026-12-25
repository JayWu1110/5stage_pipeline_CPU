package cpu

/// TODO ///
// you may need regs between stages for pipeline
import chisel3._
import chisel3.util._   

class Reg_IF_ID_io extends Bundle {
    val instr_in = Input(UInt(32.W))
    val pc_in = Input(UInt(32.W))
    val stall = Input(Bool()) 
    val flush = Input(Bool())
    val instr_out = Output(UInt(32.W))
    val pc_out = Output(UInt(32.W))
}

class Reg_IF_ID extends Module {
    val io = IO(new Reg_IF_ID_io())

    val instr_reg = RegInit(UInt(32.W), 0.U)
    val pc_reg = RegInit(UInt(32.W), 0.U)

    // if stall is true, hold the current values
    when(io.flush) {
        instr_reg := "h00000013".U // Flush to NOP (addi x0, x0, 0)
        pc_reg := 0.U    
    } .elsewhen(!io.stall) {
        instr_reg := io.instr_in
        pc_reg := io.pc_in
    }

    // output values
    io.instr_out := instr_reg
    io.pc_out := pc_reg
}
