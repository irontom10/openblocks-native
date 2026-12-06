/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.openblocks.nativecore.NativeCore;

final class CursorItem extends Item {
    CursorItem(Properties p){super(p);}
    @Override public InteractionResult useOn(UseOnContext c){
        if(c.getPlayer() instanceof ServerPlayer p){BlockPos pos=c.getClickedPos();CustomData.update(DataComponents.CUSTOM_DATA,c.getItemInHand(),tag->{tag.putLong("pos",pos.asLong());tag.putString("dimension",p.level().dimension().identifier().toString());tag.putString("face",c.getClickedFace().getName());});p.sendSystemMessage(Component.literal("Cursor linked to "+pos.toShortString()));}
        return InteractionResult.SUCCESS;
    }
    @Override public InteractionResult use(Level l,Player player,InteractionHand hand){
        if(!(player instanceof ServerPlayer p)||hand!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        ItemStack item=p.getItemInHand(hand);var data=item.get(DataComponents.CUSTOM_DATA);if(data==null)return InteractionResult.PASS;
        var tag=data.copyTag();var level=p.level();if(!tag.contains("pos")||!tag.getStringOr("dimension","").equals(level.dimension().identifier().toString()))return InteractionResult.FAIL;
        BlockPos pos=BlockPos.of(tag.getLongOr("pos",0));Direction face=Direction.byName(tag.getStringOr("face","up"));if(face==null)face=Direction.UP;
        Vec3 center=Vec3.atCenterOf(pos);int cost=NativeCore.cursorCost(p.position().distanceToSqr(center),p.getAbilities().instabuild);
        if(cost<0||!level.hasChunkAt(pos)||!level.getWorldBorder().isWithinBounds(pos)||!p.mayUseItemAt(pos,face,item)||level.getBlockState(pos).isAir())return InteractionResult.FAIL;
        if(!p.getAbilities().instabuild&&p.totalExperience<cost){p.sendSystemMessage(Component.literal("Not enough experience."));return InteractionResult.FAIL;}
        // Dispatch through the normal server interaction pipeline (not direct block activation),
        // with a temporary empty hand to prevent recursion into the cursor's linking action.
        var hit=new BlockHitResult(center,face,pos,false);
        p.setItemInHand(hand,ItemStack.EMPTY);
        InteractionResult result;
        try{result=p.gameMode.useItemOn(p,level,ItemStack.EMPTY,hand,hit);}
        finally{p.setItemInHand(hand,item);}
        if(result.consumesAction()&&!p.getAbilities().instabuild&&cost>0)p.giveExperiencePoints(-cost);
        return result;
    }
}
