package com.deepengineering;

import java.util.ArrayDeque;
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
    private record Destination(Inventory inv,Direction side,BlockPos pipe){}
    private static int[] slots(Inventory inv,Direction side){return inv instanceof SidedInventory s?s.getAvailableSlots(side):IntStream.range(0,inv.size()).toArray();}
    public static void tick(World world,BlockPos p,BlockState s,PipeEntity e){
        if(!(world instanceof ServerWorld w)||w.isReceivingRedstonePower(p))return;
        boolean fast=s.isOf(DeepEngineering.EXPRESS_PIPE);
        if(Math.floorMod(w.getTime()+p.asLong(),fast?4:8)!=0)return;
        e.transfer(w,p,s.get(PipeBlock.FACING),fast?8:1);
    }
    private void transfer(ServerWorld w,BlockPos p,Direction facing,int amount){
        BlockPos sourcePos=p.offset(facing.getOpposite());
        if(!w.isChunkLoaded(sourcePos)||!(w.getBlockEntity(sourcePos) instanceof Inventory source))return;
        int[] input=slots(source,facing);if(input.length==0||source.isEmpty())return;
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
                }else if(!(state.getBlock() instanceof PipeBlock)&&w.getBlockEntity(next) instanceof Inventory inv&&inv!=source){
                    destinations.add(new Destination(inv,dir.getOpposite(),here));
                }
            }
        }
        if(destinations.isEmpty())return;
        for(int j=0;j<input.length;j++){
            int slot=input[(rotation+j)%input.length];ItemStack stack=source.getStack(slot);
            if(stack.isEmpty()||source instanceof SidedInventory si&&!si.canExtract(slot,stack,facing))continue;
            for(Destination destination:destinations){
                Inventory inv=destination.inv;Direction side=destination.side;
                for(int out:slots(inv,side)){
                    if(!inv.isValid(out,stack)||inv instanceof SidedInventory si&&!si.canInsert(out,stack,side))continue;
                    ItemStack target=inv.getStack(out);
                    if(!target.isEmpty()&&!ItemStack.areItemsAndComponentsEqual(target,stack))continue;
                    int max=Math.min(inv.getMaxCountPerStack(),stack.getMaxCount()),move=Math.min(Math.min(amount,stack.getCount()),max-target.getCount());
                    if(move<=0)continue;
                    ItemStack taken=source.removeStack(slot,move);if(taken.isEmpty())return;
                    if(target.isEmpty())inv.setStack(out,taken);else{target.increment(taken.getCount());inv.markDirty();}
                    source.markDirty();rotation=(rotation+j+1)%input.length;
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
