/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.platform;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import org.openblocks.nativecore.NativeCore;

@EventBusSubscriber(modid=OpenBlocksMod.ID,value=Dist.CLIENT)
final class PaintClient {
    @SubscribeEvent public static void tints(RegisterColorHandlersEvent.BlockTintSources event){
        List<BlockTintSource> faces=new ArrayList<>();
        for(int i=0;i<6;i++){final int face=i;faces.add(new BlockTintSource(){
            public int color(BlockState state){return 0xffffffff;}
            @Override public int colorInWorld(BlockState state,BlockAndTintGetter level,BlockPos pos){if(level.getBlockEntity(pos) instanceof PaintEntity e){int rgb=e.face(face);return rgb<0?0xffffffff:0xff000000|rgb;}return color(state);}
        });}
        event.register(faces,OpenBlocksMod.paintBlock(NativeCore.CANVAS),OpenBlocksMod.paintBlock(NativeCore.CANVAS_GLASS));
        event.register(List.of(new BlockTintSource(){
            public int color(BlockState state){return 0xffffffff;}
            @Override public int colorInWorld(BlockState state,BlockAndTintGetter level,BlockPos pos){return level.getBlockEntity(pos) instanceof PaintEntity e?0xff000000|e.color():color(state);}
        }),OpenBlocksMod.paintBlock(NativeCore.PAINT_CAN));
    }
}
