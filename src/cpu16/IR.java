package cpu16;

final class IR extends Register {
	Opcode opcode() {
		return Opcode.decode(read());
	}

	int operand() {
		return read() & 0x0FFF;
	}
}
