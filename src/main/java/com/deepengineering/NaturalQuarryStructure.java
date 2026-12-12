package com.deepengineering;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;

public final class NaturalQuarryStructure extends Structure {
    public static final MapCodec<NaturalQuarryStructure> CODEC=createCodec(NaturalQuarryStructure::new);
    private static StructureType<NaturalQuarryStructure> TYPE;
    private static StructurePieceType PIECE;
    public NaturalQuarryStructure(Config config){super(config);}
    static void register(){
        TYPE=Registry.register(Registries.STRUCTURE_TYPE,DeepEngineering.id("natural_quarry"),()->CODEC);
        PIECE=Registry.register(Registries.STRUCTURE_PIECE,DeepEngineering.id("quarry_excavation"),Piece::new);
    }
    @Override public StructureType<?> getType(){return TYPE;}
    @Override protected Optional<StructurePosition> getStructurePosition(Context c){
        int x=c.chunkPos().getStartX()+8,z=c.chunkPos().getStartZ()+8;
        boolean rectangular=c.random().nextBoolean();int radius=rectangular?18:23;
        int y=height(c,x,z)-1;
        if(y<c.chunkGenerator().getSeaLevel()+5||y-24<c.world().getBottomY()||y+12>=c.world().getTopY())return Optional.empty();
        for(int dx=-radius;dx<=radius;dx+=radius)for(int dz=-radius;dz<=radius;dz+=radius){
            int h=height(c,x+dx,z+dz)-1;
            if(h<c.chunkGenerator().getSeaLevel()+2||Math.abs(h-y)>8)return Optional.empty();
        }
        BlockPos center=new BlockPos(x,y,z);
        return Optional.of(new StructurePosition(center,collector->collector.addPiece(new Piece(center,radius,rectangular))));
    }
    private static int height(Context c,int x,int z){
        return c.chunkGenerator().getHeight(x,z,Heightmap.Type.WORLD_SURFACE_WG,c.world(),c.noiseConfig());
    }
    public static final class Piece extends StructurePiece {
        private final int radius;private final boolean rectangular;
        Piece(BlockPos center,int r,boolean rect){
            super(PIECE,0,new BlockBox(center.getX()-r,center.getY()-24,center.getZ()-r,center.getX()+r,center.getY()+12,center.getZ()+r));
            radius=r;rectangular=rect;
        }
        Piece(StructureContext c,NbtCompound n){super(PIECE,n);radius=Math.max(1,Math.min(23,n.getInt("Radius")));rectangular=n.getBoolean("Rectangular");}
        @Override protected void writeNbt(StructureContext c,NbtCompound n){n.putInt("Radius",radius);n.putBoolean("Rectangular",rectangular);}
        static int depth(int x,int z,int r,boolean rectangular){
            double distance=rectangular?Math.max(Math.abs(x),Math.abs(z)):Math.hypot(x,z);
            if(distance>r)return 0;
            int depth=Math.min(21,3*(1+(int)((r-distance)/3)));
            if(x>=0&&Math.abs(z)<=2)depth=Math.min(depth,Math.max(1,r-x+1));
            return depth;
        }
        private static boolean natural(BlockState s){
            return s.isAir()||s.isIn(net.minecraft.registry.tag.BlockTags.BASE_STONE_OVERWORLD)||
                s.isIn(net.minecraft.registry.tag.BlockTags.DIRT)||s.isIn(net.minecraft.registry.tag.BlockTags.SAND)||
                s.isOf(Blocks.GRAVEL)||s.isOf(Blocks.CLAY)||s.isOf(Blocks.SNOW)||s.isOf(Blocks.SNOW_BLOCK)||
                s.isOf(Blocks.COAL_ORE)||s.isOf(Blocks.IRON_ORE)||s.isOf(Blocks.COPPER_ORE)||
                s.isOf(Blocks.DEEPSLATE_COAL_ORE)||s.isOf(Blocks.DEEPSLATE_IRON_ORE)||s.isOf(Blocks.DEEPSLATE_COPPER_ORE);
        }
        @Override public void generate(StructureWorldAccess w,StructureAccessor accessor,ChunkGenerator generator,Random random,BlockBox clip,ChunkPos chunk,BlockPos pivot){
            int cx=boundingBox.getMinX()+radius,cz=boundingBox.getMinZ()+radius,y=boundingBox.getMinY()+24;
            // Each invocation touches only its own chunk, so excavation survives chunk boundaries.
            for(int x=Math.max(boundingBox.getMinX(),clip.getMinX());x<=Math.min(boundingBox.getMaxX(),clip.getMaxX());x++)
            for(int z=Math.max(boundingBox.getMinZ(),clip.getMinZ());z<=Math.min(boundingBox.getMaxZ(),clip.getMaxZ());z++){
                int dx=x-cx,dz=z-cz,depth=depth(dx,dz,radius,rectangular);if(depth==0)continue;
                int floor=y-depth;
                int surface=Math.min(y+12,w.getTopY(Heightmap.Type.WORLD_SURFACE_WG,x,z)-1);
                if(surface<=floor)continue;
                boolean safe=true;
                for(int yy=floor;yy<=surface;yy++){
                    BlockState state=w.getBlockState(new BlockPos(x,yy,z));
                    if(!natural(state)||state.hasBlockEntity()||!state.getFluidState().isEmpty()){safe=false;break;}
                }
                if(!safe)continue;
                for(int yy=floor+1;yy<=surface;yy++){
                    BlockPos p=new BlockPos(x,yy,z);
                    if(clip.contains(p))w.setBlockState(p,Blocks.AIR.getDefaultState(),Block.NOTIFY_LISTENERS);
                }
                BlockPos p=new BlockPos(x,floor,z);
                if(clip.contains(p)&&!w.getBlockState(p).isAir()){
                    // Stone benches and a non-falling gravel-like haul road.
                    Block material=dx>=0&&Math.abs(dz)<=2?Blocks.COBBLESTONE:random.nextInt(5)==0?Blocks.ANDESITE:Blocks.STONE;
                    w.setBlockState(p,material.getDefaultState(),Block.NOTIFY_LISTENERS);
                }
            }
        }
    }
}
