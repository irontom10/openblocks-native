#!/usr/bin/env python3
"""Install the source-only backend into a clean checkout at the pinned revision."""
# SPDX-License-Identifier: GPL-2.0-only
import argparse
import pathlib
import subprocess
import sys

HERE = pathlib.Path(__file__).resolve().parent
ROOT = HERE.parents[2]
COMMIT = 'e59ed2d033f27420eb56dc70490d13eb619118ac'

BUILD_ANCHOR = '\tconst exe = b.addExecutable(.{\n\t\t.name = "Cubyz",'
BUILD_CODE = '''\t// OpenBlocks Native: C89 core, no JVM or JNI.
\tmainModule.addIncludePath(b.path("src/openblocks_native/core/include"));
\tmainModule.addIncludePath(b.path("src/openblocks_native/bridge"));
\tmainModule.addCSourceFiles(.{
\t\t.files = &.{
\t\t\t"src/openblocks_native/core/src/ob.c",
\t\t\t"src/openblocks_native/core/src/ob_machine.c",
\t\t\t"src/openblocks_native/core/src/ob_tank.c",
\t\t\t"src/openblocks_native/core/src/ob_item.c",
\t\t\t"src/openblocks_native/core/src/ob_interact.c",
			"src/openblocks_native/core/src/ob_event.c",
\t\t\t"src/openblocks_native/bridge/ob_cubyz.c",
\t\t},
\t\t.flags = &.{"-std=c89", "-pedantic-errors", "-Wall", "-Wextra", "-Werror"},
\t});
\tconst ob_c = b.addTranslateC(.{
\t\t.root_source_file = b.path("src/openblocks_native/bridge/ob_cubyz.h"),
\t\t.target = target,
\t\t.optimize = optimize,
\t});
\tob_c.addIncludePath(b.path("src/openblocks_native/core/include"));
\tmainModule.addImport("openblocks_c", ob_c.createModule());
\tif (target.result.os.tag == .linux) mainModule.linkSystemLibrary("m", .{});

'''
PATCHES = {
    'build.zig': [(BUILD_ANCHOR, BUILD_CODE + BUILD_ANCHOR)],
    'src/game.zig': [
        ('\tphysics.calculateVolumeProperties(.client, &player.volumeProperties, player.super.pos, player.outerBoundingBox, physics.playerAirTerminalVelocity);',
         '\tconst ob_consumes_jump = @import("openblocks_backend.zig").clientTick(deltaTime);\n\tphysics.calculateVolumeProperties(.client, &player.volumeProperties, player.super.pos, player.outerBoundingBox, physics.playerAirTerminalVelocity);'),
        ('\t\tif (keyboard.key("jump").pressed) {\n\t\t\tif (player.isFlying.load(.monotonic)) {',
         '\t\tif (keyboard.key("jump").pressed and !ob_consumes_jump) {\n\t\t\tif (player.isFlying.load(.monotonic)) {'),
    ],
    'src/server/world.zig': [
        ('\t\tself.tick();\n\t\t// TODO: Entities', '\t\tself.tick();\n\t\t@import("../openblocks_backend.zig").serverTick(self);\n\t\t// TODO: Entities'),
        # Queue a placement event instead of executing the sponge while a chunk mutex is held.
        ('\t\tself.triggerNeighborBlockUpdates(wx, wy, wz);\n\n\t\treturn null;',
         '\t\tself.triggerNeighborBlockUpdates(wx, wy, wz);\n\t\tif (currentBlock.typ != newBlock.typ and @import("../openblocks_backend.zig").id(newBlock) == @import("openblocks_c").OB_SPONGE) {\n\t\t\tif (self.getSimulationChunkAndIncreaseRefCount(wx, wy, wz)) |sim| {\n\t\t\t\tdefer sim.decreaseRefCount();\n\t\t\t\tsim.blockUpdateSystem.add(pos);\n\t\t\t}\n\t\t}\n\n\t\treturn null;'),
    ],
    'src/callbacks/block/server/_list.zig': [
        ('pub const replace_block_type = @import("replace_block_type.zig");', 'pub const replace_block_type = @import("replace_block_type.zig");\npub const openblocks_tick = @import("openblocks_tick.zig");'),
    ],
    'src/callbacks/block/client/_list.zig': [
        ('pub const open_chest = @import("open_chest.zig");', 'pub const open_chest = @import("open_chest.zig");\npub const openblocks_use = @import("openblocks_use.zig");'),
    ],
    'src/server/command/_list.zig': [
        ('pub const tp = @import("tp.zig");', 'pub const tp = @import("tp.zig");\npub const openblocks_lift = @import("openblocks_lift.zig");\npub const openblocks_use = @import("openblocks_use.zig");'),
    ],
    'src/server/command.zig': [
        ('\t\tsource.sendMessage("#00ff00Executing Command /{s}", .{msg});',
         '\t\tif (!std.mem.eql(u8, command, "openblocks_lift") and !std.mem.eql(u8, command, "openblocks_use")) source.sendMessage("#00ff00Executing Command /{s}", .{msg});'),
    ],
}


def patch_text(name, text):
    for old, new in PATCHES[name]:
        if text.count(old) != 1:
            raise ValueError(f'{name}: expected exactly one upstream anchor: {old[:100]!r}')
        text = text.replace(old, new, 1)
    return text


def plan(dest):
    changes = {}
    for name in PATCHES:
        target = dest / name
        changes[target] = patch_text(name, target.read_text()).encode()
    copies = {}
    for src in sorted((HERE / 'overlay').rglob('*')):
        if src.is_file():
            copies[dest / src.relative_to(HERE / 'overlay')] = src
    for sub in ['include', 'src']:
        for src in sorted((ROOT / 'core' / sub).glob('*')):
            if src.is_file():
                copies[dest / 'src/openblocks_native/core' / sub / src.name] = src
    for src in sorted((HERE / 'src').glob('*')):
        if src.is_file():
            copies[dest / 'src/openblocks_native/bridge' / src.name] = src
    for name in ['COPYING', 'LICENSE-OpenBlocks.txt']:
        copies[dest / 'src/openblocks_native' / name] = ROOT / name
    for target, src in copies.items():
        if target.exists():
            raise ValueError(f'Will not overwrite existing file: {target}')
        changes[target] = src.read_bytes()
    return changes


def git(dest, *args):
    return subprocess.check_output(['git', '-C', str(dest), *args], text=True).strip()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('checkout', type=pathlib.Path)
    parser.add_argument('--check', action='store_true', help='validate without writing anything')
    args = parser.parse_args()
    dest = args.checkout.resolve()
    if git(dest, 'rev-parse', 'HEAD') != COMMIT:
        raise ValueError(f'Expected Cubyz checkout at {COMMIT}. Use a separate worktree or clone.')
    if git(dest, 'status', '--porcelain', '--untracked-files=no'):
        raise ValueError('Tracked checkout has local modifications. Use a clean worktree.')
    changes = plan(dest)
    if not args.check:
        # All inputs and destination conflicts were checked before writing.
        for path, data in changes.items():
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(data)
    print(f'{"Validated" if args.check else "Installed"} {len(changes)} source/resource files at {dest}')
    print('No combined binary distributed. Core and Cubyz licenses remain unchanged.')

if __name__ == '__main__':
    try:
        main()
    except (OSError, ValueError, subprocess.CalledProcessError) as e:
        print(f'Error: {e}', file=sys.stderr)
        sys.exit(1)
