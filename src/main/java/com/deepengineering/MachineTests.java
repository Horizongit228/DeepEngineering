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

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 270)
    public void shaftClearsThreeByThreeAndInstallsLadder(TestContext context) {
        BlockPos p = new BlockPos(3,3,5), center = new BlockPos(3,2,3);
        context.setBlockState(p, DeepEngineering.SHAFT_SINKER.getDefaultState().with(MachineBlock.FACING, Direction.NORTH));
        context.setBlockState(new BlockPos(3,2,5), Blocks.STONE);
        for (int x=-1;x<=1;x++) for (int z=-1;z<=1;z++) {
            context.setBlockState(center.add(x,0,z), Blocks.STONE);
            context.setBlockState(center.add(x,-1,z), Blocks.BEDROCK);
        }
        MachineEntity machine = (MachineEntity) context.getBlockEntity(p);
        machine.setStack(0, new ItemStack(Items.COAL, 3));
        machine.setStack(1, new ItemStack(Items.LADDER));
        context.waitAndRun(220, () -> {
            for (int x=-1;x<=1;x++) for (int z=-1;z<=1;z++) {
                BlockPos cell=center.add(x,0,z);
                context.assertTrue(context.getBlockState(cell).isOf(x==0 && z==1 ? Blocks.LADDER : Blocks.AIR), "Shaft layer incomplete");
                context.assertTrue(context.getBlockState(cell.down()).isOf(Blocks.BEDROCK), "Bedrock destroyed");
            }
            context.assertTrue(machine.getStack(2).isOf(Items.COBBLESTONE) && machine.getStack(2).getCount()==9, "Missing shaft output");
            context.assertTrue(machine.getStack(1).isEmpty(), "Ladder was not consumed");
            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 85)
    public void shaftStopsAtObstacle(TestContext context) {
        BlockPos p = new BlockPos(3,3,5), center = new BlockPos(3,2,3);
        context.setBlockState(p, DeepEngineering.SHAFT_SINKER.getDefaultState().with(MachineBlock.FACING, Direction.NORTH));
        context.setBlockState(center, Blocks.CHEST);
        context.setBlockState(center.add(-1,0,-1), Blocks.STONE);
        MachineEntity machine = (MachineEntity) context.getBlockEntity(p);
        machine.setStack(0, new ItemStack(Items.COAL, 3));
        context.waitAndRun(65, () -> {
            context.assertTrue(context.getBlockState(center).isOf(Blocks.CHEST), "Protected block entity removed");
            context.assertTrue(context.getBlockState(center.add(-1,0,-1)).isOf(Blocks.STONE), "Excavated an obstructed layer");
            context.assertTrue(machine.getStack(0).getCount()==3, "Fuel consumed on obstruction");
            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 100)
    public void chargeDetonatesAfterFuse(TestContext context) {
        BlockPos p = new BlockPos(3,3,3);
        context.setBlockState(p, DeepEngineering.LIGHT_CHARGE);
        context.setBlockState(p.east(), Blocks.WHITE_WOOL);
        BlockPos absolute = context.getAbsolutePos(p);
        context.assertTrue(DeepEngineering.LIGHT_CHARGE.prime(context.getWorld(), absolute), "Could not prime charge");
        context.assertTrue(context.getBlockState(p).get(IndustrialTntBlock.LIT), "Fuse is not active");
        context.waitAndRun(15, () -> context.assertTrue(context.getBlockState(p).isOf(DeepEngineering.LIGHT_CHARGE), "Fuse too short"));
        context.waitAndRun(70, () -> {
            context.assertTrue(context.getBlockState(p).isAir(), "Charge failed to detonate");
            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 110)
    public void redstonePrimesQuarryTnt(TestContext context) {
        BlockPos p = new BlockPos(3,3,3);
        context.setBlockState(p, DeepEngineering.QUARRY_TNT);
        context.setBlockState(p.east(), Blocks.REDSTONE_BLOCK);
        context.waitAndRun(5, () -> context.assertTrue(context.getBlockState(p).get(IndustrialTntBlock.LIT), "Redstone did not ignite TNT"));
        context.waitAndRun(85, () -> {
            context.assertTrue(context.getBlockState(p).isAir(), "TNT failed to detonate");
            context.complete();
        });
    }
}
