/* SPDX-License-Identifier: GPL-2.0-only */
#ifndef OB_H
#define OB_H
#include <limits.h>
#include <stddef.h>
#if UINT_MAX != 4294967295U || INT_MAX != 2147483647
#error This ABI requires 32-bit int and unsigned int
#endif
#ifdef __cplusplus
extern "C" {
#endif
#define OB_ABI_V1 1U
#define OB_CAP_ELEVATOR 1U
#define OB_INPUT_UP 1U
#define OB_INPUT_DOWN 2U
#define OB_INPUT_MASK 3U
#define OB_ELEVATOR_COUNT 16U
#define OB_NO_BLOCK 0
#define OB_UNAVAILABLE (-1)
#define OB_OK 0
#define OB_MOVED 1
#define OB_ERR (-1)
#define OB_DEFAULT_RANGE 20U
#define OB_MAX_RANGE 256U

/* Append-only, same-platform ABI. Context lives only for the synchronous call. */
struct ob_host_v1 {
    unsigned int version;
    unsigned int size;
    unsigned int capabilities;
    void *context;
    int (*block_at)(void *, int, int, int);
    int (*can_land)(void *, int, int, int);
    int (*move_player)(void *, int, int, int);
};
struct ob_input_v1 {
    unsigned int previous;
    unsigned int current;
    int eligible;
    int x, y, z;
    unsigned int range;
};
unsigned int ob_abi_version(void);
unsigned int ob_block_count(void);
const char *ob_block_name(unsigned int id);
int ob_elevator_tick(const struct ob_host_v1 *, const struct ob_input_v1 *);
/* Additive API: block_at returns 0 for air, positive native IDs for elevators,
 * and any other positive value for non-air. obstacle is queried after a failed
 * candidate; its result is one of the rules below. Existing ABI v1 stays intact. */
#define OB_ELEVATOR_IGNORE 0
#define OB_ELEVATOR_COUNT_BLOCK 1
#define OB_ELEVATOR_ABORT 2
#define OB_ELEVATOR_OTHER 65536
int ob_elevator_tick_rules(const struct ob_host_v1 *, const struct ob_input_v1 *,
    unsigned int max_blocks, int ignore_all, int (*obstacle)(void *, int, int, int));
unsigned int ob_elevator_rgb(unsigned int id);
/* Arrival quadrant: 0 south, 1 west, 2 north, 3 east. Face IDs:
 * down/up/north/south/west/east = 0..5. Return -1 for invalid input.
 * 360 means normal elevator: preserve existing yaw. */
#define OB_ELEVATOR_KEEP_YAW 360
int ob_elevator_placement(int player_quadrant);
int ob_elevator_turn(int quadrant, int face);
int ob_elevator_arrival_yaw(unsigned int id, int quadrant);
int ob_elevator_xp_cost(double player_y, int destination_y, double ratio, int creative);
#ifdef __cplusplus
}
#endif
#endif
