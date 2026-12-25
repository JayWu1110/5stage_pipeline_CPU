package cpu

import chisel3._
import chisel3.util._
import chisel3.stage.{ChiselStage, ChiselGeneratorAnnotation}
import firrtl.options.TargetDirAnnotation

// io for testbench to access
class Core_io extends Bundle {
    // for debugging
    val pc = Output(UInt(32.W))
    val inst = Output(UInt(32.W))
    val wb_result = Output(UInt(32.W))
    // for grading, DO NOT MODIFY
    val peek_write = Output(Bool())
    val peek_addr = Output(UInt(32.W))
    val peek_data = Output(UInt(32.W))
}

class Core extends Module {
    val io = IO(new Core_io())
    val pipeline_mode = sys.env.getOrElse("PIPELINE", "0") == "1"

    // instantiate all the modules
    val pc_handle = Module(new PCHandle())
    val inst_mem = Module(new InstMem())
    val decoder = Module(new Decoder())
    val reg_file = Module(new Regfile())
    val alu = Module(new Alu())
    val data_mem = Module(new DataMem())
    
    // instantiate all pipeline registers
    val reg_if_id = Module(new Reg_IF_ID())
    val reg_id_ex = Module(new Reg_ID_EX())
    val reg_ex_mem = Module(new Reg_EX_MEM())
    val reg_mem_wb = Module(new Reg_MEM_WB())

    /// TODO ///
    // connect all the modules here

    // IF stage: PCHandle → InstMem → Reg_IF_ID
    
    // Flush IF/ID when branch is taken (current cycle) or was taken (previous cycle)
    val should_flush = alu.io.to_branch
    
    // ID stage: Reg_IF_ID → Decoder (decoder is combinatorial, ready immediately)
    decoder.io.instr := reg_if_id.io.instr_out
    
    // Extract rs1 and rs2 addresses directly from IF/ID instruction
    val if_id_rs1_addr = reg_if_id.io.instr_out(19, 15)
    val if_id_rs2_addr = reg_if_id.io.instr_out(24, 20)
    
    // Load-Use Hazard Detection (must be done early before using stall)
    // If the instruction in EX stage (Reg_ID_EX) is LW and its destination matches 
    // rs1 or rs2 of the instruction in ID stage (Reg_IF_ID),
    // we need to stall for one cycle
    val load_use_hazard_rs1 = reg_id_ex.io.ctrlSignal_out.ctrlMemRead && 
                              (reg_id_ex.io.rd_addr_out === if_id_rs1_addr) &&
                              (if_id_rs1_addr =/= 0.U)
    val load_use_hazard_rs2 = reg_id_ex.io.ctrlSignal_out.ctrlMemRead && 
                              (reg_id_ex.io.rd_addr_out === if_id_rs2_addr) &&
                              (if_id_rs2_addr =/= 0.U)
    
    val load_use_hazard = load_use_hazard_rs1 || load_use_hazard_rs2
    
    // no structural hazard 
    val structural_hazard = false.B
    
    val stall = load_use_hazard || structural_hazard
    
    // if Branch/Jump (should_flush) occurs, cancel Stall
    val final_stall = stall && !should_flush

    // Now setup PC handling with stall signal
    pc_handle.io.to_branch := alu.io.to_branch
    pc_handle.io.jump_addr := alu.io.jump_addr
    
    // final_stall
    pc_handle.io.stall := final_stall
    
    inst_mem.io.addr := Mux(final_stall, pc_handle.io.pc_next - 4.U, pc_handle.io.pc_next)//pc_handle.io.pc_next
    
    reg_if_id.io.pc_in := RegNext(pc_handle.io.pc_next)//pc_handle.io.pc_next//

    reg_if_id.io.flush := should_flush

    reg_if_id.io.instr_in := inst_mem.io.inst
    
    // 使用 final_stall
    reg_if_id.io.stall := final_stall
    
    // Register file address setup
    reg_file.io.reg_addr.rs1_addr := decoder.io.regAddr.rs1_addr  // read rs1 in ID stage
    reg_file.io.reg_addr.rs2_addr := decoder.io.regAddr.rs2_addr  // read rs2 in ID stage
    reg_file.io.reg_addr.rd_addr := reg_mem_wb.io.rd_addr_out     // rd address from MEM/WB stage for write back
    
    // Calculate WB data early for forwarding
    val wb_data = Mux(reg_mem_wb.io.ctrlMemToReg_out, reg_mem_wb.io.mem_data_out, reg_mem_wb.io.alu_result_out)
    
    // ID stage forwarding: Need to check all pipeline stages
    // Priority: EX/MEM > MEM/WB > register file
    
    // Forward from EX/MEM (highest priority, most recent)
    val id_forward_ex_mem_rs1 = reg_ex_mem.io.ctrlRegWrite_out && !reg_ex_mem.io.ctrlMemToReg_out && 
                                (reg_ex_mem.io.rd_addr_out =/= 0.U) && 
                                (reg_ex_mem.io.rd_addr_out === decoder.io.regAddr.rs1_addr)
    val id_forward_ex_mem_rs2 = reg_ex_mem.io.ctrlRegWrite_out && !reg_ex_mem.io.ctrlMemToReg_out && 
                                (reg_ex_mem.io.rd_addr_out =/= 0.U) && 
                                (reg_ex_mem.io.rd_addr_out === decoder.io.regAddr.rs2_addr)
    
    // Forward from MEM/WB  
    val id_forward_mem_wb_rs1 = reg_mem_wb.io.ctrlRegWrite_out && (reg_mem_wb.io.rd_addr_out =/= 0.U) && 
                                (reg_mem_wb.io.rd_addr_out === decoder.io.regAddr.rs1_addr)
    val id_forward_mem_wb_rs2 = reg_mem_wb.io.ctrlRegWrite_out && (reg_mem_wb.io.rd_addr_out =/= 0.U) && 
                                (reg_mem_wb.io.rd_addr_out === decoder.io.regAddr.rs2_addr)
    
    val id_rs1_data = Mux(id_forward_ex_mem_rs1, reg_ex_mem.io.alu_result_out,
                      Mux(id_forward_mem_wb_rs1, wb_data, reg_file.io.data_read1))
    val id_rs2_data = Mux(id_forward_ex_mem_rs2, reg_ex_mem.io.alu_result_out,
                      Mux(id_forward_mem_wb_rs2, wb_data, reg_file.io.data_read2))
    
    // ID → EX pipeline register (flush when branch is taken or was just taken, or insert NOP on stall)
    val flush_id_ex = should_flush || final_stall
    reg_id_ex.io.pc_in := reg_if_id.io.pc_out
    reg_id_ex.io.instr_in := reg_if_id.io.instr_out
    reg_id_ex.io.ctrlSignal_in := Mux(flush_id_ex, 0.U.asTypeOf(new CtrlSignal()), decoder.io.ctrlSignal)
    reg_id_ex.io.rs1_data_in := id_rs1_data
    reg_id_ex.io.rs2_data_in := id_rs2_data
    reg_id_ex.io.imm_in := decoder.io.imm
    reg_id_ex.io.rd_addr_in := decoder.io.regAddr.rd_addr
    reg_id_ex.io.rs1_addr_in := decoder.io.regAddr.rs1_addr
    reg_id_ex.io.rs2_addr_in := decoder.io.regAddr.rs2_addr
    
    // EX stage forwarding according to textbook algorithm
    // Forward from EX/MEM (EX hazard) - but NOT if it's a LW (data not ready yet)
    val forward_a_ex = reg_ex_mem.io.ctrlRegWrite_out && 
                       !reg_ex_mem.io.ctrlMemToReg_out &&
                       (reg_ex_mem.io.rd_addr_out =/= 0.U) &&
                       (reg_ex_mem.io.rd_addr_out === reg_id_ex.io.rs1_addr_out)
    val forward_b_ex = reg_ex_mem.io.ctrlRegWrite_out && 
                       !reg_ex_mem.io.ctrlMemToReg_out &&
                       (reg_ex_mem.io.rd_addr_out =/= 0.U) &&
                       (reg_ex_mem.io.rd_addr_out === reg_id_ex.io.rs2_addr_out)
    
    // Forward from MEM/WB (MEM hazard) - only if not already forwarded from EX/MEM
    val forward_a_mem = reg_mem_wb.io.ctrlRegWrite_out && 
                        (reg_mem_wb.io.rd_addr_out =/= 0.U) &&
                        !(reg_ex_mem.io.ctrlRegWrite_out && !reg_ex_mem.io.ctrlMemToReg_out && 
                          (reg_ex_mem.io.rd_addr_out =/= 0.U) && 
                          (reg_ex_mem.io.rd_addr_out === reg_id_ex.io.rs1_addr_out)) &&
                        (reg_mem_wb.io.rd_addr_out === reg_id_ex.io.rs1_addr_out)
    // For rs2, also forward LW results from MEM/WB
    val forward_b_mem = reg_mem_wb.io.ctrlRegWrite_out && 
                        (reg_mem_wb.io.rd_addr_out =/= 0.U) &&
                        !(reg_ex_mem.io.ctrlRegWrite_out && !reg_ex_mem.io.ctrlMemToReg_out && 
                          (reg_ex_mem.io.rd_addr_out =/= 0.U) && 
                          (reg_ex_mem.io.rd_addr_out === reg_id_ex.io.rs2_addr_out)) &&
                        (reg_mem_wb.io.rd_addr_out === reg_id_ex.io.rs2_addr_out)
    
    val ex_forwarded_rs1 = Mux(forward_a_ex, reg_ex_mem.io.alu_result_out,
                           Mux(forward_a_mem, wb_data, reg_id_ex.io.rs1_data_out))
    val ex_forwarded_rs2 = Mux(forward_b_ex, reg_ex_mem.io.alu_result_out,
                           Mux(forward_b_mem, wb_data, reg_id_ex.io.rs2_data_out))
    
    // EX stage: Reg_ID_EX → ALU with forwarding
    alu.io.rs1_data := ex_forwarded_rs1
    alu.io.rs2_data := Mux(reg_id_ex.io.ctrlSignal_out.ctrlALUSrc, reg_id_ex.io.imm_out, ex_forwarded_rs2)
    alu.io.imm := reg_id_ex.io.imm_out
    alu.io.AluCrl := reg_id_ex.io.ctrlSignal_out.ctrlALUOp
    alu.io.pc := reg_id_ex.io.pc_out
    
    // EX → MEM pipeline register
    reg_ex_mem.io.pc_in := reg_id_ex.io.pc_out
    reg_ex_mem.io.instr_in := reg_id_ex.io.instr_out
    reg_ex_mem.io.ctrlMemRead_in := reg_id_ex.io.ctrlSignal_out.ctrlMemRead
    reg_ex_mem.io.ctrlMemWrite_in := reg_id_ex.io.ctrlSignal_out.ctrlMemWrite
    reg_ex_mem.io.ctrlMemToReg_in := reg_id_ex.io.ctrlSignal_out.ctrlMemToReg
    reg_ex_mem.io.ctrlRegWrite_in := reg_id_ex.io.ctrlSignal_out.ctrlRegWrite
    reg_ex_mem.io.alu_result_in := alu.io.alu_result
    reg_ex_mem.io.rs2_data_in := ex_forwarded_rs2
    reg_ex_mem.io.rd_addr_in := reg_id_ex.io.rd_addr_out
    reg_ex_mem.io.rs2_addr_in := reg_id_ex.io.rs2_addr_out
    
    // MEM stage: Reg_EX_MEM → DataMem
    // Use rs2_data_out directly (already forwarded in EX stage)
    data_mem.io.ctrlMemRead := reg_ex_mem.io.ctrlMemRead_out || reg_mem_wb.io.ctrlMemToReg_out
    data_mem.io.ctrlMemWrite := reg_ex_mem.io.ctrlMemWrite_out
    data_mem.io.addr := reg_ex_mem.io.alu_result_out
    data_mem.io.data_in := reg_ex_mem.io.rs2_data_out
    
    // For peek output, also use rs2_data_out (already forwarded)
    val peek_data_out = reg_ex_mem.io.rs2_data_out
    
    // MEM → WB pipeline register
    reg_mem_wb.io.pc_in := reg_ex_mem.io.pc_out
    reg_mem_wb.io.instr_in := reg_ex_mem.io.instr_out
    reg_mem_wb.io.ctrlRegWrite_in := reg_ex_mem.io.ctrlRegWrite_out
    reg_mem_wb.io.ctrlMemToReg_in := reg_ex_mem.io.ctrlMemToReg_out
    reg_mem_wb.io.mem_data_in := data_mem.io.data_out
    reg_mem_wb.io.alu_result_in := reg_ex_mem.io.alu_result_out
    reg_mem_wb.io.rd_addr_in := reg_ex_mem.io.rd_addr_out
    
    // WB stage: Write back to register file
    reg_file.io.ctrlRegWrite := reg_mem_wb.io.ctrlRegWrite_out
    reg_file.io.data_write := wb_data
    
    // core output - use current ID stage for debugging
    io.pc := reg_if_id.io.pc_out
    io.inst := reg_if_id.io.instr_out
    io.wb_result := wb_data

    /// DO NOT MODIFY ///
    io.peek_write := data_mem.io.peek_write
    io.peek_addr := data_mem.io.addr
    io.peek_data := data_mem.io.data_in
}

/// You can add the following code
//  and generate verilog by command: sbt "runMain cpu.main" ///

// object main extends App {

//     (new ChiselStage).execute(
//     Array("--target-dir", "verilog_output"),
//     Seq(ChiselGeneratorAnnotation(() => new Core()))
//     )
// }
