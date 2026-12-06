/* SPDX-License-Identifier: GPL-2.0-only */
#include "ob_tank.h"
#if CHAR_BIT != 8
#error Tank wire format requires octets
#endif
static int valid(const struct ob_tank_v1 *t)
{ return t && t->amount<=OB_TANK_CAPACITY && ((t->fluid==0U)==(t->amount==0U)); }
static unsigned int min(unsigned int a,unsigned int b) { return a<b?a:b; }
void ob_tank_init(struct ob_tank_v1 *t) { if(t) {t->fluid=0U;t->amount=0U;} }
unsigned int ob_tank_fill(struct ob_tank_v1 *t,unsigned int f,unsigned int n,int simulate)
{
    if (!valid(t) || !f || (t->fluid && t->fluid!=f)) return 0U;
    n=min(n,OB_TANK_CAPACITY-t->amount);
    if (n && !simulate) {t->fluid=f;t->amount+=n;}
    return n;
}
unsigned int ob_tank_drain(struct ob_tank_v1 *t,unsigned int f,unsigned int n,int simulate)
{
    if (!valid(t) || (f && t->fluid!=f)) return 0U;
    n=min(n,t->amount);
    if (!simulate) {t->amount-=n;if(!t->amount)t->fluid=0U;}
    return n;
}
unsigned int ob_tank_transfer(struct ob_tank_v1 *from,struct ob_tank_v1 *to,unsigned int n,int simulate)
{
    unsigned int f;
    if (!valid(from) || !valid(to) || from==to) return 0U;
    f=from->fluid;
    n=ob_tank_fill(to,f,min(n,from->amount),1);
    if (!simulate && n) { (void)ob_tank_drain(from,f,n,0); (void)ob_tank_fill(to,f,n,0); }
    return n;
}
static void put(unsigned char *p,unsigned int n)
{ p[0]=(unsigned char)(n>>24);p[1]=(unsigned char)(n>>16);p[2]=(unsigned char)(n>>8);p[3]=(unsigned char)n; }
static unsigned int get(const unsigned char *p)
{ return ((unsigned int)p[0]<<24)|((unsigned int)p[1]<<16)|((unsigned int)p[2]<<8)|(unsigned int)p[3]; }
int ob_tank_encode(const struct ob_tank_v1 *t,unsigned char *p,size_t n)
{
    if (!valid(t) || !p || n<OB_TANK_WIRE_SIZE) return OB_ERR;
    p[0]='O';p[1]='B';p[2]='T';p[3]=1;put(p+4,t->fluid);put(p+8,t->amount);return OB_OK;
}
int ob_tank_decode(struct ob_tank_v1 *t,const unsigned char *p,size_t n)
{
    struct ob_tank_v1 v;
    if (!t || !p || n!=OB_TANK_WIRE_SIZE || p[0]!='O' || p[1]!='B' || p[2]!='T' || p[3]!=1) return OB_ERR;
    v.fluid=get(p+4);v.amount=get(p+8);if(!valid(&v))return OB_ERR;
    *t=v;return OB_OK;
}

unsigned int ob_tank_quote(const struct ob_tank_v1 *tank,unsigned int op,unsigned int f,unsigned int n,unsigned int quantum)
{
    struct ob_tank_v1 copy;
    if (!valid(tank)||!quantum||!f) return 0U;
    copy=*tank;
    if(op==1U) n=ob_tank_fill(&copy,f,n,1);
    else if(op==2U) n=ob_tank_drain(&copy,f,n,1);
    else return 0U;
    return n-(n%quantum);
}
