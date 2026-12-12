package com.deepengineering;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

public final class PipeBlock extends BlockWithEntity {
    public static final MapCodec<PipeBlock> CODEC=createCodec(PipeBlock::new);
    public static final DirectionProperty FACING=Properties.FACING;
    private static final BooleanProperty[] CONNECTIONS={Properties.DOWN,Properties.UP,Properties.NORTH,Properties.SOUTH,Properties.WEST,Properties.EAST};
    private static final VoxelShape CORE=Block.createCuboidShape(5,5,5,11,11,11);
    private static final VoxelShape[] ARMS={Block.createCuboidShape(5,0,5,11,5,11),Block.createCuboidShape(5,11,5,11,16,11),Block.createCuboidShape(5,5,0,11,11,5),Block.createCuboidShape(5,5,11,11,11,16),Block.createCuboidShape(0,5,5,5,11,11),Block.createCuboidShape(11,5,5,16,11,11)};
    public PipeBlock(Settings settings){super(settings);BlockState s=getStateManager().getDefaultState().with(FACING,Direction.NORTH);for(BooleanProperty p:CONNECTIONS)s=s.with(p,false);setDefaultState(s);}
    public static boolean extractor(BlockState s){return s.isOf(DeepEngineering.EXTRACTION_PIPE)||s.isOf(DeepEngineering.EXPRESS_PIPE);}
    @Override protected MapCodec<PipeBlock> getCodec(){return CODEC;}
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> b){b.add(FACING);b.add(CONNECTIONS);}
    private static boolean connects(BlockState s){return s.getBlock() instanceof PipeBlock||s.hasBlockEntity();}
    @Override public BlockState getPlacementState(ItemPlacementContext c){
        BlockState s=getDefaultState().with(FACING,c.getSide());
        for(Direction dir:Direction.values())s=s.with(CONNECTIONS[dir.getId()],connects(c.getWorld().getBlockState(c.getBlockPos().offset(dir))));return s;
    }
    @Override protected BlockState getStateForNeighborUpdate(BlockState s,Direction dir,BlockState neighbor,WorldAccess w,BlockPos p,BlockPos np){return s.with(CONNECTIONS[dir.getId()],connects(neighbor));}
    @Override protected VoxelShape getOutlineShape(BlockState s,BlockView w,BlockPos p,ShapeContext c){
        VoxelShape shape=CORE;for(Direction dir:Direction.values())if(s.get(CONNECTIONS[dir.getId()]))shape=VoxelShapes.union(shape,ARMS[dir.getId()]);return shape;
    }
    @Override protected VoxelShape getCollisionShape(BlockState s,BlockView w,BlockPos p,ShapeContext c){return getOutlineShape(s,w,p,c);}
    @Override protected BlockRenderType getRenderType(BlockState s){return BlockRenderType.MODEL;}
    @Override public BlockEntity createBlockEntity(BlockPos p,BlockState s){return new PipeEntity(p,s);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World w,BlockState s,BlockEntityType<T> t){return w.isClient||!extractor(s)?null:validateTicker(t,DeepEngineering.PIPE_TYPE,PipeEntity::tick);}
}
