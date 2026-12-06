/* SPDX-License-Identifier: GPL-2.0-only */
#include "ob_event.h"
#include <string.h>
static int has(unsigned int flags,unsigned int mask){return (flags&mask)!=0U;}
int ob_item_event(unsigned int id,int event,unsigned int flags,double s[OB_ITEM_STATE_VALUES],const double in[OB_ITEM_INPUT_VALUES],double out[OB_ITEM_OUTPUT_VALUES])
{
    int r,n;
    if(!s||!in||!out||!ob_item_name(id)||event<OB_EVENT_USE||event>OB_EVENT_SOAK_RESULT||
       (s[0]!=0.0&&s[0]!=1.0)||flags>16383U)return OB_ERR;
    memset(out,0,OB_ITEM_OUTPUT_VALUES*sizeof(*out));
    if(event==OB_EVENT_USE_BLOCK){
        if(id==OB_ITEM_SPONGE_STICK)return OB_ACT_SOAK;
        if(id==OB_ITEM_WRENCH)return OB_ACT_ROTATE;
        if(id==OB_ITEM_XP_BUCKET){out[0]=1000.0;return OB_ACT_FILL_XP;}
        return OB_ACT_PASS;
    }
    if(event==OB_EVENT_SOAK_RESULT){
        if(id!=OB_ITEM_SPONGE_STICK)return OB_ACT_PASS;
        if(!(in[0]>=0.0&&in[0]<=1280.0))return OB_ERR;
        n=(int)in[0];if(in[0]!=(double)n)return OB_ERR;
        if(!n)return OB_ACT_IDLE;
        if(n&OB_SOAK_LAVA){if((n&1023)==0)return OB_ERR;out[1]=has(flags,OB_F_CREATIVE)?0:1;out[2]=6;}
        else {if(n>256)return OB_ERR;out[0]=has(flags,OB_F_CREATIVE)?0:n;}
        return OB_ACT_SOAK_EFFECT;
    }
    if(event==OB_EVENT_USE){
        switch(id){
        case OB_ITEM_HANG_GLIDER:
            if(!s[0]){s[0]=1;return OB_ACT_BIND;}
            if(has(flags,OB_F_SAME_HAND)){s[0]=0;return OB_ACT_FOLD;}
            return OB_ACT_IDLE;
        case OB_ITEM_PEDOMETER:
            if(has(flags,OB_F_SNEAK)){s[0]=0;return OB_ACT_RESET;}
            if(!s[0]||!has(flags,OB_F_SAME_WORLD)){
                r=ob_pedometer(s+1,0,in[0],in[1],in[2],in[3],out);
                if(r!=1)return OB_ERR;
                s[0]=1;return OB_ACT_START;
            }
            return ob_pedometer(s+1,2,in[0],in[1],in[2],in[3],out)==1?OB_ACT_REPORT:OB_ERR;
        case OB_ITEM_SLIMALYZER:return OB_ACT_SLIME_QUERY;
        case OB_ITEM_SPONGE_STICK:return OB_ACT_SOAK;
        case OB_ITEM_TASTY_CLAY:out[0]=1;out[1]=0.1;out[2]=has(flags,OB_F_CREATIVE)?0:1;return OB_ACT_FOOD;
        default:return OB_ACT_PASS;
        }
    }
    if(!s[0])return OB_ACT_CLEAR;
    if(!has(flags,OB_F_ALIVE)||!has(flags,OB_F_SAME_WORLD)){s[0]=0;return OB_ACT_CLEAR;}
    if(id==OB_ITEM_PEDOMETER)return ob_pedometer(s+1,1,in[0],in[1],in[2],in[3],out)==1?OB_ACT_IDLE:OB_ERR;
    if(id!=OB_ITEM_HANG_GLIDER)return OB_ERR;
    if(!has(flags,OB_F_SAME_STACK)||has(flags,OB_F_SPECTATOR|OB_F_FLYING|OB_F_FALL_FLYING)){s[0]=0;return OB_ACT_CLEAR;}
    if(has(flags,OB_F_GROUND|OB_F_WATER|OB_F_LAVA|OB_F_SLEEP|OB_F_PASSENGER))return OB_ACT_IDLE;
    r=ob_glide(in[4],in[5],in[6],in[7],in[8],has(flags,OB_F_SNEAK),0,out);
    return r==1?OB_ACT_VELOCITY:r==0?OB_ACT_IDLE:OB_ERR;
}
static int bottle(const struct ob_primitive_host_v1 *h,int x,int y,int z)
{
    int slots,i,j,plan[OB_EXCHANGE_VALUES];
    if(!h||h->version!=OB_PRIMITIVE_ABI_V1||h->size<sizeof(*h)||!h->query||!h->exchange)return OB_ERR;
    if(y==INT_MIN||y==INT_MAX)return 0;
    /* Current prototype recipe: chest directly above, XP tank below.
     * Source and destination selection, cost, and quantities are native policy. */
    if(h->query(h->context,OB_Q_FLUID_DRAIN,x,y-1,z,0,OB_TOKEN_XP_FLUID,160)!=160)return 0;
    slots=h->query(h->context,OB_Q_INVENTORY_SIZE,x,y+1,z,0,0,0);
    if(slots<=0)return 0;
    if(slots>4096)return OB_ERR;
    for(i=0;i<slots;++i){
        if(h->query(h->context,OB_Q_SLOT_COUNT,x,y+1,z,i,OB_TOKEN_EMPTY_BOTTLE,1)<1)continue;
        for(j=0;j<slots;++j){
            if(j==i||h->query(h->context,OB_Q_SLOT_ROOM,x,y+1,z,j,OB_TOKEN_XP_BOTTLE,1)<1)continue;
            plan[0]=x;plan[1]=y+1;plan[2]=z;
            plan[3]=i;plan[4]=OB_TOKEN_EMPTY_BOTTLE;plan[5]=1;
            plan[6]=j;plan[7]=OB_TOKEN_XP_BOTTLE;plan[8]=1;
            plan[9]=x;plan[10]=y-1;plan[11]=z;plan[12]=OB_TOKEN_XP_FLUID;plan[13]=160;
            return h->exchange(h->context,plan);
        }
    }
    return 0;
}
int ob_machine_event(const struct ob_machine_host_v1 *legacy,const struct ob_primitive_host_v1 *host,
    unsigned int id,int x,int y,int z,int dx,int dy,int dz,unsigned int previous,unsigned int signal)
{
    if(previous>15U||signal>15U)return OB_ERR;
    if(id==OB_XP_BOTTLER)return bottle(host,x,y,z);
    /* Explicit compatibility path; migrate remaining workflows independently. */
    return ob_machine_run(legacy,id,x,y,z,dx,dy,dz,previous,signal);
}
