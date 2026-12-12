package com.deepengineering;

import java.util.ArrayDeque;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public final class PipeEntity extends BlockEntity {
    private int rotation;
    public PipeEntity(BlockPos p,BlockState s){super(DeepEngineering.PIPE_TYPE,p,s);}
    private record Destination(Storage<ItemVariant> inv,BlockPos pipe){}
    private static int[] slots(Inventory inv,Direction side){return inv instanceof SidedInventory s?s.getAvailableSlots(side):IntStream.range(0,inv.size()).toArray();}
    public static void tick(World world,BlockPos p,BlockState s,PipeEntity e){
        if(!(world instanceof ServerWorld w)||w.isReceivingRedstonePower(p))return;
        boolean fast=s.isOf(DeepEngineering.EXPRESS_PIPE);
        if(Math.floorMod(w.getTime()+p.asLong(),fast?4:8)!=0)return;
        e.transfer(w,p,s.get(PipeBlock.FACING),fast?8:1);
    }
    private void transfer(ServerWorld w,BlockPos p,Direction facing,int amount){
        BlockPos sourcePos=p.offset(facing.getOpposite());
        if(!w.isChunkLoaded(sourcePos))return;
        Storage<ItemVariant> source=ItemStorage.SIDED.find(w,sourcePos,facing);
        if(source==null||!source.supportsExtraction())return;
        Map<BlockPos,BlockPos> parent=new HashMap<>();ArrayDeque<BlockPos> queue=new ArrayDeque<>();List<Destination> destinations=new ArrayList<>();
        parent.put(p,p);queue.add(p);
        while(!queue.isEmpty()&&parent.size()<=256){
            BlockPos here=queue.remove();
            for(Direction dir:Direction.values()){
                BlockPos next=here.offset(dir);
                if(next.equals(sourcePos)||!w.isChunkLoaded(next))continue;
                BlockState state=w.getBlockState(next);
                if(state.isOf(DeepEngineering.ITEM_PIPE)){
                    if(parent.size()<256&&!parent.containsKey(next)){parent.put(next,here);queue.add(next);}
                }else if(!(state.getBlock() instanceof PipeBlock)&&!state.isAir()){
                    Storage<ItemVariant> inv=ItemStorage.SIDED.find(w,next,dir.getOpposite());
                    if(inv!=null&&inv!=source&&inv.supportsInsertion())destinations.add(new Destination(inv,here));
                }
            }
        }
        if(destinations.isEmpty())return;
        List<StorageView<ItemVariant>> input=new ArrayList<>();
        for(StorageView<ItemVariant> view:source)if(!view.isResourceBlank()&&view.getAmount()>0)input.add(view);
        if(input.isEmpty())return;
        for(int j=0;j<input.size();j++){
            StorageView<ItemVariant> view=input.get((rotation+j)%input.size());
            ItemVariant item=view.getResource();
            for(Destination destination:destinations){
                try(Transaction tx=Transaction.openOuter()){
                    long moved=destination.inv.insert(item,Math.min(amount,view.getAmount()),tx);
                    if(moved<=0||view.extract(item,moved,tx)!=moved)continue;
                    tx.commit();rotation=(rotation+j+1)%input.size();
                    ItemStack taken=item.toStack((int)moved);
                    BlockPos cursor=destination.pipe;int count=0;
                    while(cursor!=null&&count++<256){
                        if(count%3==1||cursor.equals(p))w.spawnParticles(new ItemStackParticleEffect(ParticleTypes.ITEM,taken),
                            cursor.getX()+.5,cursor.getY()+.5,cursor.getZ()+.5,1,0,0,0,0);
                        if(cursor.equals(p))break;cursor=parent.get(cursor);
                    }
                    return;
                }
            }
        }
    }
}
