package com.deepengineering;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

public final class QuarryBlueprintItem extends Item {
    private final IndustryBlock quarry;private final int width;
    public QuarryBlueprintItem(Settings s,IndustryBlock quarry,int width){super(s);this.quarry=quarry;this.width=width;}
    static Map<BlockPos,BlockState> layout(BlockPos p,Direction front,IndustryBlock machine){
        Direction right=front.rotateYClockwise();Map<BlockPos,BlockState> map=new LinkedHashMap<>();
        for(int i=0;i<3;i++)map.put(p.offset(right,i).down(),net.minecraft.registry.Registries.BLOCK.get(DeepEngineering.id("machine_casing")).getDefaultState());
        map.put(p,machine.getDefaultState().with(IndustryBlock.FACING,front));
        map.put(p.offset(right),DeepEngineering.EXPRESS_PIPE.getDefaultState().with(PipeBlock.FACING,right));
        map.put(p.offset(right,2),DeepEngineering.QUARRY_DEPOT.getDefaultState().with(IndustryBlock.FACING,front));
        return map;
    }
    private static boolean clear(ServerWorld w,Map<BlockPos,BlockState> map,Predicate<BlockPos> permission){
        for(BlockPos p:map.keySet())if(!w.isInBuildLimit(p)||!w.isChunkLoaded(p)||!w.getWorldBorder().contains(p)||
            !permission.test(p)||!w.getBlockState(p).isAir()||!w.getOtherEntities(null,new Box(p)).isEmpty())return false;
        return true;
    }
    static boolean deploy(ServerWorld w,BlockPos anchor,Direction front,IndustryBlock machine,int width,Predicate<BlockPos> permission){
        Direction right=front.rotateYClockwise();
        BlockPos first=anchor.offset(front,2),last=first.offset(front,width-1).offset(right,width-1);
        int minX=Math.min(first.getX(),last.getX()),maxX=Math.max(first.getX(),last.getX());
        int minZ=Math.min(first.getZ(),last.getZ()),maxZ=Math.max(first.getZ(),last.getZ());
        int top=w.getBottomY();
        for(int x=minX;x<=maxX;x++)for(int z=minZ;z<=maxZ;z++){
            BlockPos p=new BlockPos(x,anchor.getY(),z);
            if(!w.isChunkLoaded(p)||!w.getWorldBorder().contains(p))return false;
            top=Math.max(top,w.getTopY(Heightmap.Type.WORLD_SURFACE,x,z)-1);
        }
        // Work from the clicked level in underground spaces; on hills include all surface blocks.
        top=Math.min(top,Math.min(w.getTopY()-1,anchor.getY()+16));
        int bottom=w.getBottomY();
        if(top<bottom)return false;
        Map<BlockPos,BlockState> map=null;BlockPos controller=null;
        for(int lift=1;lift<=12;lift++){
            BlockPos p=anchor.up(lift+1);Map<BlockPos,BlockState> candidate=layout(p,front,machine);
            if(clear(w,candidate,permission)){map=candidate;controller=p;break;}
        }
        if(map==null)return false;
        int[] points={minX,minZ,maxX,maxZ};
        if(QuarryArea.create(points,width)==null)return false;
        boolean success=false;
        try{
            for(var entry:map.entrySet())if(!w.setBlockState(entry.getKey(),entry.getValue(),Block.NOTIFY_LISTENERS))return false;
            if(!(w.getBlockEntity(controller) instanceof IndustryEntity q)||!q.configure(points,top,bottom))return false;
            for(var entry:map.entrySet()){
                BlockPos p=entry.getKey();
                BlockState state=w.getBlockState(p);
                w.updateNeighborsAlways(p,state.getBlock());
            }
            success=true;return true;
        }finally{
            if(!success)for(var entry:map.entrySet())if(w.getBlockState(entry.getKey()).isOf(entry.getValue().getBlock()))w.removeBlock(entry.getKey(),false);
        }
    }
    @Override public ActionResult useOnBlock(ItemUsageContext ctx){
        PlayerEntity player=ctx.getPlayer();if(player==null||!player.getAbilities().allowModifyWorld)return ActionResult.FAIL;
        if(ctx.getWorld().isClient)return ActionResult.SUCCESS;
        if(!(ctx.getWorld() instanceof ServerWorld w)||!deploy(w,ctx.getBlockPos(),ctx.getHorizontalPlayerFacing(),quarry,width,p->w.canPlayerModifyAt(player,p))){
            player.sendMessage(Text.translatable("blueprint.deep_engineering.blocked"),true);return ActionResult.FAIL;
        }
        if(!player.getAbilities().creativeMode)ctx.getStack().decrement(1);
        player.sendMessage(Text.translatable("blueprint.deep_engineering.quarry_built",width,width),true);return ActionResult.CONSUME;
    }
}
