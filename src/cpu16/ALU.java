package cpu16;

final class ALU {
	int add(int value, int operand) {
		return value + operand;
	}

	int multiply(int value, int operand) {
		return value * operand;
	}

	int divide(int value, int operand) {
		checkDivisor(operand);

		return value / operand;
	}

	int remainder(int value, int operand) {
		checkDivisor(operand);

		return value % operand;
	}

	private void checkDivisor(int operand) {
		if (operand == 0) {
			throw new IllegalArgumentException("0으로 나눌 수 없습니다.");
		}
	}
}
