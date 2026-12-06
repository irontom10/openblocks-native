/* SPDX-License-Identifier: GPL-2.0-only */
#ifndef OB_ITEM_H
#define OB_ITEM_H
#include "ob_machine.h"
#define OB_ITEM_HANG_GLIDER 1U
#define OB_ITEM_SLIMALYZER 2U
#define OB_ITEM_SPONGE_STICK 3U
#define OB_ITEM_WRENCH 4U
#define OB_ITEM_PEDOMETER 5U
#define OB_ITEM_XP_BUCKET 6U
#define OB_ITEM_GLIDER_WING 7U
#define OB_ITEM_BEAM 8U
#define OB_ITEM_CRANE_ENGINE 9U
#define OB_ITEM_CRANE_MAGNET 10U
#define OB_ITEM_LINE 11U
#define OB_ITEM_MAP_CONTROLLER 12U
#define OB_ITEM_MAP_MEMORY 13U
#define OB_ITEM_ASSISTANT_BASE 14U
#define OB_ITEM_UNPREPARED_STENCIL 15U
#define OB_ITEM_SKETCHING_PENCIL 16U
#define OB_ITEM_TASTY_CLAY 17U
#define OB_ITEM_DEV_NULL 18U
#define OB_ITEM_CURSOR 19U
#define OB_ITEM_PAINTBRUSH 20U
#define OB_ITEM_SQUEEGEE 21U
#define OB_ITEM_COUNT 21U
unsigned int ob_item_count(void);
const char *ob_item_name(unsigned int);
unsigned int ob_item_stack_size(unsigned int);
unsigned int ob_item_durability(unsigned int);
/* Action result bits: 0..9 number absorbed, bit 10 lava consumed. Host returns
 * 1 for water, 2 for lava, 0 for no liquid, negative for unavailable. */
#define OB_SOAK_LAVA 1024
int ob_sponge_stick(const struct ob_machine_host_v1 *,int,int,int,unsigned int);
/* Host supplies direction as a horizontal unit vector and sampled thermal lift.
 * Return 1 if the output velocity should be applied, otherwise 0. */
int ob_glide(double vx,double vy,double vz,double forward_x,double forward_z,
             int fast,double thermal,double out[3]);
/* Caller-owned state; positions and time are abstract host units. */
#define OB_PEDO_VALUES 12U
int ob_pedometer(double state[OB_PEDO_VALUES],int action,double x,double y,double z,double ticks,double out[6]);
#endif
