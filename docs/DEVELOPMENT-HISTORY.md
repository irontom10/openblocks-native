> Historical development notes retained from the 0.6.2 source archive. Relative version and testing statements refer to the original development stages. See the root README for current status.

# OpenBlocks Native — 0.6.2-alpha (E02 rotating elevator parity candidate)

**E02 update:** [Rotating elevator lifecycle and acceptance tests](ROTATING-ELEVATOR-PARITY.md).

**E01 update:** [Normal elevator lifecycle, reference sources, test matrix and limitations](ELEVATOR-PARITY.md). This revision focuses on one block; other blocks remain prototype implementations. Game-level parity is not certified.

An independent, GPL-2.0-only reimplementation of OpenBlocks-style mechanics. First target: Minecraft 26.3 / NeoForge 26.3.0.119. This is a prototype, **not** a complete port of OpenBlocks or OpenModsLib. The native gameplay implementation is independent. Original MIT-licensed OpenBlocks textures and fan model geometry are included in the Minecraft adapter (see LICENSE-OpenBlocks.txt and docs/ARTWORK.md). No affiliation with OpenMods.

The strict ISO C89 core defines stable block IDs, elevator scanning, input-edge rules, range and destination selection, machine scanning and power rules, and standalone fluid storage. It has no JVM, Minecraft, OS, heap-allocation or threading dependency. The synchronous host callback interface is in `core/include/ob.h`. JNI marshals values and invokes host callbacks. Minecraft owns world storage, block registration, physics, player identity and networking; the adapter translates those facilities. The full prototype registry remains unchanged by E01 and E02. See [PARITY.md](PARITY.md) for all 41 original block families, 30 original item registrations and 11 entity registrations, including unimplemented features. This is still a partial port.

## Build and test the native engine (Linux)

Requires GNU Make, a C compiler, and a JDK for JNI. The standalone C test does not require Java.

```sh
make test
make test-jni
```

The expanded native and JNI tests were run successfully using GCC and OpenJDK 21, including `-Xcheck:jni`. The C compiler uses `-std=c89 -pedantic-errors -Wall -Wextra -Werror`. This is not a claim that the full Minecraft mod has been tested.

## Build the Minecraft adapter (Linux)

Install JDK 25, a compatible Gradle installation (use the version recommended in the official 26.3 ModDevGradle MDK), Make, and a C compiler. Internet access to Gradle and NeoForge repositories is required. A Gradle wrapper is not bundled.

```sh
export JAVA_HOME=/path/to/jdk-25
export PATH="$JAVA_HOME/bin:$PATH"
make clean
cd platform/minecraft/26.3-neoforge
gradle build
gradle runClient
# or: gradle runServer
```

Expected jar path: `platform/minecraft/26.3-neoforge/build/libs/openblocks-native-0.6.2-alpha.jar`. This project builds and packages the Linux native library for the host architecture. Install on both server and client. For a different OS or architecture, compile the JNI library for that target and pass `-Pnative_library=/absolute/path/to/library -Pnative_platform=windows-x86_64 -Pnative_name=openblocks_jni.dll` (adjust names for the target). Other targets have not been built or tested. `-Dopenblocks.native.path=/absolute/path/to/library` overrides resource extraction.

The adapter is source-only and has NOT been compiled or run against NeoForge: the authoring environment has JDK 21 and lacks dependency access. API signatures were checked against available 26.3 references, but integration corrections may be needed. No playable JAR is supplied.

## Initial in-game test plan

1. Build, launch client and dedicated server, and join with matching mod files.
2. Use `/give @s openblocks_native:elevator_white` and place two white elevators vertically aligned within 20 blocks. Try jump and sneak. Verify the server detects jump/sneak input from the elevator, and that holding a key does not repeat the move.
3. Try a different-color elevator, a blocked destination, a destination beyond 20 blocks, a world-height boundary, and simultaneous jump/sneak. Check movement packets, fall damage, and collision behavior.
4. Test recipes (eight wool of any color around an ender pearl), item models, block drops, reload, and multiplayer. The OpenBlocks creative tab lists all registered blocks. Verify each item texture, block face, all six directions, and both breaker power states. The normal elevator now has original sound and configurable range; original-save migration and permission integration remain unimplemented.

## Layout

- `core/`: freestanding-from-game C89 implementation and mock-world tests
- `bindings/jni/`: native bridge and Java-driven integration test
- `bindings/java/`: loader and stable Java bridge facade
- `platform/minecraft/26.3-neoforge/`: game-specific registration, callbacks and resources
- `docs/ABI.md`: compatibility rules

References for the initial adapter: https://github.com/NeoForgeMDKs/MDK-26.3-ModDevGradle and https://aldak0.ru/javadoc/26.3.x/ .

## 0.2.0 machine prototypes

- `sponge` (ID 17): checks a 7×7×7 cube centered on the block, excluding itself, every 20 game ticks; removes standalone liquid blocks (water/lava) through the host. Does not remove waterlogged solids or prevent all possible liquid-flow artifacts.
- `block_breaker` (ID 18): breaks the adjacent facing block once per rising redstone edge, with drops to the world. The powered latch is stored in block state and set before side effects. Skips block entities, liquid blocks and unbreakable blocks; no tool-specific loot or inventory output.
- `fan` (ID 19): checks a straight six-cell facing column every two ticks, stops at a collision shape or unavailable cell, and applies power- and distance-dependent velocity impulses to entities. Original fan geometry is now used, with static blades; collision remains a full block.
- `ob_tank_v1`: caller-owned 16,000-unit single-fluid tank, simulation, bounded fill/drain, atomic single-thread transfer, and a 12-byte versioned big-endian save format. At 0.2.0 this was native-only; see 0.3.0 below for the added JNI transaction and block entity.

Machine defaults and recipes are independent approximations, not exact original OpenBlocks behavior. Existing elevator IDs and ABI entry points are preserved. No chunk forcing. Test before installing on an existing world: machines can destroy blocks or fluids and do not integrate with claim/protection plugins.

### Machine in-game test checklist (not yet performed)

1. Give yourself each block via `/give @s openblocks_native:sponge`, `block_breaker` and `fan` (same namespace). Verify recipes, drops, orientation and models.
2. Place the sponge by water/lava in a disposable world. Verify the bounded region, waterlogged solids remain, no chunk loading, and operation resumes after world reload.
3. Face the breaker toward an ordinary block; toggle power off/on. Verify one block per pulse, no repeated break while powered, drops, and protection for bedrock and block entities. Check powered placement, piston moves, and save/reload.
4. Aim the fan in all six directions. Verify zero force when unpowered, distance/power falloff, wall obstruction, and movement of items, mobs and players. Test multiplayer synchronization and chunk unload/reload.
5. Rerun the elevator checklist from 0.1.

### Additional host-independent test

```sh
make BUILD=build/sanitize CFLAGS='-O1 -g -fsanitize=address,undefined -fno-omit-frame-pointer' test
```

All three native/JNI/sanitizer checks passed for 0.2.0 in the authoring environment. The NeoForge adapter remains uncompiled/unlaunched (JDK 21 available, JDK 25 required, Gradle dependencies unavailable).

## 0.2.1 artwork update

Original textures for all registered blocks, static original fan model, powered/unpowered breaker model variants, and a registry-driven OpenBlocks creative tab. No native core or JNI ABI changes. Elevator dye colors are baked into individual texture files. Fan animation and precise collision are not implemented. Minecraft rendering and the tab still require a real NeoForge client test.


## 0.3.0 machine expansion (current)

All eight new registered blocks have native scheduling and behavior, a Java host adapter, a model, a recipe, a loot table, a translation, and creative tab registration. These are initial gameplay implementations, not feature-parity claims.

| Block ID | Implementation and test instructions | Known limitations |
|---|---|---|
| 20 tank | Right-click with water/lava bucket to fill 1000 units; empty bucket removes 1000. Empty-hand use reports amount. Stack vertically: upper tanks transfer up to 1000 units every five ticks. Save/reload and verify all amounts. Four-step fill visualization. | No capability integration, connected rendering, horizontal equalization, arbitrary fluids or retention when broken. |
| 21 vacuum_hopper | Put a chest/barrel directly beneath, toss items within three blocks on each axis. One item per eight ticks, redstone disables. Test full inventory. | Item-only collection, no XP collection, internal inventory, output configuration, or GUI. |
| 22 block_placer | Put a chest/barrel behind facing direction with ordinary cube blocks; pulse redstone; one block per rising edge. | Plain Block class only, no placement context for complex blocks or claim protection. |
| 23 item_dropper | Chest/barrel behind; one item from first nonempty slot per rising edge, into clear front cell. | No GUI or internal inventory. |
| 24 sprinkler | Water tank immediately below; immature crops within 4 horizontal and 1 vertical blocks. One crop per 80 ticks consumes 50 units, redstone disables. | No animations, hydration, particles or randomized coverage. |
| 25 xp_drain | Place on tank, stand on plate in survival mode. One XP point every five ticks yields 20 units; verify XP at level boundaries and full/incompatible tank. | No mod-fluid capability integration; interaction with other XP mods untested. |
| 26 xp_shower | XP tank directly above, clear space below, apply redstone. One XP point emitted every 10 ticks. | Static model, no animation. |
| 27 bear_trap | Lead mob onto trap; applies strong slowness for 40 ticks, refreshed every five ticks. | Prototype restraint only; no jaw animation, capture state, damage or player trapping. |

Native ABI v1 signatures and old IDs remain unchanged. New opcodes are documented in `docs/ABI.md`. The C core/JNI suite and ASan/UBSan tests passed. Minecraft 26.3 adapter compilation and in-game behavior remain UNTESTED (JDK 25/Gradle dependencies unavailable here). Use a disposable world, especially around destructive machines and fluid/XP storage. The supplied recipes and new static geometry are approximations. The native registry automatically exposes all 27 blocks in the existing creative tab.

### Still missing / next subsystem milestones

- Full item and fluid capability interoperability, inventory GUIs, exact recipes, tank item persistence, configurable output faces, vacuum XP capture, XP bottler and auto-enchantment/auto-anvil.
- Items and equipment (hang glider, sleeping bag, cursor, sonic/other goggles, building tools, paint tools, crane controls).
- Entity and death systems (luggage, graves, trophies, golden egg, piggy bank).
- Construction and display systems (guide, drawing table, cartographer/height maps, flags, light boxes, paint mixer and painted blocks, radio, projectors, elevators' advanced variants and remaining miscellaneous blocks).
- Original world-save migration, localization, feature configuration, networking and protection integration.

The full upstream registry is the feature reference: https://github.com/OpenMods/OpenBlocks/blob/master/src/main/java/openblocks/OpenBlocks.java . No unimplemented placeholder blocks are registered as if they were complete.

## 0.4.0 source changes

- Rotating elevators in all 16 colors (IDs 36–51), compatible with normal elevators, destination-facing yaw.
- Heal, XP bottler, scaffolding, path, oversized stone/wood buttons, hatch ladder and rope ladder.
- Standalone item registry, seven behavior items and ten generic crafting ingredients. The glider's flight and pedometer's distance calculations are in the C core. Sponge-on-a-stick uses bounded native liquid absorption.
- Creative tab includes block and standalone item registries. Nine upstream textures imported; some new assets are derived or vanilla substitutes. New recipes are approximations, not copied upstream.
- Tests: strict C89, JNI with `-Xcheck:jni`, ASan/UBSan passed in authoring environment. No NeoForge/JDK25 build or launch was possible.

Do not assume the new features have exact gameplay parity. In particular the glider has no deployed entity/client predictor, the XP bottler uses a chest above and tank below, and other complex systems remain missing. See `docs/PARITY.md`.

## 0.5.0-alpha partial port

Adds target, grave, /dev/null and cursor source implementations. Native CMYK mixing is available but not wired to the game; do not count it as a ported painting system. The target uses provisional geometry and vanilla textures. Grave front, cursor and dev/null use retrieved upstream art. The grave has no backup file or claims integration; use disposable worlds only. Dev/null intentionally discards matching excess items. Test death/reload/recovery, owner checks, cursor reach/cost and filter pickup with disposable items before use in existing worlds. All previous IDs are retained. See docs/PARITY.md for the unfinished features.

Validation in this environment: strict C89 unit tests, JNI bridge with JDK 21 and -Xcheck:jni, ASan/UBSan, 337 JSON files and 63 PNGs passed. NeoForge 26.3 adapter was not compiled or run (JDK 25 and dependencies unavailable). Source inspection against selected 26.3 Javadocs is not a compiler test.

## 0.6.0-alpha: painting and portable tank contents

Four blocks and two items added. Existing native IDs unchanged. The C89 core implements six independent 24-bit RGB face values, paint transfer, CMYK dye stock/cost, batch state and collection. The adapter stores state in block entities and item components and registers six client block tint sources. Native/JNI tests run independently of Minecraft.

### Painting test procedure

1. Obtain `paint_mixer`, `paint_can`, `canvas`, `canvas_glass`, `paintbrush`, and `squeegee` from the OpenBlocks creative tab.
2. Right-click mixer with cyan, magenta, yellow, black dyes to deposit one dye (255 units) per click. Each channel holds up to two dyes. Sneak-right-click with a dye to select its color, or with paper renamed `#RRGGBB` to select exact RGB.
3. Right-click with milk bucket or empty paint can to start a 300-tick batch. Dye amounts are reserved up front. Right-click with empty hand to check status or collect finished 30-use paint can.
4. Place the can; use brush on it to load up to 24 uses. Click individual canvas faces to paint, sneak-click to paint all six. Squeegee erases one or all faces. Empty hand reports a face's exact color. Sneak-use brush in air to clear it.
5. Save, exit, reload, and verify separate face colors and remaining can/mixer quantities. Break/re-place paint can and filled tank; normal loot drops should retain their data.

**Not verified in-game.** There is no original mixer GUI or stencil/layer renderer, no arbitrary vanilla block conversion, no connected tank rendering. Mixer uses interaction-based controls, provisional cube geometry, approximate recipes; unfinished mixer contents are lost when the machine is destroyed. Brush/can artwork is original. Glass translucency, tint updates and item-data retention require Minecraft verification. Test in a disposable world.

## Second backend: Minecraft Forge 1.7.10

See [platform/minecraft/1.7.10-forge/README.md](../platform/minecraft/1.7.10-forge/README.md) for the legacy build commands, coverage and test limits. Both adapters share the same C89 core and JNI library. The legacy adapter is source-only pending a Forge compile/launch. The native ABI is unchanged.

## Third backend: Cubyz (source overlay)

See [platform/cubyz/master/README.md](../platform/cubyz/master/README.md). Direct C89 linkage with a Zig host adapter, without Java or JNI. Pinned Cubyz master source overlay, 37 block variants with source integrations, 37 provisional recipes and 40 textures. Native core and Minecraft backends are unchanged. This is a partial, uncompiled Cubyz port; license compatibility must be resolved before combined binary redistribution.
