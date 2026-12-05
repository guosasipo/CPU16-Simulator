package cpu16;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

public final class Main {
	private static final String USAGE = "사용법: cpu16.Main <프로그램 파일> [--range 시작 끝 | --all] [--bin] 또는 cpu16.Main memory";

	private Main() {
	}

	public static void main(String[] args) {
		try {
			if (args.length == 0 || (args.length == 1 && args[0].equals("--help"))) {
				System.out.println(USAGE);
			} else if (args.length == 1 && args[0].equals("memory")) {
				MemoryConsole.run(new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8)),
						System.out);
			} else {
				runProgram(args);
			}
		} catch (IOException error) {
			System.err.println("프로그램을 읽을 수 없습니다: " + error.getMessage());
			System.exit(1);
		} catch (IllegalArgumentException error) {
			System.err.println("오류: " + error.getMessage());
			System.exit(1);
		}
	}

	private static void runProgram(String[] args) throws IOException {
		int start = 0;
		int end = -1;
		int radix = 16;

		for (int index = 1; index < args.length; index++) {
			switch (args[index]) {
			case "--all" -> {
				if (end >= 0) {
					throw new IllegalArgumentException(USAGE);
				}

				end = Memory.SIZE - 1;
			}
			case "--range" -> {
				if (end >= 0 || index + 2 >= args.length) {
					throw new IllegalArgumentException(USAGE);
				}

				start = ProgramReader.hexOperand(args[++index]);
				end = ProgramReader.hexOperand(args[++index]);
			}
			case "--bin" -> radix = 2;
			default -> throw new IllegalArgumentException(USAGE);
			}
		}

		Path path = Path.of(args[0]);
		int[] words = ProgramReader.read(path);
		CPU16 cpu = new CPU16();
		cpu.load(words);

		if (end < 0) {
			end = defaultDumpEnd(words);
		}

		String before = cpu.memory().dump(start, end, radix);
		System.out.printf("입력 %s (%d개 명령)%n", path, words.length);
		System.out.printf("실행 전 메모리 [%03X..%03X]%n%s%n", start, end, before);
		System.out.println("PC   IR    명령      다음 PC   AC 전 -> 후    메모리 쓰기");

		while (cpu.hasNext()) {
			int address = cpu.pc();
			int previousAC = cpu.ac();
			int word;

			try {
				word = cpu.step();
			} catch (IllegalArgumentException error) {
				throw new IllegalArgumentException(
						"PC %03X, IR %04X: %s".formatted(address, cpu.ir(), error.getMessage()));
			}

			Opcode opcode = Opcode.decode(word);
			int operand = word & 0xFFF;
			String instruction = "%s %X".formatted(opcode, operand);
			String write = opcode == Opcode.STA
					? "[%03X..%03X]=%04X".formatted(operand, operand + 1, cpu.memory().readWord(operand))
					: "";
			System.out.printf("%03X  %04X  %-8s  %03X      %04X -> %04X  %s%n", address, word, instruction, cpu.pc(),
					previousAC, cpu.ac(), write);
		}

		System.out.printf("실행 후 메모리 [%03X..%03X]%n%s%n", start, end, cpu.memory().dump(start, end, radix));
	}

	private static int defaultDumpEnd(int[] words) {
		int end = Math.max(0, words.length * 2 - 1);

		for (int word : words) {
			Opcode opcode = Opcode.decode(word);

			if (opcode == Opcode.LDA || opcode == Opcode.STA) {
				end = Math.max(end, (word & 0xFFF) + 1);
			}
		}

		return Math.min(end, Memory.SIZE - 1);
	}
}
