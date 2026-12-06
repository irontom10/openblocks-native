/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.platform;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.openblocks.nativecore.NativeCore;

final class PaintEntity extends BlockEntity {
    // Immutable snapshots for render worker access. All writes are server-thread only.
    private volatile int[] faces={-1,-1,-1,-1,-1,-1};
    private volatile int color=0xffffff;
    private int amount;
    private final int[] mixer={0,0,0,0,0xff0000,0,0};
    PaintEntity(BlockPos p,BlockState s){super(OpenBlocksMod.paintType.get(),p,s);}
    int face(int i){return faces[i];}
    int color(){return color;}
    int amount(){return amount;}
    boolean paint(int face,int rgb){
        int[] next=faces.clone();
        if(NativeCore.canvasPaint(next,face,rgb)!=1)return false;
        faces=next;changed();return true;
    }
    void setCan(int rgb,int n){color=rgb&0xffffff;amount=Math.max(0,Math.min(30,n));changed();}
    int mix(int action,int arg){int r=NativeCore.mixer(mixer,action,arg);if(r==1)setChanged();return r;}
    int target(){return mixer[4];}
    int remaining(){return mixer[5];}
    boolean ready(){return mixer[6]==1;}
    String status(){return String.format(java.util.Locale.ROOT,"Color #%06X | CMYK stock %d/%d/%d/%d | %s",target(),mixer[0],mixer[1],mixer[2],mixer[3],ready()?"Ready":remaining()>0?remaining()+" ticks remaining":"Idle");}
    private void changed(){setChanged();if(getLevel()!=null){var s=getBlockState();getLevel().sendBlockUpdated(getBlockPos(),s,s,Block.UPDATE_CLIENTS);}}
    @Override protected void saveAdditional(ValueOutput out){
        super.saveAdditional(out);int[] f=faces;
        for(int i=0;i<6;i++)out.putInt("face"+i,f[i]);
        out.putInt("color",color);out.putInt("amount",amount);
        for(int i=0;i<7;i++)out.putInt("mix"+i,mixer[i]);
    }
    @Override protected void loadAdditional(ValueInput in){
        super.loadAdditional(in);int[] f=new int[6];Arrays.fill(f,-1);
        for(int i=0;i<6;i++){int v=in.getIntOr("face"+i,-1);if(v>=-1&&v<=0xffffff)f[i]=v;}faces=f;
        color=in.getIntOr("color",0xffffff)&0xffffff;amount=Math.max(0,Math.min(30,in.getIntOr("amount",0)));
        for(int i=0;i<4;i++)mixer[i]=Math.max(0,Math.min(510,in.getIntOr("mix"+i,0)));
        mixer[4]=in.getIntOr("mix4",0xff0000)&0xffffff;mixer[5]=Math.max(0,Math.min(300,in.getIntOr("mix5",0)));mixer[6]=mixer[5]==0&&in.getIntOr("mix6",0)==1?1:0;
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries){return saveWithoutMetadata(registries);}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
    @Override public void onDataPacket(net.minecraft.network.Connection connection,ValueInput input){handleUpdateTag(input);}
    @Override public void handleUpdateTag(ValueInput input){loadWithComponents(input);if(getLevel()!=null){var s=getBlockState();getLevel().sendBlockUpdated(getBlockPos(),s,s,Block.UPDATE_CLIENTS);}}
}
