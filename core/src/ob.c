/* SPDX-License-Identifier: GPL-2.0-only */
#include "ob_machine.h"
#include <math.h>
static int color(int id){if(id>=1&&id<=16)return id;if(id>=(int)OB_ROTATING_FIRST&&id<=(int)OB_ROTATING_LAST)return id-(int)OB_ROTATING_FIRST+1;return 0;}

/* Stable mod-local IDs: never reorder, recycle, or use Minecraft raw IDs. */
static const char *const block_names[OB_ELEVATOR_COUNT] = {
    "elevator_white", "elevator_orange", "elevator_magenta", "elevator_light_blue",
    "elevator_yellow", "elevator_lime", "elevator_pink", "elevator_gray",
    "elevator_light_gray", "elevator_cyan", "elevator_purple", "elevator_blue",
    "elevator_brown", "elevator_green", "elevator_red", "elevator_black"
};
unsigned int ob_abi_version(void) { return OB_ABI_V1; }
unsigned int ob_block_count(void) { return OB_ELEVATOR_COUNT; }
const char *ob_block_name(unsigned int id)
{
    if (id == 0U || id > OB_ELEVATOR_COUNT) return NULL;
    return block_names[id - 1U];
}
int ob_elevator_tick(const struct ob_host_v1 *host, const struct ob_input_v1 *in)
{
    unsigned int edge, i;
    int direction, source, y, block, safe;
    if (host == NULL || in == NULL || host->version != OB_ABI_V1 ||
        host->size < sizeof(struct ob_host_v1) ||
        !(host->capabilities & OB_CAP_ELEVATOR) || !host->block_at ||
        !host->can_land || !host->move_player || in->range > OB_MAX_RANGE)
        return OB_ERR;
    edge = (in->current & ~in->previous) & OB_INPUT_MASK;
    if (!in->eligible || (edge != OB_INPUT_UP && edge != OB_INPUT_DOWN) ||
        (in->current & OB_INPUT_MASK) == OB_INPUT_MASK) return OB_OK;
    source = host->block_at(host->context, in->x, in->y, in->z);
    if (source == OB_UNAVAILABLE) return OB_OK;
    source=color(source);
    if(!source)return OB_OK;
    direction = edge == OB_INPUT_UP ? 1 : -1;
    y = in->y;
    for (i = 0U; i < in->range; ++i) {
        if ((direction > 0 && y == INT_MAX) || (direction < 0 && y == INT_MIN)) break;
        y += direction;
        block = host->block_at(host->context, in->x, y, in->z);
        if (block == OB_UNAVAILABLE) break;
        if (color(block) != source) continue;
        safe = host->can_land(host->context, in->x, y, in->z);
        if (safe < 0) break;
        if (safe == 0) continue;
        return host->move_player(host->context, in->x, y, in->z) > 0 ? OB_MOVED : OB_ERR;
    }
    return OB_OK;
}

/* OpenBlocks 1.7.10 ElevatorActionHandler.findLevel: candidate before obstacle. */
int ob_elevator_tick_rules(const struct ob_host_v1 *host, const struct ob_input_v1 *in,
    unsigned int max_blocks, int ignore_all, int (*obstacle)(void *, int, int, int))
{
    unsigned int edge, i, count = 0U;
    int direction, source, y, block, safe, rule;
    if (!host || !in || host->version != OB_ABI_V1 || host->size < sizeof(*host) ||
        !(host->capabilities & OB_CAP_ELEVATOR) || !host->block_at || !host->can_land ||
        !host->move_player || !obstacle || in->range > OB_MAX_RANGE) return OB_ERR;
    edge = (in->current & ~in->previous) & OB_INPUT_MASK;
    if (!in->eligible || (edge != OB_INPUT_UP && edge != OB_INPUT_DOWN)) return OB_OK;
    source = color(host->block_at(host->context, in->x, in->y, in->z));
    if (!source) return OB_OK;
    direction = edge == OB_INPUT_UP ? 1 : -1;
    y = in->y;
    for (i = 0U; i < in->range; ++i) {
        if ((direction > 0 && y == INT_MAX) || (direction < 0 && y == INT_MIN)) break;
        y += direction;
        block = host->block_at(host->context, in->x, y, in->z);
        if (block < 0) break;
        if (!block) continue;
        if (color(block) == source) {
            safe = host->can_land(host->context, in->x, y, in->z);
            if (safe < 0) break;
            if (safe == 1) return host->move_player(host->context, in->x, y, in->z) > 0 ? OB_MOVED : OB_OK;
        }
        if (ignore_all) continue;
        rule = obstacle(host->context, in->x, y, in->z);
        if (rule == OB_ELEVATOR_IGNORE) continue;
        if (rule != OB_ELEVATOR_COUNT_BLOCK) break;
        if (count == max_blocks) break;
        ++count;
    }
    return OB_OK;
}
unsigned int ob_elevator_rgb(unsigned int id)
{
    static const unsigned int rgb[16] = {0xf0f0f0U,0xeb8844U,0xc354cdU,0x6689d3U,
        0xdecf2aU,0x41cd34U,0xd88198U,0x434343U,0xabababU,0x287697U,
        0x7b2fbeU,0x253192U,0x51301aU,0x3b511aU,0xb3312cU,0x1e1b1bU};
    int c;
    if (id > (unsigned int)INT_MAX) return 0U;
    c = color((int)id);
    return c ? rgb[c-1] : 0U;
}
int ob_elevator_xp_cost(double player_y, int destination_y, double ratio, int creative)
{
    double distance, cost;
    if (creative || ratio == 0.0) return 0;
    distance = fabs(player_y - (double)destination_y);
    if (!(distance <= (double)INT_MAX) || !(ratio >= 0.0)) return -1;
    cost = ceil((double)(int)distance * ratio);
    if (!(cost <= (double)INT_MAX) || !(cost >= 0.0)) return -1;
    return (int)cost;
}

/* Original FOUR_DIRECTIONS places opposite the player's view. */
int ob_elevator_placement(int player_quadrant)
{
    return player_quadrant >= 0 && player_quadrant < 4 ? (player_quadrant + 2) & 3 : -1;
}
int ob_elevator_turn(int quadrant, int face)
{
    static const int sides[6] = {-1,-1,2,0,1,3};
    if (quadrant < 0 || quadrant > 3 || face < 0 || face > 5) return -1;
    if (face == 0) return (quadrant + 1) & 3;
    if (face == 1) return (quadrant + 3) & 3;
    return sides[face];
}
int ob_elevator_arrival_yaw(unsigned int id, int quadrant)
{
    static const int yaws[4] = {0,90,180,-90};
    if (id >= 1U && id <= OB_ELEVATOR_COUNT) return OB_ELEVATOR_KEEP_YAW;
    if (id < OB_ROTATING_FIRST || id > OB_ROTATING_LAST || quadrant < 0 || quadrant > 3) return -1;
    return yaws[quadrant];
}
