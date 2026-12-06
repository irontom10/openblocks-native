/* SPDX-License-Identifier: GPL-2.0-only */
#include "ob.h"
#include <assert.h>
#include <stdio.h>
#include <string.h>
struct world { int blocks[64]; int safe[64]; int moved; int calls; int fail; };
static int block(void *v, int x, int y, int z)
{
    struct world *w = v;
    (void)x; (void)z;
    ++w->calls;
    return y < 0 || y >= 64 ? OB_UNAVAILABLE : w->blocks[y];
}
static int land(void *v, int x, int y, int z)
{
    struct world *w = v;
    (void)x; (void)z;
    return w->safe[y];
}
static int move(void *v, int x, int y, int z)
{
    struct world *w = v;
    (void)x; (void)z;
    if (w->fail) return 0;
    w->moved = y;
    return 1;
}
void machine_tests(void);
static int rules(void *v,int x,int y,int z)
{
    struct world *w=v;
    (void)x;(void)z;
    return w->blocks[y]==1001 ? OB_ELEVATOR_IGNORE : w->blocks[y]==1002 ? OB_ELEVATOR_ABORT : OB_ELEVATOR_COUNT_BLOCK;
}
static void elevator_parity_tests(void)
{
    struct world w;
    struct ob_host_v1 h={OB_ABI_V1,sizeof(h),OB_CAP_ELEVATOR,NULL,block,land,move};
    struct ob_input_v1 in={0U,OB_INPUT_UP,1,0,20,0,20U};
    int i;
    memset(&w,0,sizeof(w)); h.context=&w;
    w.blocks[20]=1;w.blocks[40]=1;w.safe[40]=1;
    for(i=21;i<=24;i++)w.blocks[i]=OB_ELEVATOR_OTHER;
    assert(ob_elevator_tick_rules(&h,&in,4U,0,rules)==OB_MOVED && w.moved==40);
    w.blocks[25]=OB_ELEVATOR_OTHER;w.moved=0;
    assert(ob_elevator_tick_rules(&h,&in,4U,0,rules)==OB_OK && w.moved==0);
    w.blocks[25]=1001;
    assert(ob_elevator_tick_rules(&h,&in,4U,0,rules)==OB_MOVED && w.moved==40);
    w.blocks[25]=1002;w.moved=0;
    assert(ob_elevator_tick_rules(&h,&in,4U,0,rules)==OB_OK && w.moved==0);
    assert(ob_elevator_tick_rules(&h,&in,4U,1,rules)==OB_MOVED && w.moved==40);
    w.blocks[25]=2;w.moved=0;
    assert(ob_elevator_tick_rules(&h,&in,4U,0,rules)==OB_OK && w.moved==0);
    w.blocks[25]=1;w.safe[25]=0;
    assert(ob_elevator_tick_rules(&h,&in,4U,0,rules)==OB_OK && w.moved==0);
    w.safe[25]=1;
    assert(ob_elevator_tick_rules(&h,&in,4U,0,rules)==OB_MOVED && w.moved==25);
    w.fail=1;w.moved=0;
    assert(ob_elevator_tick_rules(&h,&in,4U,0,rules)==OB_OK && w.moved==0);
    w.fail=0;w.blocks[24]=OB_UNAVAILABLE;
    assert(ob_elevator_tick_rules(&h,&in,4U,1,rules)==OB_OK);
    w.blocks[24]=OB_ELEVATOR_OTHER;w.blocks[25]=0;in.range=19;
    assert(ob_elevator_tick_rules(&h,&in,4U,0,rules)==OB_OK);
    in.range=20;in.y=40;in.current=OB_INPUT_DOWN;w.safe[20]=1;
    assert(ob_elevator_tick_rules(&h,&in,4U,0,rules)==OB_MOVED && w.moved==20);
    in.previous=OB_INPUT_DOWN;w.calls=0;
    assert(ob_elevator_tick_rules(&h,&in,4U,0,rules)==OB_OK && w.calls==0);
    in.previous=0;in.eligible=0;
    assert(ob_elevator_tick_rules(&h,&in,4U,0,rules)==OB_OK && w.calls==0);
    for(i=1;i<=16;i++)assert(ob_elevator_rgb((unsigned int)i)==ob_elevator_rgb((unsigned int)i+35U));
    assert(ob_elevator_rgb(1U)==0xf0f0f0U && ob_elevator_rgb(4U)==0x6689d3U && ob_elevator_rgb(6U)==0x41cd34U && ob_elevator_rgb(16U)==0x1e1b1bU);
    assert(ob_elevator_rgb(0U)==0U && ob_elevator_rgb(17U)==0U);
    assert(ob_elevator_xp_cost(21.1,30,.5,0)==4);
    assert(ob_elevator_xp_cost(31.1,20,.5,0)==6);
    assert(ob_elevator_xp_cost(21.1,30,.75,0)==6);
    assert(ob_elevator_xp_cost(21.1,30,100,1)==0);
    assert(ob_elevator_xp_cost(21.1,30,0,0)==0);
    assert(ob_elevator_xp_cost(21.1,30,-1,0)==-1);
    puts("Elevator source-parity fixtures passed");
}
static void rotating_tests(void)
{
    struct world w;
    struct ob_host_v1 h={OB_ABI_V1,sizeof(h),OB_CAP_ELEVATOR,NULL,block,land,move};
    struct ob_input_v1 in={0U,OB_INPUT_UP,1,0,20,0,20U};
    static const int yaws[4]={0,90,180,-90};
    static const int side[4]={2,0,1,3};
    int q,f,color,a,b;
    for(q=0;q<4;++q){
        assert(ob_elevator_placement(q)==((q+2)&3));
        assert(ob_elevator_turn(q,0)==((q+1)&3));
        assert(ob_elevator_turn(q,1)==((q+3)&3));
        for(f=2;f<6;++f)assert(ob_elevator_turn(q,f)==side[f-2]);
        for(color=1;color<=16;++color){
            assert(ob_elevator_arrival_yaw((unsigned int)color,q)==OB_ELEVATOR_KEEP_YAW);
            assert(ob_elevator_arrival_yaw((unsigned int)color+35U,q)==yaws[q]);
        }
    }
    assert(ob_elevator_placement(-1)==-1&&ob_elevator_placement(4)==-1);
    assert(ob_elevator_turn(4,0)==-1&&ob_elevator_turn(0,6)==-1);
    assert(ob_elevator_arrival_yaw(17U,0)==-1&&ob_elevator_arrival_yaw(36U,4)==-1);
    for(color=1;color<=16;++color)for(a=0;a<2;++a)for(b=0;b<2;++b){
        memset(&w,0,sizeof(w));h.context=&w;in.y=20;in.current=OB_INPUT_UP;
        w.blocks[20]=color+35*a;w.blocks[25]=color+35*b;w.safe[20]=w.safe[25]=1;
        assert(ob_elevator_tick_rules(&h,&in,4U,0,rules)==OB_MOVED&&w.moved==25);
        in.y=25;in.current=OB_INPUT_DOWN;
        assert(ob_elevator_tick_rules(&h,&in,4U,0,rules)==OB_MOVED&&w.moved==20);
        in.y=20;in.current=OB_INPUT_UP;w.blocks[25]=(color%16)+1+35*b;
        assert(ob_elevator_tick_rules(&h,&in,4U,0,rules)==OB_OK);
    }
    puts("Rotating elevator direction and mixed-family fixtures passed");
}
int main(void)
{
    struct world w;
    struct ob_host_v1 h = {OB_ABI_V1, sizeof(struct ob_host_v1), OB_CAP_ELEVATOR, NULL, block, land, move};
    struct ob_input_v1 in = {0U, OB_INPUT_UP, 1, 0, 20, 0, OB_DEFAULT_RANGE};
    unsigned int i, j;
    memset(&w, 0, sizeof(w)); h.context = &w;
    assert(ob_abi_version() == 1U && ob_block_count() == 16U);
    assert(!ob_block_name(0U) && !ob_block_name(17U));
    for (i=1U; i<=16U; ++i) for(j=i+1U;j<=16U;++j) assert(strcmp(ob_block_name(i),ob_block_name(j)));
    w.blocks[20]=1; w.blocks[23]=2; w.blocks[25]=1; w.blocks[30]=1; w.blocks[10]=1;
    w.safe[25]=1; w.safe[30]=1; w.safe[10]=1;
    assert(ob_elevator_tick(&h,&in)==OB_MOVED && w.moved==25);
    w.safe[25]=0; assert(ob_elevator_tick(&h,&in)==OB_MOVED && w.moved==30);
    in.current=OB_INPUT_DOWN; assert(ob_elevator_tick(&h,&in)==OB_MOVED && w.moved==10);
    in.previous=OB_INPUT_DOWN; w.calls=0; assert(ob_elevator_tick(&h,&in)==OB_OK && w.calls==0);
    in.previous=0; in.current=OB_INPUT_MASK; assert(ob_elevator_tick(&h,&in)==OB_OK && w.calls==0);
    in.current=OB_INPUT_UP; in.eligible=0; assert(ob_elevator_tick(&h,&in)==OB_OK && w.calls==0);
    in.eligible=1; in.range=9; assert(ob_elevator_tick(&h,&in)==OB_OK);
    in.range=10; assert(ob_elevator_tick(&h,&in)==OB_MOVED && w.moved==30);
    w.blocks[26]=OB_UNAVAILABLE; assert(ob_elevator_tick(&h,&in)==OB_OK);
    w.blocks[26]=0; w.fail=1; assert(ob_elevator_tick(&h,&in)==OB_ERR); w.fail=0;
    h.version=2; assert(ob_elevator_tick(&h,&in)==OB_ERR); h.version=1;
    h.size=0; assert(ob_elevator_tick(&h,&in)==OB_ERR); h.size=sizeof(h);
    h.capabilities=0; assert(ob_elevator_tick(&h,&in)==OB_ERR); h.capabilities=OB_CAP_ELEVATOR;
    in.range=OB_MAX_RANGE+1; assert(ob_elevator_tick(&h,&in)==OB_ERR);
    in.range=20; in.y=63; w.blocks[63]=1; assert(ob_elevator_tick(&h,&in)==OB_OK);
    assert(ob_elevator_tick(NULL,&in)==OB_ERR);
    h.version=1; h.size=sizeof(h); h.capabilities=OB_CAP_ELEVATOR;
    in.y=20; in.current=OB_INPUT_UP; in.previous=0; in.range=20; in.eligible=1;
    w.blocks[20]=36; w.blocks[30]=1; w.blocks[26]=0;
    assert(ob_elevator_tick(&h,&in)==OB_MOVED && w.moved==30);
    elevator_parity_tests(); rotating_tests(); machine_tests(); puts("C89 core: all assertions passed"); return 0;
}
