/* SPDX-License-Identifier: GPL-2.0-only */
#include "ob_cubyz.h"
#include "ob_machine.h"
#include <string.h>
struct bridge {
    void *ctx;
    ob_cubyz_cell_fn read, land, move, obstacle;
    ob_cubyz_action_fn action;
};
unsigned int ob_cubyz_id(const char *name, size_t len)
{
    static const char prefix[] = "openblocks_native:";
    unsigned int i;
    const char *s;
    if (!name || len < sizeof(prefix)-1 || memcmp(name,prefix,sizeof(prefix)-1)) return 0U;
    name += sizeof(prefix)-1;
    len -= sizeof(prefix)-1;
    for (i=1U;i<=ob_registry_count();++i) {
        s=ob_registry_name(i);
        if (s && strlen(s)==len && !memcmp(s,name,len)) return i;
    }
    return 0U;
}
static int read_cell(void *p,int x,int y,int z)
{ struct bridge *b=p; return b->read(b->ctx,x,z,y); }
static int land_cell(void *p,int x,int y,int z)
{ struct bridge *b=p; return b->land(b->ctx,x,z,y); }
static int move_cell(void *p,int x,int y,int z)
{ struct bridge *b=p; return b->move(b->ctx,x,z,y); }
static int obstacle_cell(void *p,int x,int y,int z)
{ struct bridge *b=p; return b->obstacle(b->ctx,x,z,y); }
static int action_cell(void *p,unsigned int op,int x,int y,int z,int dx,int dy,int dz,double n)
{ struct bridge *b=p; return b->action(b->ctx,op,x,z,y,dx,dz,dy,n); }
int ob_cubyz_elevator(void *ctx,ob_cubyz_cell_fn read,ob_cubyz_cell_fn land,
    ob_cubyz_cell_fn move,int x,int y,int z,unsigned int prev,unsigned int now,int eligible)
{
    struct bridge b;
    struct ob_host_v1 host;
    struct ob_input_v1 in;
    if (!read || !land || !move) return OB_ERR;
    b.ctx=ctx; b.read=read; b.land=land; b.move=move; b.action=NULL;
    host.version=OB_ABI_V1; host.size=(unsigned int)sizeof(host);
    host.capabilities=OB_CAP_ELEVATOR; host.context=&b;
    host.block_at=read_cell; host.can_land=land_cell; host.move_player=move_cell;
    in.x=x; in.y=z; in.z=y; in.previous=prev; in.current=now;
    in.eligible=eligible; in.range=OB_DEFAULT_RANGE;
    return ob_elevator_tick(&host,&in);
}
int ob_cubyz_elevator_rules(void *ctx,ob_cubyz_cell_fn read,ob_cubyz_cell_fn land,
    ob_cubyz_cell_fn move,ob_cubyz_cell_fn obstacle,int x,int y,int z,unsigned int prev,
    unsigned int now,int eligible,unsigned int range,unsigned int max_blocks,int ignore_all)
{
    struct bridge b;
    struct ob_host_v1 host;
    struct ob_input_v1 in;
    if (!read || !land || !move || !obstacle) return OB_ERR;
    b.ctx=ctx; b.read=read; b.land=land; b.move=move; b.obstacle=obstacle; b.action=NULL;
    host.version=OB_ABI_V1; host.size=(unsigned int)sizeof(host);
    host.capabilities=OB_CAP_ELEVATOR; host.context=&b;
    host.block_at=read_cell; host.can_land=land_cell; host.move_player=move_cell;
    in.x=x; in.y=z; in.z=y; in.previous=prev; in.current=now;
    in.eligible=eligible; in.range=range;
    return ob_elevator_tick_rules(&host,&in,max_blocks,ignore_all,obstacle_cell);
}
int ob_cubyz_machine(void *ctx,ob_cubyz_action_fn action,unsigned int id,
    int x,int y,int z,int dx,int dy,int dz,unsigned int prev,unsigned int now)
{
    struct bridge b;
    struct ob_machine_host_v1 host;
    if (!action) return OB_ERR;
    b.ctx=ctx; b.read=NULL; b.land=NULL; b.move=NULL; b.action=action;
    host.version=OB_MACHINE_ABI_V1; host.size=(unsigned int)sizeof(host);
    host.context=&b; host.action=action_cell;
    return ob_machine_run(&host,id,x,z,y,dx,dz,dy,prev,now);
}
