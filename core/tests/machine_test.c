/* SPDX-License-Identifier: GPL-2.0-only */
#include "ob_machine.h"
#include "ob_item.h"
#include "ob_tank.h"
#include "ob_interact.h"
#include "ob_event.h"
#include <assert.h>
#include <string.h>
struct mock { int calls, removed, broken, pushed, blocked, op, x,y,z; double quantity; double first,last; };
static int act(void *v,unsigned int op,int x,int y,int z,int dx,int dy,int dz,double force)
{
    struct mock *m=v;
    (void)y;(void)z;(void)dx;(void)dy;(void)dz;
    ++m->calls;m->op=(int)op;m->x=x;m->y=y;m->z=z;m->quantity=force;
    switch(op) {
    case OB_OP_REMOVE_LIQUID: ++m->removed;return 1;
    case OB_OP_BREAK_BLOCK: ++m->broken;return 1;
    case OB_OP_AIR_PASSABLE: return x==m->blocked?0:1;
    case OB_OP_PUSH_CELL: if(!m->pushed)m->first=force;m->last=force;++m->pushed;return 1;
    default: return op>=OB_OP_TANK_DOWN && op<=OB_OP_SCAFFOLD_DECAY ? 1 : -1;
    }
}
static int grave_site(void *v,unsigned int op,int x,int y,int z,int dx,int dy,int dz,double force)
{
    int *calls=v;
    (void)dx;(void)dy;(void)dz;(void)force;
    assert(op==OB_OP_GRAVE_SITE);++*calls;
    return x==1&&y==0&&z==0;
}
struct exchange_mock {int xp,source,room,commits,reject;};
static int query(void *v,unsigned int op,int x,int y,int z,int slot,int token,int amount)
{
    struct exchange_mock *m=v;
    assert(x==4&&z==6);
    if(op==OB_Q_FLUID_DRAIN){assert(y==19&&token==OB_TOKEN_XP_FLUID&&amount==160);return m->xp>=amount?amount:0;}
    assert(y==21);
    if(op==OB_Q_INVENTORY_SIZE)return 3;
    if(op==OB_Q_SLOT_COUNT){assert(token==OB_TOKEN_EMPTY_BOTTLE);return slot==1?m->source:0;}
    if(op==OB_Q_SLOT_ROOM){assert(token==OB_TOKEN_XP_BOTTLE);return slot==2?m->room:0;}
    return -1;
}
static int exchange(void *v,const int plan[OB_EXCHANGE_VALUES])
{
    struct exchange_mock *m=v;
    const int expected[OB_EXCHANGE_VALUES]={4,21,6,1,1,1,2,2,1,4,19,6,3,160};
    assert(!memcmp(plan,expected,sizeof(expected)));++m->commits;
    if(m->reject)return 0;
    --m->source;--m->room;m->xp-=160;return 1;
}
static void event_tests(void)
{
    double s[OB_ITEM_STATE_VALUES]={0},in[OB_ITEM_INPUT_VALUES]={0},out[OB_ITEM_OUTPUT_VALUES];
    unsigned int f=OB_F_ALIVE|OB_F_SAME_WORLD|OB_F_SAME_HAND|OB_F_SAME_STACK;
    struct exchange_mock m={160,1,1,0,0};
    struct ob_primitive_host_v1 h={OB_PRIMITIVE_ABI_V1,sizeof(h),NULL,query,exchange};
    h.context=&m;
    assert(ob_item_event(OB_ITEM_HANG_GLIDER,OB_EVENT_USE,f,s,in,out)==OB_ACT_BIND&&s[0]==1);
    assert(ob_item_event(OB_ITEM_HANG_GLIDER,OB_EVENT_USE,f&~OB_F_SAME_HAND,s,in,out)==OB_ACT_IDLE);
    in[5]=-1;in[7]=1;
    assert(ob_item_event(OB_ITEM_HANG_GLIDER,OB_EVENT_TICK,f|OB_F_GROUND,s,in,out)==OB_ACT_IDLE);
    assert(ob_item_event(OB_ITEM_HANG_GLIDER,OB_EVENT_TICK,f,s,in,out)==OB_ACT_VELOCITY&&out[0]>0&&out[1]>-1);
    assert(ob_item_event(OB_ITEM_HANG_GLIDER,OB_EVENT_TICK,f&~OB_F_SAME_STACK,s,in,out)==OB_ACT_CLEAR&&s[0]==0);
    assert(ob_item_event(OB_ITEM_HANG_GLIDER,OB_EVENT_USE,f,s,in,out)==OB_ACT_BIND);
    assert(ob_item_event(OB_ITEM_HANG_GLIDER,OB_EVENT_USE,f,s,in,out)==OB_ACT_FOLD&&s[0]==0);
    assert(ob_item_event(OB_ITEM_PEDOMETER,OB_EVENT_USE,f,s,in,out)==OB_ACT_START);
    in[0]=3;in[3]=20;
    assert(ob_item_event(OB_ITEM_PEDOMETER,OB_EVENT_TICK,f,s,in,out)==OB_ACT_IDLE);
    assert(ob_item_event(OB_ITEM_PEDOMETER,OB_EVENT_USE,f,s,in,out)==OB_ACT_REPORT&&out[0]==3&&out[3]==20);
    assert(ob_item_event(OB_ITEM_PEDOMETER,OB_EVENT_USE,f|OB_F_SNEAK,s,in,out)==OB_ACT_RESET&&s[0]==0);
    assert(ob_item_event(OB_ITEM_PEDOMETER,OB_EVENT_USE,f,s,in,out)==OB_ACT_START);
    assert(ob_item_event(OB_ITEM_PEDOMETER,OB_EVENT_TICK,f&~OB_F_SAME_WORLD,s,in,out)==OB_ACT_CLEAR);
    assert(ob_item_event(OB_ITEM_TASTY_CLAY,OB_EVENT_USE,f,s,in,out)==OB_ACT_FOOD&&out[0]==1&&out[2]==1);
    assert(ob_item_event(OB_ITEM_TASTY_CLAY,OB_EVENT_USE,f|OB_F_CREATIVE,s,in,out)==OB_ACT_FOOD&&out[2]==0);
    in[0]=1027;
    assert(ob_item_event(OB_ITEM_SPONGE_STICK,OB_EVENT_SOAK_RESULT,f,s,in,out)==OB_ACT_SOAK_EFFECT&&out[0]==0&&out[1]==1&&out[2]==6);
    assert(ob_item_event(OB_ITEM_SPONGE_STICK,OB_EVENT_SOAK_RESULT,f|OB_F_CREATIVE,s,in,out)==OB_ACT_SOAK_EFFECT&&out[1]==0&&out[2]==6);
    in[0]=32;assert(ob_item_event(OB_ITEM_SPONGE_STICK,OB_EVENT_SOAK_RESULT,f,s,in,out)==OB_ACT_SOAK_EFFECT&&out[0]==32);
    assert(ob_item_event(OB_ITEM_WRENCH,OB_EVENT_USE_BLOCK,f,s,in,out)==OB_ACT_ROTATE);
    assert(ob_item_event(OB_ITEM_XP_BUCKET,OB_EVENT_USE_BLOCK,f,s,in,out)==OB_ACT_FILL_XP&&out[0]==1000);
    assert(ob_item_event(OB_ITEM_CURSOR,OB_EVENT_USE,f,s,in,out)==OB_ACT_PASS);
    assert(ob_machine_event(NULL,&h,OB_XP_BOTTLER,4,20,6,0,0,0,0,0)==1&&m.commits==1&&m.xp==0&&m.source==0&&m.room==0);
    assert(ob_machine_event(NULL,&h,OB_XP_BOTTLER,4,20,6,0,0,0,0,0)==0&&m.commits==1);
    m.xp=160;m.source=1;
    assert(ob_machine_event(NULL,&h,OB_XP_BOTTLER,4,20,6,0,0,0,0,0)==0&&m.commits==1);
    m.room=1;m.reject=1;
    assert(ob_machine_event(NULL,&h,OB_XP_BOTTLER,4,20,6,0,0,0,0,0)==0&&m.commits==2&&m.xp==160&&m.source==1);
    assert(ob_machine_event(NULL,&h,OB_XP_BOTTLER,4,INT_MAX,6,0,0,0,0,0)==0);
    assert(ob_machine_event(NULL,NULL,OB_XP_BOTTLER,4,20,6,0,0,0,0,0)==OB_ERR);
}
void machine_tests(void)
{
    struct mock m;
    struct ob_machine_host_v1 h={OB_MACHINE_ABI_V1,sizeof(h),NULL,act};
    struct ob_tank_v1 a,b;
    unsigned char wire[OB_TANK_WIRE_SIZE];
    memset(&m,0,sizeof(m));m.blocked=4;h.context=&m;
    assert(ob_registry_count()==57U && ob_block_count()==16U);
    assert(!strcmp(ob_registry_name(17),"sponge") && !strcmp(ob_registry_name(19),"fan") && !strcmp(ob_registry_name(20),"tank") && !ob_registry_name(58));
    assert(ob_machine_period(17)==20 && ob_machine_period(18)==0 && ob_machine_period(19)==2);
    assert(ob_machine_run(&h,17,0,0,0,0,0,0,0,0)==342 && m.removed==342);
    assert(ob_machine_run(&h,17,INT_MAX,0,0,0,0,0,0,0)==195);
    assert(ob_machine_run(&h,18,0,0,0,1,0,0,0,15)==1 && m.broken==1);
    assert(ob_machine_run(&h,18,0,0,0,1,0,0,15,15)==0 && m.broken==1);
    assert(ob_machine_run(&h,18,0,0,0,1,0,0,15,0)==0);
    assert(ob_machine_run(&h,18,INT_MAX,0,0,1,0,0,0,15)==0);
    assert(ob_machine_run(&h,19,0,0,0,1,0,0,0,15)==3 && m.pushed==3 && m.first>m.last);
    assert(ob_machine_run(&h,19,0,0,0,1,0,0,0,0)==0);
    assert(ob_machine_run(&h,19,0,0,0,1,1,0,0,15)==OB_ERR);
    assert(ob_machine_run(&h,19,0,0,0,INT_MIN,0,0,0,15)==OB_ERR);
    assert(ob_machine_run(&h,19,0,0,0,1,0,0,0,16)==OB_ERR);
    assert(ob_machine_run(&h,20,10,20,30,0,0,0,0,0)==1 && m.op==5 && m.y==19 && m.quantity==1000.0);
    assert(ob_machine_run(&h,20,0,INT_MIN,0,0,0,0,0,0)==0);
    assert(ob_machine_run(&h,21,10,20,30,0,0,0,0,0)==1 && m.op==6 && m.x==7 && m.y==17 && m.z==27);
    assert(ob_machine_run(&h,21,0,0,0,0,0,0,0,15)==0);
    assert(ob_machine_run(&h,22,0,0,0,-1,0,0,0,15)==1 && m.op==7 && m.x==-1);
    assert(ob_machine_run(&h,22,0,0,0,-1,0,0,15,15)==0);
    assert(ob_machine_run(&h,23,0,0,0,0,1,0,0,15)==1 && m.op==8 && m.y==1);
    assert(ob_machine_run(&h,24,0,0,0,0,0,0,0,0)==1 && m.op==9 && m.quantity==50.0);
    assert(ob_machine_run(&h,25,0,0,0,0,0,0,0,0)==1 && m.op==10 && m.y==0 && m.quantity==20.0);
    assert(ob_machine_run(&h,26,0,0,0,0,0,0,0,0)==0);
    assert(ob_machine_run(&h,26,0,0,0,0,0,0,0,15)==1 && m.op==11 && m.y==-1);
    assert(ob_machine_run(&h,27,0,0,0,0,0,0,0,0)==1 && m.op==12 && m.quantity==40.0);
    assert(ob_machine_period(OB_XP_BOTTLER)==40);
    assert(ob_machine_run(&h,OB_HEAL,0,0,0,0,0,0,0,0)==1 && m.op==OB_OP_HEAL);
    assert(ob_machine_run(&h,OB_XP_BOTTLER,0,0,0,0,0,0,0,0)==1 && m.quantity==160);
    assert(ob_machine_run(&h,OB_SCAFFOLDING,0,0,0,0,0,0,0,0)==1 && m.quantity==4);
    assert(ob_sponge_stick(&h,0,0,0,256)==256);
    assert(ob_sponge_stick(&h,INT_MAX,INT_MAX,INT_MAX,256)==64);
    assert(!strcmp(ob_registry_name(36),"elevator_rotating_white"));
    assert(ob_item_count()==21 && !strcmp(ob_item_name(3),"sponge_on_a_stick"));
    assert(ob_item_durability(3)==256 && ob_item_stack_size(7)==64);
    { double out[6], state[OB_PEDO_VALUES];
      assert(ob_glide(0,-1,0,1,0,0,0,out)==1 && out[0]==0.03 && out[1]==-0.052);
      assert(ob_glide(0,1,0,1,0,0,0,out)==0);
      assert(ob_pedometer(state,0,0,0,0,10,out)==1);
      assert(ob_pedometer(state,1,3,4,0,11,out)==1 && out[0]==5 && out[2]==5);
      assert(ob_pedometer(state,2,0,0,0,12,out)==1 && out[0]==10 && out[1]==0);
      assert(ob_pedometer(state,1,0,0,0,11,out)==OB_ERR);
    }
    { int calls=0;
      struct ob_machine_host_v1 gh={OB_MACHINE_ABI_V1,sizeof(gh),NULL,grave_site};
      gh.context=&calls;
      assert(ob_grave_find(&gh,0,0,0,1)==1 && calls<=7);
      assert(ob_grave_find(&gh,0,0,0,0)==0);
      assert(ob_grave_find(&gh,INT_MAX,0,0,1)==0);
      assert(ob_grave_find(&gh,0,0,0,11)==OB_ERR);
      assert(ob_target_signal(0,0,0)==15 && ob_target_signal(0.5,0,0)==0);
      assert(ob_target_signal(0.125,0,0)==11);
      assert(ob_devnull_accept(60,64,20)==4 && ob_devnull_accept(64,64,10)==0);
      assert(ob_devnull_accept(65,64,1)==OB_ERR);
      assert(ob_cursor_cost(63.9,0)==53 && ob_cursor_cost(64,1)==OB_ERR);
      assert(ob_paint_mix(255,0,0,0)==65535 && ob_paint_mix(0,0,0,255)==0);
      {int f[6]={-1,-1,-1,-1,-1,-1};int m[7]={0,0,0,0,0xff0000,0,0};
       assert(ob_canvas_paint(f,1,0x123456)==1 && f[1]==0x123456 && f[0]==-1);
       assert(ob_canvas_paint(f,1,0x123456)==0 && ob_canvas_paint(f,7,0)==OB_ERR);
       assert(ob_canvas_paint(f,6,0xabcdef)==1 && f[0]==0xabcdef && f[5]==0xabcdef);
       assert(ob_canvas_paint(f,3,-1)==1 && f[3]==-1 && f[4]==0xabcdef);
       assert(ob_paint_dip(30,0,0)==24 && ob_paint_dip(6,0,0)==6 && ob_paint_dip(30,3,0)==0 && ob_paint_dip(30,3,1)==21);
       assert(ob_mixer(m,2,0)==0 && m[5]==0);
       assert(ob_mixer(m,0,1)==1 && ob_mixer(m,0,2)==1);
       assert(ob_mixer(m,2,0)==1 && m[1]==0 && m[2]==0 && m[5]==300);
       assert(ob_mixer(m,1,0)==0 && ob_mixer(m,3,299)==1 && m[5]==1 && m[6]==0);
       assert(ob_mixer(m,3,1)==1 && m[6]==1 && ob_mixer(m,4,0)==1 && ob_mixer(m,4,0)==0);
       assert(ob_mixer(m,0,0)==1 && ob_mixer(m,0,0)==1 && ob_mixer(m,0,0)==0);
      }
    }
    event_tests();
    h.size=0;assert(ob_machine_run(&h,17,0,0,0,0,0,0,0,0)==OB_ERR);
    ob_tank_init(&a);ob_tank_init(&b);
    assert(ob_tank_quote(&a,1,1,17000,1000)==16000 && a.amount==0);
    assert(ob_tank_quote(&a,1,1,999,1000)==0);
    assert(ob_tank_quote(&a,0,1,1000,1000)==0);
    assert(ob_tank_quote(&a,1,1,1000,0)==0);
    assert(ob_tank_fill(&a,7,UINT_MAX,1)==16000 && a.amount==0);
    assert(ob_tank_fill(&a,7,UINT_MAX,0)==16000 && a.amount==16000 && a.fluid==7);
    assert(ob_tank_quote(&a,2,7,1500,1000)==1000 && a.amount==16000);
    assert(ob_tank_quote(&a,2,8,1000,1000)==0);
    assert(ob_tank_quote(&a,1,7,1000,1000)==0);
    assert(ob_tank_fill(&a,8,1,0)==0 && ob_tank_drain(&a,8,1,0)==0);
    assert(ob_tank_transfer(&a,&a,100,0)==0);
    assert(ob_tank_transfer(&a,&b,4000,1)==4000 && b.amount==0 && a.amount==16000);
    assert(ob_tank_transfer(&a,&b,4000,0)==4000 && b.amount==4000 && a.amount==12000);
    assert(ob_tank_encode(&b,wire,sizeof(wire))==OB_OK && wire[7]==7 && wire[10]==15 && wire[11]==160);
    assert(ob_tank_decode(&a,wire,sizeof(wire))==OB_OK && a.amount==4000 && a.fluid==7);
    wire[3]=2;assert(ob_tank_decode(&a,wire,sizeof(wire))==OB_ERR && a.amount==4000);
    assert(ob_tank_drain(&a,0,UINT_MAX,0)==4000 && a.amount==0 && a.fluid==0);
}
