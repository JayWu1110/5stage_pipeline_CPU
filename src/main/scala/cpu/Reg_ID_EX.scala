package cpu

import chisel3._
import chisel3.util._

class Reg_ID_EX_io extends Bundle {
    // take input from ID stage
    val pc_in = Input(UInt(32.W))
    val instr_in = Input(UInt(32.W))
    val ctrlSignal_in = Input(new CtrlSignal())
    val rs1_data_in = Input(UInt(32.W))
    val rs2_data_in = Input(UInt(32.W))
    val imm_in = Input(UInt(32.W))
    val rd_addr_in = Input(UInt(5.W))
    val rs1_addr_in = Input(UInt(5.W))
    val rs2_addr_in = Input(UInt(5.W))
    
    // output to EX stage
    val pc_out = Output(UInt(32.W))
    val instr_out = Output(UInt(32.W))
    val ctrlSignal_out = Output(new CtrlSignal())
    val rs1_data_out = Output(UInt(32.W))
    val rs2_data_out = Output(UInt(32.W))
    val imm_out = Output(UInt(32.W))
    val rd_addr_out = Output(UInt(5.W))
    val rs1_addr_out = Output(UInt(5.W))
    val rs2_addr_out = Output(UInt(5.W))
}

class Reg_ID_EX extends Module {
    val io = IO(new Reg_ID_EX_io())

    val pc_reg = RegInit(UInt(32.W), 0.U)
    val instr_reg = RegInit(UInt(32.W), 0.U)
    val ctrlSignal_reg = RegInit(0.U.asTypeOf(new CtrlSignal()))
    val rs1_data_reg = RegInit(UInt(32.W), 0.U)
    val rs2_data_reg = RegInit(UInt(32.W), 0.U)
    val imm_reg = RegInit(UInt(32.W), 0.U)
    val rd_addr_reg = RegInit(UInt(5.W), 0.U)
    val rs1_addr_reg = RegInit(UInt(5.W), 0.U)
    val rs2_addr_reg = RegInit(UInt(5.W), 0.U)

    // update registers
    pc_reg := io.pc_in
    instr_reg := io.instr_in
    ctrlSignal_reg := io.ctrlSignal_in
    rs1_data_reg := io.rs1_data_in
    rs2_data_reg := io.rs2_data_in
    imm_reg := io.imm_in
    rd_addr_reg := io.rd_addr_in
    rs1_addr_reg := io.rs1_addr_in
    rs2_addr_reg := io.rs2_addr_in

    // output values
    io.pc_out := pc_reg
    io.instr_out := instr_reg
    io.ctrlSignal_out := ctrlSignal_reg
    io.rs1_data_out := rs1_data_reg
    io.rs2_data_out := rs2_data_reg
    io.imm_out := imm_reg
    io.rd_addr_out := rd_addr_reg
    io.rs1_addr_out := rs1_addr_reg
    io.rs2_addr_out := rs2_addr_reg
}