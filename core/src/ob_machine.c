/* SPDX-License-Identifier: GPL-2.0-only */
#include "ob_machine.h"
static const char *const rotating_names[16]={"elevator_rotating_white","elevator_rotating_orange","elevator_rotating_magenta","elevator_rotating_light_blue","elevator_rotating_yellow","elevator_rotating_lime","elevator_rotating_pink","elevator_rotating_gray","elevator_rotating_light_gray","elevator_rotating_cyan","elevator_rotating_purple","elevator_rotating_blue","elevator_rotating_brown","elevator_rotating_green","elevator_rotating_red","elevator_rotating_black"};
unsigned int ob_registry_count(void) { return OB_PAINT_MIXER; }
const char *ob_registry_name(unsigned int id)
{
    if(id>=OB_ROTATING_FIRST&&id<=OB_ROTATING_LAST)return rotating_names[id-OB_ROTATING_FIRST];
    switch (id) {
    case OB_TARGET:return "target";
    case OB_GRAVE:return "grave";
    case OB_CANVAS:return "canvas";
    case OB_CANVAS_GLASS:return "canvas_glass";
    case OB_PAINT_CAN:return "paint_can";
    case OB_PAINT_MIXER:return "paint_mixer";
    case OB_HEAL:return "heal";
    case OB_XP_BOTTLER:return "xp_bottler";
    case OB_SCAFFOLDING:return "scaffolding";
    case OB_PATH:return "path";
    case OB_BIG_BUTTON:return "big_button";
    case OB_BIG_BUTTON_WOOD:return "big_button_wood";
    case OB_LADDER:return "ladder";
    case OB_ROPE_LADDER:return "rope_ladder";
    case OB_SPONGE: return "sponge";
    case OB_BLOCK_BREAKER: return "block_breaker";
    case OB_FAN: return "fan";
    case OB_TANK: return "tank";
    case OB_VACUUM_HOPPER: return "vacuum_hopper";
    case OB_BLOCK_PLACER: return "block_placer";
    case OB_ITEM_DROPPER: return "item_dropper";
    case OB_SPRINKLER: return "sprinkler";
    case OB_XP_DRAIN: return "xp_drain";
    case OB_XP_SHOWER: return "xp_shower";
    case OB_BEAR_TRAP: return "bear_trap";
    default: return ob_block_name(id);
    }
}
unsigned int ob_machine_period(unsigned int id)
{
    switch (id) {
    case OB_HEAL: return 20U;
    case OB_XP_BOTTLER: return 40U;
    case OB_SCAFFOLDING: return 80U;
    case OB_SPONGE: return 20U;
    case OB_FAN: return 2U;
    case OB_TANK: return 5U;
    case OB_VACUUM_HOPPER: return 8U;
    case OB_SPRINKLER: return 80U;
    case OB_XP_DRAIN: return 5U;
    case OB_XP_SHOWER: return 10U;
    case OB_BEAR_TRAP: return 5U;
    default: return 0U;
    }
}
static int add(int v, int offset, int *out)
{
    if ((offset > 0 && v > INT_MAX-offset) ||
        (offset < 0 && v < INT_MIN-offset)) return 0;
    *out = v+offset;
    return 1;
}
static int direction(int x, int y, int z)
{
    if (x < -1 || x > 1 || y < -1 || y > 1 || z < -1 || z > 1) return 0;
    return x*x+y*y+z*z == 1;
}
int ob_machine_run(const struct ob_machine_host_v1 *h, unsigned int id,
    int x,int y,int z,int dx,int dy,int dz,unsigned int previous,unsigned int signal)
{
    int i,j,k,a,b,c,r,total;
    double force;
    if (!h || h->version != OB_MACHINE_ABI_V1 || h->size < sizeof(*h) ||
        !h->action || previous > 15U || signal > 15U) return OB_ERR;
    total=0;
    if(id==OB_HEAL||id==OB_XP_BOTTLER||id==OB_SCAFFOLDING){
        if(id==OB_HEAL)r=h->action(h->context,OB_OP_HEAL,x,y,z,0,0,0,1.0);
        else if(id==OB_XP_BOTTLER)r=h->action(h->context,OB_OP_BOTTLE_XP,x,y,z,0,0,0,160.0);
        else r=h->action(h->context,OB_OP_SCAFFOLD_DECAY,x,y,z,0,0,0,4.0);
        return r>0?1:0;
    }
    if (id == OB_SPONGE) {
        for (i=-OB_SPONGE_RADIUS;i<=OB_SPONGE_RADIUS;++i)
            for (j=-OB_SPONGE_RADIUS;j<=OB_SPONGE_RADIUS;++j)
                for (k=-OB_SPONGE_RADIUS;k<=OB_SPONGE_RADIUS;++k) {
                    if (!(i || j || k) || !add(x,i,&a) || !add(y,j,&b) || !add(z,k,&c)) continue;
                    r=h->action(h->context,OB_OP_REMOVE_LIQUID,a,b,c,0,0,0,0.0);
                    if (r > 0) ++total;
                }
        return total;
    }
    if (id == OB_TANK || id == OB_XP_DRAIN || id == OB_XP_SHOWER || id == OB_BEAR_TRAP) {
        unsigned int op;
        int offset;
        double quantity;
        offset=0; quantity=0.0;
        switch (id) {
        case OB_TANK: op=OB_OP_TANK_DOWN; offset=-1; quantity=1000.0; break;
        case OB_XP_DRAIN: op=OB_OP_DRAIN_XP; offset=0; quantity=20.0; break;
        case OB_XP_SHOWER:
            if (!signal) return 0;
            op=OB_OP_RELEASE_XP; offset=-1; quantity=20.0; break;
        default: op=OB_OP_TRAP_CELL; offset=0; quantity=40.0; break;
        }
        if (!add(y,offset,&b)) return 0;
        r=h->action(h->context,op,x,b,z,0,offset,0,quantity);
        return r>0?1:0;
    }
    if (id == OB_VACUUM_HOPPER || id == OB_SPRINKLER) {
        int radius, height;
        unsigned int op;
        if (signal) return 0;
        radius=id==OB_VACUUM_HOPPER?3:4;
        height=id==OB_VACUUM_HOPPER?3:1;
        op=id==OB_VACUUM_HOPPER?OB_OP_COLLECT_CELL:OB_OP_GROW_CROP;
        for (i=-radius;i<=radius;++i)
            for (j=-height;j<=height;++j)
                for (k=-radius;k<=radius;++k) {
                    if (!add(x,i,&a)||!add(y,j,&b)||!add(z,k,&c)) continue;
                    r=h->action(h->context,op,a,b,c,0,0,0,id==OB_SPRINKLER?50.0:1.0);
                    if (r>0) return 1;
                }
        return 0;
    }
    if (!direction(dx,dy,dz)) return OB_ERR;
    if (id == OB_BLOCK_PLACER || id == OB_ITEM_DROPPER) {
        if (previous || !signal) return 0;
        if (!add(x,dx,&a)||!add(y,dy,&b)||!add(z,dz,&c)) return 0;
        r=h->action(h->context,id==OB_BLOCK_PLACER?OB_OP_PLACE_ITEM:OB_OP_DROP_ITEM,a,b,c,dx,dy,dz,1.0);
        return r>0?1:0;
    }
    if (id == OB_BLOCK_BREAKER) {
        if (previous || !signal) return 0;
        if (!add(x,dx,&a) || !add(y,dy,&b) || !add(z,dz,&c)) return 0;
        r=h->action(h->context,OB_OP_BREAK_BLOCK,a,b,c,dx,dy,dz,0.0);
        return r > 0 ? 1 : 0;
    }
    if (id != OB_FAN) return OB_ERR;
    if (!signal) return 0;
    for (i=1;i<=OB_FAN_RANGE;++i) {
        if (!add(x,dx*i,&a) || !add(y,dy*i,&b) || !add(z,dz*i,&c)) break;
        if (h->action(h->context,OB_OP_AIR_PASSABLE,a,b,c,dx,dy,dz,0.0) <= 0) break;
        force=0.18*((double)signal/15.0)*((double)(OB_FAN_RANGE+1-i)/OB_FAN_RANGE);
        r=h->action(h->context,OB_OP_PUSH_CELL,a,b,c,dx,dy,dz,force);
        if (r < 0) break;
        if (r > 0) ++total;
    }
    return total;
}
