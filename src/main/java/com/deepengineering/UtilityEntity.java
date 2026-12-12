package com.deepengineering;

import net.minecraft.block.Block;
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
    private int energy,fluid,buckets;
    public UtilityEntity(BlockPos p,BlockState s){
        super(DeepEngineering.UTILITY_TYPE,p,s);
        tank=s.isOf(DeepEngineering.FLUID_TANK);generator=s.isOf(DeepEngineering.COAL_GENERATOR);
        inventory=DefaultedList.ofSize(tank?0:9,ItemStack.EMPTY);
    }
    public boolean isTank(){return tank;}
    public int fluidType(){return fluid;}
    public boolean canFill(int type){return tank&&(type==1||type==2)&&buckets<128&&(buckets==0||fluid==type);}
    public boolean fillBucket(int type){if(!canFill(type))return false;fluid=type;buckets++;markDirty();return true;}
    public boolean drainBucket(){if(!tank||buckets==0)return false;if(--buckets==0)fluid=0;markDirty();return true;}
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
            refuel();int remaining=Math.min(energy,640),sent=0;
            if(remaining>0)for(BlockEntity endpoint:UtilityNetwork.endpoints(w,pos,DeepEngineering.POWER_PIPE)){
                int delivered=endpoint instanceof MachineEntity m?m.receiveEnergy(remaining):endpoint instanceof IndustryEntity i?i.receiveEnergy(remaining):endpoint instanceof UtilityEntity u?u.receiveEnergy(remaining):0;
                remaining-=delivered;sent+=delivered;if(remaining==0)break;
            }
            if(sent>0){energy-=sent;markDirty();}
            active(w,s,sent>0);return;
        }
        if(w.getTime()%10!=0)return;
        if(energy<40)refuel();if(energy<40){active(w,s,false);return;}
        BlockPos source=pos.offset(s.get(UtilityBlock.FACING));
        if(!w.isChunkLoaded(source)||!w.getWorldBorder().contains(source)){active(w,s,false);return;}
        UtilityEntity sourceTank=w.getBlockEntity(source) instanceof UtilityEntity u&&u.isTank()?u:null;
        BlockState block=w.getBlockState(source);
        int type=sourceTank!=null?sourceTank.fluidType():block.getFluidState().isStill()?(block.isOf(Blocks.WATER)?1:block.isOf(Blocks.LAVA)?2:0):0;
        if(type==0){active(w,s,false);return;}
        for(BlockEntity endpoint:UtilityNetwork.endpoints(w,pos,DeepEngineering.FLUID_PIPE)){
            if(!(endpoint instanceof UtilityEntity destination)||destination==sourceTank||!destination.canFill(type))continue;
            boolean removed=sourceTank!=null?sourceTank.drainBucket():w.setBlockState(source,Blocks.AIR.getDefaultState(),Block.NOTIFY_ALL);
            if(!removed)break;
            destination.fillBucket(type);energy-=40;markDirty();active(w,s,true);return;
        }
        active(w,s,false);
    }
    private void active(ServerWorld w,BlockState state,boolean on){
        BlockState current=w.getBlockState(pos);
        if(current.getBlock()==state.getBlock()&&current.get(UtilityBlock.ACTIVE)!=on)w.setBlockState(pos,current.with(UtilityBlock.ACTIVE,on),Block.NOTIFY_LISTENERS);
    }
    @Override protected void writeNbt(NbtCompound n,RegistryWrapper.WrapperLookup r){
        super.writeNbt(n,r);Inventories.writeNbt(n,inventory,r);n.putInt("Energy",energy);n.putInt("Fluid",fluid);n.putInt("Buckets",buckets);
    }
    @Override protected void readNbt(NbtCompound n,RegistryWrapper.WrapperLookup r){
        super.readNbt(n,r);inventory.clear();Inventories.readNbt(n,inventory,r);
        energy=Math.max(0,Math.min(capacity(),n.getInt("Energy")));fluid=Math.max(0,Math.min(2,n.getInt("Fluid")));
        buckets=fluid==0?0:Math.max(0,Math.min(128,n.getInt("Buckets")));if(buckets==0)fluid=0;
    }
    public Text status(){
        return tank?Text.translatable("utility.deep_engineering.tank",Text.translatable("utility.deep_engineering.fluid"+fluid),buckets,128):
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
