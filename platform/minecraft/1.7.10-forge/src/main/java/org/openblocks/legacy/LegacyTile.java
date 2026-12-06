/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.legacy;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.nbt.*;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import org.openblocks.nativecore.NativeCore;
import java.util.*;
public final class LegacyTile extends TileEntity {
    int fluid,amount,color=0xffffff,paintAmount; int targetPower,targetTicks,lastArrow=-1;
    int[] faces={-1,-1,-1,-1,-1,-1}, mixer={0,0,0,0,0xff0000,0,0};
    String owner=""; final List<ItemStack> grave=new ArrayList<ItemStack>();
    static LegacyTile at(World w,int x,int y,int z){TileEntity t=w.getTileEntity(x,y,z);return t instanceof LegacyTile?(LegacyTile)t:null;}
    int quote(int op,int f,int n,int q){return NativeCore.tankQuote(fluid,amount,op,f,n,q);}
    int change(int op,int f,int n,int q){int v=quote(op,f,n,q);if(v<=0)return 0;if(op==1){fluid=f;amount+=v;}else{amount-=v;if(amount==0)fluid=0;}changed();return v;}
    int transfer(LegacyTile to,int limit){if(to==null||to==this||fluid==0)return 0;int f=fluid,n=to.quote(1,f,quote(2,f,limit,1),1);if(n<=0)return 0;change(2,f,n,n);to.change(1,f,n,n);return n;}
    boolean paint(int face,int rgb){int[] a=faces.clone();if(NativeCore.canvasPaint(a,face,rgb)!=1)return false;faces=a;changed();return true;}
    int mix(int op,int arg){int r=NativeCore.mixer(mixer,op,arg);if(r==1)changed();return r;}
    void changed(){markDirty();if(worldObj!=null)worldObj.markBlockForUpdate(xCoord,yCoord,zCoord);}
    @Override public void updateEntity(){if(worldObj==null||worldObj.isRemote)return;int id=LegacyMod.id(getBlockType());if(id==NativeCore.PAINT_MIXER&&mixer[5]>0)mix(3,1);if(id==NativeCore.TARGET&&targetTicks>0&&--targetTicks==0){targetPower=0;changed();worldObj.notifyBlocksOfNeighborChange(xCoord,yCoord,zCoord,getBlockType());}}
    @Override public void writeToNBT(NBTTagCompound n){super.writeToNBT(n);n.setInteger("ob_fluid",fluid);n.setInteger("ob_amount",amount);n.setInteger("color",color);n.setInteger("paintAmount",paintAmount);n.setIntArray("faces",faces);n.setIntArray("mixer",mixer);n.setInteger("targetPower",targetPower);n.setInteger("targetTicks",targetTicks);n.setString("owner",owner);NBTTagList list=new NBTTagList();for(ItemStack s:grave)if(s!=null&&s.stackSize>0)list.appendTag(s.writeToNBT(new NBTTagCompound()));n.setTag("grave",list);}
    @Override public void readFromNBT(NBTTagCompound n){super.readFromNBT(n);fluid=amount=0;int f=n.getInteger("ob_fluid"),a=n.getInteger("ob_amount");if(f>=1&&f<=3&&a>0&&NativeCore.tankQuote(0,0,1,f,a,a)==a){fluid=f;amount=a;}color=n.hasKey("color")?n.getInteger("color")&0xffffff:0xffffff;paintAmount=Math.max(0,Math.min(30,n.getInteger("paintAmount")));int[] face=n.getIntArray("faces");if(face.length==6){for(int i=0;i<6;i++)if(face[i]<-1||face[i]>0xffffff)face[i]=-1;faces=face;}int[] m=n.getIntArray("mixer");if(m.length==7){for(int i=0;i<4;i++)m[i]=Math.max(0,Math.min(510,m[i]));m[4]&=0xffffff;m[5]=Math.max(0,Math.min(300,m[5]));m[6]=m[5]==0&&m[6]==1?1:0;mixer=m;}targetPower=Math.max(0,Math.min(15,n.getInteger("targetPower")));targetTicks=Math.max(0,Math.min(10,n.getInteger("targetTicks")));owner=n.getString("owner");grave.clear();NBTTagList list=n.getTagList("grave",10);for(int i=0;i<list.tagCount();i++){ItemStack s=ItemStack.loadItemStackFromNBT(list.getCompoundTagAt(i));if(s!=null&&s.stackSize>0)grave.add(s);}}
    @Override public Packet getDescriptionPacket(){NBTTagCompound n=new NBTTagCompound();writeToNBT(n);n.removeTag("grave");n.removeTag("owner");return new S35PacketUpdateTileEntity(xCoord,yCoord,zCoord,1,n);}
    @Override public void onDataPacket(NetworkManager manager,S35PacketUpdateTileEntity packet){readFromNBT(packet.func_148857_g());worldObj.markBlockRangeForRenderUpdate(xCoord,yCoord,zCoord,xCoord,yCoord,zCoord);}
}
