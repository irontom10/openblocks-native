/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.platform;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.minecraft.util.TriState;
import org.openblocks.nativecore.NativeCore;

/** A component-backed single stack; overflow is discarded only for an explicit matching filter. */
final class DevNullItem extends Item {
    DevNullItem(Properties p){super(p);}
    private static ItemStack contents(ItemStack s){return s.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY).copyOne();}
    private static void save(ItemStack box,ItemStack s){box.set(DataComponents.CONTAINER,s.isEmpty()?ItemContainerContents.EMPTY:ItemContainerContents.fromItems(List.of(s)));}
    @Override public InteractionResult use(Level l,Player player,InteractionHand hand){
        if(!(player instanceof ServerPlayer p))return InteractionResult.SUCCESS;
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        ItemStack box=p.getMainHandItem(),stored=contents(box),off=p.getOffhandItem();
        if(p.isShiftKeyDown()){
            if(!stored.isEmpty()){p.getInventory().add(stored);save(box,stored);}
        }else if(stored.isEmpty()&&!off.isEmpty()&&!(off.getItem() instanceof DevNullItem)&&off.getMaxStackSize()>1){
            save(box,off.copy());off.setCount(0);
        }
        stored=contents(box);p.sendSystemMessage(Component.literal(stored.isEmpty()?"/dev/null empty. Hold a stack in the off hand to load it.":"/dev/null: "+stored.getCount()+" "+stored.getHoverName().getString()+"; matching overflow is discarded."));
        return InteractionResult.SUCCESS;
    }
    @Override public InteractionResult useOn(UseOnContext c){
        if(!(c.getPlayer() instanceof ServerPlayer p))return InteractionResult.PASS;
        ItemStack box=c.getItemInHand(),stored=contents(box);
        if(!(stored.getItem() instanceof BlockItem))return InteractionResult.PASS;
        // Vanilla placement pipeline retains checks, orientation and consumption.
        p.setItemInHand(c.getHand(),stored);
        try{return stored.useOn(new UseOnContext(p,c.getHand(),new net.minecraft.world.phys.BlockHitResult(c.getClickLocation(),c.getClickedFace(),c.getClickedPos(),c.isInside())));}
        finally{save(box,p.getItemInHand(c.getHand()));p.setItemInHand(c.getHand(),box);}
    }
    static void pickup(ItemEntityPickupEvent.Pre event){
        if(event.canPickup()==TriState.FALSE||!(event.getPlayer() instanceof ServerPlayer p))return;
        var e=event.getItemEntity();if(e.hasPickUpDelay()||(e.getTarget()!=null&&!e.getTarget().equals(p.getUUID())))return;
        ItemStack incoming=e.getItem();if(incoming.isEmpty())return;
        boolean matched=false;
        var inv=p.getInventory();
        for(int i=0;i<inv.getContainerSize();i++){
            ItemStack box=inv.getItem(i);if(!(box.getItem() instanceof DevNullItem))continue;
            ItemStack stored=contents(box);if(stored.isEmpty()||!ItemStack.isSameItemSameComponents(stored,incoming))continue;
            matched=true;int n=NativeCore.devNullAccept(stored.getCount(),stored.getMaxStackSize(),incoming.getCount());
            if(n>0){stored.grow(n);incoming.shrink(n);save(box,stored);}
            if(incoming.isEmpty())break;
        }
        if(matched){inv.setChanged();e.discard();event.setCanPickup(TriState.FALSE);}
    }
}
