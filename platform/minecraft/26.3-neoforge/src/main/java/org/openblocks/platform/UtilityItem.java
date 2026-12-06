/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.platform;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.tags.FluidTags;
import org.openblocks.nativecore.NativeCore;

/** Game-specific input, effects and caller-owned state. Calculations live in C. */
final class UtilityItem extends Item {
    private final int id;
    private record Flight(InteractionHand hand,ItemStack stack,ServerLevel level) {}
    private record Tracking(ServerLevel level,double[] state,double[] report) {}
    private static final Map<ServerPlayer,Flight> flights=new WeakHashMap<>();
    private static final Map<ServerPlayer,Tracking> tracking=new WeakHashMap<>();
    private UtilityItem(Properties p,int id){super(p);this.id=id;}
    static Item create(Properties p,int id){return switch(id){case NativeCore.PAINTBRUSH -> new PaintItem(p,false);case NativeCore.SQUEEGEE -> new PaintItem(p,true);case NativeCore.DEV_NULL -> new DevNullItem(p);case NativeCore.CURSOR -> new CursorItem(p);default -> new UtilityItem(p,id);};}
    static boolean is(ItemStack s,int id){return s.getItem() instanceof UtilityItem i&&i.id==id;}
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        if(id==NativeCore.SPONGE_STICK){if(level instanceof ServerLevel l&&player instanceof ServerPlayer p)soak(l,p,hand,p.blockPosition());return InteractionResult.SUCCESS;}
        if(id!=NativeCore.HANG_GLIDER&&id!=NativeCore.SLIMALYZER&&id!=NativeCore.PEDOMETER&&id!=NativeCore.TASTY_CLAY)return InteractionResult.PASS;
        if(!(level instanceof ServerLevel l)||!(player instanceof ServerPlayer p))return InteractionResult.SUCCESS;
        switch(id){
            case NativeCore.HANG_GLIDER -> {
                var old=flights.get(p);
                if(old!=null&&old.hand()==hand){flights.remove(p);message(p,"Glider folded");}
                else if(old==null){flights.put(p,new Flight(hand,p.getItemInHand(hand),l));message(p,"Glider deployed");}
            }
            case NativeCore.SLIMALYZER -> {
                BlockPos pos=p.blockPosition();
                boolean slime=WorldgenRandom.seedSlimeChunk(pos.getX()>>4,pos.getZ()>>4,l.getSeed(),987234911L).nextInt(10)==0;
                message(p,slime?"Slime chunk detected":"Not a slime chunk");
            }
            case NativeCore.PEDOMETER -> {
                if(p.isShiftKeyDown()){tracking.remove(p);message(p,"Pedometer reset");break;}
                var t=tracking.get(p);
                if(t==null||t.level()!=l){t=new Tracking(l,new double[12],new double[6]);tracking.put(p,t);sample(p,t,0);message(p,"Pedometer started");}
                else {sample(p,t,2);double[] r=t.report();message(p,String.format(Locale.ROOT,"Distance %.2f m | Direct %.2f m | Avg %.2f m/s | Time %.1f s | Since check %.2f m",r[0],r[1],r[4]*20,r[3]/20,r[5]));}
            }
            case NativeCore.TASTY_CLAY -> {
                // Original has a special joke mechanic; native port currently supplies food only.
                p.getFoodData().eat(1,0.1f);if(!p.getAbilities().instabuild)p.getItemInHand(hand).shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }
    @Override public InteractionResult useOn(UseOnContext c){
        if(id!=NativeCore.SPONGE_STICK&&id!=NativeCore.WRENCH&&id!=NativeCore.XP_BUCKET)return InteractionResult.PASS;
        if(!(c.getLevel() instanceof ServerLevel l)||!(c.getPlayer() instanceof ServerPlayer p))return InteractionResult.SUCCESS;
        BlockPos pos=c.getClickedPos();
        if(id==NativeCore.SPONGE_STICK){soak(l,p,c.getHand(),pos);return InteractionResult.SUCCESS;}
        if(!p.mayUseItemAt(pos,c.getClickedFace(),c.getItemInHand()))return InteractionResult.FAIL;
        if(id==NativeCore.XP_BUCKET){
            if(l.getBlockEntity(pos) instanceof TankEntity t&&t.change(1,TankEntity.XP,1000,1000)==1000){p.setItemInHand(c.getHand(),ItemUtils.createFilledResult(c.getItemInHand(),p,new ItemStack(Items.BUCKET)));return InteractionResult.SUCCESS;}
            return InteractionResult.PASS;
        }
        var s=l.getBlockState(pos);
        if(!(s.getBlock() instanceof MachineBlock)&&!(s.getBlock() instanceof UtilityBlocks.RotatingElevator))return InteractionResult.PASS;
        if(s.hasProperty(BlockStateProperties.FACING)){
            Direction d=s.getValue(BlockStateProperties.FACING);
            var axis=c.getClickedFace().getAxis();
            Direction next=d.getAxis()==axis?d.getOpposite():d.getClockWise(axis);
            l.setBlock(pos,s.setValue(BlockStateProperties.FACING,next),Block.UPDATE_ALL);
            return InteractionResult.SUCCESS;
        }
        if(s.hasProperty(BlockStateProperties.HORIZONTAL_FACING)){
            Direction d=s.getValue(BlockStateProperties.HORIZONTAL_FACING);
            Direction next=s.getBlock() instanceof UtilityBlocks.RotatingElevator?UtilityBlocks.RotatingElevator.direction(NativeCore.elevatorTurn(UtilityBlocks.RotatingElevator.quadrant(d),UtilityBlocks.RotatingElevator.face(c.getClickedFace()))):d.getClockWise();
            l.setBlock(pos,s.setValue(BlockStateProperties.HORIZONTAL_FACING,next),Block.UPDATE_ALL);return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }
    private static void message(ServerPlayer p,String s){p.sendSystemMessage(Component.literal(s));}
    private static void soak(ServerLevel l,ServerPlayer p,InteractionHand hand,BlockPos pos){
        ItemStack stack=p.getItemInHand(hand);
        int remaining=stack.getMaxDamage()-stack.getDamageValue();
        int r=NativeCore.spongeStick((op,x,y,z,dx,dy,dz,q)->{
            BlockPos at=new BlockPos(x,y,z);
            if(l.isOutsideBuildHeight(at)||!l.hasChunkAt(at)||!l.getWorldBorder().isWithinBounds(at)||!p.mayUseItemAt(at,Direction.UP,stack))return -1;
            var state=l.getBlockState(at);if(!(state.getBlock() instanceof LiquidBlock))return 0;
            boolean lava=state.getFluidState().is(FluidTags.LAVA);
            return l.setBlock(at,Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL)?(lava?2:1):0;
        },pos.getX(),pos.getY(),pos.getZ(),remaining);
        if(r<=0)return;
        if((r&1024)!=0){if(!p.getAbilities().instabuild)stack.shrink(1);p.igniteForSeconds(6);}
        else if(!p.getAbilities().instabuild)stack.hurtAndBreak(r,p,hand);
    }
    private static void sample(ServerPlayer p,Tracking t,int action){NativeCore.pedometer(t.state(),action,p.getX(),p.getY(),p.getZ(),t.level().getGameTime(),t.report());}
    static void tick(ServerPlayer p){
        var t=tracking.get(p);
        if(t!=null){if(t.level()!=p.level()||!p.isAlive())tracking.remove(p);else sample(p,t,1);}
        var f=flights.get(p);if(f==null)return;
        if(!p.isAlive()||p.isSpectator()||p.getAbilities().flying||p.isFallFlying()||p.level()!=f.level()||p.getItemInHand(f.hand())!=f.stack()){flights.remove(p);return;}
        if(p.onGround()||p.isInWater()||p.isInLava()||p.isSleeping()||p.isPassenger())return;
        var v=p.getDeltaMovement();var look=p.getLookAngle();double[] out=new double[3];
        if(NativeCore.glide(v.x,v.y,v.z,look.x,look.z,p.isShiftKeyDown(),0,out)==1){p.push(out[0]-v.x,out[1]-v.y,out[2]-v.z);p.resetFallDistance();}
    }
}
