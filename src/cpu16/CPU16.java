package cpu16;

public final class CPU16 {
	private final PC pc = new PC();
	private final IR ir = new IR();
	private final AC ac = new AC();
	private final CU cu = new CU();
	private final ALU alu = new ALU();
	private final Memory memory = new Memory();
	private int programEnd;

	public void load(int[] words) {
		if (words.length > Memory.SIZE / 2) {
			throw new IllegalArgumentException("프로그램이 4,096바이트 메모리를 초과합니다.");
		}

		for (int word : words) {
			if (word < 0 || word > 0xFFFF) {
				throw new IllegalArgumentException("명령 워드가 16비트 범위를 벗어났습니다.");
			}
		}

		memory.clear();
		memory.resetPointer();
		pc.reset();
		ir.reset();
		ac.reset();

		for (int index = 0; index < words.length; index++) {
			memory.writeWord(2 * index, words[index]);
		}

		programEnd = 2 * words.length;
	}

	public boolean hasNext() {
		return pc.read() < programEnd;
	}

	public int step() {
		if (!hasNext()) {
			throw new IllegalStateException("실행할 명령이 없습니다.");
		}

		ir.write(memory.readWord(pc.read()));
		cu.execute(ir, ac, alu, memory);
		pc.advance();

		return ir.read();
	}

	public int pc() {
		return pc.read();
	}

	public int ir() {
		return ir.read();
	}

	public int ac() {
		return ac.read();
	}

	public Memory memory() {
		return memory;
	}
}
