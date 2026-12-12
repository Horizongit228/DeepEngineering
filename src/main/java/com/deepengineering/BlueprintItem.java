package com.deepengineering;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.HopperBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public final class BlueprintItem extends Item {
    private final MachineBlock machine;
    public BlueprintItem(Settings settings, MachineBlock machine) {
        super(settings); this.machine = machine;
    }

    // All five functional blocks are paid for in the crafting recipe.
    // The bottom hopper drains into the adjacent chest; the upper hopper feeds the machine.
    static Map<BlockPos, BlockState> layout(BlockPos origin, Direction facing, MachineBlock machine) {
        Direction right = facing.rotateYClockwise();
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        blocks.put(origin.offset(right), Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, facing));
        blocks.put(origin, Blocks.HOPPER.getDefaultState().with(HopperBlock.FACING, right));
        blocks.put(origin.up(), machine.getDefaultState().with(MachineBlock.FACING, facing));
        blocks.put(origin.up(2), Blocks.HOPPER.getDefaultState().with(HopperBlock.FACING, Direction.DOWN));
        blocks.put(origin.up(3), Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, facing));
        return blocks;
    }

    static boolean deploy(ServerWorld world, BlockPos origin, Direction facing,
                          MachineBlock machine, Predicate<BlockPos> permission) {
        Map<BlockPos, BlockState> blocks = layout(origin, facing, machine);
        for (BlockPos p : blocks.keySet()) {
            if (!world.isInBuildLimit(p) || !world.isChunkLoaded(p) ||
                !world.getWorldBorder().contains(p) || !permission.test(p) ||
                !world.getBlockState(p).isAir() || !world.getOtherEntities(null, new Box(p)).isEmpty()) return false;
        }
        // Avoid joining an unrelated existing chest at the boundary of the design.
        for (var entry : blocks.entrySet()) {
            if (!entry.getValue().isOf(Blocks.CHEST)) continue;
            for (Direction side : new Direction[]{facing.rotateYClockwise(), facing.rotateYCounterclockwise()}) {
                BlockPos neighbor = entry.getKey().offset(side);
                if (!world.isChunkLoaded(neighbor) || world.getBlockState(neighbor).isOf(Blocks.CHEST)) return false;
            }
        }
        // Delay neighbor updates until every block is installed.
        for (var entry : blocks.entrySet()) {
            if (!world.setBlockState(entry.getKey(), entry.getValue(), Block.NOTIFY_LISTENERS)) {
                for (BlockPos p : blocks.keySet()) {
                    if (world.getBlockState(p).equals(blocks.get(p))) world.removeBlock(p, false);
                }
                return false;
            }
        }
        for (var entry : blocks.entrySet()) world.updateNeighborsAlways(entry.getKey(), entry.getValue().getBlock());
        return true;
    }

    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        PlayerEntity player = context.getPlayer();
        if (player == null || !player.getAbilities().allowModifyWorld || context.getSide() != Direction.UP)
            return ActionResult.FAIL;
        if (world.isClient) return ActionResult.SUCCESS;
        BlockPos origin = context.getBlockPos().up();
        if (!(world instanceof ServerWorld server) || !deploy(server, origin, context.getHorizontalPlayerFacing(), machine,
                p -> world.canPlayerModifyAt(player, p))) {
            player.sendMessage(Text.translatable("blueprint.deep_engineering.blocked"), true);
            return ActionResult.FAIL;
        }
        if (!player.getAbilities().creativeMode) context.getStack().decrement(1);
        player.sendMessage(Text.translatable("blueprint.deep_engineering.built"), true);
        return ActionResult.CONSUME;
    }
}
