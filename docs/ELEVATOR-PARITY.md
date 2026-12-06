# E01 — normal elevator: source-parity candidate

Reference: OpenMods/OpenBlocks `1.7.10` branch, not a decompilation of the exact installed 1.6 JAR. Source paths under `src/main/java/openblocks/`: `common/block/BlockElevator.java`, `common/item/ItemElevator.java`, `common/ElevatorActionHandler.java`, `common/ElevatorBlockRules.java`, `events/ElevatorActionEvent.java`, `Config.java`. OpenMods/OpenModsLib `1.7.10`: `movement/PlayerMovementManager.java`, `utils/ColorUtils.java`, `utils/EnchantmentUtils.java`.

## Lifecycle and acceptance criteria

| Stage | Reference | Candidate / remaining verification |
| --- | --- | --- |
| Registration | One block, 16 metadata colors, rock, hardness 1 | Existing 16 independent registry names retained for saved worlds; no new IDs. Test placement and drops for all colors. |
| Texture | Original gray texture multiplied by OpenModsLib RGB | Exact base PNG, legacy runtime tint; modern and Cubyz baked RGB. Compare both inventory and world in the same light. |
| Recipe | White elevator: eight wool (wildcard metadata) and one ender pearl | One white recipe in both Minecraft adapters. Test mixed wool; Cubyz retains its own ingredient translation. |
| Recolor | Dye ore dictionary, random eligible color, no consumption | Legacy uses ore dictionary, swaps existing block IDs; modern uses modern dye lookup. Cubyz recoloring not implemented. |
| Input | Rising jump/sneak from client movement hook; origin and dimension packet | Legacy client tick key edge and packet containing original position, validated by server before dispatch. Modern uses server player input. Cubyz uses existing client command hook. Exact input timing not yet verified. |
| Search | Same color (including rotating destinations), 20 blocks, count non-air obstructions up to 4, candidate checked before counting | Shared native rules function. Rules: ignore, increment, abort. Minecraft adapters implement configurable rules; Cubyz default obstruction limit. |
| Clearance | Test each cell across rounded-up player height; air or configured irregular shapes (average collision AABB edge < 0.7) | Both Minecraft adapters implement this policy; modern shape/full-block classifications approximate legacy definitions. Cubyz uses noncolliding cells. |
| Cost | ceil(truncated absolute player Y to destination block Y * XP ratio); creative bypass | Shared cost calculation, Minecraft-specific XP accounting; no Cubyz XP cost. |
| Move | destination Y + 1.1, retain X/Z unless configured to center, sound | Legacy original position update, modern server teleport, Cubyz translates Z-up and center-height coordinates. Original sound copied in both Minecraft adapters; Cubyz sound not implemented. Rotating destination yaw remains existing adapter approximation, not certified. |
| Persistence/removal | Preserve metadata color | Stable block registry names and colored drops; actual save/reload tests pending. |

## Configuration
Both Minecraft adapters create `config/openblocks-native-elevator.properties`. Defaults: `searchDistance=20`, `maxPassThrough=4`, `ignoreAllBlocks=false`, `ignoreHalfBlocks=false`, `centerOnBlock=false`, `irregularBlocksArePassable=true`, `elevatorXpDrainRatio=0`, `specialBlockRules=`. Rules are comma-separated registry names with action suffix, for example `minecraft:stone:abort,minecraft:glass:ignore`. Restart to apply; no live reload. The native range safety cap is 256. Each server/client should use the matching candidate version.

## Cross-test in Forge 1.7.10 before promoting
Use fresh or backed-up world, native and original creative tabs. Native tab now says OpenBlocks Native. Build two parallel independent columns, not mixed original/native columns: cross-mod recognition is not implemented. Compare each under identical settings.

1. All 16 colors: inventory, placement, breaking/drops, save/reload; compare screenshots under equal light. Craft white using mixed wool. Recolor with dyes, verify held count unchanged.
2. Put same-color platforms 20 blocks apart. Jump and sneak separately, hold key through arrival, release and press again. Compare offset X/Z and yaw, play sound. Repeat with 21 blocks (no move).
3. At distances 10–20, place four intervening full blocks, then a fifth; leave destination headroom. Expect success then refusal. Wrong-color intermediate elevator counts as an obstruction. Add a nearer valid same-color elevator (nearest wins).
4. Block destination headroom with a solid cube, then try an irregular collision shape. Compare results, rather than assuming every non-solid shape is accepted. Test both directions.
5. Change special rules, ignore-half, ignore-all and center flags; restart. Compare original settings. Test XP ratio 0.5 in survival with insufficient and sufficient XP, and creative bypass. Compare actual XP delta including distance calculation.
6. Repeat on dedicated server with latency, and then test 26.3; do not declare the block complete from native tests. Cubyz has only search/movement and texture candidate coverage so far.

## Evidence and limits
Strict ISO C89 fixtures exercise four/five obstruction boundary, rule precedence, ignore-all, wrong color, blocked and nearer destinations, unloaded cells, range 19/20, downward travel, input edge, eligibility, host refusal, color and XP cost. JNI tests use `-Xcheck:jni`. Java 8 bridge source compiled with `javac --release 8`. C and Cubyz bridge tests passed with ASan/UBSan. No Forge, NeoForge, or Zig game build or runtime was performed in the authoring environment. The previous unrelated missing-texture and machine behavior defects remain. Do not label this block parity-complete until in-game test results confirm it.

Asset source: original 1.7.10 `assets/openblocks/textures/blocks/elevator.png` Git blob `3e9bdc7e39f3c991a18625fa89e77988748f2cc3`; `assets/openblocks/sounds/teleport.ogg` Git blob `77a930661c2064ef5d6548706f4c9e8bf4b4d558`. Both copied exactly into the Minecraft namespace. Baked color variants derived from original OpenModsLib palette.
