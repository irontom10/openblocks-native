/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.legacy;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.*;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import java.util.Map;
import java.util.WeakHashMap;

/** Client sends the activation origin; server validates it against the player and world. */
public final class ElevatorPacket implements IMessage {
    private static final SimpleNetworkWrapper CHANNEL=NetworkRegistry.INSTANCE.newSimpleChannel("obnative_lift");
    private static final Map<EntityPlayerMP,ElevatorPacket[]> PENDING=new WeakHashMap<EntityPlayerMP,ElevatorPacket[]>();
    int direction,dimension,x,y,z;
    public ElevatorPacket(){}
    private ElevatorPacket(int d,int dim,int x,int y,int z){direction=d;dimension=dim;this.x=x;this.y=y;this.z=z;}
    static void init(){CHANNEL.registerMessage(Handler.class,ElevatorPacket.class,0,Side.SERVER);}
    static void send(int d,int dim,int x,int y,int z){CHANNEL.sendToServer(new ElevatorPacket(d,dim,x,y,z));}
    static ElevatorPacket[] take(EntityPlayerMP p){synchronized(PENDING){return PENDING.remove(p);}}
    @Override public void fromBytes(ByteBuf b){if(b.readableBytes()!=17){direction=0;return;}direction=b.readUnsignedByte();dimension=b.readInt();x=b.readInt();y=b.readInt();z=b.readInt();}
    @Override public void toBytes(ByteBuf b){b.writeByte(direction);b.writeInt(dimension);b.writeInt(x);b.writeInt(y);b.writeInt(z);}
    public static final class Handler implements IMessageHandler<ElevatorPacket,IMessage> {
        @Override public IMessage onMessage(ElevatorPacket msg,MessageContext ctx){
            if(msg.direction==1||msg.direction==2){EntityPlayerMP p=ctx.getServerHandler().playerEntity;synchronized(PENDING){ElevatorPacket[] old=PENDING.get(p);if(old==null){old=new ElevatorPacket[2];PENDING.put(p,old);}old[msg.direction-1]=msg;}}
            return null;
        }
    }
}
