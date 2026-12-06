/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.openblocks.nativecore.NativeCore;

final class TankBlock extends MachineBlock implements EntityBlock {
    static final IntegerProperty CONTENT= IntegerProperty.create("content",0,3);
    static final IntegerProperty FILL= IntegerProperty.create("fill",0,4);
    TankBlock(Properties p) {
        super(p,NativeCore.TANK);
        registerDefaultState(defaultBlockState().setValue(CONTENT,0).setValue(FILL,0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        super.createBlockStateDefinition(builder); builder.add(CONTENT,FILL);
    }
    @Override protected void tick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random) {
        super.tick(state,level,pos,random);
        if(level.getBlockEntity(pos) instanceof TankEntity tank) {
            var current=level.getBlockState(pos);
            // Render-only quantization. The precise amount lives in the block entity.
            var next=current.setValue(CONTENT,tank.fluid()).setValue(FILL,(tank.amount()+3999)/4000);
            if(next!=current) level.setBlock(pos,next,Block.UPDATE_CLIENTS);
        }
    }
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,net.minecraft.world.entity.LivingEntity by,ItemStack stack) {
        super.setPlacedBy(level,pos,state,by,stack);
        if(!level.isClientSide()&&level.getBlockEntity(pos) instanceof TankEntity tank){
            var data=stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
            if(data!=null){var tag=data.copyTag();int fluid=tag.getIntOr("ob_tank_fluid",0),amount=tag.getIntOr("ob_tank_amount",0);
                if(tag.getIntOr("ob_tank_version",0)==1&&fluid>=TankEntity.WATER&&fluid<=TankEntity.XP&&amount>0&&tank.quote(1,fluid,amount,amount)==amount)tank.change(1,fluid,amount,amount);
            }
        }
    }
    @Override protected java.util.List<ItemStack> getDrops(BlockState state,net.minecraft.world.level.storage.loot.LootParams.Builder params){
        var drops=super.getDrops(state,params);
        if(params.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY) instanceof TankEntity tank&&tank.amount()>0){
            for(var stack:drops)if(stack.is(asItem()))net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,stack,tag->{tag.putInt("ob_tank_version",1);tag.putInt("ob_tank_fluid",tank.fluid());tag.putInt("ob_tank_amount",tank.amount());});
        }
        return drops;
    }
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s) { return new TankEntity(p,s); }
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        boolean xp=UtilityItem.is(stack,NativeCore.XP_BUCKET);
        boolean filling=stack.is(Items.WATER_BUCKET)||stack.is(Items.LAVA_BUCKET)||xp;
        if(!filling&&!stack.is(Items.BUCKET)) return InteractionResult.PASS;
        if(level.isClientSide()) return InteractionResult.SUCCESS;
        if(!(level.getBlockEntity(pos) instanceof TankEntity tank)) return InteractionResult.PASS;
        int type=filling?(xp?TankEntity.XP:stack.is(Items.WATER_BUCKET)?TankEntity.WATER:TankEntity.LAVA):tank.fluid();
        if(type!=TankEntity.WATER&&type!=TankEntity.LAVA&&type!=TankEntity.XP) return InteractionResult.SUCCESS;
        int op=filling?1:2;
        if(tank.change(op,type,1000,1000)==1000) {
            var result=new ItemStack(filling?Items.BUCKET:type==TankEntity.WATER?Items.WATER_BUCKET:type==TankEntity.LAVA?Items.LAVA_BUCKET:OpenBlocksMod.xpBucket());
            player.setItemInHand(hand,ItemUtils.createFilledResult(stack,player,result));
        }
        report(player,tank);
        return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if(!level.isClientSide()&&level.getBlockEntity(pos) instanceof TankEntity tank) report(player,tank);
        return InteractionResult.SUCCESS;
    }
    private static void report(Player player,TankEntity t) {
        String name=switch(t.fluid()) { case 1 -> "Water"; case 2 -> "Lava"; case 3 -> "Liquid XP"; default -> "Empty"; };
        if(player instanceof net.minecraft.server.level.ServerPlayer p) p.sendSystemMessage(Component.literal(name+": "+t.amount()+" / 16000"));
    }
}
