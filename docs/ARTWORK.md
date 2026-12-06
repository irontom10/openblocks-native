# Original OpenBlocks artwork

Upstream: https://github.com/OpenMods/OpenBlocks (master, asset blobs identified below).
Copyright (c) 2015 OpenMods Team. MIT license retained in the source root and packaged META-INF/LICENSE-OpenBlocks.txt. The new implementation remains GPL-2.0-only; imported artwork and adapted upstream geometry retain MIT attribution.

Original PNG pixel data is preserved (non-rendering metadata removed). Original elevator grayscale is multiplied by a standard dye palette at authoring time, with white retaining the original grayscale. The original 1.12 blockstates used a tinted cube. This port uses separate baked textures to avoid a version-dependent runtime tint handler.

| Upstream `src/main/resources/assets/openblocks/textures/blocks/` | Git blob SHA |
|---|---|
| elevator.png | 3e9bdc7e39f3c991a18625fa89e77988748f2cc3 |
| sponge.png | 1195e873233d0a07a9543be63dcd68cd3e8fb793 |
| block_breaker_side.png | f88f9d2d4fa85354ecbb6bfd245a58f58a7c0f45 |
| block_breaker_back.png | 740f56cf074a4a591a65aa9cac5de016ee87c7d8 |
| block_breaker_active.png | 8bb21d5432f6f1b31bc051073d7ae26bef32e9a3 |
| block_breaker_inactive.png | 3e09defcea1ec1a560e8b5e1a59916803313dfd9 |
| fan_frame.png | 3cf53e29b61d8b7cc2fdc73db4cd78f942d85001 |
| fan_blades.png | 101df7e10924e5ab753a62b0c17016e5e353ad87 |

Fan geometry adapted from upstream `models/block/fan_frame.json` (aa7c31bb3e84528c8b69d234354447574745884d) and `fan_blades.json` (4640bdc644e307fa0eb7b0cc9ec7c2c86eaa2ce2), credited to upstream and Blockbench. The two models are combined with the legacy inventory blade offset; the fan is static. The old dynamic OpenMods model evaluator is not required. Breaker model faces and redstone variants follow upstream `blockstates/block_breaker.json` with north as the canonical forward face.

NeoForge creative-tab API reference: https://github.com/NeoForgeMDKs/MDK-26.3-ModDevGradle/blob/main/src/main/java/com/example/examplemod/ExampleMod.java

## 0.3.0 artwork

Additional original PNGs from OpenMods/OpenBlocks master, `src/main/resources/assets/openblocks/textures/blocks/`: tank, vacuum_hopper_body, block_placer_side, block_placer_back, block_placer_front, item_dropper, item_dropper_front, sprinkler, xp_drain, xp_shower, beartrap. Non-rendering PNG metadata removed; the pixels are preserved. All are covered by the bundled OpenBlocks MIT notice. New models use simplified static geometry; the tank fill geometry is new and uses vanilla textures for liquids/XP. Original custom model renderers, animated mechanisms and connected tank frames are not yet ported.

0.4.0 additional original OpenBlocks master assets from `src/main/resources/assets/openblocks/textures/`: `items/wrench.png`, `items/sponge_on_a_stick.png`, `items/hang_glider.png`, `items/glider_wing.png`, `items/xp_bucket.png`, `blocks/path.png`, `blocks/heal.png`, `blocks/scaffolding.png`, `blocks/rope_ladder.png`. Repacked PNG data with non-rendering metadata stripped; original MIT attribution retained. Rotating elevator textures are derived from the tinted elevator art with directional markings added. Other new resources use vanilla art until the original assets are ported. Recipes and some geometry are independent approximations.

0.5.0: Original OpenMods/OpenBlocks master textures `blocks/grave_front.png`, `items/cursor.png`, `items/dev_null.png` imported with ancillary PNG metadata stripped. Target uses vanilla target art and provisional geometry; grave geometry provisional.

0.6.0: 13 original PNG textures imported from OpenMods/OpenBlocks master: `blocks/canvas.png`, `blocks/canvas_glass.png`, `blocks/paint_mixer.png`, the seven `blocks/paint_can_*` textures, `items/paintbrush_handle.png`, `items/paintbrush_paint.png`, and `items/squeegee.png`. Original paint can geometry adapted from `models/block/paint_can.json`; tint index normalized to 0. Mixer model is provisional. All original artwork is distributed under the existing MIT notice.

E02: OpenMods/OpenBlocks 1.7.10 `src/main/resources/assets/openblocks/textures/blocks/elevator_rot.png`, exact Git blob `51229e8a1b6562b55281f48d8025af54658e9366`. Legacy top icon rotations and modern/Cubyz RGB variants derived from that original asset.

E01/E02 also reference OpenModsLib 1.7.10 for the original color palette, movement handling and orientation rules. Its MIT notice is retained in LICENSE-OpenModsLib.txt. Both original upstream notices were checked against the 1.7.10 and master branches.

Repository cleanup: legacy 1.7.10 elevators use a single original grayscale side texture with runtime tint, plus four rotated top icons for rotating elevators. The superseded 32 baked color PNGs are not needed by that backend. NeoForge and Cubyz retain their baked color assets. The original rotating source PNG is retained for provenance.
