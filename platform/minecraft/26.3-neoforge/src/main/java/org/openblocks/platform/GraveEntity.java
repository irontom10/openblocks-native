/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.platform;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

final class GraveEntity extends BlockEntity {
    private String owner="";
    private final List<ItemStack> contents=new ArrayList<>();
    GraveEntity(BlockPos pos,BlockState state){super(OpenBlocksMod.graveType.get(),pos,state);}
    boolean capture(UUID player,List<ItemStack> items){
        if(!contents.isEmpty()||!owner.isEmpty())return false;
        for(var item:items)if(!item.isEmpty())contents.add(item.copy());
        if(contents.isEmpty())return false;
        owner=player.toString();setChanged();return true;
    }
    void recover(ServerPlayer p){
        if(!owner.isEmpty()&&!owner.equals(p.getUUID().toString())){p.sendSystemMessage(Component.literal("This grave belongs to another player."));return;}
        for(var it=contents.iterator();it.hasNext();){var s=it.next();p.getInventory().add(s);if(s.isEmpty())it.remove();}
        setChanged();
        if(contents.isEmpty()){p.sendSystemMessage(Component.literal("Grave recovered."));if(getLevel() instanceof ServerLevel l)l.destroyBlock(getBlockPos(),false);}
        else p.sendSystemMessage(Component.literal("Inventory full; remaining items are still in the grave."));
    }
    @Override protected void saveAdditional(ValueOutput out){
        super.saveAdditional(out);out.putString("owner",owner);
        var list=out.list("contents",ItemStack.CODEC);for(var s:contents)if(!s.isEmpty())list.add(s);
    }
    @Override protected void loadAdditional(ValueInput in){
        super.loadAdditional(in);owner=in.getStringOr("owner","");contents.clear();
        for(var s:in.listOrEmpty("contents",ItemStack.CODEC))if(!s.isEmpty())contents.add(s);
    }
    @Override public void preRemoveSideEffects(BlockPos pos,BlockState state){
        if(getLevel() instanceof ServerLevel l){for(var s:contents)if(!s.isEmpty())Block.popResource(l,pos,s);contents.clear();setChanged();}
        super.preRemoveSideEffects(pos,state);
    }
}
