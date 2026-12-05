package cpu16;

abstract class Register {
	private int value;

	final int read() {
		return value;
	}

	final void write(int value) {
		this.value = value & 0xFFFF;
	}

	final void reset() {
		value = 0;
	}
}
