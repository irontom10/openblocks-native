/* SPDX-License-Identifier: GPL-2.0-only */
package org.openblocks.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.openblocks.nativecore.NativeCore;

/** Caller-owned persistent state. Capacity and quantization are native rules. */
final class TankEntity extends BlockEntity {
    static final int WATER=1, LAVA=2, XP=3;
    private int fluid, amount;
    TankEntity(BlockPos pos, BlockState state) { super(OpenBlocksMod.tankType.get(),pos,state); }
    int fluid() { return fluid; }
    int amount() { return amount; }
    int quote(int op,int type,int count,int quantum) {
        return NativeCore.tankQuote(fluid,amount,op,type,count,quantum);
    }
    int change(int op,int type,int count,int quantum) {
        int n=quote(op,type,count,quantum);
        if(n==0) return 0;
        if(op==1) { fluid=type; amount+=n; }
        else { amount-=n; if(amount==0) fluid=0; }
        setChanged();
        return n;
    }
    int transferTo(TankEntity to,int limit) {
        if(to==this||fluid==0) return 0;
        int type=fluid;
        int n=to.quote(1,type,quote(2,type,limit,1),1);
        if(n==0) return 0;
        // No world callbacks or concurrent mutation between these operations.
        change(2,type,n,n); to.change(1,type,n,n);
        return n;
    }
    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out); out.putInt("ob_version",1); out.putInt("ob_fluid",fluid); out.putInt("ob_amount",amount);
    }
    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        fluid=0; amount=0;
        if(in.getIntOr("ob_version",0)!=1) return;
        int f=in.getIntOr("ob_fluid",0), n=in.getIntOr("ob_amount",0);
        if(f>=WATER && f<=XP && n>0 && NativeCore.tankQuote(0,0,1,f,n,n)==n) { fluid=f; amount=n; }
    }
}
