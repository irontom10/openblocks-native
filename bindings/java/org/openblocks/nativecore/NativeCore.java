/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.nativecore;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

public final class NativeCore {
    public static final int ABI = 1;
    public static final int UP = 1, DOWN = 2, MOVED = 1;
    public static final int UNAVAILABLE = -1;
    static {
        String override = System.getProperty("openblocks.native.path");
        if (override != null) System.load(Paths.get(override).toAbsolutePath().toString());
        else loadBundled();
        if (abiVersion() != ABI) throw new LinkageError("OpenBlocks native ABI mismatch");
    }
    private NativeCore() {}
    private static void loadBundled() {
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch").toLowerCase(Locale.ROOT);
        if (arch.equals("amd64") || arch.equals("x86_64")) arch = "x86_64";
        else if (arch.equals("aarch64") || arch.equals("arm64")) arch = "aarch64";
        String platform = os.startsWith("linux") ? "linux" : os.startsWith("windows") ? "windows" : os.startsWith("mac") ? "macos" : "unsupported";
        String name = System.mapLibraryName("openblocks_jni");
        String resource = "/native/" + platform + "-" + arch + "/" + name;
        try (InputStream stream = NativeCore.class.getResourceAsStream(resource)) {
            if (stream == null) throw new IOException("Missing " + resource);
            Path dir = Files.createTempDirectory("openblocks-native-");
            dir.toFile().deleteOnExit();
            Path lib = dir.resolve(name);
            Files.copy(stream, lib, StandardCopyOption.REPLACE_EXISTING);
            lib.toFile().deleteOnExit();
            System.load(lib.toAbsolutePath().toString());
        } catch (IOException e) { throw new LinkageError("Cannot load OpenBlocks native core", e); }
    }
    public interface Host {
        int blockAt(int x, int y, int z);
        int canLand(int x, int y, int z);
        int movePlayer(int x, int y, int z);
    }
    public interface ElevatorHost extends Host { int obstacle(int x,int y,int z); }
    public static final int ELEVATOR_OTHER=65536, ELEVATOR_IGNORE=0, ELEVATOR_COUNT_BLOCK=1, ELEVATOR_ABORT=2;
    public static native int elevatorTick(ElevatorHost host,int previous,int current,boolean eligible,int x,int y,int z,int range,int maxBlocks,boolean ignoreAll);
    public static native int elevatorRgb(int id);
    public static final int ELEVATOR_KEEP_YAW=360;
    public static native int elevatorPlacement(int quadrant);
    public static native int elevatorTurn(int quadrant,int face);
    public static native int elevatorArrivalYaw(int id,int quadrant);
    public static native int elevatorXpCost(double playerY,int destinationY,double ratio,boolean creative);
    public static final int SPONGE = 17, BLOCK_BREAKER = 18, FAN = 19;
    public static final int REMOVE_LIQUID = 1, BREAK_BLOCK = 2, AIR_PASSABLE = 3, PUSH_CELL = 4;
    public static final int TANK=20, VACUUM_HOPPER=21, BLOCK_PLACER=22, ITEM_DROPPER=23,
        SPRINKLER=24, XP_DRAIN=25, XP_SHOWER=26, BEAR_TRAP=27;
    public static final int TANK_DOWN=5, COLLECT_CELL=6, PLACE_ITEM=7, DROP_ITEM=8,
        GROW_CROP=9, DRAIN_XP=10, RELEASE_XP=11, TRAP_CELL=12;
    public static final int HEAL=28, XP_BOTTLER=29, SCAFFOLDING=30, PATH=31, BIG_BUTTON=32, BIG_BUTTON_WOOD=33, LADDER=34, ROPE_LADDER=35, ROTATING_FIRST=36, ROTATING_LAST=51;
    public static final int HEAL_PLAYER=13, BOTTLE_XP=14, SOAK_LIQUID=15, SCAFFOLD_DECAY=16;
    public static final int HANG_GLIDER=1, SLIMALYZER=2, SPONGE_STICK=3, WRENCH=4, PEDOMETER=5, XP_BUCKET=6, TASTY_CLAY=17;
    public static final int TARGET=52, GRAVE=53, CANVAS=54, CANVAS_GLASS=55, PAINT_CAN=56, PAINT_MIXER=57, DEV_NULL=18, CURSOR=19, PAINTBRUSH=20, SQUEEGEE=21;
    public static native int canvasPaint(int[] faces,int face,int color);
    public static native int paintDip(int canAmount,int brushAmount,boolean sameColor);
    public static native int mixer(int[] state,int action,int arg);
    public static native int graveFind(MachineHost host,int x,int y,int z,int radius);
    public static native int targetSignal(double x,double y,double z);
    public static native int devNullAccept(int stored,int capacity,int incoming);
    public static native int cursorCost(double distanceSquared,boolean creative);
    public static native int paintMix(int c,int m,int y,int k);
    public static native int itemCount();
    public static native String itemName(int id);
    public static native int itemStackSize(int id);
    public static native int itemDurability(int id);
    public static native int spongeStick(MachineHost host,int x,int y,int z,int remaining);
    public static native int glide(double vx,double vy,double vz,double fx,double fz,boolean fast,double thermal,double[] output);
    public static native int pedometer(double[] state,int action,double x,double y,double z,double ticks,double[] output);
    public static native int tankQuote(int fluid,int amount,int operation,int requestedFluid,int requested,int quantum);
    public interface MachineHost {
        int action(int op, int x, int y, int z, int dx, int dy, int dz, double force);
    }
    public static native int registryCount();
    public static native String registryName(int id);
    public static native int machinePeriod(int id);
    public static native int machineRun(MachineHost host, int id, int x, int y, int z,
                                       int dx, int dy, int dz, int previous, int signal);
    // Event ABI. Values mirror ob_event.h; host stores state, never transitions it.
    public static final int EVENT_USE=1, EVENT_TICK=2, EVENT_USE_BLOCK=3, EVENT_SOAK_RESULT=4;
    public static final int F_ALIVE=1, F_SAME_WORLD=2, F_SAME_HAND=4, F_SAME_STACK=8,
        F_SNEAK=16, F_SPECTATOR=32, F_FLYING=64, F_FALL_FLYING=128, F_GROUND=256,
        F_WATER=512, F_LAVA=1024, F_SLEEP=2048, F_PASSENGER=4096, F_CREATIVE=8192;
    public static final int ACT_PASS=0, ACT_IDLE=1, ACT_BIND=2, ACT_FOLD=3, ACT_RESET=4,
        ACT_START=5, ACT_REPORT=6, ACT_VELOCITY=7, ACT_CLEAR=8, ACT_SLIME_QUERY=9,
        ACT_SOAK=10, ACT_ROTATE=11, ACT_FILL_XP=12, ACT_FOOD=13, ACT_SOAK_EFFECT=14;
    public static final int ITEM_STATE_VALUES=13, ITEM_INPUT_VALUES=9, ITEM_OUTPUT_VALUES=6;
    public static native int itemEvent(int id,int event,int flags,double[] state,double[] input,double[] output);
    public static final int Q_INVENTORY_SIZE=1,Q_SLOT_COUNT=2,Q_SLOT_ROOM=3,Q_FLUID_DRAIN=4;
    public static final int TOKEN_EMPTY_BOTTLE=1,TOKEN_XP_BOTTLE=2,TOKEN_XP_FLUID=3;
    public interface PrimitiveHost {
        int query(int op,int x,int y,int z,int slot,int token,int amount);
        int exchange(int[] plan);
    }
    public static native int machineEvent(MachineHost legacy,PrimitiveHost host,int id,int x,int y,int z,
                                          int dx,int dy,int dz,int previous,int signal);
    public static native int abiVersion();
    public static native int blockCount();
    public static native String blockName(int id);
    public static native int defaultRange();
    public static native int tick(Host host, int previous, int current,
                                  boolean eligible, int x, int y, int z, int range);
}
