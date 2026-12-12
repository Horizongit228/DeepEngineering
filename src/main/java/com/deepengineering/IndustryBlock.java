package com.deepengineering;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public final class IndustryBlock extends BlockWithEntity {
    public static final MapCodec<IndustryBlock> CODEC=createCodec(IndustryBlock::new);
    public static final BooleanProperty ACTIVE=Properties.LIT;
    public static final DirectionProperty FACING=Properties.HORIZONTAL_FACING;
    public IndustryBlock(Settings settings){super(settings);setDefaultState(getStateManager().getDefaultState().with(ACTIVE,false).with(FACING,Direction.NORTH));}
    @Override protected MapCodec<IndustryBlock> getCodec(){return CODEC;}
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> b){b.add(ACTIVE,FACING);}
    @Override public BlockState getPlacementState(ItemPlacementContext c){return getDefaultState().with(FACING,c.getHorizontalPlayerFacing());}
    @Override protected BlockRenderType getRenderType(BlockState s){return BlockRenderType.MODEL;}
    @Override public BlockEntity createBlockEntity(BlockPos p,BlockState s){return new IndustryEntity(p,s);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World w,BlockState s,BlockEntityType<T> t){
        if(w.isClient||s.isOf(DeepEngineering.QUARRY_DEPOT)||s.isOf(DeepEngineering.INDUSTRIAL_SILO))return null;
        return validateTicker(t,DeepEngineering.INDUSTRY_TYPE,IndustryEntity::tick);
    }
    @Override protected ItemActionResult onUseWithItem(ItemStack stack,BlockState s,World w,BlockPos p,PlayerEntity player,Hand hand,BlockHitResult hit){
        if(stack.getItem() instanceof SurveyItem&&w.getBlockEntity(p) instanceof IndustryEntity entity&&entity.isQuarry()){
            if(!w.isClient&&w.canPlayerModifyAt(player,p))SurveyItem.apply(stack,entity,player);
            return ItemActionResult.success(w.isClient);
        }
        return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    @Override protected ActionResult onUse(BlockState s,World w,BlockPos p,PlayerEntity player,BlockHitResult hit){
        if(!w.isClient&&w.getBlockEntity(p) instanceof IndustryEntity entity){
            if(player.isSneaking()){if(!entity.isQuarry())entity.nextPage();player.sendMessage(entity.status(),true);}
            else player.openHandledScreen(entity);
        }
        return ActionResult.success(w.isClient);
    }
    @Override protected void onStateReplaced(BlockState s,World w,BlockPos p,BlockState n,boolean moved){
        if(!s.isOf(n.getBlock())&&!w.isClient&&w.getBlockEntity(p) instanceof IndustryEntity e){ItemScatterer.spawn(w,p,e);w.updateComparators(p,this);}
        super.onStateReplaced(s,w,p,n,moved);
    }
    @Override protected boolean hasComparatorOutput(BlockState s){return true;}
    @Override protected int getComparatorOutput(BlockState s,World w,BlockPos p){return w.getBlockEntity(p) instanceof IndustryEntity e?ScreenHandler.calculateComparatorOutput((net.minecraft.inventory.Inventory)e):0;}
}
