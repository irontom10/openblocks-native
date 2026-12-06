# Host ABI v1

The native core must not include JNI, Minecraft or platform-specific headers. Host callbacks use a caller-owned context valid only for the duration of the synchronous operation. Do not retain it. No worker threads or native heap allocation are used. The current ABI has 32-bit signed and unsigned integers and ordinary native pointers; it is a same-platform ABI, not a cross-architecture binary or on-disk wire format.

- Never renumber mod-local IDs or repurpose existing constants.
- Keep v1 structures and functions stable. New fields require careful prefix-size checks; if semantic or layout compatibility cannot be maintained, introduce a new versioned structure and entry point while retaining v1.
- Never serialize raw structs or pointers. Future persistent state should use explicit fields, sizes, byte order and a versioned schema. Tank wire encoding is explicit; no game-side persistent native tank state exists yet.
- `block_at` returns 0 for other blocks, 1–16 for elevators, or -1 when world data is unavailable. The core stops scanning on unavailable world data.
- `can_land` returns positive for safe destination, 0 for obstructed, negative for unavailable. Host must perform real collision, bounds and authority checks; the core owns target selection.
- `move_player` returns positive only for a successful teleport. The host must revalidate the destination. No native client input is trusted as a teleport request; the adapter runs on the server thread.
- `ob_elevator_tick` returns 1 for moved, 0 for no move, -1 for invalid ABI/input or failed teleport. Pending Java callback exceptions propagate out of JNI without further callbacks.

The Java bridge is deliberately independent of any mod loader. The NeoForge adapter is the sole owner of Minecraft imports. The v1 elevator interface is unchanged. The additive machine registry, machine host interface and tank primitives are documented below. World handles, a general inventory API and a full scheduler remain future additions.

## Additive machine interface (0.2)

`ob_machine.h` introduces a separate ABI v1. Legacy `ob_block_count` and `ob_block_name` still describe only elevators; use `ob_registry_count` and `ob_registry_name` for the full registry. IDs 17–19 are sponge, block breaker, fan. A newer adapter requires the new native symbols; an old adapter can still use the old symbols in the new library.

`ob_machine_run` executes synchronously with a caller-owned callback context. Directions are signed unit-axis vectors; signal values are 0–15. Sponge ignores direction. The host stores the breaker power latch and must commit it before a rising-edge run. Scheduling interval is in host simulation ticks; the host owns scheduling and chunk lifetime.

Action opcodes: 1 remove standalone liquid; 2 break block with host-managed drops; 3 query whether airflow can pass; 4 apply force to entities in the cell, along the provided vector. Positive callback return means success, zero means no effect or obstruction, negative means unavailable/error. Sponge skips unavailable cells; fan stops at unavailable or obstructed cells; breaker attempts only one cell. The host must enforce world bounds, permissions, and mutation validity. Current Minecraft prototype does not integrate with claim plugins. Force is a host-unit velocity impulse, not a physical SI force. No native callback context is retained.

`ob_tank.h` defines caller-owned storage with a 16,000-unit cap. Fluid ID 0 is reserved for empty; a future host must establish stable persistent fluid IDs, never transient registry indices. `simulate` is non-mutating; transfer is atomic under the single-thread calling contract. Wire layout: bytes 0–2 ASCII OBT, byte 3 format version 1, bytes 4–7 unsigned fluid ID big-endian, bytes 8–11 amount big-endian. Invalid decode leaves destination unchanged. No native allocation or game-specific references.

## Additive machine operations (0.3)

IDs 20–27 are tank, vacuum hopper, block placer, item dropper, sprinkler, XP drain, XP shower, bear trap. Existing IDs and signatures remain unchanged. `ob_registry_count` is now 27; adapters must ship with their matching native library because enumerating an expanded registry requires implementing the new host opcodes. The elevator-only registry remains 16.

The final callback argument is an opcode-specific scalar (not always velocity). New operations: 5 transfer up to 1000 units to tank below, 6 collect one dropped item from selected cell, 7 place one item, 8 drop one item, 9 grow one crop for 50 water units, 10 drain one XP point for 20 units, 11 release one XP point for 20 units, 12 apply a 40-tick trap effect. The host checks source/destination availability, authorizes mutations, owns inventory objects and entity identities, and implements the world transactions. Native scanning stops after one successful collection/growth operation per scheduled tick. A powered vacuum hopper or sprinkler is disabled; shower runs when powered; placer and dropper run on rising edges. All other callbacks retain v1 behavior. Direction-agnostic machines accept zero direction.

`ob_tank_quote` and JNI `tankQuote` are additive, nonmutating whole-quantum transaction queries. The host commits the returned amount synchronously. A request of 1000 with quantum 1000 is all-or-nothing. The adapter's persistent fluid IDs are 1 water, 2 lava, 3 liquid XP; 0 means empty. These are not Minecraft registry ordinals. Minecraft stores explicit version/fluid/amount fields in a block entity. The C wire format remains unchanged. Tank contents are currently lost on block removal; do not dismantle filled tanks. Full capability exposure, fluid registry expansion and item-component persistence are not implemented.

## Additions in 0.4.0

IDs 28–35 are heal, XP bottler, scaffolding, path, big button, big wooden button, ladder, rope ladder; 36–51 are rotating elevators matching original elevator colors. Old `ob_block_count()` stays 16, while `ob_registry_count()` returns all registered block variants. Host callbacks accept new machine operations 13–16; unknown opcodes must return unavailable. `ob_item.h` defines a separate item registry, bounded sponge operation, caller-owned pedometer state and native velocity calculation. The old exported function signatures and existing block IDs are unchanged. No game objects enter the native core. Pedometer state is transient and owned by the host. New item callbacks do not imply support in old platform adapters.

## Additions in 0.5.0

Append-only block IDs 52 target and 53 grave; standalone item IDs 18 dev_null, 19 cursor. `ob_interact.h` adds target scoring, a native bounded grave search, cursor cost, single-stack capacity quote, and CMYK conversion. Grave search callback opcode 17 reports availability and returns 1 for a selected site, 0 to continue, negative for failure. The adapter owns persistent item payloads, item equality, and world operations. The native color calculation has no game adapter yet.

## Additions in 0.6.0

IDs 54–57 canvas, canvas_glass, paint_can, paint_mixer; item IDs 20–21 paintbrush and squeegee. `ob_canvas_paint` takes caller-owned six RGB ints (unpainted = -1, face 6 = all). Face order down/up/north/south/west/east is fixed. `ob_paint_dip` quotes transfer from can (max 30) to brush (max 24), refusing mixing colors in a nonempty brush. `ob_mixer` operates on seven signed ints: C/M/Y/K stock (0–510), target RGB, remaining ticks (0–300), ready flag. Actions deposit/select/start/tick/collect are 0–4. Start atomically consumes sufficient dye stock; invalid inputs and failed starts do not mutate. No heap, no game-specific headers. Java caller serializes fields explicitly; client tint code reads immutable face snapshots. Tank item retention is a host-side change, not an ABI change.

## E01 additive elevator API

`ob_elevator_tick_rules` extends the existing search with obstruction policy, `ob_elevator_rgb` provides the original palette, and `ob_elevator_xp_cost` calculates original travel cost. Existing `ob_elevator_tick`, host layout, JNI methods and registry IDs are retained. New Java host extends the existing host interface; old callers remain supported. See ELEVATOR-PARITY.md for adapter limits.

E02 adds `ob_elevator_placement`, `ob_elevator_turn`, and `ob_elevator_arrival_yaw`. Canonical arrival quadrant: south 0, west 1, north 2, east 3. Face IDs down/up/north/south/west/east = 0..5. Normal destination returns 360 (preserve yaw). Invalid returns -1. No existing IDs, exported signatures or callback structures changed.
