package com.deepengineering;

import net.minecraft.block.Block;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.fluid.Fluids;
import team.reborn.energy.api.EnergyStorage;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public final class UtilityEntity extends BlockEntity implements SidedInventory,NamedScreenHandlerFactory {
    private final DefaultedList<ItemStack> inventory;
    private final boolean tank,generator;
    private int energy;
    public final SingleFluidStorage tankStorage=SingleFluidStorage.withFixedCapacity(128*FluidConstants.BUCKET,this::markDirty);
    private final EnergyPort energyPort;
    public EnergyPort externalEnergy(){return energyPort;}
    public UtilityEntity(BlockPos p,BlockState s){
        super(DeepEngineering.UTILITY_TYPE,p,s);
        tank=s.isOf(DeepEngineering.FLUID_TANK);generator=s.isOf(DeepEngineering.COAL_GENERATOR);
        inventory=DefaultedList.ofSize(tank?0:9,ItemStack.EMPTY);
        energyPort=new EnergyPort(()->energy,n->energy=n,this::capacity,!tank&&!generator,generator,this::markDirty);
    }
    public boolean isTank(){return tank;}
    public int fluidType(){
        return tankStorage.variant.isOf(Fluids.WATER)?1:tankStorage.variant.isOf(Fluids.LAVA)?2:0;
    }
    private static FluidVariant variant(int type){return FluidVariant.of(type==1?Fluids.WATER:Fluids.LAVA);}
    public boolean canFill(int type){return tank&&(type==1||type==2)&&tankStorage.amount+FluidConstants.BUCKET<=tankStorage.getCapacity()&&
        (tankStorage.isResourceBlank()||tankStorage.variant.equals(variant(type)));}
    public boolean fillBucket(int type){
        if(!canFill(type))return false;
        try(Transaction tx=Transaction.openOuter()){
            if(tankStorage.insert(variant(type),FluidConstants.BUCKET,tx)!=FluidConstants.BUCKET)return false;
            tx.commit();return true;
        }
    }
    public boolean drainBucket(){
        if(!tank||fluidType()==0||tankStorage.amount<FluidConstants.BUCKET)return false;
        try(Transaction tx=Transaction.openOuter()){
            if(tankStorage.extract(tankStorage.variant,FluidConstants.BUCKET,tx)!=FluidConstants.BUCKET)return false;
            tx.commit();return true;
        }
    }
    private static int fuelValue(ItemStack s){return s.isOf(Items.COAL)||s.isOf(Items.CHARCOAL)?160:s.isOf(Items.COAL_BLOCK)?1600:0;}
    private int capacity(){return generator?6400:16000;}
    private void refuel(){
        if(tank)return;ItemStack s=inventory.get(0);int amount=fuelValue(s);
        if(amount>0&&energy+amount<=capacity()){energy+=amount;s.decrement(1);markDirty();}
    }
    public int receiveEnergy(int amount){
        if(tank||generator)return 0;int accepted=Math.min(Math.max(0,amount),capacity()-energy);
        if(accepted>0){energy+=accepted;markDirty();}return accepted;
    }
    public static void tick(World w,BlockPos p,BlockState s,UtilityEntity e){if(w instanceof ServerWorld server)e.work(server,s);}
    private void work(ServerWorld w,BlockState s){
        if(tank)return;if(w.isReceivingRedstonePower(pos)){active(w,s,false);return;}
        if(generator){
            if(w.getTime()%4!=0)return;
            refuel();long remaining=Math.min(energy,640),sent=0;
            if(remaining>0)for(var port:UtilityNetwork.ports(w,pos,DeepEngineering.POWER_PIPE)){
                EnergyStorage destination=EnergyStorage.SIDED.find(w,port.pos(),port.side());
                if(destination==null||destination==energyPort||!destination.supportsInsertion())continue;
                try(Transaction tx=Transaction.openOuter()){
                    long delivered=destination.insert(remaining,tx);
                    if(delivered>0&&energyPort.extract(delivered,tx)==delivered){tx.commit();remaining-=delivered;sent+=delivered;}
                }
                if(remaining==0)break;
            }
            active(w,s,sent>0);return;
        }
        if(w.getTime()%10!=0)return;
        if(energy<40)refuel();if(energy<40){active(w,s,false);return;}
        BlockPos source=pos.offset(s.get(UtilityBlock.FACING));
        if(!w.isChunkLoaded(source)||!w.getWorldBorder().contains(source)){active(w,s,false);return;}
        Storage<FluidVariant> from=FluidStorage.SIDED.find(w,source,s.get(UtilityBlock.FACING).getOpposite());
        BlockState block=w.getBlockState(source);
        FluidVariant liquid=block.getFluidState().isStill()&&block.isOf(Blocks.WATER)?FluidVariant.of(Fluids.WATER):
            block.getFluidState().isStill()&&block.isOf(Blocks.LAVA)?FluidVariant.of(Fluids.LAVA):FluidVariant.blank();
        for(var port:UtilityNetwork.ports(w,pos,DeepEngineering.FLUID_PIPE)){
            if(port.pos().equals(source))continue;
            Storage<FluidVariant> destination=FluidStorage.SIDED.find(w,port.pos(),port.side());
            if(destination==null||destination==from||!destination.supportsInsertion())continue;
            if(from!=null){
                for(StorageView<FluidVariant> view:from){
                    if(view.isResourceBlank()||view.getAmount()<=0)continue;
                    FluidVariant resource=view.getResource();
                    try(Transaction tx=Transaction.openOuter()){
                        long moved=destination.insert(resource,Math.min(view.getAmount(),FluidConstants.BUCKET),tx);
                        if(moved>0&&view.extract(resource,moved,tx)==moved){tx.commit();energy-=40;markDirty();active(w,s,true);return;}
                    }
                }
            }else if(!liquid.isBlank()){
                try(Transaction tx=Transaction.openOuter()){
                    if(destination.insert(liquid,FluidConstants.BUCKET,tx)==FluidConstants.BUCKET&&
                        w.setBlockState(source,Blocks.AIR.getDefaultState(),Block.NOTIFY_ALL)){
                        tx.commit();energy-=40;markDirty();active(w,s,true);return;
                    }
                }
            }
        }
        active(w,s,false);
    }
    private void active(ServerWorld w,BlockState state,boolean on){
        BlockState current=w.getBlockState(pos);
        if(current.getBlock()==state.getBlock()&&current.get(UtilityBlock.ACTIVE)!=on)w.setBlockState(pos,current.with(UtilityBlock.ACTIVE,on),Block.NOTIFY_LISTENERS);
    }
    @Override protected void writeNbt(NbtCompound n,RegistryWrapper.WrapperLookup r){
        super.writeNbt(n,r);Inventories.writeNbt(n,inventory,r);n.putInt("Energy",energy);if(tank){NbtCompound t=new NbtCompound();tankStorage.writeNbt(t,r);n.put("Tank",t);}
    }
    @Override protected void readNbt(NbtCompound n,RegistryWrapper.WrapperLookup r){
        super.readNbt(n,r);inventory.clear();Inventories.readNbt(n,inventory,r);
        energy=Math.max(0,Math.min(capacity(),n.getInt("Energy")));
        if(tank){
            if(n.contains("Tank"))tankStorage.readNbt(n.getCompound("Tank"),r);
            else {int type=n.getInt("Fluid"),buckets=Math.max(0,Math.min(128,n.getInt("Buckets")));
                tankStorage.variant=buckets>0&&(type==1||type==2)?variant(type):FluidVariant.blank();
                tankStorage.amount=tankStorage.variant.isBlank()?0:buckets*FluidConstants.BUCKET;}
            tankStorage.amount=Math.max(0,Math.min(128*FluidConstants.BUCKET,tankStorage.amount));
            if(tankStorage.amount==0)tankStorage.variant=FluidVariant.blank();
        }
    }
    public Text status(){
        return tank?Text.translatable("utility.deep_engineering.tank",tankStorage.variant.isBlank()?Text.translatable("utility.deep_engineering.fluid0"):tankStorage.variant.getFluid().getDefaultState().getBlockState().getBlock().getName(),String.format(java.util.Locale.ROOT,"%.3f",(double)tankStorage.amount/FluidConstants.BUCKET),128):
            Text.translatable("utility.deep_engineering.energy",energy,capacity());
    }
    @Override public int size(){return inventory.size();}
    @Override public boolean isEmpty(){return inventory.stream().allMatch(ItemStack::isEmpty);}
    @Override public ItemStack getStack(int i){return inventory.get(i);}
    @Override public ItemStack removeStack(int i,int amount){ItemStack r=Inventories.splitStack(inventory,i,amount);if(!r.isEmpty())markDirty();return r;}
    @Override public ItemStack removeStack(int i){ItemStack r=Inventories.removeStack(inventory,i);if(!r.isEmpty())markDirty();return r;}
    @Override public void setStack(int i,ItemStack s){inventory.set(i,s);markDirty();}
    @Override public boolean canPlayerUse(PlayerEntity p){return world!=null&&world.getBlockEntity(pos)==this&&p.squaredDistanceTo(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64;}
    @Override public void clear(){inventory.clear();markDirty();}
    @Override public boolean isValid(int i,ItemStack s){return !tank&&i==0&&fuelValue(s)>0;}
    @Override public int[] getAvailableSlots(Direction side){return tank?new int[0]:new int[]{0};}
    @Override public boolean canInsert(int i,ItemStack s,Direction side){return isValid(i,s);}
    @Override public boolean canExtract(int i,ItemStack s,Direction side){return false;}
    @Override public Text getDisplayName(){return Text.translatable(generator?"container.deep_engineering.generator":"container.deep_engineering.pump");}
    @Override public ScreenHandler createMenu(int sync,PlayerInventory player,PlayerEntity p){return tank?null:new GenericContainerScreenHandler(net.minecraft.screen.ScreenHandlerType.GENERIC_9X1,sync,player,this,1);}
}
