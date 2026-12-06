# OpenBlocks Native

A game-independent reimplementation of OpenBlocks, written in strict ISO C89. The goal is to reproduce the original mod's mechanics and artwork while keeping game-specific APIs in thin host adapters.

**Version: 0.6.2-alpha.** This is an experimental, incomplete port, not a replacement for the original mod. Use disposable worlds, particularly with machines that destroy blocks or store items.

## Backends

| Host | Target | Status |
|---|---|---|
| Minecraft / Forge | 1.7.10, Forge 10.13.4.1614 | Earlier prototype launched alongside original OpenBlocks; current revision needs runtime testing |
| Minecraft / NeoForge | 26.3, NeoForge 26.3.0.119 | Normal elevator functionality confirmed by user on E01; E02 runtime acceptance pending |
| Cubyz | Pinned master commit `e59ed2d033f27420eb56dc70490d13eb619118ac` | Experimental source overlay; C bridge tested, Zig/game runtime unverified |

## Architecture

```text
       Minecraft 1.7.10       Minecraft 26.3         Cubyz
          Forge / Java         NeoForge / Java        Zig
                 \                /                  /
                     JNI adapter                    /
                           \                        /
                         Stable native C ABI
                                  |
                          ISO C89 gameplay core
```

The core uses caller-owned state and synchronous host callbacks. It has no game, JVM, OS, heap-allocation or threading dependency. Hosts own world storage, rendering, networking, input and physics. Existing native registry IDs and ABI signatures are retained; new capabilities are added rather than silently replacing old contracts. See [ABI documentation](docs/ABI.md).

## Build and test

Linux: GNU Make, a C compiler, and a JDK for JNI. The standalone tests require no Java.

```sh
make test
make test-jni
make -C platform/cubyz/master test
```

### Minecraft 1.7.10

Requires **JDK 8 and Gradle 4.4.1**; do not use modern system Gradle for this backend. The launch script selects the legacy toolchain without changing your shell environment.

```sh
./run-1.7.10.sh setupDecompWorkspace # first setup only
./run-1.7.10.sh build
./run-1.7.10.sh
```

Override the defaults with `OB_JAVA8_HOME` and `OB_GRADLE1710` if installed elsewhere.

### Minecraft 26.3

Requires **JDK 25** and compatible modern Gradle (see the NeoForge MDK). A Gradle wrapper is not bundled.

```sh
./run-26.3.sh build
./run-26.3.sh
```

Override the defaults with `OB_JAVA25_HOME` and `OB_GRADLE263` if installed elsewhere. Both scripts accept Gradle task arguments, including `runServer`.

Both Minecraft adapters package the Linux JNI library for the host architecture. Use matching client/server JARs. The adapters have separate build directories and share the core. For another OS or architecture, supply a prebuilt JNI library with `-Pnative_library=/absolute/path/to/library -Pnative_platform=windows-x86_64 -Pnative_name=openblocks_jni.dll` (adjust for the target; untested). `-Dopenblocks.native.path=/absolute/path/to/library` overrides resource extraction. See the [legacy backend notes](platform/minecraft/1.7.10-forge/README.md) for additional options.

### Cubyz

See the [Cubyz backend instructions](platform/cubyz/master/README.md) for the pinned checkout, installer, compiler requirements and limitations. No Cubyz source checkout or combined executable is distributed here. The approved Cubyz normal-elevator recipe uses four colored cloth blocks and one iron ingot in place of Minecraft's wool and ender pearl. Its rotating conversion uses an elevator and two iron ingots and currently produces white output, as in the original Minecraft conversion recipe.

## Parity-first development

The original OpenBlocks 1.7.10 source is the behavioral reference. Trace each block's entire lifecycle, implement the common rules in C89, integrate each host and compare actual in-game behavior before marking it complete. Registration or a passing native unit test is not evidence of gameplay parity.

- [E01: Normal elevator](docs/ELEVATOR-PARITY.md) — basic function confirmed on NeoForge 26.3; full acceptance still pending.
- [E02: Rotating elevator](docs/ROTATING-ELEVATOR-PARITY.md) — native tests passed; game acceptance pending.
- [Upstream feature inventory](docs/PARITY.md) — remaining blocks, items, entities and known gaps.
- [Artwork attribution](docs/ARTWORK.md) — upstream assets and provenance.

Other registered blocks and items remain prototype implementations, some incomplete or nonfunctional. Do not treat them as finished ports.

## Licensing

New core code is GPL-2.0-only ([COPYING](COPYING)). Original OpenBlocks and OpenModsLib material is MIT-licensed; see [OpenBlocks notice](LICENSE-OpenBlocks.txt) and [OpenModsLib notice](LICENSE-OpenModsLib.txt). Original artwork and derived artwork retain attribution. OpenBlocks Native is independent and is not affiliated with OpenMods, Mojang, NeoForge or PixelGuys.

The Cubyz-side Zig glue is GPL-3.0-only; the C core and bridge remain GPL-2.0-only. These separately maintained sources are provided for local development. GPL-2.0-only and GPLv3 are not compatible for distribution of a linked combined work without additional permissions or compatible relicensing. **Do not distribute a combined Cubyz binary under the current licensing arrangement.** This package supplies no such binary.
