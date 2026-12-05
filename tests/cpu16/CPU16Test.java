package cpu16;

import java.util.Arrays;

public final class CPU16Test {
    public static void main(String[] args) {
        stepAndStore();
        quotientAndRemainder();
        fetchFromMemory();
        unsignedArithmetic();
        programBoundaries();
        executionErrors();
        System.out.println("CPU16 테스트 통과");
    }

    private static void stepAndStore() {
        CPU16 cpu = new CPU16();
        int[] program = {0xF801, 0x3021, 0x2002, 0x1008};
        int[] accumulators = {0x0801, 0x0821, 0x0823, 0x0823};
        cpu.load(program);
        equal(0, cpu.memory().readWord(8), "실행 전 결과 영역");

        for (int i = 0; i < program.length; i++) {
            equal(2 * i, cpu.pc(), "인출 PC");
            equal(program[i], cpu.step(), "실행 워드");
            equal(program[i], cpu.ir(), "IR");
            equal(accumulators[i], cpu.ac(), "AC");
        }

        equal(8, cpu.pc(), "종료 PC");
        equal(0x0823, cpu.memory().readWord(8), "저장 결과");

        if (cpu.hasNext()) {
            throw new AssertionError("결과 영역을 명령으로 실행합니다.");
        }
    }

    private static void quotientAndRemainder() {
        CPU16 cpu = new CPU16();
        int[] program = {0xF01D, 0x1021, 0x5008, 0x1023, 0x0021, 0x4008, 0x1025};
        int[] accumulators = {29, 29, 5, 5, 29, 3, 3};
        cpu.load(program);

        for (int expected : accumulators) {
            cpu.step();
            equal(expected, cpu.ac(), "몫과 나머지 연산 후 AC");
        }

        equal(0x00E, cpu.pc(), "종료 PC");
        equal(29, cpu.memory().readWord(0x21), "원본");
        equal(3, cpu.memory().readWord(0x25), "몫");
        equal(5, cpu.memory().readWord(0x23), "나머지");
    }

    private static void fetchFromMemory() {
        CPU16 cpu = new CPU16();
        cpu.load(new int[]{0x0010, 0x1004, 0xF001});
        cpu.memory().writeWord(0x10, 0xF0AB);
        cpu.step();
        cpu.step();
        equal(0xF0AB, cpu.step(), "STA가 갱신한 다음 명령 인출");
        equal(0x00AB, cpu.ac(), "갱신한 SEA 실행");
    }

    private static void unsignedArithmetic() {
        CPU16 cpu = new CPU16();
        cpu.load(new int[]{0x0FFE, 0x2001, 0x0FFE, 0x4002, 0x0FFE, 0x5002});
        cpu.memory().writeWord(0xFFE, 0xFFFF);
        cpu.step();
        cpu.step();
        equal(0, cpu.ac(), "덧셈의 하위 16비트");
        cpu.step();
        cpu.step();
        equal(0x7FFF, cpu.ac(), "부호 없는 나눗셈");
        cpu.step();
        cpu.step();
        equal(1, cpu.ac(), "부호 없는 나머지");
    }

    private static void programBoundaries() {
        CPU16 cpu = new CPU16();
        int[] full = new int[Memory.SIZE / 2];
        Arrays.fill(full, 0xF001);
        full[full.length - 1] = 0xFABC;
        cpu.load(full);

        for (int i = 0; i < full.length; i++) {
            cpu.step();
        }

        equal(Memory.SIZE, cpu.pc(), "마지막 명령 다음 PC");
        equal(0xABC, cpu.ac(), "FFE에서 인출한 명령");
        rejects(() -> cpu.load(new int[full.length + 1]));
        rejects(() -> cpu.load(new int[]{0, 0x10000}));
        equal(0xFABC, cpu.memory().readWord(0xFFE), "잘못된 적재 후 기존 메모리");
        equal(Memory.SIZE, cpu.pc(), "잘못된 적재 후 기존 PC");

        cpu.memory().setPointer(0x123);
        cpu.load(new int[0]);
        equal(0, cpu.pc(), "재적재 후 PC");
        equal(0, cpu.ir(), "재적재 후 IR");
        equal(0, cpu.ac(), "재적재 후 AC");
        equal(0, cpu.memory().getPointer(), "재적재 후 포인터");
        equal(0, cpu.memory().readWord(0xFFE), "재적재 후 메모리");

        if (cpu.hasNext()) {
            throw new AssertionError("빈 프로그램에 실행할 명령이 있습니다.");
        }

        try {
            cpu.step();
            throw new AssertionError("종료 후에도 step이 성공했습니다.");
        } catch (IllegalStateException expected) {
            // 종료 뒤에는 명령을 인출할 수 없다.
        }
    }

    private static void executionErrors() {
        CPU16 cpu = new CPU16();

        for (int invalidWord : new int[]{0x4000, 0x5000, 0x6000, 0x0FFF, 0x1FFF}) {
            cpu.load(new int[]{0xF011, invalidWord});
            cpu.step();
            rejects(cpu::step);
            equal(2, cpu.pc(), "오류가 난 명령의 주소");
            equal(invalidWord, cpu.ir(), "오류가 난 명령");
            equal(17, cpu.ac(), "오류 직전 AC");
        }

        equal(0xF7EF, Opcode.SEA.encode(0x7EF), "SEA 7EF 인코딩");
        equal(0x2011, Opcode.ADD.encode(0x11), "ADD 11 인코딩");
        rejects(() -> Opcode.SEA.encode(0x1000));
        rejects(() -> Opcode.SEA.encode(-1));
    }

    private static void equal(int expected, int actual, String label) {
        if (expected != actual) {
            throw new AssertionError("%s: 예상 %04X, 실제 %04X".formatted(label, expected, actual));
        }
    }

    private static void rejects(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }

        throw new AssertionError("잘못된 명령 또는 입력을 허용했습니다.");
    }
}
