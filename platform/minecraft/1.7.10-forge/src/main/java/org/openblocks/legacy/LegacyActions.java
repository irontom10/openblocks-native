/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.legacy;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.entity.item.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.*;
import net.minecraft.potion.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import org.openblocks.nativecore.NativeCore;
final class LegacyActions implements NativeCore.MachineHost, NativeCore.PrimitiveHost {
    final World w;final int ox,oy,oz;
    LegacyActions(World w,int x,int y,int z){this.w=w;ox=x;oy=y;oz=z;}
    static AxisAlignedBB cell(int x,int y,int z){return AxisAlignedBB.getBoundingBox(x,y,z,x+1,y+1,z+1);}
    static LegacyTile tank(World w,int x,int y,int z){return LegacyMod.available(w,x,y,z)&&w.getBlock(x,y,z)==LegacyMod.blocks[NativeCore.TANK]?LegacyTile.at(w,x,y,z):null;}
    IInventory inventory(int x,int y,int z){if(!LegacyMod.available(w,x,y,z))return null;TileEntity te=w.getTileEntity(x,y,z);return te instanceof net.minecraft.tileentity.TileEntityChest?(IInventory)te:null;}
    IInventory adjacent(){for(ForgeDirection d:ForgeDirection.VALID_DIRECTIONS){IInventory c=inventory(ox+d.offsetX,oy+d.offsetY,oz+d.offsetZ);if(c!=null)return c;}return null;}
    static int insert(IInventory c,ItemStack s,int max,boolean commit){if(c==null||s==null||max<=0)return 0;int left=Math.min(s.stackSize,max),start=left;for(int i=0;i<c.getSizeInventory()&&left>0;i++){ItemStack old=c.getStackInSlot(i);if(!c.isItemValidForSlot(i,s)||old!=null&&(!old.isItemEqual(s)||!ItemStack.areItemStackTagsEqual(old,s)))continue;int n=Math.min(left,Math.min(c.getInventoryStackLimit(),s.getMaxStackSize())-(old==null?0:old.stackSize));if(n<=0)continue;if(commit){if(old==null){ItemStack copy=s.copy();copy.stackSize=n;c.setInventorySlotContents(i,copy);}else old.stackSize+=n;}left-=n;}if(commit&&left!=start)c.markDirty();return start-left;}
    private static ItemStack token(int token){return token==NativeCore.TOKEN_EMPTY_BOTTLE?new ItemStack(Items.glass_bottle):token==NativeCore.TOKEN_XP_BOTTLE?new ItemStack(Items.experience_bottle):null;}
    @Override public int query(int op,int x,int y,int z,int slot,int token,int amount){
        if(op==NativeCore.Q_FLUID_DRAIN){LegacyTile t=tank(w,x,y,z);return t==null||token!=NativeCore.TOKEN_XP_FLUID||amount<=0?0:t.quote(2,3,amount,amount);}
        IInventory c=inventory(x,y,z);if(c==null)return -1;
        if(op==NativeCore.Q_INVENTORY_SIZE)return c.getSizeInventory();
        ItemStack item=token(token);if(slot<0||slot>=c.getSizeInventory()||item==null)return -1;
        ItemStack old=c.getStackInSlot(slot);
        if(op==NativeCore.Q_SLOT_COUNT)return old!=null&&old.getItem()==item.getItem()?old.stackSize:0;
        if(op==NativeCore.Q_SLOT_ROOM){if(!c.isItemValidForSlot(slot,item)||old!=null&&(!old.isItemEqual(item)||!ItemStack.areItemStackTagsEqual(old,item)))return 0;return Math.max(0,Math.min(c.getInventoryStackLimit(),item.getMaxStackSize())-(old==null?0:old.stackSize));}
        return -1;
    }
    @Override public int exchange(int[] a){
        if(a.length!=14||a[3]==a[6]||a[5]<=0||a[8]<=0||a[13]<=0)return -1;
        if(query(NativeCore.Q_SLOT_COUNT,a[0],a[1],a[2],a[3],a[4],a[5])<a[5]||query(NativeCore.Q_SLOT_ROOM,a[0],a[1],a[2],a[6],a[7],a[8])<a[8]||query(NativeCore.Q_FLUID_DRAIN,a[9],a[10],a[11],0,a[12],a[13])!=a[13])return 0;
        IInventory c=inventory(a[0],a[1],a[2]);LegacyTile t=tank(w,a[9],a[10],a[11]);if(c==null||t==null)return 0;
        ItemStack source=c.getStackInSlot(a[3]).copy();source.stackSize-=a[5];
        ItemStack dest=c.getStackInSlot(a[6]);if(dest==null){dest=token(a[7]);dest.stackSize=a[8];}else{dest=dest.copy();dest.stackSize+=a[8];}
        if(t.change(2,a[12],a[13],a[13])!=a[13])return 0;
        c.setInventorySlotContents(a[3],source.stackSize==0?null:source);c.setInventorySlotContents(a[6],dest);c.markDirty();return 1;
    }
    @Override public int action(int op,int x,int y,int z,int dx,int dy,int dz,double force){
        if(!LegacyMod.available(w,x,y,z))return -1;Block b=w.getBlock(x,y,z);int n=(int)force;LegacyTile t;
        switch(op){
        case NativeCore.REMOVE_LIQUID:case NativeCore.SOAK_LIQUID:if(!b.getMaterial().isLiquid())return 0;boolean lava=b.getMaterial()==net.minecraft.block.material.Material.lava;return w.setBlockToAir(x,y,z)?(op==NativeCore.SOAK_LIQUID&&lava?2:1):0;
        case NativeCore.BREAK_BLOCK:if(b.isAir(w,x,y,z)||b.hasTileEntity(w.getBlockMetadata(x,y,z))||b.getMaterial().isLiquid()||b.getBlockHardness(w,x,y,z)<0)return 0;return w.func_147480_a(x,y,z,true)?1:0;
        case NativeCore.AIR_PASSABLE:return b.getCollisionBoundingBoxFromPool(w,x,y,z)==null?1:0;
        case NativeCore.PUSH_CELL:int count=0;for(Object o:w.getEntitiesWithinAABB(Entity.class,cell(x,y,z))){Entity e=(Entity)o;double ey=(e.boundingBox.minY+e.boundingBox.maxY)*.5;if(e.isDead||e.posX<x||e.posX>=x+1||ey<y||ey>=y+1||e.posZ<z||e.posZ>=z+1)continue;e.addVelocity(dx*force,dy*force,dz*force);e.velocityChanged=true;count++;}return count>0?1:0;
        case NativeCore.TANK_DOWN:t=tank(w,ox,oy,oz);return t!=null&&t.transfer(tank(w,x,y,z),n)>0?1:0;
        case NativeCore.COLLECT_CELL:IInventory dst=adjacent();if(dst==null)return 0;for(Object o:w.getEntitiesWithinAABB(EntityItem.class,cell(x,y,z))){EntityItem e=(EntityItem)o;ItemStack s=e.getEntityItem();if(e.isDead||s==null||s.stackSize<=0)continue;int moved=insert(dst,s,s.stackSize,true);if(moved>0){s.stackSize-=moved;if(s.stackSize==0)e.setDead();else e.setEntityItemStack(s);return 1;}}return 0;
        case NativeCore.PLACE_ITEM:case NativeCore.DROP_ITEM:IInventory src=adjacent();if(src==null)return 0;if(op==NativeCore.PLACE_ITEM&&!w.isAirBlock(x,y,z))return 0;for(int i=0;i<src.getSizeInventory();i++){ItemStack s=src.getStackInSlot(i);if(s==null||s.stackSize<=0)continue;if(op==NativeCore.PLACE_ITEM){if(!(s.getItem() instanceof ItemBlock))continue;Block place=Block.getBlockFromItem(s.getItem());if(place==Blocks.air||place.hasTileEntity(s.getItemDamage())||!place.isOpaqueCube()||!place.canPlaceBlockAt(w,x,y,z))continue;if(!w.setBlock(x,y,z,place,s.getItem().getMetadata(s.getItemDamage()),3))continue;src.decrStackSize(i,1);src.markDirty();return 1;}ItemStack one=s.copy();one.stackSize=1;if(w.spawnEntityInWorld(new EntityItem(w,x+.5,y+.5,z+.5,one))){src.decrStackSize(i,1);src.markDirty();return 1;}}return 0;
        case NativeCore.GROW_CROP:t=tank(w,ox,oy-1,oz);if(t==null||!(b instanceof BlockCrops)||w.getBlockMetadata(x,y,z)>=7||t.quote(2,1,n,n)!=n)return 0;if(w.setBlockMetadataWithNotify(x,y,z,w.getBlockMetadata(x,y,z)+1,3)){t.change(2,1,n,n);return 1;}return 0;
        case NativeCore.DRAIN_XP:t=tank(w,ox,oy-1,oz);if(t==null||t.quote(1,3,n,n)!=n)return 0;for(Object o:w.getEntitiesWithinAABB(EntityPlayer.class,AxisAlignedBB.getBoundingBox(x,y,z,x+1,y+2,z+1))){EntityPlayer p=(EntityPlayer)o;if(p.capabilities.isCreativeMode||LegacyItem.xp(p)<1)continue;LegacyItem.takeXp(p,1);t.change(1,3,n,n);return 1;}return 0;
        case NativeCore.RELEASE_XP:t=tank(w,ox,oy+1,oz);if(t==null||!w.isAirBlock(x,y,z)||t.quote(2,3,n,n)!=n)return 0;if(!w.spawnEntityInWorld(new EntityXPOrb(w,x+.5,y+.5,z+.5,1)))return 0;t.change(2,3,n,n);return 1;
        case NativeCore.TRAP_CELL:for(Object o:w.getEntitiesWithinAABB(EntityLiving.class,cell(x,y,z))){((EntityLiving)o).addPotionEffect(new PotionEffect(Potion.moveSlowdown.id,n,4));return 1;}return 0;
        case NativeCore.HEAL_PLAYER:for(Object o:w.getEntitiesWithinAABB(EntityPlayer.class,AxisAlignedBB.getBoundingBox(x-1,y,z-1,x+2,y+3,z+2))){EntityPlayer p=(EntityPlayer)o;if(!p.capabilities.isCreativeMode){p.heal(1);p.getFoodStats().addStats(1,1);}}return 1;
        case NativeCore.SCAFFOLD_DECAY:return w.rand.nextInt(Math.max(1,n))==0&&w.func_147480_a(x,y,z,true)?1:0;
        default:return -1;
        }
    }
}
