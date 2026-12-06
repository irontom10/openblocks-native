// SPDX-License-Identifier: GPL-3.0-only
const main = @import("main");
const backend = @import("../../openblocks_backend.zig");
pub const description = "Travel to the next same-color OpenBlocks elevator.";
pub const usage = "/openblocks_lift <up/down>";
pub const Args = union(enum) {
    @"/openblocks_lift <direction>": struct { direction: enum { up, down } },
};
pub fn execute(args: Args, source: main.server.command.Source) void {
    if (source != .user) return;
    const direction = args.@"/openblocks_lift <direction>".direction;
    _ = backend.lift(source.user, if (direction == .up) 1 else 2);
}
