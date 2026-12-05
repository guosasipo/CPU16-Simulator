package cpu16;

import java.util.Arrays;

public final class Memory {
	public static final int SIZE = 4096;

	private final byte[] bytes = new byte[SIZE];
	private int mpt;

	public int getPointer() {
		return mpt;
	}

	public void setPointer(int address) {
		if (address < 0 || address >= SIZE) {
			throw new IllegalArgumentException("포인터 주소는 000~FFF여야 합니다.");
		}

		mpt = address;
	}

	public void resetPointer() {
		mpt = 0;
	}

	public int readWord(int address) {
		checkWordAddress(address);

		return (Byte.toUnsignedInt(bytes[address]) << 8) | Byte.toUnsignedInt(bytes[address + 1]);
	}

	public int readCurrentWord() {
		return readWord(mpt);
	}

	public int readFirstWord() {
		return readWord(0);
	}

	public void writeWord(int address, int value) {
		checkWordAddress(address);

		if (value < 0 || value > 0xFFFF) {
			throw new IllegalArgumentException("워드 값은 0000~FFFF여야 합니다.");
		}

		bytes[address] = (byte) (value >>> 8);
		bytes[address + 1] = (byte) value;
	}

	public void writeCurrentWord(int value) {
		writeWord(mpt, value);
	}

	public void writeFirstWord(int value) {
		writeWord(0, value);
	}

	public void clearWord(int address) {
		writeWord(address, 0);
	}

	public void clear() {
		fill(0);
	}

	public void fill(int value) {
		if (value < 0 || value > 0xFF) {
			throw new IllegalArgumentException("채울 바이트는 00~FF여야 합니다.");
		}

		Arrays.fill(bytes, (byte) value);
	}

	public String dump(int start, int end, int radix) {
		if (start < 0 || end >= SIZE || start > end) {
			throw new IllegalArgumentException("덤프 범위는 000~FFF 안에서 시작 주소가 끝 주소 이하여야 합니다.");
		}

		if (radix != 16 && radix != 2) {
			throw new IllegalArgumentException("덤프 진수는 16 또는 2여야 합니다.");
		}

		StringBuilder output = new StringBuilder();

		for (int address = start; address <= end; address++) {
			if ((address - start) % 16 == 0) {
				if (address > start) {
					output.append('\n');
				}

				output.append("%03X:".formatted(address));
			}

			int value = Byte.toUnsignedInt(bytes[address]);
			output.append(' ');

			if (radix == 16) {
				output.append("%02X".formatted(value));
			} else {
				String bits = Integer.toBinaryString(value);
				output.append("0".repeat(8 - bits.length())).append(bits);
			}
		}

		return output.toString();
	}

	private static void checkWordAddress(int address) {
		if (address < 0 || address >= SIZE - 1) {
			throw new IllegalArgumentException("16비트 워드의 시작 주소는 000~FFE여야 합니다.");
		}
	}
}
