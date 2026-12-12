package com.deepengineering;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

final class UtilityNetwork {
    private UtilityNetwork(){}
    static List<BlockEntity> endpoints(ServerWorld world,BlockPos start,Block pipe){
        Set<BlockPos> visited=new HashSet<>(),found=new HashSet<>();
        ArrayDeque<BlockPos> queue=new ArrayDeque<>();List<BlockEntity> result=new ArrayList<>();
        visited.add(start);queue.add(start);
        while(!queue.isEmpty()){
            BlockPos p=queue.remove();
            for(Direction dir:Direction.values()){
                BlockPos n=p.offset(dir);
                if(n.equals(start)||!world.isChunkLoaded(n)||!world.getWorldBorder().contains(n))continue;
                if(world.getBlockState(n).isOf(pipe)){
                    if(visited.size()<256&&visited.add(n))queue.add(n);
                }else if(found.add(n)&&world.getBlockEntity(n)!=null)result.add(world.getBlockEntity(n));
            }
        }
        return result;
    }
}
