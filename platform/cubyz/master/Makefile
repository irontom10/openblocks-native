CC ?= cc
CFLAGS ?= -O2
ROOT = ../../..
BUILD ?= build
CORE = $(wildcard $(ROOT)/core/src/*.c)
HEADERS = $(wildcard $(ROOT)/core/include/*.h) src/ob_cubyz.h
.PHONY: test clean
test: $(BUILD)/test
	./$(BUILD)/test
$(BUILD)/test: $(CORE) $(HEADERS) src/ob_cubyz.c tests/test.c
	mkdir -p $(BUILD)
	$(CC) -std=c89 -pedantic-errors -Wall -Wextra -Werror $(CFLAGS) -I$(ROOT)/core/include -Isrc $(CORE) src/ob_cubyz.c tests/test.c -lm -o $@
clean:
	rm -rf $(BUILD)
