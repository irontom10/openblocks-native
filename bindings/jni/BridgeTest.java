/* SPDX-License-Identifier: GPL-2.0-only */
import org.openblocks.nativecore.NativeCore;
public class BridgeTest {
    static class World implements NativeCore.Host {
        int moved = -1; boolean fail;
        public int blockAt(int x,int y,int z) {
            if (fail) throw new IllegalStateException("mock failure");
            return y==20 || y==30 ? 1 : 0;
        }
        public int canLand(int x,int y,int z) { return 1; }
        public int movePlayer(int x,int y,int z) { moved=y; return 1; }
    }
    static void check(boolean result) { if (!result) throw new AssertionError(); }
    public static void main(String[] args) {
        double[] state=new double[NativeCore.ITEM_STATE_VALUES],input=new double[NativeCore.ITEM_INPUT_VALUES],output=new double[NativeCore.ITEM_OUTPUT_VALUES];
        int flags=NativeCore.F_ALIVE|NativeCore.F_SAME_WORLD|NativeCore.F_SAME_HAND|NativeCore.F_SAME_STACK;
        check(NativeCore.itemEvent(NativeCore.HANG_GLIDER,NativeCore.EVENT_USE,flags,state,input,output)==NativeCore.ACT_BIND);
        input[5]=-1;input[7]=1;
        check(NativeCore.itemEvent(NativeCore.HANG_GLIDER,NativeCore.EVENT_TICK,flags,state,input,output)==NativeCore.ACT_VELOCITY&&output[1]>-1);
        check(NativeCore.itemEvent(NativeCore.HANG_GLIDER,NativeCore.EVENT_USE,flags,state,input,output)==NativeCore.ACT_FOLD);
        check(NativeCore.itemEvent(NativeCore.PEDOMETER,NativeCore.EVENT_USE,flags,state,input,output)==NativeCore.ACT_START);
        input[0]=3;input[3]=20;
        check(NativeCore.itemEvent(NativeCore.PEDOMETER,NativeCore.EVENT_USE,flags,state,input,output)==NativeCore.ACT_REPORT&&output[0]==3);
        check(NativeCore.itemEvent(NativeCore.PEDOMETER,NativeCore.EVENT_USE,flags,new double[1],input,output)==-1);
        final int[] commits={0};
        NativeCore.PrimitiveHost primitive=new NativeCore.PrimitiveHost(){
            public int query(int op,int x,int y,int z,int slot,int token,int amount){
                check(x==4&&z==6);
                if(op==NativeCore.Q_FLUID_DRAIN){check(y==19&&amount==160&&token==3);return 160;}
                check(y==21);
                if(op==NativeCore.Q_INVENTORY_SIZE)return 3;
                if(op==NativeCore.Q_SLOT_COUNT)return slot==1?1:0;
                if(op==NativeCore.Q_SLOT_ROOM)return slot==2?1:0;
                return -1;
            }
            public int exchange(int[] plan){check(java.util.Arrays.equals(plan,new int[]{4,21,6,1,1,1,2,2,1,4,19,6,3,160}));commits[0]++;return 1;}
        };
        check(NativeCore.machineEvent((op,x,y,z,dx,dy,dz,q)->{throw new AssertionError("legacy path called");},primitive,NativeCore.XP_BOTTLER,4,20,6,0,0,0,0,0)==1&&commits[0]==1);
        check(NativeCore.machineEvent((op,x,y,z,dx,dy,dz,q)->1,primitive,NativeCore.BLOCK_BREAKER,4,20,6,1,0,0,0,15)==1);
        World w=new World();
        check(NativeCore.abiVersion()==1 && NativeCore.blockCount()==16);
        check("elevator_white".equals(NativeCore.blockName(1)) && NativeCore.blockName(-1)==null);
        check(NativeCore.tick(w,0,1,true,0,20,0,20)==1 && w.moved==30);
        check(NativeCore.tick(w,1,1,true,0,20,0,20)==0);
        check(NativeCore.tick(w,0,2,true,0,30,0,20)==1 && w.moved==20);
        check(NativeCore.tick(w,0,1,true,0,20,0,-1)==-1);
        w.fail=true;
        try { NativeCore.tick(w,0,1,true,0,20,0,20); throw new AssertionError(); }
        catch (IllegalStateException expected) { check("mock failure".equals(expected.getMessage())); }
        final int[] obstacle={1};
        NativeCore.ElevatorHost lift=new NativeCore.ElevatorHost(){
            public int blockAt(int x,int y,int z){return y==20||y==30?1:y>=21&&y<=25?NativeCore.ELEVATOR_OTHER:0;}
            public int obstacle(int x,int y,int z){return obstacle[0];}
            public int canLand(int x,int y,int z){return 1;}
            public int movePlayer(int x,int y,int z){return 1;}
        };
        check(NativeCore.elevatorTick(lift,0,1,true,0,20,0,20,4,false)==0);
        check(NativeCore.elevatorTick(lift,0,1,true,0,20,0,20,5,false)==1);
        obstacle[0]=2;
        check(NativeCore.elevatorTick(lift,0,1,true,0,20,0,20,4,false)==0);
        check(NativeCore.elevatorTick(lift,0,1,true,0,20,0,20,4,true)==1);
        obstacle[0]=0;
        check(NativeCore.elevatorTick(lift,0,1,true,0,20,0,20,0,false)==1);
        check(NativeCore.elevatorRgb(4)==0x6689d3 && NativeCore.elevatorXpCost(21.1,30,.75,false)==6);
        int[] yaws={0,90,180,-90};
        for(int q=0;q<4;q++){
            check(NativeCore.elevatorPlacement(q)==((q+2)&3));
            check(NativeCore.elevatorTurn(q,1)==((q+3)&3));
            check(NativeCore.elevatorTurn(q,0)==((q+1)&3));
            check(NativeCore.elevatorArrivalYaw(36,q)==yaws[q]);
            check(NativeCore.elevatorArrivalYaw(1,q)==360);
        }
        check(NativeCore.registryCount()==57 && NativeCore.blockCount()==16);
        check("fan".equals(NativeCore.registryName(19)) && "tank".equals(NativeCore.registryName(20)) && NativeCore.registryName(58)==null);
        int[] ops = new int[13];
        NativeCore.MachineHost machine = (op,x,y,z,dx,dy,dz,force) -> {
            ops[op]++;
            if (op==NativeCore.AIR_PASSABLE && x==4) return 0;
            if (op==NativeCore.PUSH_CELL) check(force>0 && force<=0.18 && dx==1);
            return 1;
        };
        check(NativeCore.machineRun(machine,17,0,0,0,0,0,0,0,0)==342 && ops[1]==342);
        check(NativeCore.machineRun(machine,18,0,0,0,1,0,0,0,15)==1 && ops[2]==1);
        check(NativeCore.machineRun(machine,18,0,0,0,1,0,0,15,15)==0 && ops[2]==1);
        check(NativeCore.machineRun(machine,19,0,0,0,1,0,0,0,15)==3 && ops[4]==3);
        check(NativeCore.machineRun(machine,19,0,0,0,1,0,0,0,-1)==-1);
        try { NativeCore.machineRun((op,x,y,z,dx,dy,dz,f)->{throw new IllegalStateException("machine failure");},19,0,0,0,1,0,0,0,15); throw new AssertionError(); }
        catch (IllegalStateException expected) { check("machine failure".equals(expected.getMessage())); }
        for (int id=20;id<=27;id++) {
            final int expected=id-15;
            check(NativeCore.machineRun((op,x,y,z,dx,dy,dz,f)->{check(op==expected);return 1;},id,0,0,0,1,0,0,0,(id==22||id==23||id==26)?15:0)==1);
        }
        check(NativeCore.tankQuote(0,0,1,1,17000,1000)==16000);
        check(NativeCore.tankQuote(1,999,2,1,1000,1000)==0);
        check(NativeCore.tankQuote(3,20,2,3,20,20)==20);
        check(NativeCore.tankQuote(3,20,2,1,20,20)==0);
        check(NativeCore.tankQuote(0,-1,1,1,1000,1000)==0);
        check(NativeCore.itemCount()==21 && NativeCore.itemDurability(3)==256);
        check(NativeCore.spongeStick((op,x,y,z,dx,dy,dz,f)->1,0,0,0,17)==17);
        check(NativeCore.spongeStick((op,x,y,z,dx,dy,dz,f)->2,0,0,0,17)==1025);
        double[] v=new double[3], s=new double[12], o=new double[6];
        check(NativeCore.glide(0,-1,0,1,0,false,0,v)==1 && v[1]==-0.052);
        check(NativeCore.pedometer(s,0,0,0,0,0,o)==1);
        check(NativeCore.pedometer(s,1,3,4,0,1,o)==1 && o[0]==5);
        check(NativeCore.graveFind((op,x,y,z,dx,dy,dz,f)->x==1&&y==0&&z==0?1:0,0,0,0,1)==1);
        check(NativeCore.targetSignal(0.125,0,0)==11);
        check(NativeCore.devNullAccept(60,64,20)==4);
        check(NativeCore.cursorCost(64,true)==-1);
        check(NativeCore.paintMix(255,0,0,0)==65535);
        int[] faces={-1,-1,-1,-1,-1,-1}, mix={0,0,0,0,0xff0000,0,0};
        check(NativeCore.canvasPaint(faces,2,0x123456)==1 && faces[2]==0x123456 && faces[1]==-1);
        check(NativeCore.canvasPaint(faces,6,-1)==1 && faces[2]==-1);
        check(NativeCore.canvasPaint(new int[5],2,0)==-1);
        check(NativeCore.paintDip(30,0,false)==24);
        check(NativeCore.mixer(mix,0,1)==1 && NativeCore.mixer(mix,0,2)==1);
        check(NativeCore.mixer(mix,2,0)==1 && mix[5]==300);
        check(NativeCore.mixer(mix,3,300)==1 && mix[6]==1 && NativeCore.mixer(mix,4,0)==1);
        System.out.println("JNI bridge: all assertions passed");
    }
}
