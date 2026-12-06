/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.openblocks.nativecore.NativeCore;

final class TargetBlock extends Block {
    TargetBlock(Properties p){super(p.noOcclusion());registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH).setValue(BlockStateProperties.POWERED,false).setValue(BlockStateProperties.POWER,0));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BlockStateProperties.HORIZONTAL_FACING,BlockStateProperties.POWERED,BlockStateProperties.POWER);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite()).setValue(BlockStateProperties.POWERED,c.getLevel().hasNeighborSignal(c.getClickedPos()));}
    @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos p){return l.getBlockState(p.below()).isFaceSturdy(l,p.below(),Direction.UP);}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){
        if(!s.getValue(BlockStateProperties.POWERED))return Block.box(0,0,0,16,1.6,16);
        return switch(s.getValue(BlockStateProperties.HORIZONTAL_FACING)){
            case NORTH -> Block.box(0,0,14.4,16,16,16);case SOUTH -> Block.box(0,0,0,16,16,1.6);
            case EAST -> Block.box(0,0,0,1.6,16,16);default -> Block.box(14.4,0,0,16,16,16);
        };
    }
    @Override protected void neighborChanged(BlockState s,Level l,BlockPos p,Block b,Orientation o,boolean moved){
        if(!(l instanceof ServerLevel server))return;
        if(!canSurvive(s,l,p)){l.destroyBlock(p,true);return;}
        boolean powered=l.hasNeighborSignal(p);
        if(powered!=s.getValue(BlockStateProperties.POWERED))l.setBlock(p,s.setValue(BlockStateProperties.POWERED,powered).setValue(BlockStateProperties.POWER,0),Block.UPDATE_ALL);
    }
    @Override protected boolean isSignalSource(BlockState s){return true;}
    @Override protected int getSignal(BlockState s,BlockGetter l,BlockPos p,Direction d){return s.getValue(BlockStateProperties.POWER);}
    @Override protected int getDirectSignal(BlockState s,BlockGetter l,BlockPos p,Direction d){return getSignal(s,l,p,d);}
    @Override protected void onProjectileHit(Level l,BlockState s,BlockHitResult hit,Projectile projectile){
        if(!(l instanceof ServerLevel server)||!s.getValue(BlockStateProperties.POWERED))return;
        BlockPos p=hit.getBlockPos();Direction d=s.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite();var v=hit.getLocation();
        int power=NativeCore.targetSignal(v.x-(p.getX()+0.5+d.getStepX()*0.5),v.y-(p.getY()+0.55),v.z-(p.getZ()+0.5+d.getStepZ()*0.5));
        l.setBlock(p,s.setValue(BlockStateProperties.POWER,power),Block.UPDATE_ALL);server.scheduleTick(p,this,10);
    }
    @Override protected void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource r){if(s.getValue(BlockStateProperties.POWER)>0)l.setBlock(p,s.setValue(BlockStateProperties.POWER,0),Block.UPDATE_ALL);}
}
