package cpu16;

final class PC extends Register {
	void advance() {
		write(read() + 2);
	}
}
