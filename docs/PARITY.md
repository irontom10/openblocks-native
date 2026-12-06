# OpenBlocks upstream feature inventory — 0.6.2-alpha

Reference: [OpenMods/OpenBlocks master, OpenBlocks.java](https://github.com/OpenMods/OpenBlocks/blob/master/src/main/java/openblocks/OpenBlocks.java), original `@RegisterBlock`, `@RegisterItem` and `EntityRegistry` declarations. This is a source-level inventory, not a claim of exact gameplay parity. **No Minecraft integration has been compiled or tested in this environment.** The user reported basic normal-elevator functionality in the E01 NeoForge build. Full parity and E02 runtime remain pending; all other entries are source-level implementations. Existing IDs 1–27 are retained. New native block IDs 28–57 and item IDs 1–21 are separate registries.

## Blocks (41 upstream families)

| Original registration | Current source implementation | Gap |
|---|---|---|
| ladder | Climbable hatch | Vanilla artwork; verify climb support |
| guide | Missing | Shape preview renderer and controls |
| builder_guide | Missing | Build placement and preview |
| elevator | E01: 16 colors; original defaults, art, sounds and rules | Basic NeoForge functionality confirmed; full in-game acceptance pending |
| elevator_rotating | E02 source-parity candidate: original top art, placement, dye, iron recipes, wrench and destination yaw | Minecraft game runtime and Cubyz direction/texture alignment pending; see ROTATING-ELEVATOR-PARITY.md |
| heal | Scheduled heal/food | Approximate potion semantics |
| target | Partial | Fold/deploy, projectile scoring, timed pulse; arrow recovery and exact model absent |
| grave | Partial | Death drops, persistent contents, nearest supported site, owner recovery; backup, config and special events absent; game testing essential |
| flag | Missing | Color variants and geometry |
| tank | Partial | Normal loot/placement source now preserves contents; general fluid capabilities and connected rendering absent |
| trophy | Missing | Mob subtype and sound |
| beartrap | Partial | Slow effect; true capture/release and jaws not done |
| sprinkler | Partial | Tank-driven crop growth, no bone meal, water/spray animation |
| cannon | Missing | Inventory, projectile, orientation, GUI |
| vacuum_hopper | Partial | Items only, adjacent inventory; no XP or side settings |
| sponge | Partial | Bounded native removal; update flags/config differ |
| big_button | Oversized button | Artwork, exact timings |
| big_button_wood | Oversized wooden button | Artwork, verify projectile response over full face |
| imaginary | Missing | Layers/visibility rules |
| fan | Partial | Static blades and full collision |
| xp_bottler | Partial | 8 XP / bottle every 40 ticks, chest above/tank below; no GUI or internal slots |
| village_highlighter | Missing | Village/POI visualization |
| path | Thin noncolliding path | Placement and visual verification |
| auto_anvil | Missing | Repair/rename/cost/XP/GUI |
| auto_enchantment_table | Missing | Enchanting and XP/GUI |
| xp_drain | Partial | Adjacent tank only |
| block_breaker | Partial | Simple drops, no fake-player or protection compatibility |
| block_placer | Partial | Plain blocks from adjacent chest/barrel only |
| item_dropper | Partial | Pulse drops, no speed/GUI |
| rope_ladder | Partial | Hanging support; extension and cascade behavior need integration test |
| donation_station | Missing | GUI and upstream integration |
| paint_mixer | Partial | Native CMYK stock/cost, 300-tick batch, persisted output; no original GUI, capability or animation |
| canvas | Partial | Six independent RGB values, persistence and client tint source; no layers or conversion of existing blocks |
| paint_can | Partial | Persistent 30-use can, brush transfer and item data on normal drops; verify rendering |
| canvas_glass | Partial | Same face state and client tint as canvas; transparency unverified |
| projector | Missing | Map projection renderer |
| drawing_table | Missing | Stencil authoring |
| sky | Missing | Skybox rendering |
| xp_shower | Partial | Adjacent tank and redstone |
| golden_egg | Missing | Hatching and minime |
| scaffolding | Partial | Random decay and original texture; no special placement behavior |

27 of 41 families have source implementations (57 concrete registrations, including 32 elevator colors); 14 are missing. **Zero have a verified NeoForge build/run here.**

## Items (30 original registrations)

| Original registration | Current source implementation | Gap |
|---|---|---|
| hang_glider | Toggle and native velocity calculations | No glider entity, thermals, client prediction or deployed model |
| generic | 10 material subtypes registered separately | Miracle magnet integration absent; recipes/visuals not exact; some are ingredients for unimplemented features |
| luggage | Missing | Entity and inventory |
| sonic_glasses | Missing | Sound visualization |
| pencil_glasses | Missing | Visibility renderer |
| crayon_glasses | Missing | Visibility renderer |
| technicolor_glasses | Missing | Visibility renderer |
| serious_glasses | Missing | Visibility renderer |
| crane_control | Missing | Control/targeting |
| crane_backpack | Missing | Equipment and magnet |
| slimalyzer | Click-to-check vanilla slime chunk | No passive status or original active model/sound |
| xp_bucket | Tank fill and drain | No registered XP fluid capability |
| sleeping_bag | Missing | Sleep without respawn reset, armor, renderer |
| paintbrush | Partial | 24-use refillable brush, single/all face painting; no conversion of vanilla blocks or stencil handling |
| stencil | Missing | Patterns |
| squeegee | Partial | Single/all face erasure; no stencil recovery |
| height_map | Missing | Map data |
| empty_map | Missing | Height-map creation |
| cartographer | Missing | Mapping entity |
| tasty_clay | Eat for food | Original joke mechanic absent |
| golden_eye | Missing | Structure finder |
| generic_unstackable | Missing | Pointer subtype |
| cursor | Partial | Persistent link, original squared-distance cost, normal interaction path; integration untested |
| info_book | Missing | Manual GUI |
| dev_null | Partial | Single-stack filter, overflow discard, offhand loading, sneak unloading, placement; no GUI/nested storage |
| sponge_on_a_stick | Bounded native liquid absorption, damage and lava | Exact damage/update behavior differs |
| pedometer | Native distance and speed tracking, reset/report | Client UI, last-check elapsed time, hotbar-specific tracking |
| epic_eraser | Missing | Recipe remainder behavior |
| wrench | Direction rotation | Does not handle every vanilla/mod block safely; restricted to own directional blocks |
| glyph | Missing | Entity rendering and placement |

11 standalone item registrations have source behavior, plus 10 generic crafting material subtypes. 18 original item registrations are missing. The original deprecated generic cursor meta is intentionally not reintroduced.

## Custom entities (11 upstream registrations)

All missing as custom entities: luggage, xp_orb_no_fly, hang_glider, magnet, mounted_block, player_magnet, cartographer, item_projectile, golden_eye, mini_me, glyph. Vanilla experience orbs are used by the current XP shower; glider movement has a source adapter without the original entity.

## Other upstream systems

Native painting and mixer logic are implemented and tested; their source adapters are present. Stencils, drawing table, conversion of vanilla blocks and original GUI are not implemented. Original enchantments (Explosive, Last Stand, Flim-Flam), commands, configuration, documentation, advancements, sound effects, liquid XP registry/capabilities, original save migration, client-rendered overlays, recipes and integrations are not fully ported. No placeholders are counted as completed features. Tests on disposable worlds only until protection and persistence are verified.
