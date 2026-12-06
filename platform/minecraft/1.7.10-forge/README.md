> Current revision: E02 (0.6.2-alpha). Some coverage details below describe the original legacy adapter; see the root README and E01/E02 parity documents for current status.

# OpenBlocks Native: Forge 1.7.10 backend

This is a second backend for the existing v0.6.2-alpha native mod, **not** a completed port of all original OpenBlocks features. The NeoForge 26.3 backend is retained. No C core files, native public headers, or JNI C code were changed. The Java loader now uses Java 8-compatible standard library calls; all native method descriptors are unchanged.

## Build on Linux

Use a Java 8 JDK and Gradle 4.4.1 (not the current Arch Gradle package). The patched ForgeGradle 1.2 dependency is from Maven Central, and Forge is from the Forge Maven repository. First build requires network access.

From the repository root:

```sh
make test
make BUILD=build/forge1710 JAVA_HOME=/path/to/jdk8 test-jni
cd platform/minecraft/1.7.10-forge
export JAVA_HOME=/path/to/jdk8
export PATH="$JAVA_HOME/bin:$PATH"
/path/to/gradle-4.4.1/bin/gradle setupDecompWorkspace
/path/to/gradle-4.4.1/bin/gradle build --stacktrace
/path/to/gradle-4.4.1/bin/gradle runClient
```

No Gradle wrapper is supplied; use an independently installed Gradle 4.4.1 distribution. Forge target: `1.7.10-10.13.4.1614-1.7.10`. The build bundles the Linux native library, built in a separate root `build/forge1710` directory. For other OSes, a prebuilt library can be passed with `-Pnative_library=/path/to/library -Pnative_platform=windows-x86_64 -Pnative_name=openblocks_jni.dll` (not tested). The JAR should be in `build/libs/openblocks-native-1.7.10-0.6.2-alpha.jar` after the build succeeds. It is a separate mod from the historical original `openblocks`; no OpenModsLib dependency. Use Java 8 to launch. Do not put the 26.3 JAR into 1.7.10.

## Current adapter coverage

The backend registers all 57 existing native block IDs and 21 existing item IDs; the creative tab is `OpenBlocks Native`. Native gameplay functions are shared, not duplicated. 76 recipes are translated from v0.6 (including a fence substitution for the assistant base recipe, since armor stands are not in 1.7.10). No original upstream features missing from v0.6 have been added by this backend.

* Elevators: server-side ground-to-upward-motion detection and sneak edge; color and search performed by the same native code. Rotating elevators set arrival yaw. This differs from 26.3's direct client input and needs latency testing.
* Machines: scheduled block ticks and metadata latches call the existing native opcodes. Chest-only automation; crop growth, XP exchange, trap, heal and decay are implemented with legacy world callbacks. Machine placement/breaking does not integrate with third-party land claims.
* Tanks and paint: tile entity NBT persistence, bucket transfer, vertical tank transfer, tagged normal harvest drops, six-face canvas tinting, brush/can transfer and direct mixer interactions. Tank uses a simple transparent shell and inset fill; other models largely use simplified block bounds/legacy icons rather than the exact 26.3 geometry. No third-party fluid handler integration. Explosion and silk-touch preservation are not verified.
* Graves: native site search; capture player death drops and owner-restricted retrieval. Not tested with other death-drop mods; use a throwaway world. `/dev/null`: sneak-use to load next hotbar slot/unload into player inventory; excess matching pickups are deleted. No original GUI or nested containers. Cursor links on block use and activates on air use, subject to native cost/range, loaded chunk and edit permission. No protection-mod integration. Slimalyzer, wrench, sponge stick, pedometer, glider physics, tasty clay and crafting materials translated; glider has no custom entity/model, and tasty clay only provides food.
* Large buttons reuse legacy vanilla button mechanics with enlarged bounds (legacy wall placement, not modern floor/ceiling parity); hatch and rope ladder use legacy ladder/trapdoor mechanics. Target folding/arrow detection is an unverified approximation. Paint system lacks stencils/vanilla block conversion as in v0.6. Models and recipes are approximations in places; original v0.6 limitations still apply.

## Validation performed in authoring environment

* Strict C89 regression suite: passed.
* JNI regression suite with `-Xcheck:jni`: passed on Java 21, also using Java 8 classfile output compiled with `javac --release 8`.
* AddressSanitizer and UndefinedBehaviorSanitizer native suite: passed.
* Java 8 parsing of backend and binding: passed; **not** Forge type checking or compilation.
* Forge build, Java 8 runtime, client/server launch, and gameplay: **not tested**. The environment has Java 21 only and cannot resolve Maven Forge. No runnable mod JAR is claimed.

## Smoke test

Create a new disposable creative world. `/give @p openblocks_native:elevator_white 2` and place same-color elevators on the same column, within 20 blocks. Jump and sneak. Check the creative tab, redstone breaker/fan, stack two tanks, fill/drain with water buckets, test /dev/null only with disposable items, and test paint mixing by loading cyan/magenta/yellow/black dye, sneak-clicking a dye to choose a target, and using a milk bucket. Retrieve after 300 ticks. Save/reload and repeat. Test graves using expendable inventory and check inventory recovery after death. Run both client and dedicated server before using a real world. Existing 26.3 saves are not interchangeable with 1.7.10 saves.
