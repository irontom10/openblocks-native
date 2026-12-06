// SPDX-License-Identifier: GPL-3.0-only
// Cubyz host adapter. All mod decisions are delegated to the native C ABI.
const std = @import("std");
const main = @import("main");
const c = @import("openblocks_c");
const Block = main.blocks.Block;
const Vec3i = main.vec.Vec3i;
const Vec3d = main.vec.Vec3d;
const Neighbor = main.chunk.Neighbor;

const Context = struct { user: *main.server.User };
const FanContext = struct { cell: Vec3i, delta: f64 };

pub fn id(block: Block) c_uint {
    const name = block.id();
    return c.ob_cubyz_id(name.ptr, name.len);
}

fn isLift(block: Block) bool {
    const n = id(block);
    return (n >= 1 and n <= c.OB_ELEVATOR_COUNT) or (n >= c.OB_ROTATING_FIRST and n <= c.OB_ROTATING_LAST);
}

fn readServer(_: ?*anyopaque, x: c_int, y: c_int, z: c_int) callconv(.c) c_int {
    const block = main.server.world.?.getBlock(x, y, z) orelse return c.OB_UNAVAILABLE;
    if (block.typ == 0) return 0;
    const native = id(block);
    return if (native == 0) c.OB_ELEVATOR_OTHER else @intCast(native);
}

fn obstacleServer(_: ?*anyopaque, _: c_int, _: c_int, _: c_int) callconv(.c) c_int {
    return c.OB_ELEVATOR_COUNT_BLOCK;
}

fn safeCell(x: i32, y: i32, z: i32) c_int {
    const b = main.server.world.?.getBlock(x, y, z) orelse return c.OB_UNAVAILABLE;
    return if (b.collide()) 0 else 1;
}

fn landServer(_: ?*anyopaque, x: c_int, y: c_int, z: c_int) callconv(.c) c_int {
    if (z > std.math.maxInt(i32) - 2) return 0;
    const a = safeCell(x, y, z + 1);
    if (a != 1) return a;
    return safeCell(x, y, z + 2);
}

fn moveServer(raw: ?*anyopaque, x: c_int, y: c_int, z: c_int) callconv(.c) c_int {
    const ctx: *Context = @ptrCast(@alignCast(raw.?));
    const world = main.server.world.?;
    const b = world.getBlock(x, y, z) orelse return 0;
    if (!isLift(b) or landServer(null, x, y, z) != 1) return 0;
    const pos: Vec3d = .{
        ctx.user.player().pos[0],
        ctx.user.player().pos[1],
        @as(f64, @floatFromInt(z)) + 2.0,
    };
    // Same teleport mechanism as Cubyz's /tp command.
    main.network.protocols.generic_update.sendTPCoordinates(ctx.user.conn, pos);
    if (id(b) >= c.OB_ROTATING_FIRST and id(b) <= c.OB_ROTATING_LAST) {
        // Cubyz planar data: +X, -X, +Y, -Y. Convert the placer direction
        // to shared quadrant, reverse, then convert Minecraft yaw to Cubyz radians.
        const quadrants = [_]c_int{3,1,0,2};
        const arrival = c.ob_elevator_arrival_yaw(id(b), c.ob_elevator_placement(quadrants[@min(b.data, 3)]));
        const yaw: f32 = -@as(f32,@floatFromInt(arrival)) * (std.math.pi / 180.0);
        main.sync.server.sendSyncOperation(.{ .rotation = .{
            .target = ctx.user, .rotation = .{ctx.user.player().rot[0], 0, yaw},
        } }, ctx.user);
    }
    return 1;
}

fn floorPos(p: Vec3d) ?Vec3i {
    // Leave room for the native search and Cubyz's neighbor calculations.
    const low: f64 = @floatFromInt(std.math.minInt(i32) + 512);
    const high: f64 = @floatFromInt(std.math.maxInt(i32) - 512);
    for (0..3) |i| {
        if (!std.math.isFinite(p[i]) or p[i] < low or p[i] > high) return null;
    }
    return @intFromFloat(@floor(p));
}

pub fn lift(user: *main.server.User, input: c_uint) bool {
    const p = user.player().pos;
    const floor = floorPos(p - Vec3d{0, 0, 1.65}) orelse return false;
    const b = main.server.world.?.getBlock(floor[0], floor[1], floor[2]) orelse return false;
    if (!isLift(b)) return false;
    const relative = p[2] - @as(f64, @floatFromInt(floor[2]));
    // Accept standing/crouching centers; reject requests from far above/below.
    if (relative < 1.65 or relative > 2.05) return false;
    var ctx = Context{ .user = user };
    return c.ob_cubyz_elevator_rules(&ctx, readServer, landServer, moveServer, obstacleServer,
        floor[0], floor[1], floor[2], 0, input, 1, c.OB_DEFAULT_RANGE, 4, 0) == c.OB_MOVED;
}

fn serverAction(raw: ?*anyopaque, op: c_uint, x: c_int, y: c_int, z: c_int,
    dx: c_int, dy: c_int, dz: c_int, amount: f64) callconv(.c) c_int {
    _ = dx; _ = dy; _ = dz;
    const world = main.server.world.?;
    switch (op) {
        c.OB_OP_REMOVE_LIQUID => {
            const b = world.getBlock(x, y, z) orelse return c.OB_UNAVAILABLE;
            if (!b.hasTag(.fluid)) return 0;
            return if (world.cmpxchgBlock(x, y, z, b, .air) == null) 1 else 0;
        },
        c.OB_OP_BREAK_BLOCK => {
            const b = world.getBlock(x, y, z) orelse return c.OB_UNAVAILABLE;
            // Refuse fluids, indestructible blocks, and inventories/block entities.
            if (b.typ == 0 or b.hasTag(.fluid) or b.blockHealth() <= 0 or b.blockEntity() != null) return 0;
            if (world.cmpxchgBlock(x, y, z, b, .air) != null) return 0;
            const loc = main.server.BlockDrop.Location.natural(.{x, y, z}, .{0, 0, 0}, .{1, 1, 1});
            (main.server.BlockDrop.Context{ .oldBlock = b, .newBlock = .air }).drop(loc);
            return 1;
        },
        c.OB_OP_SCAFFOLD_DECAY => {
            const b = world.getBlock(x, y, z) orelse return c.OB_UNAVAILABLE;
            if (id(b) != c.OB_SCAFFOLDING) return 0;
            const chance: u31 = @intFromFloat(amount);
            if (chance == 0 or main.random.nextIntBounded(u31, &main.seed, chance) != 0) return 0;
            if (world.cmpxchgBlock(x, y, z, b, .air) != null) return 0;
            const loc = main.server.BlockDrop.Location.natural(.{x, y, z}, .{0, 0, 0}, .{1, 1, 1});
            (main.server.BlockDrop.Context{ .oldBlock = b, .newBlock = .air }).drop(loc);
            return 1;
        },
        c.OB_OP_HEAL => {
            const ctx: *Context = @ptrCast(@alignCast(raw orelse return 0));
            const user = ctx.user;
            if (user.gamemode.load(.monotonic) == .creative) return 0;
            const player = user.player();
            const missing = player.maxHealth - player.health;
            if (missing <= 0) return 0;
            main.sync.addHealth(@min(missing, @as(f32, @floatCast(amount))), .heal, .server, user.id);
            return 1;
        },
        else => return c.OB_UNAVAILABLE,
    }
}

pub fn runBlock(pos: Vec3i, block: Block, pulse: bool) bool {
    const n = id(block);
    const dir: Vec3i = if (n == c.OB_BLOCK_BREAKER and block.data < 6)
        (@as(Neighbor, @fromBackingInt(@as(u3, @intCast(block.data))))).relPos()
    else .{0, 0, 0};
    if (n != c.OB_SPONGE and n != c.OB_SCAFFOLDING and !(n == c.OB_BLOCK_BREAKER and pulse)) return false;
    return c.ob_cubyz_machine(null, serverAction, n, pos[0], pos[1], pos[2], dir[0], dir[1], dir[2], 0, if (pulse) 15 else 0) > 0;
}

pub fn useMachine(user: *main.server.User, pos: Vec3i) bool {
    const center: Vec3d = @floatFromInt(pos);
    const diff = user.player().pos - center - @as(Vec3d, @splat(0.5));
    if (@reduce(.Add, diff * diff) > 36.0) return false;
    const b = main.server.world.?.getBlock(pos[0], pos[1], pos[2]) orelse return false;
    const n = id(b);
    if (n != c.OB_SPONGE and n != c.OB_BLOCK_BREAKER) return false;
    return runBlock(pos, b, true);
}

var heal_tick: u32 = 0;
pub fn serverTick(world: *main.server.ServerWorld) void {
    heal_tick +%= 1;
    if (heal_tick % c.ob_machine_period(c.OB_HEAL) != 0) return;
    const users = main.server.getUserList(main.stackAllocator);
    defer main.stackAllocator.free(users);
    for (users) |user| {
        const pos = floorPos(user.player().pos - Vec3d{0, 0, 0.95}) orelse continue;
        const b = world.getBlock(pos[0], pos[1], pos[2]) orelse continue;
        if (id(b) != c.OB_HEAL) continue;
        var ctx = Context{ .user = user };
        _ = c.ob_cubyz_machine(&ctx, serverAction, c.OB_HEAL, pos[0], pos[1], pos[2], 0, 0, 0, 0, 0);
    }
}

fn clientAction(raw: ?*anyopaque, op: c_uint, x: c_int, y: c_int, z: c_int,
    dx: c_int, dy: c_int, dz: c_int, amount: f64) callconv(.c) c_int {
    const ctx: *FanContext = @ptrCast(@alignCast(raw.?));
    if (op == c.OB_OP_AIR_PASSABLE) {
        const b = main.game.getBlockWithSide(.client, x, y, z) orelse return c.OB_UNAVAILABLE;
        return if (b.collide()) 0 else 1;
    }
    if (op != c.OB_OP_PUSH_CELL) return c.OB_UNAVAILABLE;
    if (!@reduce(.And, ctx.cell == Vec3i{x, y, z})) return 0;
    const dir: Vec3d = @floatFromInt(Vec3i{dx, dy, dz});
    main.game.player.mutex.lock();
    defer main.game.player.mutex.unlock();
    // C core outputs blocks/tick per two-tick activation; convert to m/s/frame.
    main.game.player.super.vel += dir * @as(Vec3d, @splat(amount * 200.0 * ctx.delta));
    return 1;
}

fn fanTick(p: Vec3d, delta: f64) void {
    const cell = floorPos(p) orelse return;
    var ctx = FanContext{ .cell = cell, .delta = std.math.clamp(delta, 0, 0.1) };
    for (Neighbor.iterable) |direction| {
        const d = direction.relPos();
        for (1..c.OB_FAN_RANGE + 1) |distance| {
            const origin = cell - d * @as(Vec3i, @splat(@as(i32, @intCast(distance))));
            const b = main.game.getBlockWithSide(.client, origin[0], origin[1], origin[2]) orelse break;
            if (id(b) == c.OB_FAN and b.data == direction.toInt()) {
                _ = c.ob_cubyz_machine(&ctx, clientAction, c.OB_FAN, origin[0], origin[1], origin[2], d[0], d[1], d[2], 0, 15);
                break;
            }
            if (b.collide()) break;
        }
    }
}

var previous_input: c_uint = 0;
pub fn clientTick(delta: f64) bool {
    const player = main.game.player;
    const p = player.getPosBlocking();
    if (!player.isFlying.load(.monotonic) and !player.isGhost.load(.monotonic)) fanTick(p, delta);
    var input: c_uint = 0;
    if (main.Window.grabbed) {
        if (main.keyboard.key("jump").pressed) input |= c.OB_INPUT_UP;
        if (main.keyboard.key("crouch").pressed) input |= c.OB_INPUT_DOWN;
    }
    const edge = input & ~previous_input;
    previous_input = input;
    if (!player.onGround or player.isFlying.load(.monotonic) or player.isGhost.load(.monotonic)) return false;
    const floor = floorPos(p - Vec3d{0, 0, player.outerBoundingBoxExtent[2] + 0.05}) orelse return false;
    const block = main.game.getBlockWithSide(.client, floor[0], floor[1], floor[2]) orelse return false;
    if (!isLift(block)) return false;
    if (input == c.OB_INPUT_UP and edge == c.OB_INPUT_UP) sendCommand("openblocks_lift up");
    if (input == c.OB_INPUT_DOWN and edge == c.OB_INPUT_DOWN) sendCommand("openblocks_lift down");
    // Prevent the vanilla jump from racing the server teleport while held on a lift.
    return input == c.OB_INPUT_UP;
}

pub fn sendCommand(message: []const u8) void {
    main.sync.client.executeCommand(.{ .chatCommand = .{ .message = main.globalAllocator.dupe(u8, message) } });
}
