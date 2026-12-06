/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.legacy;
import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.client.registry.RenderingRegistry;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.init.Blocks;
import org.openblocks.nativecore.NativeCore;
public final class LegacyClient extends LegacyProxy implements ISimpleBlockRenderingHandler {
    private int liftKeys;
    private net.minecraft.client.entity.EntityClientPlayerMP lastPlayer;
    @Override public void init(){cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(this);LegacyBlock.LegacyRenderID.value=RenderingRegistry.getNextAvailableRenderId();RenderingRegistry.registerBlockHandler(this);}
    @cpw.mods.fml.common.eventhandler.SubscribeEvent public void clientTick(cpw.mods.fml.common.gameevent.TickEvent.ClientTickEvent event){
        if(event.phase!=cpw.mods.fml.common.gameevent.TickEvent.Phase.START)return;
        net.minecraft.client.Minecraft mc=net.minecraft.client.Minecraft.getMinecraft();
        if(mc.thePlayer!=lastPlayer){lastPlayer=mc.thePlayer;liftKeys=0;}
        if(mc.thePlayer==null||mc.currentScreen!=null){liftKeys=0;return;}
        int keys=(mc.gameSettings.keyBindJump.getIsKeyPressed()?1:0)|(mc.gameSettings.keyBindSneak.getIsKeyPressed()?2:0);
        int edges=keys&~liftKeys;liftKeys=keys;
        if(edges==0)return;
        net.minecraft.entity.player.EntityPlayer p=mc.thePlayer;
        int x=net.minecraft.util.MathHelper.floor_double(p.posX),y=net.minecraft.util.MathHelper.floor_double(p.boundingBox.minY)-1,z=net.minecraft.util.MathHelper.floor_double(p.posZ);
        if(!LegacyMod.elevator(LegacyMod.id(p.worldObj.getBlock(x,y,z))))return;
        if((edges&1)!=0)ElevatorPacket.send(1,p.dimension,x,y,z);
        if((edges&2)!=0)ElevatorPacket.send(2,p.dimension,x,y,z);
    }
    @Override public int getRenderId(){return LegacyBlock.LegacyRenderID.value;}
    @Override public boolean shouldRender3DInInventory(int id){return false;}
    @Override public void renderInventoryBlock(Block b,int meta,int model,RenderBlocks r){}
    @Override public boolean renderWorldBlock(IBlockAccess w,int x,int y,int z,Block b,int model,RenderBlocks r){
        TileEntity te=w.getTileEntity(x,y,z);int[] colors=te instanceof LegacyTile?((LegacyTile)te).faces:null;
        r.setRenderBoundsFromBlock(b);Tessellator t=Tessellator.instance;
        if(LegacyMod.id(b)==NativeCore.TANK){
            // Transparent vanilla glass enclosure; contents rendered as an inset cuboid.
            if(te instanceof LegacyTile){LegacyTile tank=(LegacyTile)te;if(tank.amount>0){
                IIcon fluid=(tank.fluid==2?Blocks.lava:Blocks.water).getIcon(1,0);
                double fill=.0625+.875*tank.amount/16000.0;r.setRenderBounds(.0625,.0625,.0625,.9375,fill,.9375);
                t.setBrightness(b.getMixedBrightnessForBlock(w,x,y,z));t.setColorOpaque_I(tank.fluid==3?0x76dd21:0xffffff);
                r.renderFaceYNeg(b,x,y,z,fluid);r.renderFaceYPos(b,x,y,z,fluid);r.renderFaceXNeg(b,x,y,z,fluid);r.renderFaceXPos(b,x,y,z,fluid);r.renderFaceZNeg(b,x,y,z,fluid);r.renderFaceZPos(b,x,y,z,fluid);
            }}
            r.setRenderBounds(0,0,0,1,1,1);return r.renderStandardBlock(b,x,y,z);
        }
        final int[] dx={0,0,0,0,-1,1},dy={-1,1,0,0,0,0},dz={0,0,-1,1,0,0};final float[] light={.5f,1f,.8f,.8f,.6f,.6f};boolean rendered=false;
        for(int i=0;i<6;i++){if(!r.renderAllFaces&&!b.shouldSideBeRendered(w,x+dx[i],y+dy[i],z+dz[i],i))continue;int c=colors==null||colors[i]<0?0xffffff:colors[i];float k=light[i];t.setColorOpaque_F(((c>>16)&255)/255f*k,((c>>8)&255)/255f*k,(c&255)/255f*k);t.setBrightness(b.getMixedBrightnessForBlock(w,x+dx[i],y+dy[i],z+dz[i]));IIcon icon=b.getIcon(w,x,y,z,i);switch(i){case 0:r.renderFaceYNeg(b,x,y,z,icon);break;case 1:r.renderFaceYPos(b,x,y,z,icon);break;case 2:r.renderFaceZNeg(b,x,y,z,icon);break;case 3:r.renderFaceZPos(b,x,y,z,icon);break;case 4:r.renderFaceXNeg(b,x,y,z,icon);break;case 5:r.renderFaceXPos(b,x,y,z,icon);break;}rendered=true;}return rendered;
    }
}
