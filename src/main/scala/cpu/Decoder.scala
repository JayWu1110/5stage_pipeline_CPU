package cpu

import chisel3._
import chisel3.util._
import cpu.OP_TYPES._


class Decoder_io extends Bundle {
    /// TODO ///
    val instr = Input(UInt(32.W))
    val imm = Output(UInt(32.W)) // connect to imm in Alu.scala
    val ctrlSignal = Output(new CtrlSignal()) // from Bundle.scala
    val regAddr = Output(new RegAddr()) // from Bundle.scala
}

class Decoder extends Module {
    val io = IO(new Decoder_io())

    /// TODO ///
    // extract fields from instruction
    val opcode = io.instr(6,0)
    val rd = io.instr(11, 7)
    val funct3 = io.instr(14, 12)
    val rs1 = io.instr(19, 15)
    val rs2 = io.instr(24, 20)
    val funct7 = io.instr(31, 25)

    // immediate generator
    // immediate extraction (I-type)
    val imm_i = io.instr(31, 20)
    // immediate extraction (S-type)
    val imm_s = Cat(io.instr(31, 25), io.instr(11, 7))
    // immediate extraction (B-type)
    val imm_b = Cat(io.instr(31), io.instr(7), io.instr(30, 25), io.instr(11, 8))
    // immediate extraction (U-type)
    val imm_u = io.instr(31, 12)
    // immediate extraction (J-type)
    val imm_j = Cat(io.instr(31), io.instr(19, 12), io.instr(20), io.instr(30, 21), 0.U(1.W))

    // default values
    io.ctrlSignal.ctrlJump := false.B
    io.ctrlSignal.ctrlBranch := false.B
    io.ctrlSignal.ctrlRegWrite := false.B
    io.ctrlSignal.ctrlMemRead := false.B
    io.ctrlSignal.ctrlMemWrite := false.B
    io.ctrlSignal.ctrlALUSrc := false.B
    io.ctrlSignal.ctrlALUOp := OP_NOP
    io.ctrlSignal.ctrlMemToReg := false.B

    io.regAddr.rs1_addr := rs1
    io.regAddr.rs2_addr := rs2
    io.regAddr.rd_addr := rd

    io.imm := 0.U

    // TODO ///
    // decode based on opcode
    switch(opcode) {
        // R-type: ADD, SUB, AND, OR, XOR, SLT, SLL, SRL, SRA
        is("b0110011".U) {
            io.ctrlSignal.ctrlRegWrite := true.B
            io.ctrlSignal.ctrlALUSrc := false.B // use rs2
            io.ctrlSignal.ctrlMemWrite := false.B
            
            when(funct7 === "b0000000".U) {
                when(funct3 === "b000".U) {
                    io.ctrlSignal.ctrlALUOp := OP_ADD
                }
                .elsewhen(funct3 === "b001".U) {
                    io.ctrlSignal.ctrlALUOp := OP_SLL
                }
                .elsewhen(funct3 === "b010".U) {
                    io.ctrlSignal.ctrlALUOp := OP_SLT
                }
                .elsewhen(funct3 === "b100".U) {
                    io.ctrlSignal.ctrlALUOp := OP_XOR
                }
                .elsewhen(funct3 === "b101".U) {
                    io.ctrlSignal.ctrlALUOp := OP_SRL
                }
                .elsewhen(funct3 === "b110".U) {
                    io.ctrlSignal.ctrlALUOp := OP_OR
                }
                .elsewhen(funct3 === "b111".U) {
                    io.ctrlSignal.ctrlALUOp := OP_AND
                }
            }
            .elsewhen(funct7 === "b0100000".U) {
                when(funct3 === "b000".U) {
                    io.ctrlSignal.ctrlALUOp := OP_SUB
                }
                .elsewhen(funct3 === "b101".U) {
                    io.ctrlSignal.ctrlALUOp := OP_SRA
                }
            }
        }
        
        // I-type: ADDI, SLTI, SLLI, SRLI, SRAI, except JALR and LW
        is("b0010011".U) {
            io.ctrlSignal.ctrlRegWrite := true.B
            io.ctrlSignal.ctrlALUSrc := true.B // use immediate
            io.imm := Cat(Fill(20, imm_i(11)), imm_i)  // 12 bits sign-extend to 32 bits
            
            when(funct3 === "b000".U) {
                io.ctrlSignal.ctrlALUOp := OP_ADD
            }
            .elsewhen(funct3 === "b001".U) {
                io.ctrlSignal.ctrlALUOp := OP_SLL
            }
            .elsewhen(funct3 === "b101".U) {
                when(funct7 === "b0000000".U) {
                    io.ctrlSignal.ctrlALUOp := OP_SRL
                }
                .elsewhen(funct7 === "b0100000".U) {
                    io.ctrlSignal.ctrlALUOp := OP_SRA
                }
            }
            .elsewhen(funct3 === "b010".U) {
                io.ctrlSignal.ctrlALUOp := OP_SLT
            }
        }
        
        // S-type: SW
        is("b0100011".U) {
            io.ctrlSignal.ctrlMemWrite := true.B
            io.ctrlSignal.ctrlALUSrc := true.B // use immediate
            io.ctrlSignal.ctrlALUOp := OP_ADD
            io.imm := Cat(Fill(20, imm_s(11)), imm_s) // 12 bits sign-extend to 32 bits
        }
        
        // B-type: BEQ, BNE, BLT, BGE
        is("b1100011".U) {
            io.ctrlSignal.ctrlBranch := true.B
            io.ctrlSignal.ctrlALUSrc := false.B
            io.imm := Cat(Fill(19, imm_b(11)), imm_b, 0.U(1.W))  // 12 bits sign-extend to 32 bits
            
            when(funct3 === "b000".U) {
                io.ctrlSignal.ctrlALUOp := OP_BEQ
            }
            .elsewhen(funct3 === "b001".U) {
                io.ctrlSignal.ctrlALUOp := OP_BNE
            }
            .elsewhen(funct3 === "b100".U) {
                io.ctrlSignal.ctrlALUOp := OP_BLT
            }
            .elsewhen(funct3 === "b101".U) {
                io.ctrlSignal.ctrlALUOp := OP_BGE
            }
        }
        
        // U-type: LUI, AUIPC
        is("b0110111".U) {  // LUI
            io.ctrlSignal.ctrlRegWrite := true.B
            io.ctrlSignal.ctrlALUOp := OP_LUI
            io.imm := imm_u << 12
        }
        is("b0010111".U) {  // AUIPC
            io.ctrlSignal.ctrlRegWrite := true.B
            io.ctrlSignal.ctrlALUOp := OP_AUIPC
            io.imm := imm_u << 12
        }
        
        // J-type: JAL
        is("b1101111".U) {
            io.ctrlSignal.ctrlJump := true.B
            io.ctrlSignal.ctrlRegWrite := true.B
            io.ctrlSignal.ctrlALUOp := OP_JAL
            io.imm := Cat(Fill(11, imm_j(20)), imm_j)  // 21 bits sign-extend to 32 bits
        }
        
        // I-type: JALR, LW
        is("b1100111".U) {  // JALR
            io.ctrlSignal.ctrlJump := true.B
            io.ctrlSignal.ctrlRegWrite := true.B
            io.ctrlSignal.ctrlALUSrc := true.B // use immediate
            io.ctrlSignal.ctrlALUOp := OP_JALR
            io.imm := Cat(Fill(20, imm_i(11)), imm_i)  // 12 bits sign-extend to 32 bits
        }
        is("b0000011".U) {  // LW
            io.ctrlSignal.ctrlRegWrite := true.B
            io.ctrlSignal.ctrlMemRead := true.B
            io.ctrlSignal.ctrlALUSrc := true.B // use immediate
            io.ctrlSignal.ctrlALUOp := OP_ADD
            io.ctrlSignal.ctrlMemToReg := true.B
            io.imm := Cat(Fill(20, imm_i(11)), imm_i)  // 12 bits sign-extend to 32 bits
        }
    }
}