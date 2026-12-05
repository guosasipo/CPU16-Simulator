package cpu16;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

public final class MemoryTest {
    public static void main(String[] args) throws IOException {
        checkAccess();
        checkInitialization();
        checkBounds();
        checkConsole();
        System.out.println("메모리 검사 통과");
    }

    private static void checkAccess() {
        Memory memory = new Memory();
        memory.writeFirstWord(0xABCD);
        memory.setPointer(1);
        memory.writeCurrentWord(0x80FF);
        require(memory.readFirstWord() == 0xAB80, "홀수 주소에서 겹치는 두 워드");
        require(memory.readWord(1) == 0x80FF, "지정 주소에서 읽은 부호 없는 워드");
        require(memory.readCurrentWord() == 0x80FF && memory.getPointer() == 1, "현재 주소 접근 후 포인터");
        require(memory.dump(0, 2, 16).equals("000: AB 80 FF"), "상위 바이트 우선 덤프");
        require(memory.dump(1, 2, 2).equals("001: 10000000 11111111"), "2진수 범위 덤프");
        memory.resetPointer();
        require(memory.getPointer() == 0 && memory.readCurrentWord() == 0xAB80, "포인터 시작 주소 복귀");
    }

    private static void checkInitialization() {
        Memory memory = new Memory();
        memory.setPointer(0x800);
        memory.fill(0xA5);
        memory.clearWord(2);
        require(memory.dump(1, 4, 16).equals("001: A5 00 00 A5"), "지정 워드만 초기화");
        require(memory.readWord(0xFFE) == 0xA5A5, "마지막 바이트까지 지정 값 초기화");
        memory.clear();
        require(memory.readFirstWord() == 0 && memory.readWord(0xFFE) == 0, "전체 0 초기화");
        require(memory.getPointer() == 0x800, "데이터 초기화와 포인터 초기화 독립");

        String[] rows = memory.dump(0, Memory.SIZE - 1, 16).split("\n");
        require(rows.length == 256, "전체 덤프 행 수");
        require(rows[0].equals("000:" + " 00".repeat(16)), "첫 덤프 행");
        require(rows[255].equals("FF0:" + " 00".repeat(16)), "마지막 덤프 행");
    }

    private static void checkBounds() {
        Memory memory = new Memory();
        memory.writeWord(0xFFE, 0x12AB);
        memory.setPointer(0xFFF);
        require(memory.dump(0xFFF, 0xFFF, 16).equals("FFF: AB"), "마지막 단일 바이트");
        expectError(memory::readCurrentWord);
        expectError(() -> memory.writeCurrentWord(0xFFFF));
        expectError(() -> memory.setPointer(0x1000));
        expectError(() -> memory.setPointer(-1));
        require(memory.getPointer() == 0xFFF, "범위 오류 후 포인터");
        expectError(() -> memory.writeWord(0xFFE, 0x10000));
        expectError(() -> memory.fill(0x100));
        require(memory.readWord(0xFFE) == 0x12AB, "잘못된 쓰기 후 마지막 워드 보존");
        expectError(() -> memory.dump(2, 1, 16));
        expectError(() -> memory.dump(0, Memory.SIZE, 16));
        expectError(() -> memory.dump(0, 1, 8));
    }

    private static void checkConsole() throws IOException {
        String commands = """
                fill A5
                clear 002
                dump 001 004
                ptr 004
                write here 12AB
                read 004
                write first 00FE
                ptr reset
                read here
                ptr FFF
                write here 1111
                read first
                dump 004 005 bin
                clear
                dump FFF FFF
                quit
                fill FF
                """;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            MemoryConsole.run(new BufferedReader(new StringReader(commands)), output);
        }

        String log = bytes.toString(StandardCharsets.UTF_8);
        require(log.contains("001: A5 00 00 A5"), "기본 16진수 보기");
        require(log.contains("읽기 004 = 12AB") && log.contains("읽기 here = 00FE"), "메모리 콘솔 주소 선택");
        require(log.contains("오류:") && log.contains("읽기 first = 00FE"), "콘솔 오류 이후 계속 실행");
        require(log.contains("004: 00010010 10101011") && log.contains("FFF: 00"), "출력 진수와 마지막 바이트");
        require(!log.contains("초기화 = FF"), "quit에서 입력 처리 종료");
    }

    private static void expectError(Runnable operation) {
        try {
            operation.run();
        } catch (IllegalArgumentException expected) {
            return;
        }

        throw new AssertionError("잘못된 입력을 허용했습니다.");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
