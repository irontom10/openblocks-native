/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import org.openblocks.nativecore.NativeCore;

/** Translates scheduled ticks, block state and world operations. No machine algorithms. */
class MachineBlock extends Block {
    private static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    private static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private final int nativeId;
    MachineBlock(Properties properties, int id) {
        super(properties);
        nativeId = id;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(FACING,POWERED);
    }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context) {
        return switch(nativeId) {
            case NativeCore.XP_DRAIN -> Block.box(0,0,0,16,1,16);
            case NativeCore.BEAR_TRAP -> Block.box(2,0,2,14,3,14);
            case NativeCore.SPRINKLER -> Block.box(2,0,2,14,9,14);
            case NativeCore.XP_SHOWER -> Block.box(4,6,4,12,16,12);
            case NativeCore.VACUUM_HOPPER -> Block.box(4,0,4,12,12,12);
            default -> super.getShape(state,level,pos,context);
        };
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING,context.getNearestLookingDirection().getOpposite());
    }
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state,level,pos,old,moved);
        if (!(level instanceof ServerLevel server) || old.is(this)) return;
        int period = NativeCore.machinePeriod(nativeId);
        if (period > 0) server.scheduleTick(pos,this,1);
        else updateSignal(server,pos);
    }
    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, Orientation orientation, boolean moved) {
        if (level instanceof ServerLevel server && NativeCore.machinePeriod(nativeId)==0) updateSignal(server,pos);
    }
    private void updateSignal(ServerLevel level, BlockPos pos) {
        BlockState state=level.getBlockState(pos);
        if (!state.is(this)) return;
        boolean old=state.getValue(POWERED);
        int signal=level.getBestNeighborSignal(pos);
        boolean now=signal>0;
        if(old==now) return;
        // Persist the latch before native side effects can notify neighbors recursively.
        level.setBlock(pos,state.setValue(POWERED,now),Block.UPDATE_CLIENTS);
        run(level,pos,state.getValue(FACING),old?15:0,signal);
    }
    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int period=NativeCore.machinePeriod(nativeId);
        if(period<=0) return;
        run(level,pos,state.getValue(FACING),0,level.getBestNeighborSignal(pos));
        if(level.getBlockState(pos).is(this)) level.scheduleTick(pos,this,period);
    }
    private void run(ServerLevel level,BlockPos pos,Direction dir,int previous,int signal) {
        NativeCore.machineEvent((op,x,y,z,dx,dy,dz,force)->action(level,pos,op,x,y,z,dx,dy,dz,force),MachineActions.primitives(level),
            nativeId,pos.getX(),pos.getY(),pos.getZ(),dir.getStepX(),dir.getStepY(),dir.getStepZ(),previous,signal);
    }
    private static int action(ServerLevel level,BlockPos origin,int op,int x,int y,int z,int dx,int dy,int dz,double force) {
        BlockPos pos=new BlockPos(x,y,z);
        if(level.isOutsideBuildHeight(pos)||!level.hasChunkAt(pos)||!level.getWorldBorder().isWithinBounds(pos)) return -1;
        BlockState state=level.getBlockState(pos);
        switch(op) {
            case NativeCore.REMOVE_LIQUID:
                // Only standalone liquid blocks; never erase waterlogged solid blocks.
                return state.getBlock() instanceof LiquidBlock && level.setBlock(pos,Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL)?1:0;
            case NativeCore.BREAK_BLOCK:
                // Conservative prototype: skip block entities, unbreakables and liquids.
                if(state.isAir()||state.hasBlockEntity()||state.getBlock() instanceof LiquidBlock||state.getDestroySpeed(level,pos)<0) return 0;
                return level.destroyBlock(pos,true)?1:0;
            case NativeCore.AIR_PASSABLE:
                return state.getCollisionShape(level,pos).isEmpty()?1:0;
            case NativeCore.PUSH_CELL:
                int count=0;
                AABB cell=new AABB(x,y,z,x+1.0,y+1.0,z+1.0);
                for(Entity e:level.getEntities((Entity)null,cell,entity->entity.isAlive()&&!entity.isSpectator())) {
                    // Each entity center belongs to one cell, preventing duplicate impulses.
                    var center=e.getBoundingBox().getCenter();
                    if(center.x<x||center.x>=x+1.0||center.y<y||center.y>=y+1.0||center.z<z||center.z>=z+1.0) continue;
                    e.push(dx*force,dy*force,dz*force);
                    count++;
                }
                return count>0?1:0;
            default: return MachineActions.run(level,origin,pos,op,dx,dy,dz,force);
        }
    }
}
