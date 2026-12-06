/* SPDX-License-Identifier: GPL-2.0-only */
#ifndef OB_MACHINE_H
#define OB_MACHINE_H
#include "ob.h"
/* All IDs and opcodes are stable. Directions are explicit unit vectors. */
#define OB_SPONGE 17U
#define OB_BLOCK_BREAKER 18U
#define OB_FAN 19U
#define OB_TANK 20U
#define OB_VACUUM_HOPPER 21U
#define OB_BLOCK_PLACER 22U
#define OB_ITEM_DROPPER 23U
#define OB_SPRINKLER 24U
#define OB_XP_DRAIN 25U
#define OB_XP_SHOWER 26U
#define OB_BEAR_TRAP 27U
#define OB_HEAL 28U
#define OB_XP_BOTTLER 29U
#define OB_SCAFFOLDING 30U
#define OB_PATH 31U
#define OB_BIG_BUTTON 32U
#define OB_BIG_BUTTON_WOOD 33U
#define OB_LADDER 34U
#define OB_ROPE_LADDER 35U
#define OB_ROTATING_FIRST 36U
#define OB_ROTATING_LAST 51U
#define OB_TARGET 52U
#define OB_GRAVE 53U
#define OB_CANVAS 54U
#define OB_CANVAS_GLASS 55U
#define OB_PAINT_CAN 56U
#define OB_PAINT_MIXER 57U
#define OB_OP_HEAL 13U
#define OB_OP_BOTTLE_XP 14U
#define OB_OP_SOAK_LIQUID 15U
#define OB_OP_SCAFFOLD_DECAY 16U
#define OB_OP_REMOVE_LIQUID 1U
#define OB_OP_BREAK_BLOCK 2U
#define OB_OP_AIR_PASSABLE 3U
#define OB_OP_PUSH_CELL 4U
#define OB_OP_TANK_DOWN 5U
#define OB_OP_COLLECT_CELL 6U
#define OB_OP_PLACE_ITEM 7U
#define OB_OP_DROP_ITEM 8U
#define OB_OP_GROW_CROP 9U
#define OB_OP_DRAIN_XP 10U
#define OB_OP_RELEASE_XP 11U
#define OB_OP_TRAP_CELL 12U
#define OB_MACHINE_ABI_V1 1U
#define OB_SPONGE_RADIUS 3
#define OB_FAN_RANGE 6
struct ob_machine_host_v1 {
    unsigned int version, size;
    void *context;
    /* Positive success, zero no effect/blocked, negative unavailable/error. */
    int (*action)(void *, unsigned int, int, int, int, int, int, int, double);
};
unsigned int ob_registry_count(void);
const char *ob_registry_name(unsigned int id);
unsigned int ob_machine_period(unsigned int id);
/* input signal 0..15; previous signal is persisted by the host. */
int ob_machine_run(const struct ob_machine_host_v1 *, unsigned int id,
    int x, int y, int z, int dx, int dy, int dz,
    unsigned int previous, unsigned int signal);
#endif
