/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.platform;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.openblocks.nativecore.NativeCore;

final class PaintBlock extends Block implements EntityBlock {
    final int id;
    PaintBlock(Properties p,int id){super(p);this.id=id;}
    boolean canvas(){return id==NativeCore.CANVAS||id==NativeCore.CANVAS_GLASS;}
    static int face(Direction d){return switch(d){case DOWN->0;case UP->1;case NORTH->2;case SOUTH->3;case WEST->4;case EAST->5;};}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new PaintEntity(p,s);}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return id==NativeCore.PAINT_CAN?Block.box(4,0,4,12,11,12):super.getShape(s,l,p,c);}
    @Override public void setPlacedBy(Level l,BlockPos p,BlockState s,LivingEntity by,ItemStack stack){super.setPlacedBy(l,p,s,by,stack);if(!l.isClientSide()&&id==NativeCore.PAINT_CAN&&l.getBlockEntity(p) instanceof PaintEntity e)e.setCan(PaintItem.color(stack),PaintItem.amount(stack,30));}
    @Override protected List<ItemStack> getDrops(BlockState s,LootParams.Builder params){
        var drops=super.getDrops(s,params);
        if(id==NativeCore.PAINT_CAN&&params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof PaintEntity e){for(var stack:drops)if(stack.is(asItem()))PaintItem.write(stack,e.color(),e.amount());}
        return drops;
    }
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(canvas())return InteractionResult.PASS;
        if(level.isClientSide())return InteractionResult.SUCCESS;
        if(!(player instanceof ServerPlayer p)||!(level.getBlockEntity(pos) instanceof PaintEntity e)||!p.mayUseItemAt(pos,hit.getDirection(),stack))return InteractionResult.FAIL;
        if(id==NativeCore.PAINT_CAN){
            if(!PaintItem.brush(stack))return InteractionResult.PASS;
            int n=PaintItem.amount(stack,24),rgb=e.color();
            int delta=NativeCore.paintDip(e.amount(),n,PaintItem.color(stack)==rgb);
            if(delta>0){PaintItem.write(stack,rgb,n+delta);e.setCan(rgb,e.amount()-delta);}
            PaintItem.report(p,rgb,PaintItem.amount(stack,24));return InteractionResult.SUCCESS;
        }
        if(stack.is(Items.PAPER)&&p.isShiftKeyDown()){
            String value=stack.getHoverName().getString();
            if(value.matches("#[0-9a-fA-F]{6}")){e.mix(1,Integer.parseInt(value.substring(1),16));p.sendSystemMessage(Component.literal(e.status()));return InteractionResult.SUCCESS;}
        }
        DyeColor dye=DyeColor.getColor(stack);
        if(dye!=null){
            if(p.isShiftKeyDown())e.mix(1,dye.getTextureDiffuseColor()&0xffffff);
            else {int channel=switch(dye){case CYAN->0;case MAGENTA->1;case YELLOW->2;case BLACK->3;default->-1;};if(channel>=0&&e.mix(0,channel)==1&&!p.getAbilities().instabuild)stack.shrink(1);}
            p.sendSystemMessage(Component.literal(e.status()));return InteractionResult.SUCCESS;
        }
        if(PaintItem.brush(stack)&&p.isShiftKeyDown()&&PaintItem.amount(stack,24)>0){e.mix(1,PaintItem.color(stack));p.sendSystemMessage(Component.literal(e.status()));return InteractionResult.SUCCESS;}
        if(stack.is(Items.MILK_BUCKET)||stack.is(OpenBlocksMod.paintCan())&&PaintItem.amount(stack,30)==0){
            if(e.mix(2,0)==1){if(!p.getAbilities().instabuild){if(stack.is(Items.MILK_BUCKET))p.setItemInHand(hand,ItemUtils.createFilledResult(stack,p,new ItemStack(Items.BUCKET)));else stack.shrink(1);}level.scheduleTick(pos,this,1);}
            p.sendSystemMessage(Component.literal(e.status()));return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult h){
        if(player instanceof ServerPlayer p&&l.getBlockEntity(pos) instanceof PaintEntity e){
            if(id==NativeCore.PAINT_CAN)PaintItem.report(p,e.color(),e.amount());
            else if(id==NativeCore.PAINT_MIXER){if(e.ready()){var can=new ItemStack(OpenBlocksMod.paintCan());PaintItem.write(can,e.target(),30);if(e.mix(4,0)==1){p.getInventory().add(can);if(!can.isEmpty())Block.popResource(l,pos,can);}}else p.sendSystemMessage(Component.literal(e.status()));}
            else {int rgb=e.face(face(h.getDirection()));p.sendSystemMessage(Component.literal(rgb<0?"Unpainted":String.format(java.util.Locale.ROOT,"#%06X",rgb)));}
        }
        return InteractionResult.SUCCESS;
    }
    @Override protected void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource random){if(id==NativeCore.PAINT_MIXER&&l.getBlockEntity(p) instanceof PaintEntity e&&e.remaining()>0){e.mix(3,1);if(e.remaining()>0)l.scheduleTick(p,this,1);}}
}
