/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.platform;

import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.openblocks.nativecore.NativeCore;
import org.openblocks.nativecore.ElevatorSettings;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.Identifier;
import net.neoforged.fml.loading.FMLPaths;

@Mod(OpenBlocksMod.ID)
public final class OpenBlocksMod {
    public static final String ID = "openblocks_native";
    private final DeferredRegister.Blocks blocks = DeferredRegister.createBlocks(ID);
    private final DeferredRegister.Items items = DeferredRegister.createItems(ID);
    private final DeferredRegister<CreativeModeTab> tabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    private final DeferredRegister<BlockEntityType<?>> blockEntities = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    static DeferredHolder<BlockEntityType<?>, BlockEntityType<TankEntity>> tankType;
    static DeferredHolder<BlockEntityType<?>, BlockEntityType<GraveEntity>> graveType;
    static DeferredHolder<BlockEntityType<?>, BlockEntityType<PaintEntity>> paintType;
    private static final Map<Integer,DeferredBlock<Block>> paintBlocks=new java.util.HashMap<>();
    static Block paintBlock(int id){return paintBlocks.get(id).get();}
    static Item paintCan(){return paintBlock(NativeCore.PAINT_CAN).asItem();}
    private final List<DeferredBlock<Block>> registered = new ArrayList<>();
    private static DeferredItem<Item> xpBucket;
    static Item xpBucket(){return xpBucket.get();}
    private final List<DeferredItem<Item>> standalone = new ArrayList<>();
    private final Map<ServerPlayer,Integer> last = new WeakHashMap<>();
    private final ElevatorSettings elevatorSettings=ElevatorSettings.load(FMLPaths.CONFIGDIR.get().toFile());
    private static final Map<Integer,DeferredBlock<Block>> elevators=new java.util.HashMap<>();
    static Block elevatorBlock(int id){return elevators.get(id).get();}
    private final DeferredRegister<SoundEvent> sounds=DeferredRegister.create(Registries.SOUND_EVENT,ID);
    private final DeferredHolder<SoundEvent,SoundEvent> elevatorSound=sounds.register("elevator.activate",()->SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(ID,"elevator.activate")));

    public OpenBlocksMod(IEventBus bus) {
        for (int id = 1; id <= NativeCore.registryCount(); id++) {
            String name = NativeCore.registryName(id);
            final int blockId = id;
            var block = blocks.registerBlock(name, properties -> blockId <= NativeCore.blockCount()
                ? new NormalElevatorBlock(properties,blockId) : blockId == NativeCore.TANK ? new TankBlock(properties) : UtilityBlocks.create(properties,blockId),
                () -> {
                    boolean rotating=blockId>=NativeCore.ROTATING_FIRST&&blockId<=NativeCore.ROTATING_LAST;
                    var properties = BlockBehaviour.Properties.of().strength(blockId<=16||rotating?1.0f:0.8f);
                    if(rotating)return properties;
                    return name.equals("fan") || blockId==NativeCore.TANK || blockId==NativeCore.VACUUM_HOPPER || blockId>=NativeCore.SPRINKLER ? properties.noOcclusion() : properties;
                });
            registered.add(block);
            if(blockId<=16||blockId>=NativeCore.ROTATING_FIRST&&blockId<=NativeCore.ROTATING_LAST)elevators.put(blockId,block);
            if(blockId>=NativeCore.CANVAS&&blockId<=NativeCore.PAINT_MIXER)paintBlocks.put(blockId,block);
            if(blockId==NativeCore.PAINT_CAN)items.registerItem(name,p->new net.minecraft.world.item.BlockItem(block.get(),p),()->new Item.Properties().stacksTo(1));
            else items.registerSimpleBlockItem(name, block);
        }
        for(int id=1;id<=NativeCore.itemCount();id++) {
            final int itemId=id;
            standalone.add(items.registerItem(NativeCore.itemName(id), p -> UtilityItem.create(p,itemId), () -> {
                Item.Properties p=new Item.Properties().stacksTo(NativeCore.itemStackSize(itemId));
                int durability=NativeCore.itemDurability(itemId);
                return durability>0?p.durability(durability):p;
            }));
        }
        xpBucket=standalone.get(NativeCore.XP_BUCKET-1);
        tankType = blockEntities.register("tank", () -> new BlockEntityType<>(TankEntity::new, false, registered.get(NativeCore.TANK-1).get()));
        graveType = blockEntities.register("grave", () -> new BlockEntityType<>(GraveEntity::new, false, registered.get(NativeCore.GRAVE-1).get()));
        paintType=blockEntities.register("paint",()->new BlockEntityType<>(PaintEntity::new,false,paintBlock(NativeCore.CANVAS),paintBlock(NativeCore.CANVAS_GLASS),paintBlock(NativeCore.PAINT_CAN),paintBlock(NativeCore.PAINT_MIXER)));
        blockEntities.register(bus);
        tabs.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.openblocks_native"))
            .icon(() -> new ItemStack(registered.get(0).get()))
            .displayItems((parameters, output) -> {
                for (var block : registered) output.accept(block.get().asItem());
                for (var item : standalone) output.accept(item.get());
            }).build());
        blocks.register(bus);
        items.register(bus);
        tabs.register(bus);
        sounds.register(bus);
        NeoForge.EVENT_BUS.addListener(this::tick);
        NeoForge.EVENT_BUS.addListener(this::deathDrops);
        NeoForge.EVENT_BUS.addListener(DevNullItem::pickup);
    }

    private void deathDrops(net.neoforged.neoforge.event.entity.living.LivingDropsEvent event) {
        if(event.isCanceled()||!(event.getEntity() instanceof ServerPlayer p)||event.getDrops().isEmpty())return;
        ServerLevel level=p.level();BlockPos origin=p.blockPosition();
        var contents=event.getDrops().stream().map(e->e.getItem().copy()).filter(s->!s.isEmpty()).toList();
        if(contents.isEmpty())return;
        BlockPos[] site=new BlockPos[1];
        NativeCore.graveFind((op,x,y,z,dx,dy,dz,f)->{
            BlockPos pos=new BlockPos(x,y,z),below=pos.below();
            if(level.isOutsideBuildHeight(pos)||level.isOutsideBuildHeight(below)||!level.hasChunkAt(pos)||!level.getWorldBorder().isWithinBounds(pos)||!level.getBlockState(pos).isAir()||!level.getBlockState(below).isFaceSturdy(level,below,net.minecraft.core.Direction.UP))return 0;
            site[0]=pos;return 1;
        },origin.getX(),origin.getY(),origin.getZ(),10);
        if(site[0]==null)return;
        Block block=registered.get(NativeCore.GRAVE-1).get();
        if(!level.setBlock(site[0],block.defaultBlockState(),Block.UPDATE_ALL))return;
        if(level.getBlockEntity(site[0]) instanceof GraveEntity grave && grave.capture(p.getUUID(),contents)) {
            event.getDrops().clear();
            p.sendSystemMessage(Component.literal("Grave: "+site[0].toShortString()));
        } else level.removeBlock(site[0],false);
    }

    private void tick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        UtilityItem.tick(p);
        var input = p.getLastClientInput();
        int current = (input.jump() ? NativeCore.UP : 0) | (input.shift() ? NativeCore.DOWN : 0);
        Integer old = last.put(p, current);
        int edges=current&~(old==null?0:old);
        if(edges==0||!p.isAlive()||p.isPassenger()||p.isSpectator())return;
        for(int direction=1;direction<=2;direction++)if((edges&direction)!=0){
            BlockPos pos=BlockPos.containing(p.getX(),Math.floor(p.getBoundingBox().minY)-1,p.getZ());
            NativeCore.elevatorTick(new WorldHost(p),0,direction,true,pos.getX(),pos.getY(),pos.getZ(),elevatorSettings.range,elevatorSettings.maxBlocks,elevatorSettings.ignoreAll);
        }
    }
    private final class WorldHost implements NativeCore.ElevatorHost {
        private final ServerPlayer player;
        private final ServerLevel level;
        WorldHost(ServerPlayer p){player=p;level=p.level();}
        private boolean available(BlockPos pos){return !level.isOutsideBuildHeight(pos)&&level.hasChunkAt(pos);}
        public int blockAt(int x,int y,int z){
            BlockPos pos=new BlockPos(x,y,z);if(!available(pos))return -1;
            BlockState state=level.getBlockState(pos);if(state.isAir())return 0;
            Block block=state.getBlock();for(int i=0;i<registered.size();i++)if(registered.get(i).get()==block)return i+1;
            return NativeCore.ELEVATOR_OTHER;
        }
        public int obstacle(int x,int y,int z){BlockPos pos=new BlockPos(x,y,z);BlockState s=level.getBlockState(pos);return elevatorSettings.obstacle(BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString(),s.isCollisionShapeFullBlock(level,pos));}
        public int canLand(int x,int y,int z){
            int height=Math.max(1,(int)Math.ceil(player.getBoundingBox().maxY-player.getBoundingBox().minY));
            for(int dy=1;dy<=height;dy++){
                BlockPos pos=new BlockPos(x,y+dy,z);if(!available(pos))return -1;
                if(!level.getWorldBorder().isWithinBounds(pos))return 0;
                BlockState state=level.getBlockState(pos);if(state.isAir())continue;
                if(!elevatorSettings.irregular)return 0;
                var shape=state.getCollisionShape(level,pos);if(shape.isEmpty())continue;
                AABB box=shape.bounds();double average=((box.maxX-box.minX)+(box.maxY-box.minY)+(box.maxZ-box.minZ))/3.0;
                if(average>=0.7)return 0;
            }return 1;
        }
        public int movePlayer(int x,int y,int z){
            if(canLand(x,y,z)!=1)return 0;
            int cost=NativeCore.elevatorXpCost(player.getY(),y,elevatorSettings.xpRatio,player.getAbilities().instabuild);
            long xp=levelXP(player.experienceLevel)+(int)(player.experienceProgress*player.getXpNeededForNextLevel());
            if(cost<0||xp<cost)return 0;
            BlockState target=level.getBlockState(new BlockPos(x,y,z));
            int targetId=blockAt(x,y,z);
            int q=target.getBlock() instanceof UtilityBlocks.RotatingElevator?UtilityBlocks.RotatingElevator.quadrant(target.getValue(BlockStateProperties.HORIZONTAL_FACING)):0;
            int arrival=NativeCore.elevatorArrivalYaw(targetId,q);
            float yaw=arrival==NativeCore.ELEVATOR_KEEP_YAW?player.getYRot():arrival;
            boolean moved=player.teleportTo(level,elevatorSettings.center?x+.5:player.getX(),y+1.1,elevatorSettings.center?z+.5:player.getZ(),Set.of(),yaw,player.getXRot(),false);
            if(moved){if(cost>0)player.giveExperiencePoints(-cost);level.playSound(null,new BlockPos(x,y+1,z),elevatorSound.get(),SoundSource.BLOCKS,1,1);}
            return moved?1:0;
        }
    }
    private static long levelXP(int level){long l=level;return l<=16?l*l+6*l:l<=31?(5*l*l-81*l+720)/2:(9*l*l-325*l+4440)/2;}
}
