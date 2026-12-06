/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.platform;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

final class NormalElevatorBlock extends Block {
    private final int id;
    NormalElevatorBlock(Properties properties,int id){super(properties);this.id=id;}
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        DyeColor color=DyeColor.getColor(stack);
        if(color==null)return InteractionResult.TRY_WITH_EMPTY_HAND;
        int next=color.getId()+1;
        if(next!=id&&!level.isClientSide())level.setBlock(pos,OpenBlocksMod.elevatorBlock(next).defaultBlockState(),Block.UPDATE_ALL);
        return InteractionResult.SUCCESS;
    }
}
