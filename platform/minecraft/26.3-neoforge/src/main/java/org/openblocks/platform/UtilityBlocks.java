/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.openblocks.nativecore.NativeCore;

final class UtilityBlocks {
    private UtilityBlocks() {}
    static Block create(Block.Properties p,int id) {
        if(id>=NativeCore.ROTATING_FIRST&&id<=NativeCore.ROTATING_LAST) return new RotatingElevator(p,id);
        return switch(id) {
            case NativeCore.CANVAS, NativeCore.CANVAS_GLASS, NativeCore.PAINT_CAN, NativeCore.PAINT_MIXER -> new PaintBlock(p,id);
            case NativeCore.TARGET -> new TargetBlock(p);
            case NativeCore.GRAVE -> new GraveBlock(p);
            case NativeCore.PATH -> new Path(p.noCollision());
            case NativeCore.BIG_BUTTON -> new BigButton(BlockSetType.STONE,20,p.noCollision());
            case NativeCore.BIG_BUTTON_WOOD -> new BigButton(BlockSetType.OAK,30,p.noCollision());
            case NativeCore.LADDER -> new Hatch(p);
            case NativeCore.ROPE_LADDER -> new Rope(p);
            default -> new MachineBlock(p,id);
        };
    }
    static final class RotatingElevator extends Block {
        private final int id;
        RotatingElevator(Properties p,int id){super(p);this.id=id;registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));}
        static int quadrant(Direction d){return switch(d){case SOUTH->0;case WEST->1;case NORTH->2;case EAST->3;default->-1;};}
        static Direction direction(int q){return switch(q){case 0->Direction.SOUTH;case 1->Direction.WEST;case 2->Direction.NORTH;case 3->Direction.EAST;default->throw new IllegalArgumentException("Invalid elevator direction");};}
        static int face(Direction d){return switch(d){case DOWN->0;case UP->1;case NORTH->2;case SOUTH->3;case WEST->4;case EAST->5;};}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BlockStateProperties.HORIZONTAL_FACING);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,direction(NativeCore.elevatorPlacement(quadrant(c.getHorizontalDirection()))));}
        @Override protected net.minecraft.world.InteractionResult useItemOn(net.minecraft.world.item.ItemStack stack,BlockState state,Level level,BlockPos pos,net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand,net.minecraft.world.phys.BlockHitResult hit){
            var color=net.minecraft.world.item.DyeColor.getColor(stack);
            if(color==null)return net.minecraft.world.InteractionResult.TRY_WITH_EMPTY_HAND;
            int next=NativeCore.ROTATING_FIRST+color.getId();
            if(next!=id&&!level.isClientSide())level.setBlock(pos,OpenBlocksMod.elevatorBlock(next).defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,state.getValue(BlockStateProperties.HORIZONTAL_FACING)),Block.UPDATE_ALL);
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
    }
    static final class Path extends Block {
        Path(Properties p){super(p);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext c){return Block.box(0,0,0,16,1.6,16);}
        @Override protected void neighborChanged(BlockState s,Level l,BlockPos pos,Block b,Orientation o,boolean m){if(!l.isClientSide()&&!l.getBlockState(pos.below()).isFaceSturdy(l,pos.below(),Direction.UP))l.destroyBlock(pos,true);}
    }
    static final class Hatch extends TrapDoorBlock {
        Hatch(Properties p){super(BlockSetType.OAK,p);}
        @Override public boolean isLadder(BlockState state,net.minecraft.world.level.LevelReader world,BlockPos pos,LivingEntity entity){return state.getValue(BlockStateProperties.OPEN);}
    }
    static final class Rope extends LadderBlock {
        Rope(Properties p){super(p);}
        @Override protected boolean canSurvive(BlockState s,net.minecraft.world.level.LevelReader l,BlockPos pos){
            BlockState above=l.getBlockState(pos.above());
            return above.is(this)&&above.getValue(BlockStateProperties.HORIZONTAL_FACING)==s.getValue(BlockStateProperties.HORIZONTAL_FACING)||super.canSurvive(s,l,pos);
        }
        @Override public boolean isLadder(BlockState s,net.minecraft.world.level.LevelReader world,BlockPos pos,LivingEntity e){return true;}
    }
    static final class BigButton extends ButtonBlock {
        BigButton(BlockSetType type,int ticks,Properties p){super(type,ticks,p);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext c){
            double depth=s.getValue(BlockStateProperties.POWERED)?1:2;
            return switch(s.getValue(BlockStateProperties.ATTACH_FACE)) {
                case FLOOR -> Block.box(1,0,1,15,depth,15);
                case CEILING -> Block.box(1,16-depth,1,15,16,15);
                case WALL -> switch(s.getValue(BlockStateProperties.HORIZONTAL_FACING)) {
                    case NORTH -> Block.box(1,1,16-depth,15,15,16);
                    case SOUTH -> Block.box(1,1,0,15,15,depth);
                    case WEST -> Block.box(16-depth,1,1,16,15,15);
                    default -> Block.box(0,1,1,depth,15,15);
                };
            };
        }
    }
}
