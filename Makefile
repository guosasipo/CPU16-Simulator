JAVAC ?= javac
JAVA ?= java
BUILD := build/classes
TEST_BUILD := build/tests
SOURCES := $(wildcard src/cpu16/*.java)
TESTS := $(wildcard tests/cpu16/*.java)
ARGS ?=

.PHONY: all run memory test clean
all: $(BUILD)/.stamp

$(BUILD)/.stamp: $(SOURCES) Makefile
	mkdir -p "$(BUILD)"
	$(JAVAC) --release 17 -encoding UTF-8 -Xlint:all -d "$(BUILD)" $(SOURCES)
	touch "$@"

$(TEST_BUILD)/.stamp: $(TESTS) $(BUILD)/.stamp
	mkdir -p "$(TEST_BUILD)"
	$(JAVAC) --release 17 -encoding UTF-8 -Xlint:all -cp "$(BUILD)" -d "$(TEST_BUILD)" $(TESTS)
	touch "$@"

run: all
	$(JAVA) -cp "$(BUILD)" cpu16.Main $(if $(PROGRAM),"$(PROGRAM)") $(ARGS)

memory: all
	$(JAVA) -cp "$(BUILD)" cpu16.Main memory

test: $(TEST_BUILD)/.stamp
	$(JAVA) -cp "$(BUILD):$(TEST_BUILD)" cpu16.MemoryTest
	$(JAVA) -cp "$(BUILD):$(TEST_BUILD)" cpu16.CPU16Test
	JAVA="$(JAVA)" sh tests/cli_test.sh

clean:
	rm -rf build
