/* SPDX-License-Identifier: GPL-2.0-only */
#include "ob_cubyz.h"
#include "ob_machine.h"
#include <assert.h>
#include <stdio.h>
#include <string.h>
struct fixture { int moved, blocked, unavailable, calls, dense, last[6]; unsigned int op; };
static int read(void *p,int x,int y,int z)
{
    struct fixture *f=p;
    assert(x==11 && y==-23);
    if (f->unavailable && z==6) return OB_UNAVAILABLE;
    if (z==4 || z==12) return 1;
    if (f->dense && z>=5 && z<=10) return OB_ELEVATOR_OTHER;
    if (z==8) return 36;
    return 0;
}
static int land(void *p,int x,int y,int z)
{ struct fixture *f=p; assert(x==11&&y==-23); return !(f->blocked&&z==8); }
static int move(void *p,int x,int y,int z)
{ struct fixture *f=p; assert(x==11&&y==-23); f->moved=z; return 1; }
static int obstacle(void *p,int x,int y,int z)
{ (void)p;(void)z;assert(x==11&&y==-23);return OB_ELEVATOR_COUNT_BLOCK; }
static int action(void *p,unsigned int op,int x,int y,int z,int dx,int dy,int dz,double n)
{ struct fixture *f=p; (void)n; f->calls++; f->op=op; f->last[0]=x; f->last[1]=y; f->last[2]=z; f->last[3]=dx; f->last[4]=dy; f->last[5]=dz; return 1; }
int main(void)
{
    struct fixture f;
    unsigned int i;
    char name[128];
    memset(&f,0,sizeof(f));
    for(i=1;i<=ob_registry_count();++i){sprintf(name,"openblocks_native:%s",ob_registry_name(i));assert(ob_cubyz_id(name,strlen(name))==i);}
    assert(ob_cubyz_id("cubyz:water",11)==0);
    assert(ob_cubyz_id(NULL,0)==0);
    assert(ob_cubyz_elevator(&f,read,land,move,11,-23,4,0,1,1)==OB_MOVED&&f.moved==8);
    f.blocked=1; assert(ob_cubyz_elevator(&f,read,land,move,11,-23,4,0,1,1)==OB_MOVED&&f.moved==12);
    assert(ob_cubyz_elevator(&f,read,land,move,11,-23,12,0,2,1)==OB_MOVED&&f.moved==4);
    f.unavailable=1; f.moved=0; assert(ob_cubyz_elevator(&f,read,land,move,11,-23,4,0,1,1)==OB_OK&&f.moved==0);
    assert(ob_cubyz_elevator(&f,read,land,move,11,-23,4,1,1,1)==OB_OK);
    assert(ob_cubyz_elevator(&f,read,land,move,11,-23,4,0,3,1)==OB_OK);
    assert(ob_cubyz_elevator(&f,read,land,move,11,-23,4,0,1,0)==OB_OK);
    f.unavailable=0;f.dense=1;f.moved=0;
    assert(ob_cubyz_elevator_rules(&f,read,land,move,obstacle,11,-23,4,0,1,1,20,4,0)==OB_OK&&f.moved==0);
    assert(ob_cubyz_elevator_rules(&f,read,land,move,obstacle,11,-23,4,0,1,1,20,6,0)==OB_MOVED&&f.moved==12);
    assert(ob_cubyz_machine(&f,action,OB_SPONGE,11,-23,4,0,0,0,0,0)==342&&f.calls==342&&f.op==OB_OP_REMOVE_LIQUID);
    f.calls=0; assert(ob_cubyz_machine(&f,action,OB_BLOCK_BREAKER,11,-23,4,0,0,1,0,15)==1);
    assert(f.calls==1&&f.last[0]==11&&f.last[1]==-23&&f.last[2]==5&&f.last[5]==1);
    assert(ob_cubyz_machine(&f,action,OB_TANK,11,-23,4,0,0,0,0,0)==1&&f.last[2]==3&&f.last[5]==-1);
    puts("Cubyz C bridge: ID map, axes, input edges, unloaded cells, landing checks and machine dispatch passed");
    return 0;
}
