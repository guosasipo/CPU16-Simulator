#!/bin/sh
set -eu

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

run() {
    "${JAVA:-java}" -cp build/classes cpu16.Main "$@"
}

require_line() {
    grep -Fqx -- "$2" "$1" || {
        printf '출력 행 불일치: %s\n' "$2" >&2
        exit 1
    }
}

run > "$work/no-args"
run --help > "$work/help"
grep -q '^사용법:' "$work/help"
cmp "$work/help" "$work/no-args"

printf '%s\n' 'SEA 81' 'MUL 2' 'ADD 4' 'STA 9' > "$work/arithmetic.cpu"
run "$work/arithmetic.cpu" > "$work/trace"
require_line "$work/trace" '000: F0 81 30 02 20 04 10 09 00 00 00'
require_line "$work/trace" '000: F0 81 30 02 20 04 10 09 00 01 06'
require_line "$work/trace" '006  1009  STA 9     008      0106 -> 0106  [009..00A]=0106'

printf '%s\n' 'SEA 2E' 'DIV 4' 'STA 21' 'LDA 21' 'MOD 6' 'STA 23' > "$work/divmod.cpu"
run "$work/divmod.cpu" --range 21 24 > "$work/divmod"
require_line "$work/divmod" '021: 00 00 00 00'
require_line "$work/divmod" '021: 00 0B 00 05'

cat > "$work/chars.cpu" <<'PROGRAM'
sea 'a'
STA 10
SEA 'A'
STA 12
SEA '1'
STA 14
ADD 11
STA 16
PROGRAM
run "$work/chars.cpu" --range 10 17 > "$work/chars"
require_line "$work/chars" '010: 00 61 00 41 00 31 00 42'

run "$work/arithmetic.cpu" --range 9 A --bin > "$work/bits"
require_line "$work/bits" '009: 00000001 00000110'
run "$work/arithmetic.cpu" --all > "$work/all"
test "$(grep -c '^FF0:' "$work/all")" -eq 2
test "$(grep -Ec '^[[:xdigit:]]{3}:' "$work/all")" -eq 512

bad_source() {
    printf '%s\n' 'SEA 0' "$1" > "$work/bad.cpu"
    if run "$work/bad.cpu" > "$work/log" 2>&1; then
        printf '잘못된 입력을 허용했습니다: %s\n' "$1" >&2
        exit 1
    fi
    grep -Fq -- "$2" "$work/log"
}

bad_source 'ADD 1000' '2행'
bad_source 'ADD 1 2' '2행'
bad_source "SEA 'AA'" '2행'
bad_source 'NOP 0' '2행'
bad_source 'DIV 0' 'PC 002, IR 4000'
bad_source 'MOD 0' 'PC 002, IR 5000'
bad_source 'STA FFF' 'PC 002, IR 1FFF'
awk 'BEGIN {for (i=0; i<2049; i++) print "SEA 0"}' > "$work/full.cpu"
if run "$work/full.cpu" > "$work/log" 2>&1; then
    exit 1
fi
grep -Fq '2049행' "$work/log"

printf '%s\n' 'write first 3F80' 'ptr 005' 'write here 80A1' 'read 005' 'write 006 BCDE' 'read here' 'ptr reset' 'read here' 'read first' 'quit' | run memory > "$work/memory"
require_line "$work/memory" '읽기 005 = 80A1'
require_line "$work/memory" '읽기 here = 80BC'
require_line "$work/memory" '읽기 here = 3F80'
require_line "$work/memory" '읽기 first = 3F80'

printf '%s\n' 'fill C3' 'clear 003' 'dump 002 005' 'write FFE 80FF' 'dump FFE FFF bin' 'ptr FFF' 'read here' 'clear' 'dump FFE FFF' 'quit' | run memory > "$work/display"
require_line "$work/display" '002: C3 00 00 C3'
require_line "$work/display" 'FFE: 10000000 11111111'
require_line "$work/display" '오류: 16비트 워드의 시작 주소는 000~FFE여야 합니다.'
require_line "$work/display" 'FFE: 00 00'
printf '%s\n' 'CLI 통합 테스트 통과'
