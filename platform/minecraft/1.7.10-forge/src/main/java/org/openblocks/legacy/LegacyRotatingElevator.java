/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.legacy;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import org.openblocks.nativecore.NativeCore;

/** Color is the stable registry variant; metadata is the arrival yaw quadrant. */
public final class LegacyRotatingElevator extends LegacyElevator {
    @SideOnly(Side.CLIENT) private IIcon[] tops;
    LegacyRotatingElevator(int id){super(id);}
    @Override @SideOnly(Side.CLIENT) public void registerBlockIcons(IIconRegister r){
        super.registerBlockIcons(r); tops=new IIcon[4];
        for(int i=0;i<4;i++)tops[i]=r.registerIcon(LegacyMod.ID+":elevator_rot_"+i);
    }
    @Override @SideOnly(Side.CLIENT) public IIcon getIcon(int side,int meta){return side==1?tops[meta&3]:blockIcon;}
    @Override public void onBlockPlacedBy(World w,int x,int y,int z,EntityLivingBase p,ItemStack stack){
        if(!w.isRemote){int q=MathHelper.floor_double(p.rotationYaw*4.0/360.0+0.5)&3;
            w.setBlockMetadataWithNotify(x,y,z,NativeCore.elevatorPlacement(q),3);}
    }
    @Override int recolorMeta(World w,int x,int y,int z){return w.getBlockMetadata(x,y,z)&3;}
    @Override public boolean rotateBlock(World w,int x,int y,int z,ForgeDirection axis){
        int q=w.getBlockMetadata(x,y,z)&3;int next=NativeCore.elevatorTurn(q,axis.ordinal());
        return next>=0&&next!=q&&(w.isRemote||w.setBlockMetadataWithNotify(x,y,z,next,3));
    }
    @Override public ForgeDirection[] getValidRotations(World w,int x,int y,int z){return ForgeDirection.VALID_DIRECTIONS;}
}
