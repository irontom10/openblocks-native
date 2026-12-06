// SPDX-License-Identifier: GPL-3.0-only
const main = @import("main");
const backend = @import("../../../openblocks_backend.zig");
pub fn init(_: main.ZonElement, _: main.callbacks.Creator) ?*anyopaque {
    return @as(*anyopaque, undefined);
}
pub fn run(_: *anyopaque, params: main.callbacks.ServerBlockCallback.Params) main.callbacks.Result {
    const p = params.chunk.super.localToGlobalPosition(params.blockPos);
    _ = backend.runBlock(p, params.block, false);
    return .handled;
}
