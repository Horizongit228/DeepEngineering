package com.deepengineering;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
final class UtilityNetwork {
    record Port(BlockPos pos,Direction side){}
    private UtilityNetwork(){}
    static List<Port> ports(ServerWorld world,BlockPos start,Block pipe){
        Set<BlockPos> visited=new HashSet<>();Set<Port> found=new LinkedHashSet<>();
        ArrayDeque<BlockPos> queue=new ArrayDeque<>();visited.add(start);queue.add(start);
        while(!queue.isEmpty()){
            BlockPos p=queue.remove();
            for(Direction dir:Direction.values()){
                BlockPos n=p.offset(dir);
                if(n.equals(start)||!world.isChunkLoaded(n)||!world.getWorldBorder().contains(n))continue;
                if(world.getBlockState(n).isOf(pipe)){
                    if(visited.size()<256&&visited.add(n))queue.add(n);
                }else if(!world.getBlockState(n).isAir())found.add(new Port(n,dir.getOpposite()));
            }
        }
        return new ArrayList<>(found);
    }
}
