/* SPDX-License-Identifier: GPL-2.0-only */
#ifndef OB_CUBYZ_H
#define OB_CUBYZ_H
#include <stddef.h>
#include "ob_machine.h"
/* All coordinates on this boundary are Cubyz X,Y horizontal, Z vertical. */
typedef int (*ob_cubyz_cell_fn)(void *, int, int, int);
typedef int (*ob_cubyz_action_fn)(void *, unsigned int, int, int, int, int, int, int, double);
unsigned int ob_cubyz_id(const char *, size_t);
int ob_cubyz_elevator(void *, ob_cubyz_cell_fn, ob_cubyz_cell_fn,
    ob_cubyz_cell_fn, int, int, int, unsigned int, unsigned int, int);
int ob_cubyz_elevator_rules(void *, ob_cubyz_cell_fn, ob_cubyz_cell_fn,
    ob_cubyz_cell_fn, ob_cubyz_cell_fn, int, int, int, unsigned int, unsigned int, int,
    unsigned int, unsigned int, int);
int ob_cubyz_machine(void *, ob_cubyz_action_fn, unsigned int,
    int, int, int, int, int, int, unsigned int, unsigned int);
#endif
