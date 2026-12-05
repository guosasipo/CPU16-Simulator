package cpu16;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;

final class ProgramReader {
	private ProgramReader() {
	}

	static int[] read(Path path) throws IOException {
		int[] words = new int[Memory.SIZE / 2];
		int count = 0;

		try (BufferedReader input = Files.newBufferedReader(path)) {
			int lineNumber = 0;
			String line;

			while ((line = input.readLine()) != null) {
				lineNumber++;
				line = line.strip();

				if (line.isEmpty()) {
					continue;
				}

				try {
					if (count == words.length) {
						throw new IllegalArgumentException("메모리에 적재할 수 있는 명령은 최대 2048개입니다.");
					}

					words[count] = encode(line);
					count++;
				} catch (IllegalArgumentException error) {
					throw new IllegalArgumentException(path + " " + lineNumber + "행: " + error.getMessage());
				}
			}
		}

		return Arrays.copyOf(words, count);
	}

	private static int encode(String line) {
		String[] fields = line.split("\\s+");

		if (fields.length != 2) {
			throw new IllegalArgumentException("명령과 피연산자 한 개를 입력하세요.");
		}

		Opcode opcode;

		try {
			opcode = Opcode.valueOf(fields[0].toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException error) {
			throw new IllegalArgumentException("알 수 없는 명령: " + fields[0]);
		}

		String operand = fields[1];
		int value;

		if (operand.matches("'[A-Za-z0-9]'")) {
			value = operand.charAt(1);
		} else {
			value = hexOperand(operand);
		}

		return opcode.encode(value);
	}

	static int hexOperand(String text) {
		if (!text.matches("[0-9A-Fa-f]+")) {
			throw new IllegalArgumentException("16진수(000~FFF)로 읽을 수 없습니다: " + text);
		}

		try {
			int value = Integer.parseInt(text, 16);

			if (value <= 0xFFF) {
				return value;
			}
		} catch (NumberFormatException error) {
			// 너무 긴 수에도 같은 12비트 범위 오류를 표시한다.
		}

		throw new IllegalArgumentException("12비트 범위를 벗어났습니다: " + text);
	}
}
