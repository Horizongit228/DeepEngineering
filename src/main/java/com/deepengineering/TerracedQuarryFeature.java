package com.deepengineering;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

public final class TerracedQuarryFeature extends Feature<DefaultFeatureConfig> {
    public TerracedQuarryFeature(){super(DefaultFeatureConfig.CODEC);}
    static int depthAt(int x,int z,int radius,boolean rectangular){
        double r=rectangular?Math.max(Math.abs(x),Math.abs(z)):Math.sqrt(x*x+z*z);
        if(r>radius)return 0;
        int depth=Math.min(15,3*(1+(int)((radius-r)/3)));
        if(x>=0&&Math.abs(z)<=1)depth=Math.min(depth,Math.max(1,radius-x));
        return depth;
    }
    @Override public boolean generate(FeatureContext<DefaultFeatureConfig> c){
        StructureWorldAccess w=c.getWorld();
        int cx=(c.getOrigin().getX()&~15)+8,cz=(c.getOrigin().getZ()&~15)+8;
        boolean rectangular=c.getRandom().nextBoolean();int radius=rectangular?10:13;
        Heightmap.Type height=w instanceof net.minecraft.server.world.ServerWorld?Heightmap.Type.WORLD_SURFACE:Heightmap.Type.WORLD_SURFACE_WG;
        return carve(w,cx,cz,radius,rectangular,c.getRandom(),height);
    }
    static boolean carve(StructureWorldAccess w,int cx,int cz,int radius,boolean rectangular,net.minecraft.util.math.random.Random random,Heightmap.Type height){
        int center=w.getTopY(height,cx,cz)-1;
        if(center<w.getSeaLevel()+3||center-18<w.getBottomY())return false;
        for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){
            int depth=depthAt(x,z,radius,rectangular);if(depth==0)continue;
            int y=w.getTopY(height,cx+x,cz+z)-1;
            if(Math.abs(y-center)>5||!w.isValidForSetBlock(new BlockPos(cx+x,y,cz+z)))return false;
            BlockState surface=w.getBlockState(new BlockPos(cx+x,y,cz+z));
            if(!surface.isOf(Blocks.GRASS_BLOCK)&&!surface.isOf(Blocks.DIRT)&&!surface.isOf(Blocks.STONE)&&!surface.isOf(Blocks.COARSE_DIRT)&&!surface.isOf(Blocks.SAND)&&!surface.isOf(Blocks.GRAVEL))return false;
            int floor=center-depth;
            for(int yy=floor;yy<=y;yy++){BlockPos p=new BlockPos(cx+x,yy,cz+z);BlockState s=w.getBlockState(p);if(s.hasBlockEntity()||!s.getFluidState().isEmpty()||s.getHardness(w,p)<0)return false;}
        }
        for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){
            int depth=depthAt(x,z,radius,rectangular);if(depth==0)continue;
            int y=w.getTopY(height,cx+x,cz+z)-1,floor=center-depth;
            for(int yy=floor+1;yy<=y;yy++)w.setBlockState(new BlockPos(cx+x,yy,cz+z),Blocks.AIR.getDefaultState(),Block.NOTIFY_LISTENERS);
            BlockPos p=new BlockPos(cx+x,floor,cz+z);
            if(w.getBlockState(p.down()).isSolidBlock(w,p.down())&&floor<=y)w.setBlockState(p,x>=0&&Math.abs(z)<=1?Blocks.GRAVEL.getDefaultState():random.nextInt(5)==0?Blocks.ANDESITE.getDefaultState():Blocks.STONE.getDefaultState(),Block.NOTIFY_LISTENERS);
        }
        return true;
    }
}
