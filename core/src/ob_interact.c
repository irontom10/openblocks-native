/* SPDX-License-Identifier: GPL-2.0-only */
#include "ob_interact.h"
#include <math.h>
static int safe_add(int a,int b,int *out)
{
    if((b>0&&a>INT_MAX-b)||(b<0&&a<INT_MIN-b))return 0;
    *out=a+b;return 1;
}
static int absolute(int n){return n<0?-n:n;}
int ob_grave_find(const struct ob_machine_host_v1 *host,int x,int y,int z,int radius)
{
    int r,i,j,k,a,b,c,rc;
    if(!host||host->version!=OB_MACHINE_ABI_V1||host->size<sizeof(*host)||!host->action||radius<0||radius>OB_GRAVE_RADIUS)return OB_ERR;
    /* Increasing Manhattan distance, no terrain alteration or chunk loads. */
    for(r=0;r<=radius*3;++r)for(j=-radius;j<=radius;++j)for(i=-radius;i<=radius;++i)for(k=-radius;k<=radius;++k){
        if(absolute(i)+absolute(j)+absolute(k)!=r)continue;
        if(!safe_add(x,i,&a)||!safe_add(y,j,&b)||!safe_add(z,k,&c))continue;
        rc=host->action(host->context,OB_OP_GRAVE_SITE,a,b,c,0,0,0,0.0);
        if(rc>0)return 1;
        if(rc<0)return OB_ERR;
    }
    return 0;
}
int ob_target_signal(double x,double y,double z)
{
    double d;
    if(!(x>=-1&&x<=1&&y>=-1&&y<=1&&z>=-1&&z<=1))return 0;
    d=sqrt(x*x+y*y+z*z)*32.0;
    return d>=15.0?0:15-(int)d;
}
int ob_devnull_accept(int stored,int capacity,int incoming)
{
    int room;
    if(stored<0||capacity<1||stored>capacity||incoming<0)return OB_ERR;
    room=capacity-stored;
    return incoming<room?incoming:room;
}
int ob_cursor_cost(double d,int creative)
{
    if(!(d>=0&&d<64.0))return OB_ERR;
    if(creative||d<=10.0)return 0;
    return (int)(d-10.0);
}
int ob_paint_mix(int c,int m,int y,int k)
{
    int r,g,b;
    if(c<0||c>255||m<0||m>255||y<0||y>255||k<0||k>255)return OB_ERR;
    r=((255-c)*(255-k)+127)/255;
    g=((255-m)*(255-k)+127)/255;
    b=((255-y)*(255-k)+127)/255;
    return r*65536+g*256+b;
}

int ob_canvas_paint(int faces[6],int face,int color)
{
    int i,changed;
    if(!faces||face<0||face>6||color< -1||color>0xffffff)return OB_ERR;
    for(i=0;i<6;++i)if(faces[i]< -1||faces[i]>0xffffff)return OB_ERR;
    changed=0;
    for(i=0;i<6;++i)if((face==6||face==i)&&faces[i]!=color){faces[i]=color;changed=1;}
    return changed;
}
int ob_paint_dip(int can_amount,int brush_amount,int same_color)
{
    int room;
    if(can_amount<0||can_amount>30||brush_amount<0||brush_amount>24)return OB_ERR;
    if(brush_amount&&!same_color)return 0;
    room=24-brush_amount;
    return can_amount<room?can_amount:room;
}
static void ink_cost(int rgb,int cost[4])
{
    int r,g,b,v;
    r=(rgb>>16)&255;g=(rgb>>8)&255;b=rgb&255;
    v=r>g?r:g;if(b>v)v=b;
    cost[3]=255-v;
    if(!v){cost[0]=cost[1]=cost[2]=0;return;}
    cost[0]=((v-r)*255+v/2)/v;
    cost[1]=((v-g)*255+v/2)/v;
    cost[2]=((v-b)*255+v/2)/v;
}
int ob_mixer(int s[OB_MIXER_VALUES],int action,int arg)
{
    int i,cost[4];
    if(!s)return OB_ERR;
    for(i=0;i<4;++i)if(s[i]<0||s[i]>510)return OB_ERR;
    if(s[4]<0||s[4]>0xffffff||s[5]<0||s[5]>300||s[6]<0||s[6]>1||(s[5]&&s[6]))return OB_ERR;
    switch(action){
    case 0:
        if(arg<0||arg>3)return OB_ERR;
        if(s[arg]>255)return 0;
        s[arg]+=255;return 1;
    case 1:
        if(arg<0||arg>0xffffff)return OB_ERR;
        if(s[5]||s[6])return 0;
        s[4]=arg;return 1;
    case 2:
        if(s[5]||s[6])return 0;
        ink_cost(s[4],cost);
        for(i=0;i<4;++i)if(s[i]<cost[i])return 0;
        for(i=0;i<4;++i)s[i]-=cost[i];
        s[5]=300;return 1;
    case 3:
        if(arg<0)return OB_ERR;
        if(!s[5]||!arg)return 0;
        if(arg>=s[5]){s[5]=0;s[6]=1;}else s[5]-=arg;
        return 1;
    case 4:
        if(!s[6])return 0;
        s[6]=0;return 1;
    default:return OB_ERR;
    }
}
