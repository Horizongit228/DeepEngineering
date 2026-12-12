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

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 200)
    public void blueprintBuildsWorkingCrusherLine(TestContext context) {
        BlockPos p = new BlockPos(3,2,3);
        BlockPos origin = context.getAbsolutePos(p);
        context.assertTrue(BlueprintItem.deploy(context.getWorld(), origin, Direction.NORTH,
            DeepEngineering.CRUSHER, pos -> true), "Blueprint placement failed");
        context.assertTrue(context.getBlockState(p.up()).isOf(DeepEngineering.CRUSHER), "Missing crusher");
        context.assertTrue(context.getBlockState(p).isOf(Blocks.HOPPER), "Missing extraction hopper");
        var input = (net.minecraft.block.entity.ChestBlockEntity) context.getBlockEntity(p.up(3));
        input.setStack(0, new ItemStack(Items.COAL));
        input.setStack(1, new ItemStack(DeepEngineering.ITEMS.get("raw_tin")));
        context.waitAndRun(170, () -> {
            var output = (net.minecraft.block.entity.ChestBlockEntity) context.getBlockEntity(p.east());
            int count=0;
            for (int i=0;i<output.size();i++) if (output.getStack(i).isOf(DeepEngineering.ITEMS.get("crushed_tin")))
                count+=output.getStack(i).getCount();
            context.assertTrue(count==2, "Automated line failed to transfer two crushed ore to chest");
            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 20)
    public void blueprintRejectsObstructedSpace(TestContext context) {
        BlockPos p = new BlockPos(3,2,3);
        context.setBlockState(p.up(2), Blocks.STONE);
        context.assertTrue(!BlueprintItem.deploy(context.getWorld(), context.getAbsolutePos(p), Direction.NORTH,
            DeepEngineering.BASIC_DRILL, pos -> true), "Built through existing block");
        context.assertTrue(context.getBlockState(p).isAir(), "Partial construction");
        context.assertTrue(context.getBlockState(p.up(2)).isOf(Blocks.STONE), "Obstruction removed");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 170)
    public void blueprintDrillProducesCobblestone(TestContext context) {
        BlockPos p = new BlockPos(3,2,3), target=p.north();
        context.setBlockState(target, Blocks.STONE);
        context.setBlockState(target.down(), Blocks.BEDROCK);
        context.assertTrue(BlueprintItem.deploy(context.getWorld(), context.getAbsolutePos(p), Direction.NORTH,
            DeepEngineering.BASIC_DRILL, pos -> true), "Drill blueprint failed");
        var input = (net.minecraft.block.entity.ChestBlockEntity) context.getBlockEntity(p.up(3));
        input.setStack(0, new ItemStack(Items.COAL));
        context.waitAndRun(150, () -> {
            context.assertTrue(context.getBlockState(target).isAir(), "Blueprint drill did not mine");
            var output = (net.minecraft.block.entity.ChestBlockEntity) context.getBlockEntity(p.east());
            context.assertTrue(output.getStack(0).isOf(Items.COBBLESTONE), "Drill output not in chest");
            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 100)
    public void polygonQuarryHonorsConcaveBoundary(TestContext c){
        BlockPos p=new BlockPos(1,3,1),origin=new BlockPos(3,3,3);
        c.setBlockState(p,DeepEngineering.MEGA_QUARRY);
        for(int x=0;x<3;x++)for(int z=0;z<3;z++)c.setBlockState(origin.add(x,0,z),Blocks.STONE);
        BlockPos a=c.getAbsolutePos(origin);IndustryEntity q=(IndustryEntity)c.getBlockEntity(p);
        int x=a.getX(),z=a.getZ(),y=a.getY();
        c.assertTrue(q.configure(new int[]{x,z,x+2,z,x+2,z+1,x+1,z+1,x+1,z+2,x,z+2},y,y),"Polygon rejected");
        q.setStack(0,new ItemStack(Items.COAL,2));
        c.waitAndRun(60,()->{
            c.assertTrue(c.getBlockState(origin).isAir(),"Inside block not mined");
            c.assertTrue(c.getBlockState(origin.add(2,0,2)).isOf(Blocks.STONE),"Outside polygon was mined");
            c.assertTrue(q.getStack(1).isOf(Items.COBBLESTONE)&&q.getStack(1).getCount()==8,"Wrong quarry output");
            c.complete();
        });
    }
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 100)
    public void pipeRoutesIntoLargeStorage(TestContext c){
        BlockPos p=new BlockPos(1,3,3);
        c.setBlockState(p,Blocks.CHEST);
        c.setBlockState(p.east(),DeepEngineering.EXPRESS_PIPE.getDefaultState().with(PipeBlock.FACING,Direction.EAST));
        c.setBlockState(p.east(2),DeepEngineering.ITEM_PIPE);
        c.setBlockState(p.east(3),DeepEngineering.QUARRY_DEPOT);
        var source=(net.minecraft.block.entity.ChestBlockEntity)c.getBlockEntity(p);
        source.setStack(0,new ItemStack(Items.COBBLESTONE,32));
        IndustryEntity depot=(IndustryEntity)c.getBlockEntity(p.east(3));
        c.waitAndRun(70,()->{
            c.assertTrue(depot.size()==216,"Wrong depot capacity");
            c.assertTrue(depot.getStack(0).getCount()==32&&source.isEmpty(),"Pipe transfer failed or duplicated");
            c.complete();
        });
    }
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 20)
    public void siloPersistsHighSlots(TestContext c){
        BlockPos p=new BlockPos(3,3,3);c.setBlockState(p,DeepEngineering.INDUSTRIAL_SILO);
        IndustryEntity silo=(IndustryEntity)c.getBlockEntity(p);
        c.assertTrue(silo.size()==864,"Wrong silo capacity");
        silo.setStack(863,new ItemStack(Items.DIAMOND,17));
        var n=new net.minecraft.nbt.NbtCompound();silo.writeNbt(n,c.getWorld().getRegistryManager());
        IndustryEntity copy=new IndustryEntity(c.getAbsolutePos(p),DeepEngineering.INDUSTRIAL_SILO.getDefaultState());copy.readNbt(n,c.getWorld().getRegistryManager());
        c.assertTrue(copy.getStack(863).isOf(Items.DIAMOND)&&copy.getStack(863).getCount()==17,"High inventory slot lost");
        c.assertTrue(copy.getStack(95).isEmpty(),"Byte slot overflow");c.complete();
    }
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 20)
    public void quarryGeometryValidation(TestContext c){
        c.assertTrue(QuarryArea.create(new int[]{0,0,4,4,0,4,4,0},32)==null,"Accepted intersecting polygon");
        c.assertTrue(QuarryArea.create(new int[]{0,0,512,512},512)==null,"Accepted oversized area");
        c.assertTrue(TerracedQuarryFeature.depthAt(0,0,13,false)>TerracedQuarryFeature.depthAt(13,0,13,false),"No stepped excavation");c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 180)
    public void powerPipeRunsDrillWithoutLocalFuel(TestContext c){
        BlockPos p=new BlockPos(1,3,3), drill=p.east(3), target=drill.north().down();
        c.setBlockState(p,DeepEngineering.COAL_GENERATOR);
        c.setBlockState(p.east(),DeepEngineering.POWER_PIPE);
        c.setBlockState(p.east(2),DeepEngineering.POWER_PIPE);
        c.setBlockState(drill,DeepEngineering.BASIC_DRILL.getDefaultState().with(MachineBlock.FACING,Direction.NORTH));
        c.setBlockState(target,Blocks.STONE);c.setBlockState(target.down(),Blocks.BEDROCK);
        ((UtilityEntity)c.getBlockEntity(p)).setStack(0,new ItemStack(Items.COAL));
        c.waitAndRun(150,()->{
            MachineEntity machine=(MachineEntity)c.getBlockEntity(drill);
            c.assertTrue(c.getBlockState(target).isAir(),"Powered drill did not excavate");
            c.assertTrue(machine.getStack(0).isEmpty()&&machine.getStack(1).isOf(Items.COBBLESTONE),"Energy network did not power drill");
            c.complete();
        });
    }
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 100)
    public void pumpTransfersWaterThroughFluidNetwork(TestContext c){
        BlockPos p=new BlockPos(2,3,3), source=p.west(), dest=p.east(2);
        c.setBlockState(p,DeepEngineering.FLUID_PUMP.getDefaultState().with(UtilityBlock.FACING,Direction.WEST));
        c.setBlockState(source,Blocks.WATER);
        c.setBlockState(source.down(),Blocks.STONE);
        c.setBlockState(source.west(),Blocks.STONE);
        c.setBlockState(source.north(),Blocks.STONE);
        c.setBlockState(source.south(),Blocks.STONE);
        c.setBlockState(p.east(),DeepEngineering.FLUID_PIPE);
        c.setBlockState(dest,DeepEngineering.FLUID_TANK);
        ((UtilityEntity)c.getBlockEntity(p)).setStack(0,new ItemStack(Items.COAL));
        c.waitAndRun(70,()->{
            UtilityEntity tank=(UtilityEntity)c.getBlockEntity(dest);
            c.assertTrue(tank.fluidType()==1&&tank.drainBucket(),"No water delivered");
            c.assertTrue(tank.fluidType()==0&&!tank.drainBucket(),"Duplicated water");
            c.assertTrue(!c.getBlockState(source).isOf(Blocks.WATER),"Water source not removed");
            c.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 20)
    public void energyApiRollbackAndCommit(TestContext c){
        BlockPos p=new BlockPos(3,3,3);c.setBlockState(p,DeepEngineering.BASIC_DRILL);
        var storage=team.reborn.energy.api.EnergyStorage.SIDED.find(c.getWorld(),c.getAbsolutePos(p),Direction.UP);
        c.assertTrue(storage!=null,"Missing energy API");
        try(var tx=net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()){
            c.assertTrue(storage.insert(100,tx)==100,"Energy insert failed");
        }
        c.assertTrue(storage.getAmount()==0,"Aborted energy transaction not restored");
        try(var tx=net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()){storage.insert(300,tx);tx.commit();}
        c.assertTrue(storage.getAmount()==300,"Committed energy not saved");c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 20)
    public void fluidApiPartialBucketAndRollback(TestContext c){
        BlockPos p=new BlockPos(3,3,3);c.setBlockState(p,DeepEngineering.FLUID_TANK);
        var tank=net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(c.getWorld(),c.getAbsolutePos(p),Direction.UP);
        var water=net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.fluid.Fluids.WATER);
        long amount=net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET/2;
        c.assertTrue(tank!=null,"Missing fluid API");
        try(var tx=net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()){c.assertTrue(tank.insert(water,amount,tx)==amount,"Half-bucket failed");}
        c.assertTrue(((UtilityEntity)c.getBlockEntity(p)).tankStorage.amount==0,"Fluid rollback failed");
        try(var tx=net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()){tank.insert(water,amount,tx);tx.commit();}
        c.assertTrue(((UtilityEntity)c.getBlockEntity(p)).tankStorage.amount==amount,"Committed fluid lost");c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 20)
    public void headSyncDoesNotExposeInventory(TestContext c){
        BlockPos p=new BlockPos(1,3,1),t=new BlockPos(3,3,3);c.setBlockState(p,DeepEngineering.MINI_QUARRY);c.setBlockState(t,Blocks.STONE);
        IndustryEntity q=(IndustryEntity)c.getBlockEntity(p);BlockPos at=c.getAbsolutePos(t);
        q.configure(new int[]{at.getX(),at.getZ(),at.getX()+1,at.getZ()+1},at.getY(),at.getY());
        q.setStack(0,new ItemStack(Items.COAL));
        var n=q.toInitialChunkDataNbt(c.getWorld().getRegistryManager());
        c.assertTrue(n.getBoolean("VisualOnly")&&!n.contains("Page0"),"Private inventory leaked to visual packet");c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 60)
    public void quarryCarvesMultipleTerrainProfiles(TestContext c){
        var world=c.getWorld();
        BlockPos center=c.getAbsolutePos(new BlockPos(3,3,3));
        int cx=center.getX(),cz=center.getZ(),baseY=Math.max(100,world.getSeaLevel()+20);
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)
            baseY=Math.max(baseY,world.getTopY(net.minecraft.world.Heightmap.Type.WORLD_SURFACE,cx+x,cz+z)+20);
        final int y=baseY;
        try{
            for(int seed=0;seed<6;seed++){
                boolean rectangular=seed%2==0;
                var random=net.minecraft.util.math.random.Random.create(seed*137L+11);
                for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
                    int variation=x==0&&z==0?0:random.nextInt(3)-1;
                    for(int h=-10;h<=1;h++){
                        BlockPos p=new BlockPos(cx+x,y+h,cz+z);
                        world.setBlockState(p,h<=variation?(h==variation?Blocks.GRASS_BLOCK:Blocks.STONE).getDefaultState():Blocks.AIR.getDefaultState(),3);
                    }
                }
                c.assertTrue(TerracedQuarryFeature.carve(world,cx,cz,3,rectangular,random,
                    net.minecraft.world.Heightmap.Type.WORLD_SURFACE),"Terrain rejected: "+seed);
                int depth=TerracedQuarryFeature.depthAt(-1,0,3,rectangular);
                c.assertTrue(world.getBlockState(new BlockPos(cx-1,y-depth+1,cz)).isAir(),"Excavation failed");
                c.assertTrue(world.getBlockState(new BlockPos(cx-1,y-depth,cz)).isOf(Blocks.STONE)||
                    world.getBlockState(new BlockPos(cx-1,y-depth,cz)).isOf(Blocks.ANDESITE),"Missing quarry floor");
                c.assertTrue(!world.getBlockState(new BlockPos(cx+4,y-2,cz)).isAir(),"Outside boundary damaged");
                if(!rectangular)c.assertTrue(!world.getBlockState(new BlockPos(cx+3,y-2,cz+3)).isAir(),"Circular corner damaged");
            }
        }finally{
            for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)for(int h=-10;h<=1;h++)
                world.setBlockState(new BlockPos(cx+x,y+h,cz+z),Blocks.AIR.getDefaultState(),3);
        }
        c.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 50)
    public void quarryHeadTracksActualMining(TestContext c){
        BlockPos p=new BlockPos(1,3,1),t=new BlockPos(3,3,3);
        c.setBlockState(p,DeepEngineering.MINI_QUARRY);
        c.setBlockState(t,Blocks.STONE);c.setBlockState(t.east(),Blocks.STONE);
        c.setBlockState(t.south(),Blocks.STONE);c.setBlockState(t.south().east(),Blocks.STONE);
        BlockPos at=c.getAbsolutePos(t);
        IndustryEntity q=(IndustryEntity)c.getBlockEntity(p);
        c.assertTrue(q.configure(new int[]{at.getX(),at.getZ(),at.getX()+1,at.getZ()+1},at.getY(),at.getY()),"Survey rejected");
        q.setStack(0,new ItemStack(Items.COAL));
        c.waitAndRun(15,()->{
            BlockPos head=q.visualHead();
            c.assertTrue(head!=null&&c.getWorld().getBlockState(head).isAir(),"Head did not follow excavated block");
            var n=q.toInitialChunkDataNbt(c.getWorld().getRegistryManager());
            c.assertTrue(n.contains("Head")&&n.getLong("Head")==head.asLong(),"Incorrect synchronized head");
            c.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE,tickLimit=120)
    public void quickQuarryBuildsAndExports(TestContext c){
        BlockPos p=new BlockPos(2,3,2);c.setBlockState(p,Blocks.STONE);
        BlockPos at=c.getAbsolutePos(p);
        c.assertTrue(QuarryBlueprintItem.deploy(c.getWorld(),at,Direction.NORTH,DeepEngineering.MINI_QUARRY,2,pos->true),"Quick quarry deployment failed");
        IndustryEntity q=(IndustryEntity)c.getBlockEntity(p.up(2));
        c.assertTrue(q!=null&&c.getBlockState(p.up(2).east(2)).isOf(DeepEngineering.QUARRY_DEPOT),"Missing station blocks");
        q.setStack(1,new ItemStack(Items.COBBLESTONE,16));
        c.waitAndRun(60,()->{
            IndustryEntity depot=(IndustryEntity)c.getBlockEntity(p.up(2).east(2));
            c.assertTrue(depot.getStack(0).getCount()==16,"Quick quarry output not transferred");c.complete();
        });
    }
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE,tickLimit=20)
    public void quickQuarryPermissionPreflight(TestContext c){
        BlockPos p=new BlockPos(2,3,2);c.setBlockState(p,Blocks.STONE);
        c.assertTrue(!QuarryBlueprintItem.deploy(c.getWorld(),c.getAbsolutePos(p),Direction.NORTH,DeepEngineering.MINI_QUARRY,2,pos->false),"Permission bypass");
        c.assertTrue(c.getBlockState(p).isOf(Blocks.STONE)&&c.getBlockState(p.up()).isAir(),"Failed deployment modified terrain");c.complete();
    }
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE,tickLimit=20)
    public void naturalQuarryStructureRegistered(TestContext c){
        var registry=c.getWorld().getRegistryManager().get(net.minecraft.registry.RegistryKeys.STRUCTURE);
        c.assertTrue(registry.get(DeepEngineering.id("natural_quarry")) instanceof NaturalQuarryStructure,"Natural quarry missing from structure registry");
        c.assertTrue(NaturalQuarryStructure.Piece.depth(0,0,23,false)==21&&NaturalQuarryStructure.Piece.depth(23,23,23,false)==0,"Invalid quarry profile");
        c.complete();
    }
}
