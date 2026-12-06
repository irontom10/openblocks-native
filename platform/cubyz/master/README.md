> Current revision: E02 (0.6.2-alpha). The normal elevator recipe substitution (cloth and iron ingot) is intentional. Rotating elevator conversion currently outputs white. E01/E02 supersede the original elevator implementation details below; see the root README and parity documents.

# OpenBlocks Native — Cubyz backend (experimental)

Target: PixelGuys/Cubyz commit `e59ed2d033f27420eb56dc70490d13eb619118ac` (master, Zig 0.17 development toolchain, Cubyz 0.5.0-dev). This is a source overlay, not a dynamically loaded Cubyz plugin or a ready-to-run executable. It does not require Java, JNI, Forge or NeoForge. The C89 core is copied byte-for-byte from the existing dual-backend release and compiled directly into the host by Zig's build system. No existing native ID, header, ABI or Minecraft adapter is changed.

## Install and test on Linux

From the extracted `openblocks-native` directory:

```sh
make test
make -C platform/cubyz/master test

git clone https://github.com/PixelGuys/Cubyz.git ../Cubyz
git -C ../Cubyz checkout e59ed2d033f27420eb56dc70490d13eb619118ac
python3 platform/cubyz/master/install.py --check ../Cubyz
python3 platform/cubyz/master/install.py ../Cubyz
cd ../Cubyz
./run_linux.sh
# Or, with the exact compatible Zig version already installed:
# zig build run
```

The installer refuses other commits, tracked modifications, mismatched anchors, and conflicting destination files. Use a disposable checkout and test world. It does not fetch Cubyz or modify the existing OpenBlocks source tree. Use Cubyz's compatible compiler bootstrap; the system Zig version might be incompatible. The installer preflights writes but is not a transactional filesystem operation.

## Implemented adapter source

37 concrete blocks, 37 provisional shapeless recipes and 40 textures. Search `openblocks_native:` or `.openblocks` in Cubyz's normal creative inventory. Assets are independent ZON definitions, and the C ABI resolves stable mod IDs by names rather than Cubyz's world-local numeric palette.

| Feature | Native source called | Cubyz integration / limitations |
|---|---|---|
| 16 ordinary elevators | `ob_elevator_tick` via `ob_cubyz_elevator` | Jump/crouch on same-color elevator; server searches loaded blocks up to 20 units and checks two destination cells. |
| 16 rotating elevators | same | Destination orientation maps Cubyz planar rotation data to yaw; provisional and requires runtime verification. |
| Sponge | `ob_machine_run` | Placement/neighbor update/random-tick callbacks and manual right-click. Removes fluid-tagged loaded blocks in a 7×7×7 cube. Timing differs from Minecraft. |
| Block breaker | `ob_machine_run` | Right-click supplies a one-shot synthetic signal; native direction calculation drives compare-and-swap and normal drops. No automatic redstone. Refuses fluid, block-entity and nonpositive-health targets. Not a claims-aware implementation. |
| Fan | `ob_machine_run` | Always on, player-only, client physics; native obstruction/range/force with Cubyz velocity conversion. No item or mob movement; approximate graphics and force. |
| Healing block | `ob_machine_run` | Server checks players standing over the block every 20 server update iterations and restores health. No saturation equivalent. |
| Scaffolding | `ob_machine_run` | Random-tick decay with normal drops; provisional cube collision/rendering. |

Cubyz's Z axis is vertical. `ob_cubyz.c` translates both coordinates and direction vectors to/from the engine's Y-up convention. The native bridge tests verify this independently of Zig. Cubyz's game owns all host-side actions, including teleport networking, collision queries, block mutation and drops.

Elevator input and right-click activation use Cubyz's existing reliable command transport. Both commands are permission-controlled by Cubyz:

- `/openblocks_lift up` and `/openblocks_lift down` (fallback if input hook fails).
- `/openblocks_use <x> <y> <z>` (fallback for sponge/breaker, requires a nearby matching block).

Administrators can grant `/command/openblocks_lift` and `/command/openblocks_use` using `/perm add whitelist @<playerIndex> <permissionPath>` as appropriate. Only grant destructive-machine access to trusted players. The backend does not automatically broaden existing server permissions. Vanilla jump is reserved while jump is held on a grounded elevator. Rotating destinations and client prediction must be checked in game.

### Smoke test

1. Start a disposable world. Obtain two white elevators and a red elevator from the creative search. Place the two white elevators on the same column 5–10 blocks apart with two clear cells above each. Check jump, crouch, wrong-color rejection, obstruction and loaded-chunk limits. Check a rotating destination.
2. Place sponge in a small water pool; check placement, adjacent water changes and manual activation. Check ordinary nonfluid blocks remain unchanged.
3. Place a breaker facing a disposable block. Right-click; check it removes one target and creates drops. Test obstruction by a chest and a fluid. Do not use on protected structures.
4. Place a fan and walk in/out of its six-block output path; put a wall in that path. Compare strength at different distances and orientations.
5. In survival, stand on a healing block while injured. Check scaffolding random decay. Save/reload and verify the added block IDs persist in Cubyz's palette.

## Explicitly not ported

20 remaining v0.6 block variants (tank, vacuum hopper, block placer, item dropper, sprinkler, XP drain/shower/bottler, bear trap, path, two large buttons, two ladders, target, grave, canvas/glass canvas, paint can and mixer); all 21 standalone items; original OpenBlocks features missing from v0.6. The native routines remain available, but no inert placeholders for these features are registered in Cubyz. Cubyz does not offer Minecraft's exact redstone, XP, crop, enchantment or entity model. These require game-specific adaptations, and this backend does not implement them. All 37 recipes are Cubyz-specific approximations, not identical to Minecraft. Textures are reused from the existing port, with provisional cube models and orientation.

## Validation and license

Verified here: strict ISO C89 core, JNI regression, Cubyz C bridge ID/axis/edge/landing/dispatch tests, ASan/UBSan for the bridge, 40 PNGs, installer anchor uniqueness against the pinned upstream source, and installer collision/preflight behavior on synthetic fixtures. **Zig compilation, Cubyz launch, rendering, multiplayer and runtime behavior are untested.** No Zig toolchain or upstream build dependencies were available in the execution container. The source overlay must be compiled and tested locally.

Cubyz is GPLv3; this existing core is GPL-2.0-only, and original OpenBlocks artwork is MIT. New Cubyz-side Zig glue is GPL-3.0-only; new C-side bridge code is GPL-2.0-only. Existing licenses are not modified. These source files are provided separately for local integration and testing; do not distribute a linked combined build without obtaining compatible licensing permission from the relevant copyright holders. Merely changing the linkage method does not automatically solve the GPL incompatibility. No combined executable is included.
