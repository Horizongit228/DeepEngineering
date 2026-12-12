package com.deepengineering;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.block.ShapeContext;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;

public final class IndustrialTntBlock extends Block {
    public static final BooleanProperty LIT = Properties.LIT;
    public static final MapCodec<IndustrialTntBlock> CODEC = RecordCodecBuilder.mapCodec(instance ->
        instance.group(createSettingsCodec(), Codec.FLOAT.fieldOf("power").forGetter(b -> b.power),
            Codec.INT.fieldOf("fuse").forGetter(b -> b.fuse), Codec.BOOL.fieldOf("small").forGetter(b -> b.small))
            .apply(instance, IndustrialTntBlock::new));
    private static final VoxelShape CHARGE_SHAPE = Block.createCuboidShape(4, 0, 4, 12, 12, 12);
    private final float power;
    private final int fuse;
    private final boolean small;

    public IndustrialTntBlock(Settings settings, float power, int fuse, boolean small) {
        super(settings);
        this.power = power; this.fuse = fuse; this.small = small;
        setDefaultState(getStateManager().getDefaultState().with(LIT, false));
    }
    @Override public MapCodec<IndustrialTntBlock> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(LIT); }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return small ? CHARGE_SHAPE : super.getOutlineShape(state, world, pos, context);
    }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return getOutlineShape(state, world, pos, context);
    }

    public boolean prime(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (world.isClient || !state.isOf(this) || state.get(LIT)) return false;
        if (!world.setBlockState(pos, state.with(LIT, true), Block.NOTIFY_ALL)) return false;
        world.scheduleBlockTick(pos, this, fuse);
        world.playSound(null, pos, SoundEvents.ENTITY_TNT_PRIMED, SoundCategory.BLOCKS, 1.0f, 1.0f);
        return true;
    }
    @Override protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!oldState.isOf(this) && world.isReceivingRedstonePower(pos)) prime(world, pos);
    }
    @Override protected void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        if (world.isReceivingRedstonePower(pos)) prime(world, pos);
    }
    @Override protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!stack.isOf(Items.FLINT_AND_STEEL) && !stack.isOf(Items.FIRE_CHARGE))
            return super.onUseWithItem(stack, state, world, pos, player, hand, hit);
        if (!state.get(LIT) && !world.isClient && prime(world, pos)) {
            if (!player.getAbilities().creativeMode) {
                if (stack.isOf(Items.FLINT_AND_STEEL)) stack.damage(1, player, LivingEntity.getSlotForHand(hand));
                else stack.decrement(1);
            }
        }
        return ItemActionResult.success(world.isClient);
    }
    @Override protected void onProjectileHit(World world, BlockState state, BlockHitResult hit, ProjectileEntity projectile) {
        if (!world.isClient && projectile.isOnFire() && projectile.canModifyAt(world, hit.getBlockPos())) prime(world, hit.getBlockPos());
    }
    @Override protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!state.get(LIT)) return;
        world.removeBlock(pos, false);
        world.createExplosion(null, pos.getX()+0.5, pos.getY()+0.5, pos.getZ()+0.5, power, false, World.ExplosionSourceType.TNT);
    }
    @Override public boolean shouldDropItemsOnExplosion(Explosion explosion) { return false; }
    @Override public void onDestroyedByExplosion(World world, BlockPos pos, Explosion explosion) {
        // Queue a delayed chain reaction rather than recursively exploding in the current blast.
        if (!world.isClient && world.getBlockState(pos).isAir()) {
            world.setBlockState(pos, getDefaultState().with(LIT, true), Block.NOTIFY_ALL);
            world.scheduleBlockTick(pos, this, Math.max(10, fuse / 4));
        }
    }
    @Override public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (state.get(LIT)) world.addParticle(ParticleTypes.SMOKE, pos.getX()+0.5, pos.getY()+(small ? 0.8 : 1.05), pos.getZ()+0.5, 0, 0.03, 0);
    }
}
