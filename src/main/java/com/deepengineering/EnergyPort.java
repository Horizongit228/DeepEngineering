package com.deepengineering;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import team.reborn.energy.api.EnergyStorage;

// A transaction-aware adapter over the existing DE buffer; no second energy balance.
final class EnergyPort extends SnapshotParticipant<Integer> implements EnergyStorage {
    private final IntSupplier read,capacity;
    private final IntConsumer write;
    private final Runnable changed;
    private final boolean input,output;
    EnergyPort(IntSupplier read,IntConsumer write,IntSupplier capacity,boolean input,boolean output,Runnable changed){
        this.read=read;this.write=write;this.capacity=capacity;this.input=input;this.output=output;this.changed=changed;
    }
    @Override public long insert(long max,TransactionContext tx){
        if(!input||max<=0)return 0;int moved=(int)Math.min(max,Math.max(0,capacity.getAsInt()-read.getAsInt()));
        if(moved>0){updateSnapshots(tx);write.accept(read.getAsInt()+moved);}return moved;
    }
    @Override public long extract(long max,TransactionContext tx){
        if(!output||max<=0)return 0;int moved=(int)Math.min(max,read.getAsInt());
        if(moved>0){updateSnapshots(tx);write.accept(read.getAsInt()-moved);}return moved;
    }
    @Override public long getAmount(){return read.getAsInt();}
    @Override public long getCapacity(){return capacity.getAsInt();}
    @Override public boolean supportsInsertion(){return input;}
    @Override public boolean supportsExtraction(){return output;}
    @Override protected Integer createSnapshot(){return read.getAsInt();}
    @Override protected void readSnapshot(Integer n){write.accept(n);}
    @Override protected void onFinalCommit(){changed.run();}
}
