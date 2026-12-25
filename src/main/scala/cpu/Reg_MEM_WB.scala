package cpu

import chisel3._
import chisel3.util._

class Reg_MEM_WB_io extends Bundle {
    // input from MEM stage
    val pc_in = Input(UInt(32.W))
    val instr_in = Input(UInt(32.W))
    val ctrlRegWrite_in = Input(Bool())
    val ctrlMemToReg_in = Input(Bool())
    val mem_data_in = Input(UInt(32.W))
    val alu_result_in = Input(UInt(32.W))
    val rd_addr_in = Input(UInt(5.W))
    
    // output to WB stage
    val pc_out = Output(UInt(32.W))
    val instr_out = Output(UInt(32.W))
    val ctrlRegWrite_out = Output(Bool())
    val ctrlMemToReg_out = Output(Bool())
    val mem_data_out = Output(UInt(32.W))
    val alu_result_out = Output(UInt(32.W))
    val rd_addr_out = Output(UInt(5.W))
}

class Reg_MEM_WB extends Module {
    val io = IO(new Reg_MEM_WB_io())

    val pc_reg = RegInit(UInt(32.W), 0.U)
    val instr_reg = RegInit(UInt(32.W), 0.U)
    val ctrlRegWrite_reg = RegInit(false.B)
    val ctrlMemToReg_reg = RegInit(false.B)
    val mem_data_reg = RegInit(UInt(32.W), 0.U)
    val alu_result_reg = RegInit(UInt(32.W), 0.U)
    val rd_addr_reg = RegInit(UInt(5.W), 0.U)

    // update registers
    pc_reg := io.pc_in
    instr_reg := io.instr_in
    ctrlRegWrite_reg := io.ctrlRegWrite_in
    ctrlMemToReg_reg := io.ctrlMemToReg_in
    mem_data_reg := io.mem_data_in
    alu_result_reg := io.alu_result_in
    rd_addr_reg := io.rd_addr_in

    // output values
    io.pc_out := pc_reg
    io.instr_out := instr_reg
    io.ctrlRegWrite_out := ctrlRegWrite_reg
    io.ctrlMemToReg_out := ctrlMemToReg_reg
    io.mem_data_out := io.mem_data_in
    io.alu_result_out := alu_result_reg
    io.rd_addr_out := rd_addr_reg
}