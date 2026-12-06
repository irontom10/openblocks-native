/* SPDX-License-Identifier: GPL-2.0-only */
#include <jni.h>
#include "ob.h"
#include "org_openblocks_nativecore_NativeCore.h"
struct bridge { JNIEnv *env; jobject host; jmethodID block, land, move, obstacle; };
static int call(struct bridge *b, jmethodID method, int x, int y, int z)
{
    JNIEnv *e = b->env;
    jint result;
    if ((*e)->ExceptionCheck(e)) return -1;
    result = (*e)->CallIntMethod(e,b->host,method,(jint)x,(jint)y,(jint)z);
    if ((*e)->ExceptionCheck(e)) return -1;
    return (int)result;
}
static int block(void *v,int x,int y,int z) { struct bridge *b=v; return call(b,b->block,x,y,z); }
static int land(void *v,int x,int y,int z) { struct bridge *b=v; return call(b,b->land,x,y,z); }
static int move(void *v,int x,int y,int z) { struct bridge *b=v; return call(b,b->move,x,y,z); }
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_abiVersion(JNIEnv *e,jclass c)
{ (void)e; (void)c; return (jint)ob_abi_version(); }
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_blockCount(JNIEnv *e,jclass c)
{ (void)e; (void)c; return (jint)ob_block_count(); }
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_defaultRange(JNIEnv *e,jclass c)
{ (void)e; (void)c; return (jint)OB_DEFAULT_RANGE; }
JNIEXPORT jstring JNICALL Java_org_openblocks_nativecore_NativeCore_blockName(JNIEnv *e,jclass c,jint id)
{
    const char *name;
    (void)c;
    name=ob_block_name((unsigned int)id);
    return name ? (*e)->NewStringUTF(e,name) : NULL;
}
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_tick(JNIEnv *e,jclass c,jobject obj,jint prev,jint cur,jboolean eligible,jint x,jint y,jint z,jint range)
{
    struct bridge b;
    struct ob_host_v1 h;
    struct ob_input_v1 in;
    jclass cls;
    (void)c;
    if (!obj || range<0 || range>(jint)OB_MAX_RANGE) return OB_ERR;
    cls=(*e)->GetObjectClass(e,obj);
    if (!cls) return OB_ERR;
    b.env=e; b.host=obj;
    b.block=(*e)->GetMethodID(e,cls,"blockAt","(III)I");
    if (!b.block) return OB_ERR;
    b.land=(*e)->GetMethodID(e,cls,"canLand","(III)I");
    if (!b.land) return OB_ERR;
    b.move=(*e)->GetMethodID(e,cls,"movePlayer","(III)I");
    if (!b.move) return OB_ERR;
    h.version=OB_ABI_V1; h.size=sizeof(h); h.capabilities=OB_CAP_ELEVATOR;
    h.context=&b; h.block_at=block; h.can_land=land; h.move_player=move;
    in.previous=(unsigned int)prev; in.current=(unsigned int)cur; in.eligible=eligible!=0;
    in.x=x; in.y=y; in.z=z; in.range=(unsigned int)range;
    return (jint)ob_elevator_tick(&h,&in);
}

#include "ob_machine.h"
struct machine_bridge { JNIEnv *env; jobject host; jmethodID action; };
static int machine_action(void *v,unsigned int op,int x,int y,int z,int dx,int dy,int dz,double force)
{
    struct machine_bridge *b=v;
    JNIEnv *e=b->env;
    jint result;
    if ((*e)->ExceptionCheck(e)) return -1;
    result=(*e)->CallIntMethod(e,b->host,b->action,(jint)op,(jint)x,(jint)y,(jint)z,(jint)dx,(jint)dy,(jint)dz,(jdouble)force);
    return (*e)->ExceptionCheck(e) ? -1 : (int)result;
}
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_registryCount(JNIEnv *e,jclass c)
{ (void)e; (void)c; return (jint)ob_registry_count(); }
JNIEXPORT jstring JNICALL Java_org_openblocks_nativecore_NativeCore_registryName(JNIEnv *e,jclass c,jint id)
{
    const char *name;
    (void)c;
    name=ob_registry_name((unsigned int)id);
    return name ? (*e)->NewStringUTF(e,name) : NULL;
}
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_machinePeriod(JNIEnv *e,jclass c,jint id)
{ (void)e; (void)c; return (jint)ob_machine_period((unsigned int)id); }
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_machineRun(JNIEnv *e,jclass c,jobject obj,jint id,jint x,jint y,jint z,jint dx,jint dy,jint dz,jint prev,jint signal)
{
    struct machine_bridge b;
    struct ob_machine_host_v1 h;
    jclass cls;
    (void)c;
    if (!obj || prev<0 || signal<0) return OB_ERR;
    cls=(*e)->GetObjectClass(e,obj);
    if (!cls) return OB_ERR;
    b.env=e; b.host=obj;
    b.action=(*e)->GetMethodID(e,cls,"action","(IIIIIIID)I");
    if (!b.action) return OB_ERR;
    h.version=OB_MACHINE_ABI_V1; h.size=sizeof(h); h.context=&b; h.action=machine_action;
    return (jint)ob_machine_run(&h,(unsigned int)id,x,y,z,dx,dy,dz,(unsigned int)prev,(unsigned int)signal);
}

#include "ob_tank.h"
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_tankQuote(JNIEnv *e,jclass c,jint fluid,jint amount,jint op,jint f,jint requested,jint quantum)
{
    struct ob_tank_v1 t;
    (void)e;(void)c;
    if(fluid<0||amount<0||op<0||f<0||requested<0||quantum<=0) return 0;
    t.fluid=(unsigned int)fluid;t.amount=(unsigned int)amount;
    return (jint)ob_tank_quote(&t,(unsigned int)op,(unsigned int)f,(unsigned int)requested,(unsigned int)quantum);
}

#include "ob_item.h"
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_itemCount(JNIEnv *e,jclass c){(void)e;(void)c;return (jint)ob_item_count();}
JNIEXPORT jstring JNICALL Java_org_openblocks_nativecore_NativeCore_itemName(JNIEnv *e,jclass c,jint id){const char *s;(void)c;s=ob_item_name((unsigned int)id);return s?(*e)->NewStringUTF(e,s):NULL;}
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_itemStackSize(JNIEnv *e,jclass c,jint id){(void)e;(void)c;return (jint)ob_item_stack_size((unsigned int)id);}
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_itemDurability(JNIEnv *e,jclass c,jint id){(void)e;(void)c;return (jint)ob_item_durability((unsigned int)id);}
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_spongeStick(JNIEnv *e,jclass c,jobject obj,jint x,jint y,jint z,jint remaining)
{
    struct machine_bridge b;struct ob_machine_host_v1 h;jclass cls;
    (void)c;if(!obj||remaining<0)return OB_ERR;
    cls=(*e)->GetObjectClass(e,obj);if(!cls)return OB_ERR;
    b.env=e;b.host=obj;b.action=(*e)->GetMethodID(e,cls,"action","(IIIIIIID)I");if(!b.action)return OB_ERR;
    h.version=OB_MACHINE_ABI_V1;h.size=sizeof(h);h.context=&b;h.action=machine_action;
    return (jint)ob_sponge_stick(&h,x,y,z,(unsigned int)remaining);
}
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_glide(JNIEnv *e,jclass c,jdouble vx,jdouble vy,jdouble vz,jdouble fx,jdouble fz,jboolean fast,jdouble thermal,jdoubleArray output)
{
    double out[3];jint r;(void)c;
    if(!output||(*e)->GetArrayLength(e,output)!=3)return OB_ERR;
    r=ob_glide(vx,vy,vz,fx,fz,fast!=0,thermal,out);
    if(r==1)(*e)->SetDoubleArrayRegion(e,output,0,3,out);
    return r;
}
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_pedometer(JNIEnv *e,jclass c,jdoubleArray state,jint action,jdouble x,jdouble y,jdouble z,jdouble ticks,jdoubleArray output)
{
    double s[OB_PEDO_VALUES],out[6];jint r;(void)c;
    if(!state||!output||(*e)->GetArrayLength(e,state)!=OB_PEDO_VALUES||(*e)->GetArrayLength(e,output)!=6)return OB_ERR;
    (*e)->GetDoubleArrayRegion(e,state,0,OB_PEDO_VALUES,s);if((*e)->ExceptionCheck(e))return OB_ERR;
    r=ob_pedometer(s,action,x,y,z,ticks,out);
    if(r==1){(*e)->SetDoubleArrayRegion(e,state,0,OB_PEDO_VALUES,s);if(!(*e)->ExceptionCheck(e))(*e)->SetDoubleArrayRegion(e,output,0,6,out);}
    return r;
}

#include "ob_interact.h"
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_graveFind(JNIEnv *e,jclass c,jobject obj,jint x,jint y,jint z,jint radius)
{
    struct machine_bridge b;struct ob_machine_host_v1 h;jclass cls;
    (void)c;if(!obj)return OB_ERR;
    cls=(*e)->GetObjectClass(e,obj);if(!cls)return OB_ERR;
    b.env=e;b.host=obj;b.action=(*e)->GetMethodID(e,cls,"action","(IIIIIIID)I");if(!b.action)return OB_ERR;
    h.version=OB_MACHINE_ABI_V1;h.size=sizeof(h);h.context=&b;h.action=machine_action;
    return (jint)ob_grave_find(&h,x,y,z,radius);
}
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_targetSignal(JNIEnv *e,jclass c,jdouble x,jdouble y,jdouble z)
{(void)e;(void)c;return ob_target_signal(x,y,z);}
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_devNullAccept(JNIEnv *e,jclass c,jint stored,jint capacity,jint incoming)
{(void)e;(void)c;return ob_devnull_accept(stored,capacity,incoming);}
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_cursorCost(JNIEnv *e,jclass c,jdouble d,jboolean creative)
{(void)e;(void)c;return ob_cursor_cost(d,creative!=0);}
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_paintMix(JNIEnv *e,jclass c,jint cyan,jint magenta,jint yellow,jint black)
{(void)e;(void)c;return ob_paint_mix(cyan,magenta,yellow,black);}

JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_canvasPaint(JNIEnv *e,jclass c,jintArray a,jint face,jint color)
{
    jint j[6];int s[6],i,r;(void)c;
    if(!a||(*e)->GetArrayLength(e,a)!=6)return OB_ERR;
    (*e)->GetIntArrayRegion(e,a,0,6,j);if((*e)->ExceptionCheck(e))return OB_ERR;
    for(i=0;i<6;++i)s[i]=(int)j[i];
    r=ob_canvas_paint(s,(int)face,(int)color);
    if(r>0){for(i=0;i<6;++i)j[i]=(jint)s[i];(*e)->SetIntArrayRegion(e,a,0,6,j);}
    return (jint)r;
}
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_paintDip(JNIEnv *e,jclass c,jint can,jint brush,jboolean same)
{(void)e;(void)c;return (jint)ob_paint_dip(can,brush,same);}
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_mixer(JNIEnv *e,jclass c,jintArray a,jint action,jint arg)
{
    jint j[OB_MIXER_VALUES];int s[OB_MIXER_VALUES],i,r;(void)c;
    if(!a||(*e)->GetArrayLength(e,a)!=OB_MIXER_VALUES)return OB_ERR;
    (*e)->GetIntArrayRegion(e,a,0,OB_MIXER_VALUES,j);if((*e)->ExceptionCheck(e))return OB_ERR;
    for(i=0;i<(int)OB_MIXER_VALUES;++i)s[i]=(int)j[i];
    r=ob_mixer(s,action,arg);
    if(r>0){for(i=0;i<(int)OB_MIXER_VALUES;++i)j[i]=(jint)s[i];(*e)->SetIntArrayRegion(e,a,0,OB_MIXER_VALUES,j);}
    return (jint)r;
}

static int obstacle(void *v,int x,int y,int z){struct bridge *b=v;return call(b,b->obstacle,x,y,z);}
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_elevatorTick(JNIEnv *e,jclass c,jobject obj,jint prev,jint cur,jboolean eligible,jint x,jint y,jint z,jint range,jint maxBlocks,jboolean ignoreAll)
{
    struct bridge b;
    struct ob_host_v1 h;
    struct ob_input_v1 in;
    jclass cls;
    (void)c;
    if (!obj || range<0 || maxBlocks<0 || range>(jint)OB_MAX_RANGE) return OB_ERR;
    cls=(*e)->GetObjectClass(e,obj);
    if (!cls) return OB_ERR;
    b.env=e; b.host=obj;
    b.block=(*e)->GetMethodID(e,cls,"blockAt","(III)I"); if(!b.block)return OB_ERR;
    b.land=(*e)->GetMethodID(e,cls,"canLand","(III)I"); if(!b.land)return OB_ERR;
    b.move=(*e)->GetMethodID(e,cls,"movePlayer","(III)I"); if(!b.move)return OB_ERR;
    b.obstacle=(*e)->GetMethodID(e,cls,"obstacle","(III)I"); if(!b.obstacle)return OB_ERR;
    h.version=OB_ABI_V1; h.size=sizeof(h); h.capabilities=OB_CAP_ELEVATOR;
    h.context=&b; h.block_at=block; h.can_land=land; h.move_player=move;
    in.previous=(unsigned int)prev; in.current=(unsigned int)cur; in.eligible=eligible!=0;
    in.x=x; in.y=y; in.z=z; in.range=(unsigned int)range;
    return (jint)ob_elevator_tick_rules(&h,&in,(unsigned int)maxBlocks,ignoreAll!=0,obstacle);
}
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_elevatorRgb(JNIEnv *e,jclass c,jint id)
{ (void)e;(void)c; return (jint)ob_elevator_rgb((unsigned int)id); }
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_elevatorXpCost(JNIEnv *e,jclass c,jdouble py,jint y,jdouble ratio,jboolean creative)
{ (void)e;(void)c; return (jint)ob_elevator_xp_cost(py,y,ratio,creative!=0); }

JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_elevatorPlacement(JNIEnv *e,jclass c,jint q)
{ (void)e;(void)c; return (jint)ob_elevator_placement(q); }
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_elevatorTurn(JNIEnv *e,jclass c,jint q,jint face)
{ (void)e;(void)c; return (jint)ob_elevator_turn(q,face); }
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_elevatorArrivalYaw(JNIEnv *e,jclass c,jint id,jint q)
{ (void)e;(void)c; return (jint)ob_elevator_arrival_yaw((unsigned int)id,q); }

#include "ob_event.h"
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_itemEvent(JNIEnv *e,jclass c,jint id,jint event,jint flags,jdoubleArray state,jdoubleArray input,jdoubleArray output)
{
    double s[OB_ITEM_STATE_VALUES],in[OB_ITEM_INPUT_VALUES],out[OB_ITEM_OUTPUT_VALUES];
    int r;
    (void)c;
    if(!state||!input||!output||id<0||flags<0||(*e)->GetArrayLength(e,state)!=OB_ITEM_STATE_VALUES||
       (*e)->GetArrayLength(e,input)!=OB_ITEM_INPUT_VALUES||(*e)->GetArrayLength(e,output)!=OB_ITEM_OUTPUT_VALUES)return OB_ERR;
    (*e)->GetDoubleArrayRegion(e,state,0,OB_ITEM_STATE_VALUES,s);if((*e)->ExceptionCheck(e))return OB_ERR;
    (*e)->GetDoubleArrayRegion(e,input,0,OB_ITEM_INPUT_VALUES,in);if((*e)->ExceptionCheck(e))return OB_ERR;
    r=ob_item_event((unsigned int)id,event,(unsigned int)flags,s,in,out);
    if(r>=0){(*e)->SetDoubleArrayRegion(e,state,0,OB_ITEM_STATE_VALUES,s);if(!(*e)->ExceptionCheck(e))(*e)->SetDoubleArrayRegion(e,output,0,OB_ITEM_OUTPUT_VALUES,out);}
    return r;
}
struct primitive_bridge { JNIEnv *env; jobject host; jmethodID query,exchange; };
static int primitive_query(void *v,unsigned int op,int x,int y,int z,int slot,int token,int amount)
{
    struct primitive_bridge *b=v;JNIEnv *e=b->env;jint r;
    if((*e)->ExceptionCheck(e))return OB_ERR;
    r=(*e)->CallIntMethod(e,b->host,b->query,(jint)op,(jint)x,(jint)y,(jint)z,(jint)slot,(jint)token,(jint)amount);
    return (*e)->ExceptionCheck(e)?OB_ERR:r;
}
static int primitive_exchange(void *v,const int plan[OB_EXCHANGE_VALUES])
{
    struct primitive_bridge *b=v;JNIEnv *e=b->env;jintArray a;jint r,j[OB_EXCHANGE_VALUES];int i;
    if((*e)->ExceptionCheck(e))return OB_ERR;
    a=(*e)->NewIntArray(e,OB_EXCHANGE_VALUES);if(!a)return OB_ERR;
    for(i=0;i<OB_EXCHANGE_VALUES;++i)j[i]=(jint)plan[i];
    (*e)->SetIntArrayRegion(e,a,0,OB_EXCHANGE_VALUES,j);if((*e)->ExceptionCheck(e))return OB_ERR;
    r=(*e)->CallIntMethod(e,b->host,b->exchange,a);
    if((*e)->ExceptionCheck(e))return OB_ERR;
    (*e)->DeleteLocalRef(e,a);return r;
}
JNIEXPORT jint JNICALL Java_org_openblocks_nativecore_NativeCore_machineEvent(JNIEnv *e,jclass c,jobject old,jobject obj,jint id,jint x,jint y,jint z,jint dx,jint dy,jint dz,jint prev,jint signal)
{
    struct machine_bridge b;struct ob_machine_host_v1 h;
    struct primitive_bridge p;struct ob_primitive_host_v1 ph;jclass cls;
    (void)c;
    if(!old||!obj||id<0||prev<0||signal<0)return OB_ERR;
    cls=(*e)->GetObjectClass(e,old);if(!cls)return OB_ERR;
    b.env=e;b.host=old;b.action=(*e)->GetMethodID(e,cls,"action","(IIIIIIID)I");if(!b.action)return OB_ERR;
    h.version=OB_MACHINE_ABI_V1;h.size=sizeof(h);h.context=&b;h.action=machine_action;
    cls=(*e)->GetObjectClass(e,obj);if(!cls)return OB_ERR;
    p.env=e;p.host=obj;p.query=(*e)->GetMethodID(e,cls,"query","(IIIIIII)I");if(!p.query)return OB_ERR;
    p.exchange=(*e)->GetMethodID(e,cls,"exchange","([I)I");if(!p.exchange)return OB_ERR;
    ph.version=OB_PRIMITIVE_ABI_V1;ph.size=sizeof(ph);ph.context=&p;ph.query=primitive_query;ph.exchange=primitive_exchange;
    return ob_machine_event(&h,&ph,(unsigned int)id,x,y,z,dx,dy,dz,(unsigned int)prev,(unsigned int)signal);
}
