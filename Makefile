CC ?= cc
CFLAGS ?= -O2
STRICT = -std=c89 -pedantic-errors -Wall -Wextra -Werror
JAVA_HOME ?= $(shell dirname $$(dirname $$(readlink -f $$(command -v javac))))
BUILD ?= build
CORE = core/src/ob.c core/src/ob_machine.c core/src/ob_tank.c core/src/ob_item.c core/src/ob_interact.c core/src/ob_event.c
HEADERS = $(wildcard core/include/*.h)
JAVA = bindings/java/org/openblocks/nativecore/NativeCore.java
JNI = bindings/jni/ob_jni.c
ARCH = $(shell uname -m)
LIB = $(BUILD)/libopenblocks_jni.so
.PHONY: all test jni test-jni clean
all: test jni
$(BUILD):
	mkdir -p $@
$(BUILD)/test: $(CORE) core/tests/test.c core/tests/machine_test.c $(HEADERS) | $(BUILD)
	$(CC) $(STRICT) $(CFLAGS) -Icore/include $(CORE) core/tests/test.c core/tests/machine_test.c -o $@ -lm
test: $(BUILD)/test
	./$(BUILD)/test
$(BUILD)/headers/org_openblocks_nativecore_NativeCore.h: $(JAVA) | $(BUILD)
	mkdir -p $(BUILD)/headers $(BUILD)/classes
	$(JAVA_HOME)/bin/javac -h $(BUILD)/headers -d $(BUILD)/classes $(JAVA)
$(LIB): $(CORE) $(JNI) $(HEADERS) $(BUILD)/headers/org_openblocks_nativecore_NativeCore.h
	$(CC) $(STRICT) $(CFLAGS) -fPIC -shared -Icore/include -I$(BUILD)/headers -I$(JAVA_HOME)/include -I$(JAVA_HOME)/include/linux $(CORE) $(JNI) -o $@ -lm
jni: $(LIB)
test-jni: jni
	$(JAVA_HOME)/bin/javac -cp $(BUILD)/classes -d $(BUILD)/classes bindings/jni/BridgeTest.java
	$(JAVA_HOME)/bin/java -Xcheck:jni -Dopenblocks.native.path=$(abspath $(LIB)) -cp $(BUILD)/classes BridgeTest
clean:
	rm -rf $(BUILD)
