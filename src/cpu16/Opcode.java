package cpu16;

public enum Opcode {
	LDA(0x0), STA(0x1), ADD(0x2), MUL(0x3), DIV(0x4), MOD(0x5), SEA(0xF);

	private final int code;

	Opcode(int code) {
		this.code = code;
	}

	public int encode(int operand) {
		if (operand < 0 || operand > 0x0FFF) {
			throw new IllegalArgumentException("피연산자가 12비트 범위를 벗어났습니다.");
		}

		return (code << 12) | operand;
	}

	public static Opcode decode(int word) {
		int code = word >>> 12;

		for (Opcode opcode : values()) {
			if (opcode.code == code) {
				return opcode;
			}
		}

		throw new IllegalArgumentException("알 수 없는 연산 코드: %X".formatted(code));
	}
}
