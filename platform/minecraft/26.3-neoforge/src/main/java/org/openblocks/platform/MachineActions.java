/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.openblocks.nativecore.NativeCore;

/** Host primitives. Native code chooses schedule, coordinates, quantity and edge policy. */
final class MachineActions {
    private MachineActions() {}
    private static boolean available(ServerLevel level,BlockPos p) {
        return !level.isOutsideBuildHeight(p)&&level.hasChunkAt(p)&&level.getWorldBorder().isWithinBounds(p);
    }
    private static TankEntity tank(ServerLevel level,BlockPos p) {
        return available(level,p)&&level.getBlockEntity(p) instanceof TankEntity t?t:null;
    }
    private static Container container(ServerLevel level,BlockPos p) {
        if(!available(level,p)) return null;
        var be=level.getBlockEntity(p);
        // Deliberately exclude sided/special inventories until capability support exists.
        if(be instanceof ChestBlockEntity c) return c;
        if(be instanceof BarrelBlockEntity b) return b;
        return null;
    }
    private static AABB cell(BlockPos p) { return new AABB(p.getX(),p.getY(),p.getZ(),p.getX()+1.0,p.getY()+1.0,p.getZ()+1.0); }
    private static int insert(Container c,ItemStack s,int limit) {
        int wanted=Math.min(s.getCount(),limit);
        for(int i=0;i<c.getContainerSize();i++) {
            if(!c.canPlaceItem(i,s)) continue;
            ItemStack old=c.getItem(i);
            if(!old.isEmpty()&&!ItemStack.isSameItemSameComponents(old,s)) continue;
            int n=Math.min(wanted,Math.min(c.getMaxStackSize(),s.getMaxStackSize())-old.getCount());
            if(n<=0) continue;
            if(old.isEmpty()) c.setItem(i,s.copyWithCount(n)); else { old.grow(n); c.setChanged(); }
            return n;
        }
        return 0;
    }
    // Generic, synchronous world-storage primitives. C supplies the complete exchange plan.
    static NativeCore.PrimitiveHost primitives(ServerLevel level) {
        return new NativeCore.PrimitiveHost() {
            private ItemStack token(int token) {
                return switch(token) {
                    case NativeCore.TOKEN_EMPTY_BOTTLE -> new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE);
                    case NativeCore.TOKEN_XP_BOTTLE -> new ItemStack(net.minecraft.world.item.Items.EXPERIENCE_BOTTLE);
                    default -> ItemStack.EMPTY;
                };
            }
            public int query(int op,int x,int y,int z,int slot,int token,int amount) {
                BlockPos pos=new BlockPos(x,y,z);
                if(op==NativeCore.Q_FLUID_DRAIN) {
                    var t=tank(level,pos);
                    return t==null||token!=NativeCore.TOKEN_XP_FLUID||amount<=0?0:t.quote(2,TankEntity.XP,amount,amount);
                }
                var c=container(level,pos);
                if(c==null)return -1;
                if(op==NativeCore.Q_INVENTORY_SIZE)return c.getContainerSize();
                var item=token(token);
                if(slot<0||slot>=c.getContainerSize()||item.isEmpty())return -1;
                var old=c.getItem(slot);
                if(op==NativeCore.Q_SLOT_COUNT)return old.is(item.getItem())?old.getCount():0;
                if(op==NativeCore.Q_SLOT_ROOM) {
                    if(!c.canPlaceItem(slot,item)||!old.isEmpty()&&!ItemStack.isSameItemSameComponents(old,item))return 0;
                    return Math.max(0,Math.min(c.getMaxStackSize(),item.getMaxStackSize())-old.getCount());
                }
                return -1;
            }
            public int exchange(int[] a) {
                if(a.length!=14||a[3]==a[6]||a[5]<=0||a[8]<=0||a[13]<=0)return -1;
                if(query(NativeCore.Q_SLOT_COUNT,a[0],a[1],a[2],a[3],a[4],a[5])<a[5]||
                   query(NativeCore.Q_SLOT_ROOM,a[0],a[1],a[2],a[6],a[7],a[8])<a[8]||
                   query(NativeCore.Q_FLUID_DRAIN,a[9],a[10],a[11],0,a[12],a[13])!=a[13])return 0;
                var c=container(level,new BlockPos(a[0],a[1],a[2]));
                var t=tank(level,new BlockPos(a[9],a[10],a[11]));
                // Only vanilla chest/barrel and our tank, on the server thread. Prepare copies before mutation.
                if(c==null||t==null)return 0;
                var source=c.getItem(a[3]).copy();source.shrink(a[5]);
                var dest=c.getItem(a[6]).copy();
                if(dest.isEmpty())dest=token(a[7]).copyWithCount(a[8]);else dest.grow(a[8]);
                if(t.change(2,a[12],a[13],a[13])!=a[13])return 0;
                c.setItem(a[3],source.isEmpty()?ItemStack.EMPTY:source);c.setItem(a[6],dest);c.setChanged();return 1;
            }
        };
    }
    static int run(ServerLevel l,BlockPos origin,BlockPos p,int op,int dx,int dy,int dz,double quantity) {
        switch(op) {
            case NativeCore.HEAL_PLAYER: {
                int count=0;
                for(var player:l.getEntitiesOfClass(ServerPlayer.class,cell(p).inflate(1,2,1),v->v.isAlive()&&!v.isSpectator()&&!v.getAbilities().instabuild)) {
                    player.heal((float)quantity); player.getFoodData().eat(1,1.0f); count++;
                }
                return count>0?1:0;
            }
            case NativeCore.SCAFFOLD_DECAY:
                return l.getRandom().nextInt((int)quantity)==0&&l.destroyBlock(p,true)?1:0;
            case NativeCore.TANK_DOWN: {
                var from=tank(l,origin); var to=tank(l,p);
                return from!=null&&to!=null&&from.transferTo(to,(int)quantity)>0?1:0;
            }
            case NativeCore.COLLECT_CELL: {
                Container c=container(l,origin.below());
                if(c==null) return 0;
                for(var e:l.getEntitiesOfClass(ItemEntity.class,cell(p),Entity::isAlive)) {
                    int n=insert(c,e.getItem(),(int)quantity);
                    if(n>0) { var remaining=e.getItem().copy(); remaining.shrink(n); if(remaining.isEmpty()) e.discard(); else e.setItem(remaining); return 1; }
                }
                return 0;
            }
            case NativeCore.PLACE_ITEM: case NativeCore.DROP_ITEM: {
                if(!l.getBlockState(p).isAir()||!l.getEntities((Entity)null,cell(p),Entity::isAlive).isEmpty()) return 0;
                Container c=container(l,origin.offset(-dx,-dy,-dz));
                if(c==null) return 0;
                for(int i=0;i<c.getContainerSize();i++) {
                    ItemStack s=c.getItem(i);
                    if(s.isEmpty()) continue;
                    if(op==NativeCore.PLACE_ITEM) {
                        // Plain cube blocks only: do not bypass placement logic for doors, signs, etc.
                        if(!(s.getItem() instanceof BlockItem item)||item.getBlock().getClass()!=Block.class) continue;
                        var state=item.getBlock().defaultBlockState();
                        if(state.hasBlockEntity()||!state.canSurvive(l,p)) continue;
                        ItemStack one=c.removeItem(i,1);
                        if(one.isEmpty()) continue;
                        if(l.setBlock(p,state,Block.UPDATE_ALL)) { c.setChanged(); return 1; }
                        // Restore or drop on failure (including synchronous neighbor side effects).
                        if(insert(c,one,1)==0) Block.popResource(l,origin,one);
                        return 0;
                    }
                    ItemStack one=c.removeItem(i,1);
                    if(one.isEmpty()) continue;
                    var drop=new ItemEntity(l,p.getX()+0.5,p.getY()+0.5,p.getZ()+0.5,one);
                    if(l.addFreshEntity(drop)) { c.setChanged(); return 1; }
                    if(insert(c,one,1)==0) Block.popResource(l,origin,one);
                    return 0;
                }
                return 0;
            }
            case NativeCore.GROW_CROP: {
                var t=tank(l,origin.below()); var state=l.getBlockState(p); int n=(int)quantity;
                if(t==null||!(state.getBlock() instanceof CropBlock crop)||crop.isMaxAge(state)||t.quote(2,TankEntity.WATER,n,n)!=n) return 0;
                t.change(2,TankEntity.WATER,n,n);
                crop.growCrops(l,p,state);
                return 1;
            }
            case NativeCore.DRAIN_XP: {
                var t=tank(l,origin.below()); int n=(int)quantity;
                if(t==null||t.quote(1,TankEntity.XP,n,n)!=n) return 0;
                for(var player:l.getEntitiesOfClass(ServerPlayer.class,cell(p),v->v.isAlive()&&!v.isSpectator()&&!v.getAbilities().instabuild)) {
                    int beforeLevel=player.experienceLevel;
                    int beforeProgress=Math.round(player.experienceProgress*player.getXpNeededForNextLevel());
                    if(beforeLevel<=0&&beforeProgress<=0) continue;
                    player.giveExperiencePoints(-1);
                    int afterProgress=Math.round(player.experienceProgress*player.getXpNeededForNextLevel());
                    if((player.experienceLevel==beforeLevel&&afterProgress==beforeProgress-1)||
                       (player.experienceLevel==beforeLevel-1&&beforeProgress==0&&afterProgress==player.getXpNeededForNextLevel()-1)) {
                        t.change(1,TankEntity.XP,n,n); return 1;
                    }
                }
                return 0;
            }
            case NativeCore.RELEASE_XP: {
                var t=tank(l,origin.above()); int n=(int)quantity;
                if(t==null||!l.getBlockState(p).getCollisionShape(l,p).isEmpty()||t.change(2,TankEntity.XP,n,n)!=n) return 0;
                ExperienceOrb.award(l,new Vec3(p.getX()+0.5,p.getY()+0.5,p.getZ()+0.5),1);
                return 1;
            }
            case NativeCore.TRAP_CELL: {
                for(var mob:l.getEntitiesOfClass(Mob.class,cell(p),Entity::isAlive)) {
                    mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,(int)quantity,4));
                    return 1;
                }
                return 0;
            }
            default: return -1;
        }
    }
}
