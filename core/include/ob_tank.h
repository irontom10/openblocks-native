/* SPDX-License-Identifier: GPL-2.0-only */
#ifndef OB_TANK_H
#define OB_TANK_H
#include "ob.h"
#define OB_TANK_CAPACITY 16000U
#define OB_TANK_WIRE_SIZE 12U
/* Fluid ID 0 is empty. Nonzero IDs are supplied by a stable host registry. */
struct ob_tank_v1 { unsigned int fluid, amount; };
void ob_tank_init(struct ob_tank_v1 *);
unsigned int ob_tank_fill(struct ob_tank_v1 *, unsigned int fluid, unsigned int amount, int simulate);
unsigned int ob_tank_drain(struct ob_tank_v1 *, unsigned int fluid, unsigned int amount, int simulate);
unsigned int ob_tank_transfer(struct ob_tank_v1 *,struct ob_tank_v1 *,unsigned int amount,int simulate);
int ob_tank_encode(const struct ob_tank_v1 *,unsigned char *,size_t);
int ob_tank_decode(struct ob_tank_v1 *,const unsigned char *,size_t);
/* Compute a whole-quantum transaction, without mutating host state.
 * operation 1 = fill, 2 = drain; zero = no movement or invalid input. */
unsigned int ob_tank_quote(const struct ob_tank_v1 *,unsigned int operation,unsigned int fluid,unsigned int requested,unsigned int quantum);
#endif
