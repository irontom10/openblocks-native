/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.legacy;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.*;
import net.minecraft.init.Items;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import org.openblocks.nativecore.NativeCore;
import java.util.*;
final class LegacyItem extends Item {
    final int id;
    private IIcon paintIcon;
    static class Flight {final ItemStack stack;final int dimension;Flight(EntityPlayer p){stack=p.getHeldItem();dimension=p.dimension;}}
    static class Track {final int dimension;final double[] state=new double[12],report=new double[6];Track(EntityPlayer p){dimension=p.dimension;}}
    static final Map<EntityPlayer,Flight> flights=new WeakHashMap<EntityPlayer,Flight>();static final Map<EntityPlayer,Track> tracks=new WeakHashMap<EntityPlayer,Track>();
    LegacyItem(int id){this.id=id;setMaxStackSize(NativeCore.itemStackSize(id));setMaxDamage(NativeCore.itemDurability(id));}
    static NBTTagCompound tag(ItemStack s){if(!s.hasTagCompound())s.setTagCompound(new NBTTagCompound());return s.getTagCompound();}
    static ItemStack contained(ItemStack s){return s!=null&&s.hasTagCompound()&&s.getTagCompound().hasKey("contained")?ItemStack.loadItemStackFromNBT(s.getTagCompound().getCompoundTag("contained")):null;}
    static void store(ItemStack s,ItemStack inner){if(inner==null||inner.stackSize<=0)tag(s).removeTag("contained");else tag(s).setTag("contained",inner.writeToNBT(new NBTTagCompound()));}
    static int color(ItemStack s){return s!=null&&s.hasTagCompound()&&s.getTagCompound().hasKey("ob_paint_color")?s.getTagCompound().getInteger("ob_paint_color")&0xffffff:0xffffff;}
    static int paintAmount(ItemStack s,int max){return s!=null&&s.hasTagCompound()?Math.max(0,Math.min(max,s.getTagCompound().getInteger("ob_paint_amount"))):0;}
    static void writePaint(ItemStack s,int rgb,int n){tag(s).setInteger("ob_paint_color",rgb&0xffffff);tag(s).setInteger("ob_paint_amount",n);}
    static int xp(EntityPlayer p){
        long l=Math.max(0,p.experienceLevel), total=17L*Math.min(l,15L);
        if(l>15){long n=Math.min(l-15,15L);total+=17*n+3*n*(n-1)/2;}
        if(l>30){long n=Math.min(l-30,10000000L);total+=62*n+7*n*(n-1)/2;}
        return (int)Math.min(Integer.MAX_VALUE,total+Math.round(p.experience*p.xpBarCap()));
    }
    static void takeXp(EntityPlayer p,int n){if(n<0||n>xp(p))return;int total=xp(p)-n;int level=p.experienceLevel;int progress=Math.round(p.experience*p.xpBarCap())-n;while(progress<0&&level>0){p.experienceLevel=--level;progress+=p.xpBarCap();}p.experienceLevel=level;p.experience=Math.max(0,progress)/(float)p.xpBarCap();p.experienceTotal=total;}
    @Override public ItemStack onItemRightClick(ItemStack s,World w,EntityPlayer p){if(w.isRemote)return s;
        switch(id){
        case NativeCore.HANG_GLIDER:if(flights.remove(p)==null){flights.put(p,new Flight(p));LegacyMod.message(p,"Glider deployed");}else LegacyMod.message(p,"Glider folded");break;
        case NativeCore.SLIMALYZER:LegacyMod.message(p,w.getChunkFromBlockCoords(MathHelper.floor_double(p.posX),MathHelper.floor_double(p.posZ)).getRandomWithSeed(987234911L).nextInt(10)==0?"Slime chunk detected":"Not a slime chunk");break;
        case NativeCore.SPONGE_STICK:soak(s,w,p,MathHelper.floor_double(p.posX),MathHelper.floor_double(p.posY),MathHelper.floor_double(p.posZ));break;
        case NativeCore.PEDOMETER:if(p.isSneaking()){tracks.remove(p);LegacyMod.message(p,"Pedometer reset");break;}Track t=tracks.get(p);if(t==null||t.dimension!=p.dimension){t=new Track(p);tracks.put(p,t);sample(p,t,0);LegacyMod.message(p,"Pedometer started");}else{sample(p,t,2);LegacyMod.message(p,String.format(Locale.ROOT,"Distance %.2f m | Direct %.2f m | Avg %.2f m/s | Time %.1f s",t.report[0],t.report[1],t.report[4]*20,t.report[3]/20));}break;
        case NativeCore.TASTY_CLAY:p.getFoodStats().addStats(1,.1f);if(!p.capabilities.isCreativeMode)s.stackSize--;break;
        case NativeCore.DEV_NULL:ItemStack in=contained(s);if(p.isSneaking()){if(in!=null){store(s,null);LegacyMod.give(p,in);}else {int slot=(p.inventory.currentItem+1)%9;ItemStack other=p.inventory.getStackInSlot(slot);if(other!=null&&LegacyMod.id(other)!=NativeCore.DEV_NULL){store(s,other.copy());p.inventory.setInventorySlotContents(slot,null);}}}else LegacyMod.message(p,in==null?"Empty; sneak-use to load the next hotbar slot":"Contains "+in.stackSize+" x "+in.getDisplayName());break;
        case NativeCore.CURSOR:if(s.hasTagCompound()&&tag(s).hasKey("bound")&&tag(s).getInteger("dim")==p.dimension){NBTTagCompound n=tag(s);int x=n.getInteger("x"),y=n.getInteger("y"),z=n.getInteger("z"),side=n.getInteger("side");int cost=NativeCore.cursorCost(p.getDistanceSq(x+.5,y+.5,z+.5),p.capabilities.isCreativeMode);if(cost>=0&&xp(p)>=cost&&LegacyMod.available(w,x,y,z)&&p.canPlayerEdit(x,y,z,side,s)&&w.getBlock(x,y,z).onBlockActivated(w,x,y,z,p,side,.5f,.5f,.5f)&&cost>0)takeXp(p,cost);}break;
        case NativeCore.PAINTBRUSH:if(p.isSneaking())writePaint(s,0xffffff,0);LegacyMod.message(p,String.format("Paint #%06X: %d uses",color(s),paintAmount(s,24)));break;
        }return s;
    }
    @Override public boolean onItemUse(ItemStack s,EntityPlayer p,World w,int x,int y,int z,int side,float hx,float hy,float hz){if(id!=NativeCore.SPONGE_STICK&&id!=NativeCore.WRENCH&&id!=NativeCore.CURSOR&&id!=NativeCore.DEV_NULL&&id!=NativeCore.PAINTBRUSH&&id!=NativeCore.SQUEEGEE)return false;if(w.isRemote){int bid=LegacyMod.id(w.getBlock(x,y,z));return id!=NativeCore.PAINTBRUSH&&id!=NativeCore.SQUEEGEE||bid==NativeCore.CANVAS||bid==NativeCore.CANVAS_GLASS;}if(!p.canPlayerEdit(x,y,z,side,s))return false;
        Block b=w.getBlock(x,y,z);int blockId=LegacyMod.id(b),meta=w.getBlockMetadata(x,y,z);
        switch(id){case NativeCore.SPONGE_STICK:soak(s,w,p,x,y,z);return true;
        case NativeCore.WRENCH:if(LegacyMod.rotating(blockId))return b.rotateBlock(w,x,y,z,ForgeDirection.getOrientation(side));if(b instanceof LegacyBlock&&((LegacyBlock)b).directional()){ForgeDirection d=ForgeDirection.getOrientation(meta&7),axis=ForgeDirection.getOrientation(side);ForgeDirection next=d==axis||d==axis.getOpposite()?d.getOpposite():d.getRotation(axis);return w.setBlockMetadataWithNotify(x,y,z,(meta&8)|next.ordinal(),3);}return b.rotateBlock(w,x,y,z,ForgeDirection.getOrientation(side));
        case NativeCore.CURSOR:NBTTagCompound n=tag(s);n.setBoolean("bound",true);n.setInteger("dim",p.dimension);n.setInteger("x",x);n.setInteger("y",y);n.setInteger("z",z);n.setInteger("side",side);LegacyMod.message(p,"Cursor linked");return true;
        case NativeCore.DEV_NULL:ItemStack in=contained(s);if(in==null||!(in.getItem() instanceof ItemBlock))return false;boolean ok=in.tryPlaceItemIntoWorld(p,w,x,y,z,side,hx,hy,hz);store(s,in);return ok;
        case NativeCore.PAINTBRUSH:case NativeCore.SQUEEGEE:if(blockId!=NativeCore.CANVAS&&blockId!=NativeCore.CANVAS_GLASS)return false;LegacyTile t=LegacyTile.at(w,x,y,z);int uses=paintAmount(s,24);if(t==null||id==NativeCore.PAINTBRUSH&&uses==0)return false;if(t.paint(p.isSneaking()?6:side,id==NativeCore.SQUEEGEE?-1:color(s))&&id==NativeCore.PAINTBRUSH&&!p.capabilities.isCreativeMode)writePaint(s,color(s),uses-1);return true;
        }return false;
    }
    static void soak(ItemStack s,World w,EntityPlayer p,int x,int y,int z){LegacyActions h=new LegacyActions(w,x,y,z);int r=NativeCore.spongeStick((op,a,b,c,dx,dy,dz,f)->p.canPlayerEdit(a,b,c,1,s)?h.action(op,a,b,c,dx,dy,dz,f):-1,x,y,z,s.getMaxDamage()-s.getItemDamage());if(r<=0)return;if((r&1024)!=0){if(!p.capabilities.isCreativeMode)s.stackSize--;p.setFire(6);}else if(!p.capabilities.isCreativeMode)s.damageItem(r,p);}
    static void sample(EntityPlayer p,Track t,int action){NativeCore.pedometer(t.state,action,p.posX,p.posY,p.posZ,p.worldObj.getTotalWorldTime(),t.report);}
    static void tick(EntityPlayer p){Track t=tracks.get(p);if(t!=null){if(t.dimension!=p.dimension||p.isDead)tracks.remove(p);else sample(p,t,1);}Flight f=flights.get(p);if(f==null)return;if(f.dimension!=p.dimension||f.stack!=p.getHeldItem()||p.isDead||p.capabilities.isFlying){flights.remove(p);return;}if(p.onGround||p.isInWater()||p.handleLavaMovement()||p.isPlayerSleeping()||p.ridingEntity!=null)return;Vec3 look=p.getLookVec();double[] out=new double[3];if(NativeCore.glide(p.motionX,p.motionY,p.motionZ,look.xCoord,look.zCoord,p.isSneaking(),0,out)==1){p.motionX=out[0];p.motionY=out[1];p.motionZ=out[2];p.velocityChanged=true;p.fallDistance=0;}}
    @Override public boolean doesSneakBypassUse(World w,int x,int y,int z,EntityPlayer p){return id==NativeCore.WRENCH||id==NativeCore.CURSOR||id==NativeCore.SQUEEGEE||id==NativeCore.DEV_NULL;}
    @SideOnly(Side.CLIENT) @Override public void registerIcons(IIconRegister r){String n=NativeCore.itemName(id);String fallback=null;switch(id){case NativeCore.SLIMALYZER:fallback="slimeball";break;case NativeCore.PEDOMETER:fallback="clock";break;case 8:fallback="stick";break;case 9:case 10:fallback="iron_ingot";break;case 11:fallback="string";break;case 12:case 13:case 14:fallback="paper";break;case 15:fallback="paper";break;case 16:fallback="stick";break;case NativeCore.TASTY_CLAY:fallback="clay_ball";break;case NativeCore.PAINTBRUSH:n="paintbrush_handle";paintIcon=r.registerIcon(LegacyMod.ID+":paintbrush_paint");break;}itemIcon=r.registerIcon(fallback==null?LegacyMod.ID+":"+n:"minecraft:"+fallback);}
    @SideOnly(Side.CLIENT) @Override public boolean requiresMultipleRenderPasses(){return id==NativeCore.PAINTBRUSH;}
    @SideOnly(Side.CLIENT) @Override public int getRenderPasses(int meta){return id==NativeCore.PAINTBRUSH?2:1;}
    @SideOnly(Side.CLIENT) @Override public IIcon getIcon(ItemStack s,int pass){return id==NativeCore.PAINTBRUSH&&pass==1?paintIcon:itemIcon;}
    @SideOnly(Side.CLIENT) @Override public int getColorFromItemStack(ItemStack s,int pass){return id==NativeCore.PAINTBRUSH&&pass==1?color(s):0xffffff;}

}
