/* SPDX-License-Identifier: GPL-2.0-only */
#ifndef OB_EVENT_H
#define OB_EVENT_H
#include "ob_item.h"
/* Additive event ABI: host owns storage and opaque game object identities.
 * C owns state transitions. No game objects or pointers cross the JNI boundary. */
#define OB_EVENT_USE 1
#define OB_EVENT_TICK 2
#define OB_EVENT_USE_BLOCK 3
#define OB_EVENT_SOAK_RESULT 4
#define OB_F_ALIVE 1U
#define OB_F_SAME_WORLD 2U
#define OB_F_SAME_HAND 4U
#define OB_F_SAME_STACK 8U
#define OB_F_SNEAK 16U
#define OB_F_SPECTATOR 32U
#define OB_F_FLYING 64U
#define OB_F_FALL_FLYING 128U
#define OB_F_GROUND 256U
#define OB_F_WATER 512U
#define OB_F_LAVA 1024U
#define OB_F_SLEEP 2048U
#define OB_F_PASSENGER 4096U
#define OB_F_CREATIVE 8192U
#define OB_ITEM_STATE_VALUES 13
#define OB_ITEM_INPUT_VALUES 9
#define OB_ITEM_OUTPUT_VALUES 6
/* state[0]: active; remaining values are private C-owned state.
 * input: position xyz, ticks, velocity xyz, look x/z.
 * SOAK_RESULT uses input[0] for the previous absorption result.
 * output depends on action; food: points,saturation,consume; velocity: xyz;
 * soak effect: durability damage, item consumption, fire seconds. */
enum ob_item_action { OB_ACT_PASS=0, OB_ACT_IDLE, OB_ACT_BIND, OB_ACT_FOLD,
    OB_ACT_RESET, OB_ACT_START, OB_ACT_REPORT, OB_ACT_VELOCITY, OB_ACT_CLEAR,
    OB_ACT_SLIME_QUERY, OB_ACT_SOAK, OB_ACT_ROTATE, OB_ACT_FILL_XP,
    OB_ACT_FOOD, OB_ACT_SOAK_EFFECT };
int ob_item_event(unsigned int id,int event,unsigned int flags,
    double state[OB_ITEM_STATE_VALUES],const double input[OB_ITEM_INPUT_VALUES],
    double output[OB_ITEM_OUTPUT_VALUES]);
/* Primitive inventory queries. Position identifies host storage; slot and token
 * are integers, not Minecraft objects. Negative query results mean unavailable.
 * Exchange commits two slot deltas and one fluid drain together, or no mutation.
 * The host must revalidate all preconditions on its world thread. */
#define OB_PRIMITIVE_ABI_V1 1U
#define OB_Q_INVENTORY_SIZE 1U
#define OB_Q_SLOT_COUNT 2U
#define OB_Q_SLOT_ROOM 3U
#define OB_Q_FLUID_DRAIN 4U
#define OB_TOKEN_EMPTY_BOTTLE 1
#define OB_TOKEN_XP_BOTTLE 2
#define OB_TOKEN_XP_FLUID 3
#define OB_EXCHANGE_VALUES 14
/* plan: inv xyz, source slot/token/count, destination slot/token/count,
 * tank xyz, fluid token/amount. All counts positive, slots distinct. */
struct ob_primitive_host_v1 {
    unsigned int version,size;
    void *context;
    int (*query)(void *,unsigned int,int,int,int,int,int,int);
    int (*exchange)(void *,const int [OB_EXCHANGE_VALUES]);
};
int ob_machine_event(const struct ob_machine_host_v1 *,const struct ob_primitive_host_v1 *,
    unsigned int,int,int,int,int,int,int,unsigned int,unsigned int);
#endif
