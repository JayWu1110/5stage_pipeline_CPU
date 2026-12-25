package cpu

import chisel3._
import chisel3.util._

class Reg_EX_MEM_io extends Bundle {
    // take input from EX stage
    val pc_in = Input(UInt(32.W))
    val instr_in = Input(UInt(32.W))
    val ctrlMemRead_in = Input(Bool())
    val ctrlMemWrite_in = Input(Bool())
    val ctrlMemToReg_in = Input(Bool())
    val ctrlRegWrite_in = Input(Bool())
    val alu_result_in = Input(UInt(32.W))
    val rs2_data_in = Input(UInt(32.W))
    val rd_addr_in = Input(UInt(5.W))
    val rs2_addr_in = Input(UInt(5.W))
    
    // output to MEM stage
    val pc_out = Output(UInt(32.W))
    val instr_out = Output(UInt(32.W))
    val ctrlMemRead_out = Output(Bool())
    val ctrlMemWrite_out = Output(Bool())
    val ctrlMemToReg_out = Output(Bool())
    val ctrlRegWrite_out = Output(Bool())
    val alu_result_out = Output(UInt(32.W))
    val rs2_data_out = Output(UInt(32.W))
    val rd_addr_out = Output(UInt(5.W))
    val rs2_addr_out = Output(UInt(5.W))
}

class Reg_EX_MEM extends Module {
    val io = IO(new Reg_EX_MEM_io())

    val pc_reg = RegInit(UInt(32.W), 0.U)
    val instr_reg = RegInit(UInt(32.W), 0.U)
    val ctrlMemRead_reg = RegInit(false.B)
    val ctrlMemWrite_reg = RegInit(false.B)
    val ctrlMemToReg_reg = RegInit(false.B)
    val ctrlRegWrite_reg = RegInit(Bool(), false.B)
    val alu_result_reg = RegInit(UInt(32.W), 0.U)
    val rs2_data_reg = RegInit(UInt(32.W), 0.U)
    val rd_addr_reg = RegInit(UInt(5.W), 0.U)
    val rs2_addr_reg = RegInit(UInt(5.W), 0.U)

    // update registers
    pc_reg := io.pc_in
    instr_reg := io.instr_in
    ctrlMemRead_reg := io.ctrlMemRead_in
    ctrlMemWrite_reg := io.ctrlMemWrite_in
    ctrlMemToReg_reg := io.ctrlMemToReg_in
    ctrlRegWrite_reg := io.ctrlRegWrite_in
    alu_result_reg := io.alu_result_in
    rs2_data_reg := io.rs2_data_in
    rd_addr_reg := io.rd_addr_in
    rs2_addr_reg := io.rs2_addr_in

    // output
    io.pc_out := pc_reg
    io.instr_out := instr_reg
    io.ctrlMemRead_out := ctrlMemRead_reg
    io.ctrlMemWrite_out := ctrlMemWrite_reg
    io.ctrlMemToReg_out := ctrlMemToReg_reg
    io.ctrlRegWrite_out := ctrlRegWrite_reg
    io.alu_result_out := alu_result_reg
    io.rs2_data_out := rs2_data_reg
    io.rd_addr_out := rd_addr_reg
    io.rs2_addr_out := rs2_addr_reg
}