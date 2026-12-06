/* SPDX-License-Identifier: GPL-2.0-only */
#ifndef OB_INTERACT_H
#define OB_INTERACT_H
#include "ob.h"
#include "ob_machine.h"
#define OB_GRAVE_RADIUS 10
#define OB_OP_GRAVE_SITE 17U
/* Site callback returns 1 only for a loaded, unoccupied, supported location. */
int ob_grave_find(const struct ob_machine_host_v1 *,int,int,int,int);
int ob_target_signal(double,double,double);
int ob_devnull_accept(int stored,int capacity,int incoming);
int ob_cursor_cost(double distance_squared,int creative);
/* CMYK channels are 0..255. Returns packed RGB, or -1 on invalid input. */
int ob_paint_mix(int,int,int,int);
/* -1 represents an unpainted face. Direction indices are down, up, north,
 * south, west, east. Face 6 selects all. Returns 1 for mutation, 0 for no-op. */
int ob_canvas_paint(int faces[6],int face,int color);
/* Paint can 30 uses, brush 24 uses. Transfer conserves the total paint. */
int ob_paint_dip(int can_amount,int brush_amount,int same_color);
/* Mixer state: C,M,Y,K stock in 1/255 dye units; target RGB; remaining ticks;
 * ready flag. Actions: 0 deposit channel, 1 select RGB, 2 start batch,
 * 3 advance ticks, 4 collect. State is caller-owned and serializable. */
#define OB_MIXER_VALUES 7U
int ob_mixer(int state[OB_MIXER_VALUES],int action,int arg);
#endif
