/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.platform;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import org.openblocks.nativecore.NativeCore;

final class PaintItem extends Item {
    final boolean eraser;
    PaintItem(Properties p,boolean eraser){super(p);this.eraser=eraser;}
    static int color(ItemStack s){var d=s.get(DataComponents.CUSTOM_DATA);return d==null?0xffffff:d.copyTag().getIntOr("ob_paint_color",0xffffff)&0xffffff;}
    static int amount(ItemStack s,int max){var d=s.get(DataComponents.CUSTOM_DATA);return d==null?0:Math.max(0,Math.min(max,d.copyTag().getIntOr("ob_paint_amount",0)));}
    static void write(ItemStack s,int color,int amount){CustomData.update(DataComponents.CUSTOM_DATA,s,t->{t.putInt("ob_paint_color",color);t.putInt("ob_paint_amount",amount);});s.set(DataComponents.DYED_COLOR,new net.minecraft.world.item.component.DyedItemColor(color));}
    static boolean brush(ItemStack s){return s.getItem() instanceof PaintItem p&&!p.eraser;}
    static void report(ServerPlayer p,int color,int amount){p.sendSystemMessage(Component.literal(String.format(java.util.Locale.ROOT,"Paint #%06X: %d uses",color,amount)));}
    @Override public InteractionResult use(net.minecraft.world.level.Level l,net.minecraft.world.entity.player.Player player,InteractionHand hand){
        if(eraser)return InteractionResult.PASS;
        if(player instanceof ServerPlayer p){ItemStack s=p.getItemInHand(hand);if(p.isShiftKeyDown())write(s,0xffffff,0);report(p,color(s),amount(s,24));}
        return InteractionResult.SUCCESS;
    }
    @Override public InteractionResult useOn(UseOnContext c){
        var state=c.getLevel().getBlockState(c.getClickedPos());
        if(!(state.getBlock() instanceof PaintBlock b)||!b.canvas())return InteractionResult.PASS;
        if(!(c.getPlayer() instanceof ServerPlayer p))return InteractionResult.SUCCESS;
        ItemStack s=c.getItemInHand();int n=amount(s,24);
        if(!p.mayUseItemAt(c.getClickedPos(),c.getClickedFace(),s)||(!eraser&&n==0))return InteractionResult.FAIL;
        if(!(c.getLevel().getBlockEntity(c.getClickedPos()) instanceof PaintEntity e))return InteractionResult.FAIL;
        int face=p.isShiftKeyDown()?6:PaintBlock.face(c.getClickedFace());
        if(e.paint(face,eraser?-1:color(s))&&!eraser&&!p.getAbilities().instabuild){write(s,color(s),n-1);report(p,color(s),n-1);}
        return InteractionResult.SUCCESS;
    }
}
