package com.deepengineering;

import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public final class MachineEntity extends BlockEntity implements SidedInventory, NamedScreenHandlerFactory {
    private final DefaultedList<ItemStack> inventory = DefaultedList.ofSize(27, ItemStack.EMPTY);
    private int depth = 1, fuel = 0, progress = 0, energy = 0;
    private String reason = "idle";
    private BlockState lastTarget;
    private Item lastInput;
    private BlockPos lastShaftTarget;

    public MachineEntity(BlockPos pos, BlockState state) { super(DeepEngineering.MACHINE_TYPE, pos, state); }
    private boolean crusher() { return getCachedState().isOf(DeepEngineering.CRUSHER); }
    private boolean advanced() { return getCachedState().isOf(DeepEngineering.ADVANCED_DRILL); }
    private boolean shaft() { return getCachedState().isOf(DeepEngineering.SHAFT_SINKER); }
    private int firstOutput() { return crusher() || shaft() ? 2 : 1; }
    private int cost() { return advanced() || shaft() ? 2 : 1; }
    private int cycle() { return shaft() ? 20 : advanced() ? 40 : crusher() ? 80 : 100; }

    private static int fuelValue(ItemStack stack) {
        if (stack.isOf(Items.COAL) || stack.isOf(Items.CHARCOAL)) return 8;
        if (stack.isOf(Items.COAL_BLOCK)) return 80;
        return 0;
    }

    public static void tick(World world, BlockPos pos, BlockState state, MachineEntity machine) {
        if (!(world instanceof ServerWorld server)) return;
        machine.work(server, pos, state);
    }

    private void work(ServerWorld world, BlockPos pos, BlockState state) {
        if (world.isReceivingRedstonePower(pos)) { pause(world, state, "redstone"); return; }
        if (!shaft() && !hasPower()) { pause(world, state, "fuel"); return; }
        if (crusher()) { crush(world, state); return; }
        if (shaft()) { sinkShaft(world, state); return; }

        BlockPos column = pos.offset(state.get(MachineBlock.FACING));
        if (!world.isChunkLoaded(column)) { pause(world, state, "unloaded"); return; }
        // Skip empty cells, but never scan more than eight per tick or load new chunks.
        BlockPos target = column.down(depth);
        int skipped = 0;
        while (target.getY() >= world.getBottomY() && world.getBlockState(target).isAir() && skipped < 8) {
            depth++; skipped++; target = column.down(depth);
        }
        if (skipped > 0) { progress = 0; lastTarget = null; markDirty(); }
        if (target.getY() < world.getBottomY()) { pause(world, state, "bottom"); return; }
        if (!world.getWorldBorder().contains(target)) { pause(world, state, "blocked"); return; }
        BlockState rock = world.getBlockState(target);
        if (rock.isAir()) { pause(world, state, "idle"); return; }
        ItemStack tool = new ItemStack(advanced() ? Items.DIAMOND_PICKAXE : Items.IRON_PICKAXE);
        if (!rock.getFluidState().isEmpty() || rock.hasBlockEntity() ||
            rock.getHardness(world, target) < 0 || !rock.isIn(BlockTags.PICKAXE_MINEABLE) ||
            (rock.isToolRequired() && !tool.isSuitableFor(rock))) {
            pause(world, state, "blocked"); return;
        }
        if (lastTarget != rock) { lastTarget = rock; progress = 0; }
        if (!advance(world, state)) return;
        List<ItemStack> drops = Block.getDroppedStacks(rock, world, target, null, null, tool);
        DefaultedList<ItemStack> next = simulateOutput(drops);
        if (next == null) { pause(world, state, "full"); return; }
        if (!world.breakBlock(target, false)) { pause(world, state, "blocked"); return; }
        applyOutput(next);
        consumeFuel();
        depth++; progress = 0; lastTarget = null;
        markDirty();
    }

    // A three-by-three shaft starts one level below the controller, two blocks in front.
    // Validate the entire layer before excavating; never force-load neighbouring chunks.
    private void sinkShaft(ServerWorld world, BlockState state) {
        Direction facing = state.get(MachineBlock.FACING);
        BlockPos center = pos.offset(facing, 2).down(depth);
        if (center.getY() < world.getBottomY()) { pause(world, state, "bottom"); return; }
        BlockPos ladderPos = center.offset(facing.getOpposite());
        BlockPos target = null;
        ItemStack tool = ItemStack.EMPTY;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            BlockPos cell = center.add(x, 0, z);
            if (!world.isChunkLoaded(cell)) { pause(world, state, "unloaded"); return; }
            if (!world.getWorldBorder().contains(cell)) { pause(world, state, "blocked"); return; }
            BlockState rock = world.getBlockState(cell);
            if (rock.isAir() || (cell.equals(ladderPos) && rock.isOf(Blocks.LADDER) &&
                rock.get(LadderBlock.FACING) == facing && rock.getFluidState().isEmpty())) continue;
            if (!rock.getFluidState().isEmpty() || rock.hasBlockEntity() ||
                rock.getBlock() instanceof IndustrialTntBlock || rock.isOf(Blocks.TNT) ||
                rock.getHardness(world, cell) < 0) { pause(world, state, "blocked"); return; }
            ItemStack candidate = new ItemStack(rock.isIn(BlockTags.PICKAXE_MINEABLE) ? Items.DIAMOND_PICKAXE :
                rock.isIn(BlockTags.SHOVEL_MINEABLE) ? Items.DIAMOND_SHOVEL :
                rock.isIn(BlockTags.AXE_MINEABLE) ? Items.DIAMOND_AXE : Items.AIR);
            if (candidate.isEmpty() || (rock.isToolRequired() && !candidate.isSuitableFor(rock))) {
                pause(world, state, "blocked"); return;
            }
            if (target == null) { target = cell; tool = candidate; }
        }
        if (target == null) {
            ItemStack ladders = inventory.get(1);
            if (ladders.isOf(Items.LADDER) && world.getBlockState(ladderPos).isAir()) {
                BlockState ladder = Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, facing);
                // No unsupported or magically generated ladders.
                if (ladder.canPlaceAt(world, ladderPos) && world.setBlockState(ladderPos, ladder, Block.NOTIFY_ALL)) {
                    ladders.decrement(1);
                }
            }
            depth++; progress = 0; lastTarget = null; lastShaftTarget = null; markDirty();
            setActive(world, state, true, "working");
            return;
        }
        if (!hasPower()) { pause(world, state, "fuel"); return; }
        BlockState rock = world.getBlockState(target);
        if (!target.equals(lastShaftTarget) || lastTarget != rock) {
            lastShaftTarget = target; lastTarget = rock; progress = 0;
        }
        if (!advance(world, state)) return;
        DefaultedList<ItemStack> next = simulateOutput(Block.getDroppedStacks(rock, world, target, null, null, tool));
        if (next == null) { pause(world, state, "full"); return; }
        if (!world.breakBlock(target, false)) { pause(world, state, "blocked"); return; }
        applyOutput(next);
        consumeFuel();
        progress = 0; lastTarget = null; lastShaftTarget = null;
        markDirty();
    }

    private void crush(ServerWorld world, BlockState state) {
        ItemStack input = inventory.get(1);
        Item result = DeepEngineering.CRUSHING.get(input.getItem());
        if (input.isEmpty() || result == null) { pause(world, state, "input"); return; }
        if (lastInput != input.getItem()) { lastInput = input.getItem(); progress = 0; }
        DefaultedList<ItemStack> next = simulateOutput(List.of(new ItemStack(result, 2)));
        if (next == null) { pause(world, state, "full"); return; }
        if (!advance(world, state)) return;
        input.decrement(1);
        applyOutput(next);
        consumeFuel();
        progress = 0;
        markDirty();
    }

    private boolean advance(ServerWorld world, BlockState state) {
        setActive(world, state, true, "working");
        progress++;
        markDirty();
        return progress >= cycle();
    }
    private void pause(ServerWorld world, BlockState state, String why) {
        if (progress != 0) { progress = 0; markDirty(); }
        setActive(world, state, false, why);
    }
    private void setActive(ServerWorld world, BlockState state, boolean active, String why) {
        reason = why;
        if (state.get(MachineBlock.ACTIVE) != active) {
            world.setBlockState(pos, state.with(MachineBlock.ACTIVE, active), Block.NOTIFY_LISTENERS);
        }
    }
    private final EnergyPort energyPort=new EnergyPort(()->energy,n->energy=n,()->16000,true,false,this::markDirty);
    public EnergyPort externalEnergy(){return energyPort;}
    public int receiveEnergy(int amount) {
        int accepted = Math.min(Math.max(0, amount), 16000 - energy);
        if (accepted > 0) { energy += accepted; markDirty(); }
        return accepted;
    }
    private boolean hasPower() { return energy >= cost()*20 || fuel + fuelValue(inventory.get(0)) >= cost(); }
    private void consumeFuel() {
        if (energy >= cost()*20) { energy -= cost()*20; return; }
        if (fuel < cost()) {
            ItemStack stack = inventory.get(0);
            fuel += fuelValue(stack);
            stack.decrement(1);
        }
        fuel -= cost();
    }

    // Work on copies so an operation never partially inserts its result.
    private DefaultedList<ItemStack> simulateOutput(List<ItemStack> drops) {
        DefaultedList<ItemStack> next = DefaultedList.ofSize(size(), ItemStack.EMPTY);
        for (int i = firstOutput(); i < size(); i++) next.set(i, inventory.get(i).copy());
        for (ItemStack drop : drops) {
            ItemStack remaining = drop.copy();
            for (int i = firstOutput(); i < size() && !remaining.isEmpty(); i++) {
                ItemStack existing = next.get(i);
                if (!existing.isEmpty() && ItemStack.areItemsAndComponentsEqual(existing, remaining)) {
                    int moved = Math.min(remaining.getCount(), existing.getMaxCount() - existing.getCount());
                    if (moved > 0) { existing.increment(moved); remaining.decrement(moved); }
                }
            }
            for (int i = firstOutput(); i < size() && !remaining.isEmpty(); i++) {
                if (next.get(i).isEmpty()) {
                    int moved = Math.min(remaining.getCount(), remaining.getMaxCount());
                    ItemStack copy = remaining.copy(); copy.setCount(moved);
                    next.set(i, copy); remaining.decrement(moved);
                }
            }
            if (!remaining.isEmpty()) return null;
        }
        return next;
    }
    private void applyOutput(DefaultedList<ItemStack> next) {
        for (int i = firstOutput(); i < size(); i++) inventory.set(i, next.get(i));
    }

    @Override protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt, registries);
        Inventories.writeNbt(nbt, inventory, registries);
        nbt.putInt("Depth", depth); nbt.putInt("Fuel", fuel); nbt.putInt("Energy", energy);
    }
    @Override protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        inventory.clear();
        Inventories.readNbt(nbt, inventory, registries);
        depth = Math.max(1, Math.min(4096, nbt.getInt("Depth")));
        fuel = Math.max(0, Math.min(80, nbt.getInt("Fuel"))); energy = Math.max(0, Math.min(16000, nbt.getInt("Energy")));
        progress = 0; lastTarget = null; lastInput = null; lastShaftTarget = null;
    }
    @Override public int size() { return inventory.size(); }
    @Override public boolean isEmpty() { return inventory.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getStack(int slot) { return inventory.get(slot); }
    @Override public ItemStack removeStack(int slot, int amount) {
        ItemStack result = Inventories.splitStack(inventory, slot, amount);
        if (!result.isEmpty()) markDirty();
        return result;
    }
    @Override public ItemStack removeStack(int slot) {
        ItemStack result = Inventories.removeStack(inventory, slot);
        if (!result.isEmpty()) markDirty();
        return result;
    }
    @Override public void setStack(int slot, ItemStack stack) {
        inventory.set(slot, stack);
        if (stack.getCount() > stack.getMaxCount()) stack.setCount(stack.getMaxCount());
        markDirty();
    }
    @Override public void clear() { inventory.clear(); markDirty(); }
    @Override public boolean canPlayerUse(PlayerEntity player) {
        return world != null && world.getBlockEntity(pos) == this &&
            player.squaredDistanceTo(pos.getX()+0.5, pos.getY()+0.5, pos.getZ()+0.5) <= 64;
    }
    @Override public boolean isValid(int slot, ItemStack stack) {
        return slot == 0 ? fuelValue(stack) > 0 : slot == 1 && (shaft() ? stack.isOf(Items.LADDER) : crusher() && DeepEngineering.CRUSHING.containsKey(stack.getItem()));
    }
    @Override public int[] getAvailableSlots(Direction side) {
        return side == Direction.DOWN ? IntStream.range(firstOutput(), size()).toArray() :
            crusher() || shaft() ? new int[]{0,1} : new int[]{0};
    }
    @Override public boolean canInsert(int slot, ItemStack stack, Direction dir) { return dir != Direction.DOWN && isValid(slot, stack); }
    @Override public boolean canExtract(int slot, ItemStack stack, Direction dir) { return slot >= firstOutput() && dir == Direction.DOWN; }

    @Override public Text getDisplayName() {
        return Text.translatable(shaft() ? "container.deep_engineering.shaft_sinker" : crusher() ? "container.deep_engineering.crusher" : advanced() ?
            "container.deep_engineering.advanced_drill" : "container.deep_engineering.basic_drill");
    }
    @Override public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return GenericContainerScreenHandler.createGeneric9x3(syncId, playerInventory, this);
    }
    public Text status() {
        return Text.translatable("status.deep_engineering.summary", Text.translatable("status.deep_engineering."+reason),
            fuel, progress, cycle(), crusher() ? 0 : depth, energy);
    }
}
