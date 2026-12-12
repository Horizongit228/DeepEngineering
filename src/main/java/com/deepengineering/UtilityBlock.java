package com.deepengineering;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ItemUsage;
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

public final class UtilityBlock extends BlockWithEntity {
    public static final MapCodec<UtilityBlock> CODEC=createCodec(UtilityBlock::new);
    public static final BooleanProperty ACTIVE=Properties.LIT;
    public static final DirectionProperty FACING=Properties.FACING;
    public UtilityBlock(Settings s){super(s);setDefaultState(getStateManager().getDefaultState().with(ACTIVE,false).with(FACING,Direction.NORTH));}
    @Override protected MapCodec<UtilityBlock> getCodec(){return CODEC;}
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> b){b.add(ACTIVE,FACING);}
    @Override public BlockState getPlacementState(ItemPlacementContext c){return getDefaultState().with(FACING,c.getPlayerLookDirection());}
    @Override protected BlockRenderType getRenderType(BlockState s){return BlockRenderType.MODEL;}
    @Override public BlockEntity createBlockEntity(BlockPos p,BlockState s){return new UtilityEntity(p,s);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World w,BlockState s,BlockEntityType<T> t){
        return w.isClient||s.isOf(DeepEngineering.FLUID_TANK)?null:validateTicker(t,DeepEngineering.UTILITY_TYPE,UtilityEntity::tick);
    }
    @Override protected ItemActionResult onUseWithItem(ItemStack stack,BlockState s,World w,BlockPos p,PlayerEntity player,Hand hand,BlockHitResult hit){
        if(s.isOf(DeepEngineering.FLUID_TANK)&&(stack.isOf(Items.BUCKET)||stack.isOf(Items.WATER_BUCKET)||stack.isOf(Items.LAVA_BUCKET))){
            if(!w.isClient&&w.canPlayerModifyAt(player,p)&&w.getBlockEntity(p) instanceof UtilityEntity tank){
                if(stack.isOf(Items.BUCKET)){
                    int type=tank.fluidType();if(type!=0&&tank.drainBucket()){
                        player.setStackInHand(hand,ItemUsage.exchangeStack(stack,player,new ItemStack(type==1?Items.WATER_BUCKET:Items.LAVA_BUCKET)));
                    }
                }else{
                    int type=stack.isOf(Items.WATER_BUCKET)?1:2;
                    if(tank.fillBucket(type))player.setStackInHand(hand,ItemUsage.exchangeStack(stack,player,new ItemStack(Items.BUCKET)));
                }
                player.sendMessage(tank.status(),true);
            }
            return ItemActionResult.success(w.isClient);
        }
        return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    @Override protected ActionResult onUse(BlockState s,World w,BlockPos p,PlayerEntity player,BlockHitResult hit){
        if(!w.isClient&&w.getBlockEntity(p) instanceof UtilityEntity e){
            if(e.isTank()||player.isSneaking())player.sendMessage(e.status(),true);
            else player.openHandledScreen(e);
        }
        return ActionResult.success(w.isClient);
    }
    @Override protected void onStateReplaced(BlockState s,World w,BlockPos p,BlockState n,boolean moved){
        if(!s.isOf(n.getBlock())&&!w.isClient&&w.getBlockEntity(p) instanceof UtilityEntity e)ItemScatterer.spawn(w,p,e);
        super.onStateReplaced(s,w,p,n,moved);
    }
}
