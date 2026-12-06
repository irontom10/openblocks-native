// SPDX-License-Identifier: GPL-3.0-only
const main = @import("main");
const backend = @import("../../../openblocks_backend.zig");
pub fn init(_: main.ZonElement, _: main.callbacks.Creator) ?*anyopaque {
    return @as(*anyopaque, undefined);
}
pub fn run(_: *anyopaque, params: main.callbacks.ClientBlockCallback.Params) main.callbacks.Result {
    const p = params.blockPos;
    const command = main.stackAllocator.print("openblocks_use {d} {d} {d}", .{p[0], p[1], p[2]});
    defer main.stackAllocator.free(command);
    backend.sendCommand(command);
    return .handled;
}
