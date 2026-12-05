package cpu16;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.util.Locale;

public final class MemoryConsole {
	private static final String HELP = """
			메모리 명령 (주소와 값은 16진수)
			  read <주소|here|first>             16비트 읽기
			  write <주소|here|first> <워드>     16비트 쓰기
			  ptr [주소|reset]                  포인터 확인, 이동, 복귀
			  clear [주소]                      전체 또는 지정 워드를 0으로 초기화
			  fill <바이트>                     전체를 한 바이트 값으로 초기화
			  dump all [hex|bin]                메모리 전체 보기
			  dump <시작> <끝> [hex|bin]        양 끝 주소를 포함한 범위 보기
			  help / quit                       도움말 / 종료""";

	private MemoryConsole() {
	}

	public static void run(BufferedReader input, PrintStream output) throws IOException {
		Memory memory = new Memory();
		if (System.console() != null) {
			output.println(HELP);
		}

		String line;

		while ((line = input.readLine()) != null) {
			if (line.isBlank()) {
				continue;
			}

			String[] fields = line.strip().toLowerCase(Locale.ROOT).split("\\s+");

			try {
				switch (fields[0]) {
				case "read" -> {
					requireLength(fields, 2, 2);
					int word = switch (fields[1]) {
					case "here" -> memory.readCurrentWord();
					case "first" -> memory.readFirstWord();
					default -> memory.readWord(hex(fields[1]));
					};
					output.printf("읽기 %s = %04X%n", fields[1], word);
				}
				case "write" -> {
					requireLength(fields, 3, 3);
					int word = hex(fields[2]);

					switch (fields[1]) {
					case "here" -> memory.writeCurrentWord(word);
					case "first" -> memory.writeFirstWord(word);
					default -> memory.writeWord(hex(fields[1]), word);
					}

					output.printf("쓰기 %s = %04X%n", fields[1], word);
				}
				case "ptr" -> {
					requireLength(fields, 1, 2);

					if (fields.length == 2) {
						if (fields[1].equals("reset")) {
							memory.resetPointer();
						} else {
							memory.setPointer(hex(fields[1]));
						}
					}

					output.printf("mpt = %03X%n", memory.getPointer());
				}
				case "clear" -> {
					requireLength(fields, 1, 2);

					if (fields.length == 1) {
						memory.clear();
						output.println("전체 메모리 초기화 = 00");
					} else {
						int address = hex(fields[1]);
						memory.clearWord(address);
						output.printf("워드 초기화 %03X = 0000%n", address);
					}
				}
				case "fill" -> {
					requireLength(fields, 2, 2);
					int value = hex(fields[1]);
					memory.fill(value);
					output.printf("전체 메모리 초기화 = %02X%n", value);
				}
				case "dump" -> output.println(dump(memory, fields));
				case "help" -> {
					requireLength(fields, 1, 1);
					output.println(HELP);
				}
				case "quit" -> {
					requireLength(fields, 1, 1);

					return;
				}
				default -> throw new IllegalArgumentException("알 수 없는 명령: " + fields[0]);
				}
			} catch (IllegalArgumentException error) {
				output.println("오류: " + error.getMessage());
			}
		}
	}

	private static String dump(Memory memory, String[] fields) {
		boolean all = fields.length > 1 && fields[1].equals("all");
		int required = all ? 2 : 3;
		requireLength(fields, required, required + 1);
		int start = all ? 0 : hex(fields[1]);
		int end = all ? Memory.SIZE - 1 : hex(fields[2]);
		String format = fields.length == required ? "hex" : fields[required];
		int radix = switch (format) {
		case "hex" -> 16;
		case "bin" -> 2;
		default -> throw new IllegalArgumentException("덤프 형식은 hex 또는 bin이어야 합니다.");
		};

		return memory.dump(start, end, radix);
	}

	private static void requireLength(String[] fields, int min, int max) {
		if (fields.length < min || fields.length > max) {
			throw new IllegalArgumentException("명령 형식을 확인하세요 (help).");
		}
	}

	private static int hex(String text) {
		try {
			return Integer.parseInt(text, 16);
		} catch (NumberFormatException error) {
			throw new IllegalArgumentException("잘못된 16진수: " + text);
		}
	}
}
