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
    // Opaque Minecraft identities and caller-owned native state. No item state machine here.
    private static final class Session {
        final double[] state=new double[NativeCore.ITEM_STATE_VALUES],out=new double[NativeCore.ITEM_OUTPUT_VALUES];
        ServerLevel level;InteractionHand hand;ItemStack stack;
        void bind(ServerPlayer p,InteractionHand h){level=(ServerLevel)p.level();hand=h;stack=p.getItemInHand(h);}
    }
    private static final Map<ServerPlayer,Map<Integer,Session>> sessions=new WeakHashMap<>();
    private static int flags(ServerPlayer p,InteractionHand hand,Session s){
        return (p.isAlive()?NativeCore.F_ALIVE:0)|(s.level==p.level()?NativeCore.F_SAME_WORLD:0)|
            (hand==s.hand?NativeCore.F_SAME_HAND:0)|(s.hand!=null&&p.getItemInHand(s.hand)==s.stack?NativeCore.F_SAME_STACK:0)|
            (p.isShiftKeyDown()?NativeCore.F_SNEAK:0)|(p.isSpectator()?NativeCore.F_SPECTATOR:0)|
            (p.getAbilities().flying?NativeCore.F_FLYING:0)|(p.isFallFlying()?NativeCore.F_FALL_FLYING:0)|
            (p.onGround()?NativeCore.F_GROUND:0)|(p.isInWater()?NativeCore.F_WATER:0)|(p.isInLava()?NativeCore.F_LAVA:0)|
            (p.isSleeping()?NativeCore.F_SLEEP:0)|(p.isPassenger()?NativeCore.F_PASSENGER:0)|(p.getAbilities().instabuild?NativeCore.F_CREATIVE:0);
    }
    private static double[] input(ServerPlayer p){var v=p.getDeltaMovement();var look=p.getLookAngle();return new double[]{p.getX(),p.getY(),p.getZ(),p.level().getGameTime(),v.x,v.y,v.z,look.x,look.z};}
    private static int probe(int id,int event,double[] out){return NativeCore.itemEvent(id,event,0,new double[NativeCore.ITEM_STATE_VALUES],new double[NativeCore.ITEM_INPUT_VALUES],out);}
    private UtilityItem(Properties p,int id){super(p);this.id=id;}
    static Item create(Properties p,int id){return switch(id){case NativeCore.PAINTBRUSH -> new PaintItem(p,false);case NativeCore.SQUEEGEE -> new PaintItem(p,true);case NativeCore.DEV_NULL -> new DevNullItem(p);case NativeCore.CURSOR -> new CursorItem(p);default -> new UtilityItem(p,id);};}
    static boolean is(ItemStack s,int id){return s.getItem() instanceof UtilityItem i&&i.id==id;}
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        if(!(level instanceof ServerLevel l)||!(player instanceof ServerPlayer p))
            return probe(id,NativeCore.EVENT_USE,new double[NativeCore.ITEM_OUTPUT_VALUES])>0?InteractionResult.SUCCESS:InteractionResult.PASS;
        var active=sessions.get(p);Session session=active==null?null:active.get(id);
        if(session==null)session=new Session();
        int action=NativeCore.itemEvent(id,NativeCore.EVENT_USE,flags(p,hand,session),session.state,input(p),session.out);
        switch(action){
            case NativeCore.ACT_BIND,NativeCore.ACT_START -> {
                session.bind(p,hand);sessions.computeIfAbsent(p,k->new java.util.HashMap<>()).put(id,session);
                message(p,action==NativeCore.ACT_BIND?"Glider deployed":"Pedometer started");
            }
            case NativeCore.ACT_FOLD,NativeCore.ACT_RESET -> {
                if(active!=null)active.remove(id);message(p,action==NativeCore.ACT_FOLD?"Glider folded":"Pedometer reset");
            }
            case NativeCore.ACT_REPORT -> {
                double[] r=session.out;message(p,String.format(Locale.ROOT,"Distance %.2f m | Direct %.2f m | Avg %.2f m/s | Time %.1f s | Since check %.2f m",r[0],r[1],r[4]*20,r[3]/20,r[5]));
            }
            case NativeCore.ACT_SLIME_QUERY -> {
                BlockPos pos=p.blockPosition();boolean slime=WorldgenRandom.seedSlimeChunk(pos.getX()>>4,pos.getZ()>>4,l.getSeed(),987234911L).nextInt(10)==0;
                message(p,slime?"Slime chunk detected":"Not a slime chunk");
            }
            case NativeCore.ACT_SOAK -> soak(l,p,hand,p.blockPosition());
            case NativeCore.ACT_FOOD -> {p.getFoodData().eat((int)session.out[0],(float)session.out[1]);p.getItemInHand(hand).shrink((int)session.out[2]);}
            case NativeCore.ACT_IDLE -> {}
            default -> {return InteractionResult.PASS;}
        }
        return InteractionResult.SUCCESS;
    }
    @Override public InteractionResult useOn(UseOnContext c){
        double[] out=new double[NativeCore.ITEM_OUTPUT_VALUES];int action=probe(id,NativeCore.EVENT_USE_BLOCK,out);
        if(action<=0)return InteractionResult.PASS;
        if(!(c.getLevel() instanceof ServerLevel l)||!(c.getPlayer() instanceof ServerPlayer p))return InteractionResult.SUCCESS;
        BlockPos pos=c.getClickedPos();
        if(action==NativeCore.ACT_SOAK){soak(l,p,c.getHand(),pos);return InteractionResult.SUCCESS;}
        if(!p.mayUseItemAt(pos,c.getClickedFace(),c.getItemInHand()))return InteractionResult.FAIL;
        if(action==NativeCore.ACT_FILL_XP){
            if(l.getBlockEntity(pos) instanceof TankEntity t&&t.change(1,TankEntity.XP,(int)out[0],(int)out[0])==(int)out[0]){p.setItemInHand(c.getHand(),ItemUtils.createFilledResult(c.getItemInHand(),p,new ItemStack(Items.BUCKET)));return InteractionResult.SUCCESS;}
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
        double[] in=new double[NativeCore.ITEM_INPUT_VALUES],out=new double[NativeCore.ITEM_OUTPUT_VALUES];in[0]=r;
        if(NativeCore.itemEvent(NativeCore.SPONGE_STICK,NativeCore.EVENT_SOAK_RESULT,p.getAbilities().instabuild?NativeCore.F_CREATIVE:0,new double[NativeCore.ITEM_STATE_VALUES],in,out)!=NativeCore.ACT_SOAK_EFFECT)return;
        if(out[1]>0)stack.shrink((int)out[1]);if(out[2]>0)p.igniteForSeconds((int)out[2]);if(out[0]>0)stack.hurtAndBreak((int)out[0],p,hand);
    }
    static void tick(ServerPlayer p){
        var active=sessions.get(p);if(active==null)return;
        var it=active.entrySet().iterator();
        while(it.hasNext()){
            var entry=it.next();Session session=entry.getValue();
            int action=NativeCore.itemEvent(entry.getKey(),NativeCore.EVENT_TICK,flags(p,session.hand,session),session.state,input(p),session.out);
            if(action==NativeCore.ACT_CLEAR||action<0){it.remove();continue;}
            if(action==NativeCore.ACT_VELOCITY){var v=p.getDeltaMovement();p.push(session.out[0]-v.x,session.out[1]-v.y,session.out[2]-v.z);p.resetFallDistance();}
        }
        if(active.isEmpty())sessions.remove(p);
    }
}
