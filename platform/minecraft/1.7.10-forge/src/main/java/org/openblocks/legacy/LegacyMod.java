/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.legacy;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import org.openblocks.nativecore.NativeCore;
import org.openblocks.nativecore.ElevatorSettings;
import java.util.*;
@Mod(modid=LegacyMod.ID,name="OpenBlocks Native",version="0.6.2-alpha",acceptedMinecraftVersions="[1.7.10]")
public final class LegacyMod {
    public static final String ID="openblocks_native";
    @SidedProxy(clientSide="org.openblocks.legacy.LegacyClient",serverSide="org.openblocks.legacy.LegacyProxy") public static LegacyProxy proxy;
    static Block[] blocks;
    static Item[] items;
    static final CreativeTabs TAB=new CreativeTabs(ID){public Item getTabIconItem(){return Item.getItemFromBlock(blocks[1]);}};
    static ElevatorSettings elevatorSettings;
    static boolean available(World w,int x,int y,int z){return y>=0&&y<256&&w.blockExists(x,y,z);}
    static int id(Block b){for(int i=1;i<blocks.length;i++)if(blocks[i]==b)return i;return 0;}
    static int id(ItemStack s){if(s==null)return 0;for(int i=1;i<items.length;i++)if(items[i]==s.getItem())return i;return 0;}
    static boolean rotating(int id){return id>=NativeCore.ROTATING_FIRST&&id<=NativeCore.ROTATING_LAST;}
    static boolean elevator(int id){return id>=1&&id<=16||rotating(id);}
    static void message(EntityPlayer p,String text){p.addChatMessage(new ChatComponentText(text));}
    static void give(EntityPlayer p,ItemStack s){if(!p.inventory.addItemStackToInventory(s)&&s.stackSize>0)p.dropPlayerItemWithRandomChoice(s,false);}
    @Mod.EventHandler public void preInit(FMLPreInitializationEvent e){
        elevatorSettings=ElevatorSettings.load(e.getModConfigurationDirectory());
        ElevatorPacket.init();
        blocks=new Block[NativeCore.registryCount()+1];items=new Item[NativeCore.itemCount()+1];
        for(int i=1;i<blocks.length;i++){
            String name=NativeCore.registryName(i);Block b=i<=16?new LegacyElevator(i):rotating(i)?new LegacyRotatingElevator(i):LegacyBlock.create(i);
            b.setBlockName(ID+"."+name).setCreativeTab(TAB);blocks[i]=b;
            if(elevator(i))GameRegistry.registerBlock(b,LegacyElevator.LiftItem.class,name);
            else GameRegistry.registerBlock(b,LegacyBlock.LegacyBlockItem.class,name);
        }
        for(int i=1;i<items.length;i++){
            Item item=new LegacyItem(i).setUnlocalizedName(ID+"."+NativeCore.itemName(i)).setCreativeTab(TAB);
            items[i]=item;GameRegistry.registerItem(item,NativeCore.itemName(i));
        }
        GameRegistry.registerTileEntity(LegacyTile.class,ID+":state");
        MinecraftForge.EVENT_BUS.register(this);FMLCommonHandler.instance().bus().register(this);
        proxy.init();
    }
    @Mod.EventHandler public void init(FMLInitializationEvent e){LegacyRecipes.register();}
    @SubscribeEvent public void playerTick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof EntityPlayerMP)||e.player.worldObj.isRemote)return;
        EntityPlayerMP p=(EntityPlayerMP)e.player;LegacyItem.tick(p);
        ElevatorPacket[] requests=ElevatorPacket.take(p);
        if(requests==null||p.isDead||p.ridingEntity!=null)return;
        for(ElevatorPacket req:requests){
            if(req==null||req.dimension!=p.dimension||!available(p.worldObj,req.x,req.y,req.z))continue;
            if(MathHelper.floor_double(p.posX)!=req.x||MathHelper.floor_double(p.posZ)!=req.z)continue;
            double above=p.boundingBox.minY-(req.y+1.0);
            if(above<-.25||above>1.5||!elevator(id(p.worldObj.getBlock(req.x,req.y,req.z))))continue;
            NativeCore.elevatorTick(new ElevatorHost(p),0,req.direction,true,req.x,req.y,req.z,elevatorSettings.range,elevatorSettings.maxBlocks,elevatorSettings.ignoreAll);
        }
    }
    static class ElevatorHost implements NativeCore.ElevatorHost {
        final EntityPlayerMP p;final World w;
        ElevatorHost(EntityPlayerMP p){this.p=p;w=p.worldObj;}
        public int blockAt(int x,int y,int z){if(!available(w,x,y,z))return -1;if(w.isAirBlock(x,y,z))return 0;int id=id(w.getBlock(x,y,z));return id==0?NativeCore.ELEVATOR_OTHER:id;}
        public int obstacle(int x,int y,int z){Block b=w.getBlock(x,y,z);return elevatorSettings.obstacle(String.valueOf(Block.blockRegistry.getNameForObject(b)),b.isNormalCube());}
        public int canLand(int x,int y,int z){
            int height=Math.max(1,MathHelper.ceiling_double_int(Math.abs(p.boundingBox.maxY-p.boundingBox.minY)));
            for(int dy=1;dy<=height;dy++){int yy=y+dy;if(!available(w,x,yy,z))return -1;if(w.isAirBlock(x,yy,z))continue;
                if(!elevatorSettings.irregular)return 0;
                AxisAlignedBB a=w.getBlock(x,yy,z).getCollisionBoundingBoxFromPool(w,x,yy,z);
                if(a!=null&&a.getAverageEdgeLength()>=0.7)return 0;
            }return 1;
        }
        public int movePlayer(int x,int y,int z){
            if(canLand(x,y,z)!=1)return 0;
            int cost=NativeCore.elevatorXpCost(p.posY,y,elevatorSettings.xpRatio,p.capabilities.isCreativeMode);
            if(cost<0||cost>0&&!spendXP(p,cost))return 0;
            int arrival=NativeCore.elevatorArrivalYaw(blockAt(x,y,z),w.getBlockMetadata(x,y,z)&3);
            float yaw=arrival==NativeCore.ELEVATOR_KEEP_YAW?p.rotationYaw:arrival;
            p.rotationYaw=yaw;
            p.setPositionAndUpdate(elevatorSettings.center?x+.5:p.posX,y+1.1,elevatorSettings.center?z+.5:p.posZ);
            w.playSoundAtEntity(p,"openblocks_native:elevator.activate",1,1);
            return 1;
        }
    }
    static long levelXP(int level){long l=level;return l<16?17*l:l<31?(3*l*l-59*l+720)/2:(7*l*l-303*l+4440)/2;}
    static boolean spendXP(EntityPlayerMP p,int cost){
        long total=levelXP(p.experienceLevel)+(int)(p.experience*p.xpBarCap());
        if(total<cost||total>Integer.MAX_VALUE)return false;
        int remaining=(int)total-cost,low=0,high=65536;
        while(low+1<high){int middle=(low+high)/2;if(levelXP(middle)<=remaining)low=middle;else high=middle;}
        p.experienceTotal=remaining;p.experienceLevel=low;p.experience=(float)(remaining-levelXP(low))/p.xpBarCap();return true;
    }
    @SubscribeEvent public void death(LivingDropsEvent e){
        if(e.isCanceled()||!(e.entityLiving instanceof EntityPlayerMP)||e.drops.isEmpty())return;
        EntityPlayerMP p=(EntityPlayerMP)e.entityLiving;World w=p.worldObj;int[] site=new int[3];
        int found=NativeCore.graveFind((op,x,y,z,dx,dy,dz,f)->{if(!available(w,x,y,z)||y<1||!w.isAirBlock(x,y,z)||!World.doesBlockHaveSolidTopSurface(w,x,y-1,z))return 0;site[0]=x;site[1]=y;site[2]=z;return 1;},MathHelper.floor_double(p.posX),MathHelper.floor_double(p.posY),MathHelper.floor_double(p.posZ),10);
        if(found!=1||!w.setBlock(site[0],site[1],site[2],blocks[NativeCore.GRAVE],0,3))return;
        LegacyTile t=LegacyTile.at(w,site[0],site[1],site[2]);if(t==null){w.setBlockToAir(site[0],site[1],site[2]);return;}
        t.owner=p.getUniqueID().toString();for(EntityItem d:e.drops)if(d.getEntityItem()!=null&&d.getEntityItem().stackSize>0)t.grave.add(d.getEntityItem().copy());t.markDirty();e.drops.clear();message(p,"Grave: "+Arrays.toString(site));
    }
    @SubscribeEvent public void pickup(EntityItemPickupEvent e){
        if(e.entityPlayer.worldObj.isRemote)return;ItemStack s=e.item.getEntityItem();if(s==null||s.stackSize<=0)return;
        boolean match=false;for(ItemStack box:e.entityPlayer.inventory.mainInventory){if(id(box)!=NativeCore.DEV_NULL)continue;ItemStack filter=LegacyItem.contained(box);if(filter==null||!filter.isItemEqual(s)||!ItemStack.areItemStackTagsEqual(filter,s))continue;match=true;int n=NativeCore.devNullAccept(filter.stackSize,filter.getMaxStackSize(),s.stackSize);if(n>0){filter.stackSize+=n;s.stackSize-=n;LegacyItem.store(box,filter);}if(s.stackSize==0)break;}
        if(match){s.stackSize=0;e.item.setDead();e.setCanceled(true);e.entityPlayer.inventory.markDirty();}
    }
}
