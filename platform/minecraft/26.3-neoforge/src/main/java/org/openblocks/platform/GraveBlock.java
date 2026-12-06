/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.server.level.ServerPlayer;

final class GraveBlock extends Block implements EntityBlock {
    GraveBlock(Properties p){super(p.noOcclusion());}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new GraveEntity(p,s);}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){
        return Shapes.or(Block.box(2,0,2,14,2,14),Block.box(3,2,6,13,14,10));
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult h){
        if(player instanceof ServerPlayer p&&l.getBlockEntity(pos) instanceof GraveEntity g)g.recover(p);
        return InteractionResult.SUCCESS;
    }
}
