/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.legacy;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraftforge.common.util.ForgeDirection;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import org.openblocks.nativecore.NativeCore;
import java.util.*;
public class LegacyBlock extends Block {
    final int id;private IIcon front,back,active;
    LegacyBlock(int id){super(id==NativeCore.CANVAS_GLASS||id==NativeCore.TANK?Material.glass:Material.rock);this.id=id;setHardness(.8f);setResistance(2);setStepSound(soundTypeStone);if(!isOpaqueCube())setLightOpacity(0);}
    static Block create(int id){if(id==NativeCore.BIG_BUTTON||id==NativeCore.BIG_BUTTON_WOOD)return new BigButton(id==NativeCore.BIG_BUTTON_WOOD);if(id==NativeCore.LADDER)return new Hatch();if(id==NativeCore.ROPE_LADDER)return new Rope();return new LegacyBlock(id);}
    boolean machine(){return NativeCore.machinePeriod(id)>0||id==NativeCore.BLOCK_BREAKER||id==NativeCore.BLOCK_PLACER||id==NativeCore.ITEM_DROPPER;}
    boolean directional(){return id==NativeCore.FAN||id==NativeCore.BLOCK_BREAKER||id==NativeCore.BLOCK_PLACER||id==NativeCore.ITEM_DROPPER;}
    boolean canvas(){return id==NativeCore.CANVAS||id==NativeCore.CANVAS_GLASS;}
    @Override public boolean hasTileEntity(int meta){return id==NativeCore.TANK||id==NativeCore.GRAVE||id==NativeCore.TARGET||id>=NativeCore.CANVAS&&id<=NativeCore.PAINT_MIXER;}
    @Override public TileEntity createTileEntity(World w,int meta){return new LegacyTile();}
    @Override public boolean isOpaqueCube(){return !(id==NativeCore.TANK||id==NativeCore.PATH||id==NativeCore.CANVAS_GLASS||id==NativeCore.PAINT_CAN||id==NativeCore.GRAVE||id==NativeCore.FAN||id==NativeCore.BEAR_TRAP||id==NativeCore.SPRINKLER||id==NativeCore.XP_DRAIN||id==NativeCore.XP_SHOWER||id==NativeCore.VACUUM_HOPPER||id==NativeCore.SCAFFOLDING||id==NativeCore.TARGET);}
    @Override public boolean renderAsNormalBlock(){return isOpaqueCube();}
    @Override public int getRenderBlockPass(){return id==NativeCore.CANVAS_GLASS||id==NativeCore.TANK?1:0;}
    @Override public int getRenderType(){return canvas()||id==NativeCore.TANK?LegacyRenderID.value:0;}
    static class LegacyRenderID {static int value=0;}
    private void bounds(int meta){setBlockBounds(0,0,0,1,1,1);switch(id){case NativeCore.PATH:setBlockBounds(0,0,0,1,.1f,1);break;case NativeCore.XP_DRAIN:setBlockBounds(0,0,0,1,.0625f,1);break;case NativeCore.BEAR_TRAP:setBlockBounds(.125f,0,.125f,.875f,.1875f,.875f);break;case NativeCore.FAN:case NativeCore.SPRINKLER:setBlockBounds(.125f,0,.125f,.875f,.9375f,.875f);break;case NativeCore.XP_SHOWER:setBlockBounds(.25f,.4f,.25f,.75f,1,.75f);break;case NativeCore.VACUUM_HOPPER:setBlockBounds(.25f,.25f,.25f,.75f,.75f,.75f);break;case NativeCore.PAINT_CAN:setBlockBounds(.25f,0,.25f,.75f,.6875f,.75f);break;case NativeCore.GRAVE:setBlockBounds(.15f,0,.3f,.85f,.9f,.7f);break;case NativeCore.TARGET:if((meta&8)==0)setBlockBounds(0,0,0,1,.1f,1);else if((meta&3)%2==0)setBlockBounds(0,0,.45f,1,1,.55f);else setBlockBounds(.45f,0,0,.55f,1,1);break;}}
    @Override public void setBlockBoundsBasedOnState(IBlockAccess w,int x,int y,int z){bounds(w.getBlockMetadata(x,y,z));}
    @Override public void setBlockBoundsForItemRender(){bounds(id==NativeCore.TARGET?8:0);}
    @Override public AxisAlignedBB getCollisionBoundingBoxFromPool(World w,int x,int y,int z){if(id==NativeCore.PATH)return null;bounds(w.getBlockMetadata(x,y,z));return super.getCollisionBoundingBoxFromPool(w,x,y,z);}
    @Override public void onBlockPlacedBy(World w,int x,int y,int z,EntityLivingBase p,ItemStack s){if(w.isRemote)return;if(LegacyMod.rotating(id)||id==NativeCore.TARGET)w.setBlockMetadataWithNotify(x,y,z,(w.getBlockMetadata(x,y,z)&8)|(MathHelper.floor_double(p.rotationYaw*4/360+.5)&3),3);if(directional()){int d=net.minecraft.block.BlockPistonBase.determineOrientation(w,x,y,z,p);w.setBlockMetadataWithNotify(x,y,z,(w.getBlockMetadata(x,y,z)&8)|d,3);}LegacyTile t=LegacyTile.at(w,x,y,z);if(t!=null&&s.hasTagCompound()){NBTTagCompound n=s.getTagCompound();if(id==NativeCore.TANK){int f=n.getInteger("ob_fluid"),a=n.getInteger("ob_amount");if(f>=1&&f<=3&&a>0)t.change(1,f,a,a);}if(id==NativeCore.PAINT_CAN){t.color=LegacyItem.color(s);t.paintAmount=LegacyItem.paintAmount(s,30);t.changed();}}}
    @Override public void onBlockAdded(World w,int x,int y,int z){if(w.isRemote)return;if(NativeCore.machinePeriod(id)>0)w.scheduleBlockUpdate(x,y,z,this,1);else if(machine()||id==NativeCore.TARGET)w.scheduleBlockUpdate(x,y,z,this,1);}
    @Override public void onNeighborBlockChange(World w,int x,int y,int z,Block neighbor){if(w.isRemote)return;if(id==NativeCore.PATH&&!World.doesBlockHaveSolidTopSurface(w,x,y-1,z)){w.func_147480_a(x,y,z,true);return;}if((machine()&&NativeCore.machinePeriod(id)==0)||id==NativeCore.TARGET)signal(w,x,y,z);}
    private void signal(World w,int x,int y,int z){int m=w.getBlockMetadata(x,y,z),s=w.getStrongestIndirectPower(x,y,z);boolean was=(m&8)!=0,now=s>0;if(was==now)return;w.setBlockMetadataWithNotify(x,y,z,(m&7)|(now?8:0),2);if(id!=NativeCore.TARGET)run(w,x,y,z,was?15:0,s);else {LegacyTile t=LegacyTile.at(w,x,y,z);if(t!=null&&!now){t.targetPower=0;t.targetTicks=0;t.changed();w.notifyBlocksOfNeighborChange(x,y,z,this);}}}
    @Override public void updateTick(World w,int x,int y,int z,Random r){if(w.isRemote)return;int period=NativeCore.machinePeriod(id);if(period>0){run(w,x,y,z,0,w.getStrongestIndirectPower(x,y,z));if(w.getBlock(x,y,z)==this)w.scheduleBlockUpdate(x,y,z,this,period);}else if(machine()||id==NativeCore.TARGET)signal(w,x,y,z);}
    private void run(World w,int x,int y,int z,int prev,int signal){ForgeDirection dir=ForgeDirection.getOrientation(w.getBlockMetadata(x,y,z)&7);if(dir==ForgeDirection.UNKNOWN)dir=ForgeDirection.NORTH;LegacyActions host=new LegacyActions(w,x,y,z);NativeCore.machineEvent(host,host,id,x,y,z,dir.offsetX,dir.offsetY,dir.offsetZ,prev,signal);}
    @Override public boolean canProvidePower(){return id==NativeCore.TARGET;}
    @Override public int isProvidingWeakPower(IBlockAccess w,int x,int y,int z,int side){TileEntity t=w.getTileEntity(x,y,z);return id==NativeCore.TARGET&&t instanceof LegacyTile?((LegacyTile)t).targetPower:0;}
    @Override public int isProvidingStrongPower(IBlockAccess w,int x,int y,int z,int side){return isProvidingWeakPower(w,x,y,z,side);}
    @Override public void onEntityCollidedWithBlock(World w,int x,int y,int z,Entity e){if(w.isRemote||id!=NativeCore.TARGET||!(e instanceof EntityArrow)||(w.getBlockMetadata(x,y,z)&8)==0)return;LegacyTile t=LegacyTile.at(w,x,y,z);if(t==null||t.lastArrow==e.getEntityId())return;t.lastArrow=e.getEntityId();int facing=w.getBlockMetadata(x,y,z)&3;t.targetPower=NativeCore.targetSignal(facing%2==0?e.posX-x-.5:0,e.posY-y-.55,facing%2==0?0:e.posZ-z-.5);t.targetTicks=10;t.changed();w.notifyBlocksOfNeighborChange(x,y,z,this);}
    @Override public boolean onBlockActivated(World w,int x,int y,int z,EntityPlayer p,int side,float hx,float hy,float hz){
        if(id!=NativeCore.TANK&&id!=NativeCore.GRAVE&&id!=NativeCore.PAINT_CAN&&id!=NativeCore.PAINT_MIXER)return false;
        if(w.isRemote)return true;LegacyTile t=LegacyTile.at(w,x,y,z);if(t==null)return false;ItemStack s=p.getHeldItem();
        if(id==NativeCore.GRAVE){if(!t.owner.isEmpty()&&!t.owner.equals(p.getUniqueID().toString())){LegacyMod.message(p,"This grave belongs to another player");return true;}Iterator<ItemStack> it=t.grave.iterator();while(it.hasNext()){ItemStack stack=it.next();p.inventory.addItemStackToInventory(stack);if(stack.stackSize<=0)it.remove();}t.markDirty();if(t.grave.isEmpty())w.setBlockToAir(x,y,z);return true;}
        if(id==NativeCore.TANK){if(s!=null){int f=s.getItem()==Items.water_bucket?1:s.getItem()==Items.lava_bucket?2:LegacyMod.id(s)==NativeCore.XP_BUCKET?3:0;if(f!=0&&t.change(1,f,1000,1000)==1000){exchange(p,s,new ItemStack(Items.bucket));return true;}if(s.getItem()==Items.bucket&&t.amount>=1000){f=t.fluid;if(t.change(2,f,1000,1000)==1000){exchange(p,s,new ItemStack(f==1?Items.water_bucket:f==2?Items.lava_bucket:LegacyMod.items[NativeCore.XP_BUCKET]));return true;}}}LegacyMod.message(p,"Tank: "+t.amount+" / 16000 mB (fluid "+t.fluid+")");return true;}
        if(id==NativeCore.PAINT_CAN){if(LegacyMod.id(s)==NativeCore.PAINTBRUSH){int n=LegacyItem.paintAmount(s,24),v=NativeCore.paintDip(t.paintAmount,n,LegacyItem.color(s)==t.color);if(v>0){LegacyItem.writePaint(s,t.color,n+v);t.paintAmount-=v;t.changed();}}LegacyMod.message(p,String.format("Paint #%06X: %d uses",t.color,t.paintAmount));return true;}
        if(s!=null&&s.getItem()==Items.paper&&p.isSneaking()&&s.getDisplayName().matches("#[0-9a-fA-F]{6}"))t.mix(1,Integer.parseInt(s.getDisplayName().substring(1),16));else if(s!=null&&s.getItem()==Items.dye){int d=s.getItemDamage();int channel=d==6?0:d==13?1:d==11?2:d==0?3:-1;if(p.isSneaking()&&d>=0&&d<16)t.mix(1,net.minecraft.item.ItemDye.field_150922_c[d]&0xffffff);else if(channel>=0&&t.mix(0,channel)==1&&!p.capabilities.isCreativeMode)s.stackSize--;}
        else if(s!=null&&(s.getItem()==Items.milk_bucket||LegacyMod.id(Block.getBlockFromItem(s.getItem()))==NativeCore.PAINT_CAN&&LegacyItem.paintAmount(s,30)==0)){if(t.mix(2,0)==1){if(s.getItem()==Items.milk_bucket)exchange(p,s,new ItemStack(Items.bucket));else if(!p.capabilities.isCreativeMode)s.stackSize--;}}
        else if(s==null&&t.mixer[6]==1){ItemStack can=new ItemStack(LegacyMod.blocks[NativeCore.PAINT_CAN]);LegacyItem.writePaint(can,t.mixer[4],30);if(t.mix(4,0)==1)LegacyMod.give(p,can);}
        LegacyMod.message(p,String.format("Mixer #%06X: %d ticks, ready=%d",t.mixer[4],t.mixer[5],t.mixer[6]));return true;
    }
    static void exchange(EntityPlayer p,ItemStack old,ItemStack next){if(p.capabilities.isCreativeMode)return;if(--old.stackSize<=0)p.inventory.setInventorySlotContents(p.inventory.currentItem,next);else LegacyMod.give(p,next);}
    @Override public ArrayList<ItemStack> getDrops(World w,int x,int y,int z,int meta,int fortune){ArrayList<ItemStack> list=super.getDrops(w,x,y,z,meta,fortune);LegacyTile t=LegacyTile.at(w,x,y,z);if(t!=null&&!list.isEmpty()){ItemStack s=list.get(0);if(id==NativeCore.TANK&&t.amount>0){NBTTagCompound n=LegacyItem.tag(s);n.setInteger("ob_fluid",t.fluid);n.setInteger("ob_amount",t.amount);}if(id==NativeCore.PAINT_CAN)LegacyItem.writePaint(s,t.color,t.paintAmount);}return list;}
    @Override public boolean removedByPlayer(World w,EntityPlayer p,int x,int y,int z,boolean willHarvest){LegacyTile t=LegacyTile.at(w,x,y,z);if(id==NativeCore.GRAVE&&t!=null&&!t.grave.isEmpty())return false;if(willHarvest&&(id==NativeCore.TANK||id==NativeCore.PAINT_CAN))return true;return super.removedByPlayer(w,p,x,y,z,willHarvest);}
    @Override public void harvestBlock(World w,EntityPlayer p,int x,int y,int z,int meta){super.harvestBlock(w,p,x,y,z,meta);if(id==NativeCore.TANK||id==NativeCore.PAINT_CAN)w.setBlockToAir(x,y,z);}
    @Override public void breakBlock(World w,int x,int y,int z,Block b,int meta){LegacyTile t=LegacyTile.at(w,x,y,z);if(!w.isRemote&&id==NativeCore.GRAVE&&t!=null){for(ItemStack s:t.grave)w.spawnEntityInWorld(new EntityItem(w,x+.5,y+.5,z+.5,s));t.grave.clear();}super.breakBlock(w,x,y,z,b,meta);w.removeTileEntity(x,y,z);}
    @SideOnly(Side.CLIENT) @Override public void registerBlockIcons(IIconRegister r){String name=NativeCore.registryName(id);switch(id){case NativeCore.BLOCK_BREAKER:blockIcon=r.registerIcon(LegacyMod.ID+":block_breaker_side");front=r.registerIcon(LegacyMod.ID+":block_breaker_inactive");back=r.registerIcon(LegacyMod.ID+":block_breaker_back");active=r.registerIcon(LegacyMod.ID+":block_breaker_active");return;case NativeCore.BLOCK_PLACER:blockIcon=r.registerIcon(LegacyMod.ID+":block_placer_side");front=r.registerIcon(LegacyMod.ID+":block_placer_front");back=r.registerIcon(LegacyMod.ID+":block_placer_back");return;case NativeCore.ITEM_DROPPER:front=r.registerIcon(LegacyMod.ID+":item_dropper_front");break;case NativeCore.FAN:name="fan_frame";break;case NativeCore.BEAR_TRAP:name="beartrap";break;case NativeCore.VACUUM_HOPPER:name="vacuum_hopper_body";break;case NativeCore.GRAVE:name="grave_front";break;case NativeCore.TANK:blockIcon=r.registerIcon("minecraft:glass");return;case NativeCore.PAINT_CAN:name="paint_can_side";front=r.registerIcon(LegacyMod.ID+":paint_can_top");break;case NativeCore.TARGET:blockIcon=r.registerIcon("minecraft:wool_colored_red");return;case NativeCore.XP_BOTTLER:blockIcon=r.registerIcon("minecraft:dispenser_front_horizontal");return;}blockIcon=r.registerIcon(LegacyMod.ID+":"+name);}
    @SideOnly(Side.CLIENT) @Override public IIcon getIcon(int side,int meta){if(id==NativeCore.PAINT_CAN&&side==1)return front;if(directional()&&front!=null){int d=meta&7;if(side==d)return (meta&8)!=0&&active!=null?active:front;if(back!=null&&side==(d^1))return back;}return blockIcon;}
    public static class LegacyBlockItem extends ItemBlock {public LegacyBlockItem(Block b){super(b);if(LegacyMod.id(b)==NativeCore.PAINT_CAN)setMaxStackSize(1);}}
    static class Hatch extends BlockTrapDoor {Hatch(){super(Material.wood);setHardness(3);setBlockTextureName("minecraft:trapdoor");}@Override public boolean isLadder(IBlockAccess w,int x,int y,int z,EntityLivingBase e){return (w.getBlockMetadata(x,y,z)&4)!=0;}}
    static class Rope extends BlockLadder {Rope(){super();setHardness(.4f);setBlockTextureName(LegacyMod.ID+":rope_ladder");}@Override public void onNeighborBlockChange(World w,int x,int y,int z,Block b){if(w.getBlock(x,y+1,z)==this)return;super.onNeighborBlockChange(w,x,y,z,b);}}
    static class BigButton extends BlockButton {
        final boolean wood;
        BigButton(boolean wood){super(wood);this.wood=wood;setHardness(.5f);setBlockTextureName(wood?"minecraft:planks_oak":"minecraft:stone");}
        @Override public int tickRate(World w){return wood?30:20;}
        @Override public void setBlockBoundsBasedOnState(IBlockAccess w,int x,int y,int z){int m=w.getBlockMetadata(x,y,z);float a=.0625f,b=.9375f,d=(m&8)==0?.125f:.0625f;switch(m&7){case 1:setBlockBounds(0,a,a,d,b,b);break;case 2:setBlockBounds(1-d,a,a,1,b,b);break;case 3:setBlockBounds(a,a,0,b,b,d);break;case 4:setBlockBounds(a,a,1-d,b,b,1);break;default:setBlockBounds(a,0,a,b,d,b);}}
        @Override public void setBlockBoundsForItemRender(){setBlockBounds(.0625f,.0625f,.4375f,.9375f,.9375f,.5625f);}
    }
}
