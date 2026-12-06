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
    private static final class Session {
        final double[] state=new double[NativeCore.ITEM_STATE_VALUES],out=new double[NativeCore.ITEM_OUTPUT_VALUES];
        World world;ItemStack stack;
        void bind(EntityPlayer p){world=p.worldObj;stack=p.getHeldItem();}
    }
    private static final Map<EntityPlayer,Map<Integer,Session>> sessions=new WeakHashMap<EntityPlayer,Map<Integer,Session>>();
    private static int flags(EntityPlayer p,Session s){
        return (!p.isDead?NativeCore.F_ALIVE:0)|(p.worldObj==s.world?NativeCore.F_SAME_WORLD:0)|NativeCore.F_SAME_HAND|
            (s.stack==p.getHeldItem()?NativeCore.F_SAME_STACK:0)|(p.isSneaking()?NativeCore.F_SNEAK:0)|
            (p.capabilities.isFlying?NativeCore.F_FLYING:0)|(p.onGround?NativeCore.F_GROUND:0)|
            (p.isInWater()?NativeCore.F_WATER:0)|(p.handleLavaMovement()?NativeCore.F_LAVA:0)|
            (p.isPlayerSleeping()?NativeCore.F_SLEEP:0)|(p.ridingEntity!=null?NativeCore.F_PASSENGER:0)|(p.capabilities.isCreativeMode?NativeCore.F_CREATIVE:0);
    }
    private static double[] input(EntityPlayer p){Vec3 look=p.getLookVec();return new double[]{p.posX,p.posY,p.posZ,p.worldObj.getTotalWorldTime(),p.motionX,p.motionY,p.motionZ,look.xCoord,look.zCoord};}
    private boolean nativeUse(ItemStack stack,World w,EntityPlayer p){
        Map<Integer,Session> active=sessions.get(p);Session s=active==null?null:active.get(id);if(s==null)s=new Session();
        int action=NativeCore.itemEvent(id,NativeCore.EVENT_USE,flags(p,s),s.state,input(p),s.out);
        switch(action){
        case NativeCore.ACT_BIND:case NativeCore.ACT_START:
            s.bind(p);if(active==null){active=new HashMap<Integer,Session>();sessions.put(p,active);}active.put(id,s);LegacyMod.message(p,action==NativeCore.ACT_BIND?"Glider deployed":"Pedometer started");return true;
        case NativeCore.ACT_FOLD:case NativeCore.ACT_RESET:
            if(active!=null)active.remove(id);LegacyMod.message(p,action==NativeCore.ACT_FOLD?"Glider folded":"Pedometer reset");return true;
        case NativeCore.ACT_REPORT:LegacyMod.message(p,String.format(Locale.ROOT,"Distance %.2f m | Direct %.2f m | Avg %.2f m/s | Time %.1f s",s.out[0],s.out[1],s.out[4]*20,s.out[3]/20));return true;
        case NativeCore.ACT_SLIME_QUERY:LegacyMod.message(p,w.getChunkFromBlockCoords(MathHelper.floor_double(p.posX),MathHelper.floor_double(p.posZ)).getRandomWithSeed(987234911L).nextInt(10)==0?"Slime chunk detected":"Not a slime chunk");return true;
        case NativeCore.ACT_SOAK:soak(stack,w,p,MathHelper.floor_double(p.posX),MathHelper.floor_double(p.posY),MathHelper.floor_double(p.posZ));return true;
        case NativeCore.ACT_FOOD:p.getFoodStats().addStats((int)s.out[0],(float)s.out[1]);stack.stackSize-=(int)s.out[2];return true;
        case NativeCore.ACT_IDLE:return true;
        default:return false;
        }
    }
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
        if(nativeUse(s,w,p))return s;
        switch(id){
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
    static void soak(ItemStack s,World w,EntityPlayer p,int x,int y,int z){
        LegacyActions h=new LegacyActions(w,x,y,z);int r=NativeCore.spongeStick((op,a,b,c,dx,dy,dz,f)->p.canPlayerEdit(a,b,c,1,s)?h.action(op,a,b,c,dx,dy,dz,f):-1,x,y,z,s.getMaxDamage()-s.getItemDamage());if(r<=0)return;
        double[] in=new double[NativeCore.ITEM_INPUT_VALUES],out=new double[NativeCore.ITEM_OUTPUT_VALUES];in[0]=r;
        if(NativeCore.itemEvent(NativeCore.SPONGE_STICK,NativeCore.EVENT_SOAK_RESULT,p.capabilities.isCreativeMode?NativeCore.F_CREATIVE:0,new double[NativeCore.ITEM_STATE_VALUES],in,out)!=NativeCore.ACT_SOAK_EFFECT)return;
        s.stackSize-=(int)out[1];if(out[2]>0)p.setFire((int)out[2]);if(out[0]>0)s.damageItem((int)out[0],p);
    }
    static void tick(EntityPlayer p){
        Map<Integer,Session> active=sessions.get(p);if(active==null)return;Iterator<Map.Entry<Integer,Session>> it=active.entrySet().iterator();
        while(it.hasNext()){Map.Entry<Integer,Session> entry=it.next();Session s=entry.getValue();int action=NativeCore.itemEvent(entry.getKey(),NativeCore.EVENT_TICK,flags(p,s),s.state,input(p),s.out);
            if(action==NativeCore.ACT_CLEAR||action<0){it.remove();continue;}
            if(action==NativeCore.ACT_VELOCITY){p.motionX=s.out[0];p.motionY=s.out[1];p.motionZ=s.out[2];p.velocityChanged=true;p.fallDistance=0;}
        }
        if(active.isEmpty())sessions.remove(p);
    }
    @Override public boolean doesSneakBypassUse(World w,int x,int y,int z,EntityPlayer p){return id==NativeCore.WRENCH||id==NativeCore.CURSOR||id==NativeCore.SQUEEGEE||id==NativeCore.DEV_NULL;}
    @SideOnly(Side.CLIENT) @Override public void registerIcons(IIconRegister r){String n=NativeCore.itemName(id);String fallback=null;switch(id){case NativeCore.SLIMALYZER:fallback="slimeball";break;case NativeCore.PEDOMETER:fallback="clock";break;case 8:fallback="stick";break;case 9:case 10:fallback="iron_ingot";break;case 11:fallback="string";break;case 12:case 13:case 14:fallback="paper";break;case 15:fallback="paper";break;case 16:fallback="stick";break;case NativeCore.TASTY_CLAY:fallback="clay_ball";break;case NativeCore.PAINTBRUSH:n="paintbrush_handle";paintIcon=r.registerIcon(LegacyMod.ID+":paintbrush_paint");break;}itemIcon=r.registerIcon(fallback==null?LegacyMod.ID+":"+n:"minecraft:"+fallback);}
    @SideOnly(Side.CLIENT) @Override public boolean requiresMultipleRenderPasses(){return id==NativeCore.PAINTBRUSH;}
    @SideOnly(Side.CLIENT) @Override public int getRenderPasses(int meta){return id==NativeCore.PAINTBRUSH?2:1;}
    @SideOnly(Side.CLIENT) @Override public IIcon getIcon(ItemStack s,int pass){return id==NativeCore.PAINTBRUSH&&pass==1?paintIcon:itemIcon;}
    @SideOnly(Side.CLIENT) @Override public int getColorFromItemStack(ItemStack s,int pass){return id==NativeCore.PAINTBRUSH&&pass==1?color(s):0xffffff;}

}
