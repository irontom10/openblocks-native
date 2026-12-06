# E02 — rotating elevator (source-parity candidate)

Reference: OpenBlocks 1.7.10 branch, `common/block/BlockElevatorRotating.java`, `common/tileentity/TileEntityElevatorRotating.java`, `common/ElevatorActionHandler.java`, `Config.java`; OpenModsLib 1.7.10 `block/BlockRotationMode.java` (FOUR_DIRECTIONS), `geometry/Orientation.java`, `utils/BlockUtils.java`. Not a byte-for-byte comparison to the installed JAR.

## Lifecycle
- Registration: all 16 existing rotating variant IDs 36–51 remain stable. Original uses a block plus tile entity for color; here color remains encoded in the stable block ID and orientation in legacy metadata / modern horizontal state / Cubyz planar data. No tile entity needed for Minecraft native variants.
- Crafting: six wool, two iron ingots, one ender pearl, or any normal elevator plus two iron ingots; white output. Both Minecraft backends implement these. Cubyz conversion recipe uses two iron ingots; direct recipe has no equivalent pearl and is omitted.
- Placement: original FOUR_DIRECTIONS chooses the opposite of the placer's horizontal facing. Canonical native quadrant is *arrival* yaw, 0 south, 1 west, 2 north, 3 east; it is deliberately not the original internal metadata ordering. Legacy saved yaw quadrants and modern saved facing values are retained; Cubyz retains its existing planar data, so old Cubyz blocks may change arrival yaw.
- Rendering: exact `elevator_rot.png` blob `51229e8a1b6562b55281f48d8025af54658e9366`, 573 bytes, arrow on top only. Legacy uses rotated icon atlas entries and original runtime tint; modern uses colored top models and four blockstate rotations; Cubyz uses normal side texture and planar top rotation. Inventory rendering orientation and exact world UV mapping still require cross-testing.
- Dye: recolor without consuming dye; preserve direction. Legacy supports ore dictionary; modern uses DyeColor lookup. Cubyz dye not implemented.
- Wrench: top and bottom rotate in opposite directions; horizontal side sets the arrival direction. Shared native rotation table. Both Minecraft adapters use this; Cubyz wrench not implemented.
- Activation: E01 search/clearance/XP rules reused, including mixed normal and rotating same-color destinations. ONLY rotating destinations change yaw; preserve pitch; no change on normal destination. Canonical yaw matches original switch (0,90,180,-90). Cubyz converts to radians and reverses placer facing; actual client rotation sync and arrow alignment not yet verified.
- Persistence/drops: existing native variant IDs retained, direction persisted in world block state; colored item drops discard orientation and placement computes it again. Verify save/reload, creative pick and break in game.

## Acceptance tests
1. Put original and native rotating elevators in parallel columns. Compare all 16 colors, top and side textures, placement facing in four directions.
2. Normal -> rotating, rotating -> normal, rotating -> rotating, both up and down. Verify target-facing yaw, unchanged pitch, X/Z offset and E01 behavior. Test wrong color.
3. Rotate using wrench on top, bottom, and each horizontal face; verify arrow and arrival yaw correspond. Recolor, check no dye consumption and orientation unchanged.
4. Craft both iron recipes; break, pick and replace a nonwhite variant; save and reload orientation.
5. Repeat modern backend and Cubyz (where available). No game build or runtime in authoring environment; only E01 normal elevator was reported functional on 26.3 by user. E02 runtime is pending. Cubyz lacks XP, dye, wrench, original sound and full irregular-block rule parity.

Native tests: strict C89, all color/family pairings in both directions, wrong-color rejection, all directions and wrench faces, JNI calls, sanitizer tests, Cubyz C bridge. Game adapters not compiled here.
