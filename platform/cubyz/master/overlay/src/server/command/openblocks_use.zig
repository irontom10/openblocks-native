// SPDX-License-Identifier: GPL-3.0-only
const std = @import("std");
const main = @import("main");
const backend = @import("../../openblocks_backend.zig");
const command = main.server.command;
pub const description = "Activate a nearby OpenBlocks sponge or block breaker.";
pub const usage = "/openblocks_use <x> <y> <z>";
pub const Args = union(enum) {
    @"/openblocks_use <x> <y> <z>": struct { x: command.Coordinate, y: command.Coordinate, z: command.Coordinate },
};
pub fn execute(args: Args, source: command.Source) void {
    if (source != .user) return;
    const a = args.@"/openblocks_use <x> <y> <z>";
    const p = command.resolveCoordinates(a.x, a.y, a.z, source) catch return;
    const low: f64 = @floatFromInt(std.math.minInt(i32) + 512);
    const high: f64 = @floatFromInt(std.math.maxInt(i32) - 512);
    for (0..3) |i| if (!std.math.isFinite(p[i]) or p[i] < low or p[i] > high) return;
    _ = backend.useMachine(source.user, @intFromFloat(@floor(p)));
}
