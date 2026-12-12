package com.deepengineering;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class MachineTests implements FabricGameTest {
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 150)
    public void basicDrillMinesRealBlock(TestContext context) {
        BlockPos drill = new BlockPos(3,3,3), target = new BlockPos(3,2,2);
        context.setBlockState(drill, DeepEngineering.BASIC_DRILL.getDefaultState().with(MachineBlock.FACING, Direction.NORTH));
        context.setBlockState(target, Blocks.STONE);
        context.setBlockState(target.down(), Blocks.BEDROCK);
        MachineEntity machine = (MachineEntity) context.getBlockEntity(drill);
        machine.setStack(0, new ItemStack(Items.COAL));
        context.waitAndRun(120, () -> {
            context.assertTrue(context.getBlockState(target).isAir(), "Drill did not remove stone");
            context.assertTrue(machine.getStack(1).isOf(Items.COBBLESTONE), "Cobblestone missing from output");
            context.assertTrue(machine.getStack(0).isEmpty(), "Fuel was not consumed");
            context.assertTrue(context.getBlockState(target.down()).isOf(Blocks.BEDROCK), "Bedrock was removed");
            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 120)
    public void crusherDoublesOre(TestContext context) {
        BlockPos p = new BlockPos(3,2,3);
        context.setBlockState(p, DeepEngineering.CRUSHER);
        MachineEntity machine = (MachineEntity) context.getBlockEntity(p);
        machine.setStack(0, new ItemStack(Items.COAL));
        machine.setStack(1, new ItemStack(DeepEngineering.ITEMS.get("raw_tin")));
        context.waitAndRun(100, () -> {
            context.assertTrue(machine.getStack(1).isEmpty(), "Input was not consumed");
            context.assertTrue(machine.getStack(2).isOf(DeepEngineering.ITEMS.get("crushed_tin"))
                && machine.getStack(2).getCount() == 2, "Crusher did not produce two crushed ore");
            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 140)
    public void noFuelNoMining(TestContext context) {
        BlockPos drill = new BlockPos(3,3,3), target = new BlockPos(3,2,2);
        context.setBlockState(drill, DeepEngineering.BASIC_DRILL.getDefaultState().with(MachineBlock.FACING, Direction.NORTH));
        context.setBlockState(target, Blocks.STONE);
        context.waitAndRun(120, () -> {
            context.assertTrue(context.getBlockState(target).isOf(Blocks.STONE), "Drill mined without fuel");
            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 90)
    public void advancedDrillMinesTungsten(TestContext context) {
        BlockPos p = new BlockPos(3,3,3), target = new BlockPos(3,2,2);
        context.setBlockState(p, DeepEngineering.ADVANCED_DRILL.getDefaultState().with(MachineBlock.FACING, Direction.NORTH));
        context.setBlockState(target, net.minecraft.registry.Registries.BLOCK.get(DeepEngineering.id("deepslate_tungsten_ore")));
        context.setBlockState(target.down(), Blocks.BEDROCK);
        MachineEntity machine = (MachineEntity) context.getBlockEntity(p);
        machine.setStack(0, new ItemStack(Items.CHARCOAL));
        context.waitAndRun(60, () -> {
            context.assertTrue(context.getBlockState(target).isAir(), "Advanced drill did not mine tungsten");
            context.assertTrue(machine.getStack(1).isOf(DeepEngineering.ITEMS.get("raw_tungsten")), "Tungsten drop missing");
            context.complete();
        });
    }
}
