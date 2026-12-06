/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.legacy;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.oredict.OreDictionary;
import org.openblocks.nativecore.NativeCore;
import java.util.TreeSet;

/** Plain full cube. Stable variant registry names retained for existing native worlds. */
public class LegacyElevator extends Block {
    final int nativeId;
    private static final String[] DYES={"White","Orange","Magenta","LightBlue","Yellow","Lime","Pink","Gray","LightGray","Cyan","Purple","Blue","Brown","Green","Red","Black"};
    LegacyElevator(int id){super(Material.rock);nativeId=id;setHardness(1.0F);}
    @Override @SideOnly(Side.CLIENT) public void registerBlockIcons(IIconRegister r){blockIcon=r.registerIcon(LegacyMod.ID+":elevator");}
    @Override public int colorMultiplier(IBlockAccess w,int x,int y,int z){return NativeCore.elevatorRgb(nativeId);}
    @Override @SideOnly(Side.CLIENT) public int getRenderColor(int meta){return NativeCore.elevatorRgb(nativeId);}
    @Override public int damageDropped(int meta){return 0;}
    int colorId(){return LegacyMod.rotating(nativeId)?nativeId-NativeCore.ROTATING_FIRST+1:nativeId;}
    int variant(int color){return LegacyMod.rotating(nativeId)?NativeCore.ROTATING_FIRST+color-1:color;}
    int recolorMeta(World w,int x,int y,int z){return 0;}
    @Override public boolean recolourBlock(World w,int x,int y,int z,ForgeDirection side,int colour){
        if(colour<0||colour>=16||colour+1==colorId())return false;
        return w.isRemote||w.setBlock(x,y,z,LegacyMod.blocks[variant(colour+1)],recolorMeta(w,x,y,z),3);
    }
    @Override public boolean onBlockActivated(World w,int x,int y,int z,EntityPlayer p,int side,float hx,float hy,float hz){
        ItemStack stack=p.getHeldItem();if(stack==null)return false;
        TreeSet<Integer> colors=new TreeSet<Integer>();
        for(int ore:OreDictionary.getOreIDs(stack))for(int i=0;i<16;i++)if(OreDictionary.getOreName(ore).equals("dye"+DYES[i]))colors.add(i+1);
        if(colors.isEmpty())return false;
        if(!w.isRemote){Integer[] choices=colors.toArray(new Integer[colors.size()]);int selected=choices[w.rand.nextInt(choices.length)];if(selected!=colorId())w.setBlock(x,y,z,LegacyMod.blocks[variant(selected)],recolorMeta(w,x,y,z),3);}
        return true; // Original does not consume the dye.
    }
    public static final class LiftItem extends ItemBlock {
        private final Block lift;
        public LiftItem(Block b){super(b);lift=b;}
        @Override @SideOnly(Side.CLIENT) public int getColorFromItemStack(ItemStack stack,int pass){return lift.getRenderColor(0);}
    }
}
