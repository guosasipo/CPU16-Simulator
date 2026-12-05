package cpu16;

final class CU {
	void execute(IR ir, AC ac, ALU alu, Memory memory) {
		int operand = ir.operand();

		switch (ir.opcode()) {
		case LDA -> ac.write(memory.readWord(operand));
		case STA -> memory.writeWord(operand, ac.read());
		case ADD -> ac.write(alu.add(ac.read(), operand));
		case MUL -> ac.write(alu.multiply(ac.read(), operand));
		case DIV -> ac.write(alu.divide(ac.read(), operand));
		case MOD -> ac.write(alu.remainder(ac.read(), operand));
		case SEA -> ac.write(operand);
		}
	}
}
