/* SPDX-License-Identifier: GPL-2.0-only */
#include "ob_item.h"
#include <math.h>
#include <float.h>
static const char *const names[OB_ITEM_COUNT]={"hang_glider","slimalyzer","sponge_on_a_stick","wrench","pedometer","xp_bucket","glider_wing","beam","crane_engine","crane_magnet","line","map_controller","map_memory","assistant_base","unprepared_stencil","sketching_pencil","tasty_clay","dev_null","cursor","paintbrush","squeegee"};
unsigned int ob_item_count(void){return OB_ITEM_COUNT;}
const char *ob_item_name(unsigned int id){return id&&id<=OB_ITEM_COUNT?names[id-1U]:NULL;}
unsigned int ob_item_stack_size(unsigned int id){return !ob_item_name(id)?0U:(id<=OB_ITEM_XP_BUCKET||id==OB_ITEM_DEV_NULL||id==OB_ITEM_CURSOR||id==OB_ITEM_PAINTBRUSH||id==OB_ITEM_SQUEEGEE)?1U:64U;}
unsigned int ob_item_durability(unsigned int id){return id==OB_ITEM_SPONGE_STICK?256U:0U;}
static int add(int n,int d,int *r){if((d>0&&n>INT_MAX-d)||(d<0&&n<INT_MIN-d))return 0;*r=n+d;return 1;}
int ob_sponge_stick(const struct ob_machine_host_v1 *h,int x,int y,int z,unsigned int remaining)
{
    int i,j,k,a,b,c,r,total;
    if(!h||h->version!=OB_MACHINE_ABI_V1||h->size<sizeof(*h)||!h->action||remaining>256U)return OB_ERR;
    total=0;
    for(i=-3;i<=3;++i)for(j=-3;j<=3;++j)for(k=-3;k<=3;++k){
        if((unsigned int)total>=remaining)return total;
        if(!add(x,i,&a)||!add(y,j,&b)||!add(z,k,&c))continue;
        r=h->action(h->context,OB_OP_SOAK_LIQUID,a,b,c,0,0,0,0.0);
        if(r==2)return (total+1)|OB_SOAK_LAVA;
        if(r==1)++total;
    }
    return total;
}
static int finite_range(double v,double limit){return v>=-limit&&v<=limit;}
int ob_glide(double vx,double vy,double vz,double fx,double fz,int fast,double thermal,double out[3])
{
    double target,boost,length;
    if(!out||!finite_range(vx,1000)||!finite_range(vy,1000)||!finite_range(vz,1000)||!finite_range(fx,1)||!finite_range(fz,1)||!finite_range(thermal,1))return OB_ERR;
    target=(fast?-0.176:-0.052)+thermal*(thermal>=0?0.4:0.32);
    if(target< -0.32)target=-0.32;
    if(vy>=target)return 0;
    boost=fast?0.1:0.03;
    length=sqrt(fx*fx+fz*fz);
    if(length>0.000001){fx/=length;fz/=length;}
    else {fx=0;fz=0;}
    out[0]=vx+fx*boost;out[1]=target;out[2]=vz+fz*boost;
    return 1;
}
static double distance(double x,double y,double z){return sqrt(x*x+y*y+z*z);}
/* state: start xyz, previous xyz, start tick, prev tick, total, last check xyz.
 * actions: 0 start/reset, 1 tick, 2 report and update check position. */
int ob_pedometer(double s[OB_PEDO_VALUES],int action,double x,double y,double z,double ticks,double out[6])
{
    double delta,dt;
    unsigned int i;
    if(!s||!out||action<0||action>2||!finite_range(x,1e9)||!finite_range(y,1e9)||!finite_range(z,1e9)||!finite_range(ticks,1e15)||ticks<0)return OB_ERR;
    for(i=0;i<6U;++i)out[i]=0;
    if(action==0){s[0]=s[3]=s[9]=x;s[1]=s[4]=s[10]=y;s[2]=s[5]=s[11]=z;s[6]=s[7]=ticks;s[8]=0;return 1;}
    for(i=0;i<OB_PEDO_VALUES;++i)if(!finite_range(s[i],1e15))return OB_ERR;
    if(ticks<s[7]||s[7]<s[6]||s[8]<0)return OB_ERR;
    dt=ticks-s[7];delta=distance(x-s[3],y-s[4],z-s[5]);
    if(dt>0){s[8]+=delta;s[3]=x;s[4]=y;s[5]=z;s[7]=ticks;}
    out[0]=s[8];out[1]=distance(x-s[0],y-s[1],z-s[2]);out[2]=dt>0?delta/dt:0;
    out[3]=ticks-s[6];out[4]=out[3]>0?out[0]/out[3]:0;out[5]=distance(x-s[9],y-s[10],z-s[11]);
    if(action==2){s[9]=x;s[10]=y;s[11]=z;}
    return 1;
}
