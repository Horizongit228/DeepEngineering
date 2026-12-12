package com.deepengineering;

import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SidedInventory;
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

public final class IndustryEntity extends BlockEntity implements SidedInventory,NamedScreenHandlerFactory {
    private final DefaultedList<ItemStack> inventory;
    private final boolean quarry;
    private final int tier;
    private int page,top,bottom,fuel,skipped,energy;
    private long cursor;
    private QuarryArea area;
    private String reason="unconfigured";
    private BlockPos head, previousHead;
    private long headChanged;
    private final EnergyPort energyPort=new EnergyPort(()->energy,n->energy=n,()->16000,true,false,this::markDirty);
    public EnergyPort externalEnergy(){return energyPort;}
    public BlockPos visualHead(){return head;}
    public BlockPos previousVisualHead(){return previousHead==null?head:previousHead;}
    public long visualChanged(){return headChanged;}
    public int visualTop(){return top;}
    public boolean visualActive(){return getCachedState().get(IndustryBlock.ACTIVE);}
    private void updateHead(ServerWorld w,BlockPos target){
        if(target.equals(head))return;
        head=target;
    }
    private BlockPos lastSentHead;
    private long lastHeadSync=-100;
    private void syncHead(ServerWorld w,boolean force){
        if(force||(!java.util.Objects.equals(head,lastSentHead)&&w.getTime()-lastHeadSync>=4)){
            lastSentHead=head;lastHeadSync=w.getTime();w.getChunkManager().markForUpdate(pos);
        }
    }
    @Override public net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket toUpdatePacket(){
        return net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket.create(this);
    }
    @Override public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup r){
        NbtCompound n=new NbtCompound();n.putBoolean("VisualOnly",true);n.putInt("Top",top);
        if(head!=null)n.putLong("Head",head.asLong());
        return n;
    }
    public IndustryEntity(BlockPos pos,BlockState state){
        super(DeepEngineering.INDUSTRY_TYPE,pos,state);
        quarry=!state.isOf(DeepEngineering.QUARRY_DEPOT)&&!state.isOf(DeepEngineering.INDUSTRIAL_SILO);
        tier=state.isOf(DeepEngineering.MEGA_QUARRY)?3:state.isOf(DeepEngineering.INDUSTRIAL_QUARRY)?2:1;
        inventory=DefaultedList.ofSize(quarry?54:state.isOf(DeepEngineering.INDUSTRIAL_SILO)?864:216,ItemStack.EMPTY);
    }
    public boolean isQuarry(){return quarry;}
    private int limit(){return tier==3?512:tier==2?128:32;}
    public boolean configure(int[] points,int top,int bottom){
        if(!quarry||world==null||bottom<world.getBottomY()||top>=world.getTopY()||top<bottom)return false;
        QuarryArea candidate=QuarryArea.create(points,limit());
        if(candidate==null||candidate.contains(pos.getX(),pos.getZ())||Math.abs((long)candidate.minX-pos.getX())>limit()+32||
            Math.abs((long)candidate.maxX-pos.getX())>limit()+32||Math.abs((long)candidate.minZ-pos.getZ())>limit()+32||
            Math.abs((long)candidate.maxZ-pos.getZ())>limit()+32)return false;
        if(!world.getWorldBorder().contains(new BlockPos(candidate.minX,top,candidate.minZ))||
            !world.getWorldBorder().contains(new BlockPos(candidate.maxX,top,candidate.maxZ)))return false;
        this.area=candidate;this.top=top;this.bottom=bottom;cursor=0;skipped=0;head=null;reason="ready";markDirty();if(world instanceof ServerWorld s)syncHead(s,true);return true;
    }
    private long total(){return area==null?0:(long)area.width()*area.length()*(top-bottom+1);}
    private static int fuelValue(ItemStack s){return s.isOf(Items.COAL)||s.isOf(Items.CHARCOAL)?8:s.isOf(Items.COAL_BLOCK)?80:0;}
    public int receiveEnergy(int amount){if(!quarry)return 0;int accepted=Math.min(Math.max(0,amount),16000-energy);if(accepted>0){energy+=accepted;markDirty();}return accepted;}
    private void consume(){if(energy>=20){energy-=20;return;}if(fuel==0){ItemStack s=inventory.get(0);fuel=fuelValue(s);s.decrement(1);}fuel--;}
    public static void tick(World w,BlockPos p,BlockState s,IndustryEntity e){if(w instanceof ServerWorld server)e.work(server,s);}
    private void work(ServerWorld w,BlockState s){
        if(!quarry)return;
        if(area==null){active(w,s,false,"unconfigured");return;}
        if(w.isReceivingRedstonePower(pos)){active(w,s,false,"redstone");return;}
        if(cursor>=total()){active(w,s,false,"complete");return;}
        if(w.getTime()%(tier==1?10:tier==2?4:1)!=0)return;
        int budget=tier==3?8:tier==2?3:1,scans=0,mined=0;long layer=(long)area.width()*area.length();
        while(cursor<total()&&scans++<64&&mined<budget){
            long offset=cursor%layer;
            int x=area.minX+(int)(offset%area.width()),z=area.minZ+(int)(offset/area.width()),y=top-(int)(cursor/layer);
            if(!area.contains(x,z)){cursor++;continue;}
            BlockPos target=new BlockPos(x,y,z);
            if(!w.isChunkLoaded(target)){active(w,s,false,"unloaded");markDirty();return;}
            if(!w.getWorldBorder().contains(target)){cursor++;skipped++;continue;}
            BlockState rock=w.getBlockState(target);
            if(rock.isAir()){cursor++;continue;}
            if(!rock.getFluidState().isEmpty()||rock.hasBlockEntity()||rock.getHardness(w,target)<0||rock.isOf(DeepEngineering.QUARRY_MARKER)||rock.isOf(Blocks.TNT)||rock.getBlock() instanceof IndustrialTntBlock){cursor++;skipped++;continue;}
            ItemStack tool=new ItemStack(rock.isIn(BlockTags.PICKAXE_MINEABLE)?(tier==1?Items.IRON_PICKAXE:Items.DIAMOND_PICKAXE):
                rock.isIn(BlockTags.SHOVEL_MINEABLE)?Items.DIAMOND_SHOVEL:rock.isIn(BlockTags.AXE_MINEABLE)?Items.DIAMOND_AXE:Items.AIR);
            if(tool.isEmpty()||(rock.isToolRequired()&&!tool.isSuitableFor(rock))){cursor++;skipped++;continue;}
            if(energy<20&&fuel+fuelValue(inventory.get(0))==0){active(w,s,false,"fuel");markDirty();return;}
            List<ItemStack> drops=Block.getDroppedStacks(rock,w,target,null,null,tool);
            DefaultedList<ItemStack> next=DefaultedList.ofSize(size(),ItemStack.EMPTY);
            for(int i=1;i<size();i++)next.set(i,inventory.get(i).copy());
            for(ItemStack drop:drops){
                ItemStack remaining=drop.copy();
                for(int i=1;i<size()&&!remaining.isEmpty();i++){
                    ItemStack dst=next.get(i);
                    if(!dst.isEmpty()&&!ItemStack.areItemsAndComponentsEqual(dst,remaining))continue;
                    int move=Math.min(remaining.getCount(),dst.isEmpty()?remaining.getMaxCount():dst.getMaxCount()-dst.getCount());
                    if(move<=0)continue;
                    if(dst.isEmpty())next.set(i,remaining.copyWithCount(move));else dst.increment(move);
                    remaining.decrement(move);
                }
                if(!remaining.isEmpty()){active(w,s,false,"full");markDirty();return;}
            }
            updateHead(w,target);
            if(!w.breakBlock(target,false)){cursor++;skipped++;continue;}
            for(int i=1;i<size();i++)inventory.set(i,next.get(i));
            consume();cursor++;mined++;
        }
        active(w,s,cursor<total(),cursor>=total()?"complete":"working");markDirty();
    }
    private void active(ServerWorld w,BlockState state,boolean on,String why){
        reason=why;BlockState now=w.getBlockState(pos);
        if(!on&&why.equals("complete"))head=null;
        syncHead(w,false);
        if(now.getBlock()==state.getBlock()&&now.get(IndustryBlock.ACTIVE)!=on)w.setBlockState(pos,now.with(IndustryBlock.ACTIVE,on),Block.NOTIFY_LISTENERS);
    }
    // Slot indices in vanilla inventory NBT are bytes; use separate 54-slot pages.
    @Override protected void writeNbt(NbtCompound n,RegistryWrapper.WrapperLookup r){
        super.writeNbt(n,r);
        for(int p=0;p<size()/54;p++){
            DefaultedList<ItemStack> part=DefaultedList.ofSize(54,ItemStack.EMPTY);
            for(int i=0;i<54;i++)part.set(i,inventory.get(p*54+i));
            NbtCompound tag=new NbtCompound();Inventories.writeNbt(tag,part,r);n.put("Page"+p,tag);
        }
        if(head!=null)n.putLong("Head",head.asLong());n.putInt("Page",page);n.putInt("Top",top);n.putInt("Bottom",bottom);n.putLong("Cursor",cursor);
        n.putInt("Energy",energy);n.putInt("Fuel",fuel);n.putInt("Skipped",skipped);if(area!=null)n.putIntArray("Vertices",area.vertices());
    }
    @Override protected void readNbt(NbtCompound n,RegistryWrapper.WrapperLookup r){
        super.readNbt(n,r);
        if(n.getBoolean("VisualOnly")){
            previousHead=head;head=n.contains("Head")?BlockPos.fromLong(n.getLong("Head")):null;top=n.getInt("Top");
            headChanged=world==null?0:world.getTime();
            return;
        }
        head=n.contains("Head")?BlockPos.fromLong(n.getLong("Head")):null;
        inventory.clear();
        for(int p=0;p<size()/54;p++){
            DefaultedList<ItemStack> part=DefaultedList.ofSize(54,ItemStack.EMPTY);
            Inventories.readNbt(n.getCompound("Page"+p),part,r);
            for(int i=0;i<54;i++)inventory.set(p*54+i,part.get(i));
        }
        page=Math.max(0,Math.min(size()/54-1,n.getInt("Page")));top=n.getInt("Top");bottom=n.getInt("Bottom");
        energy=Math.max(0,Math.min(16000,n.getInt("Energy")));fuel=Math.max(0,Math.min(80,n.getInt("Fuel")));skipped=Math.max(0,n.getInt("Skipped"));
        area=quarry&&top>=bottom&&(long)top-bottom<=4096?QuarryArea.create(n.getIntArray("Vertices"),limit()):null;
        cursor=Math.max(0,Math.min(total(),n.getLong("Cursor")));
    }
    public void nextPage(){if(!quarry){page=(page+1)%(size()/54);markDirty();}}
    public Text status(){
        if(!quarry)return Text.translatable("storage.deep_engineering.page",page+1,size()/54,inventory.stream().mapToLong(ItemStack::getCount).sum());
        return Text.translatable("quarry.deep_engineering.status",Text.translatable("quarry.deep_engineering."+reason),area==null?0:area.width(),area==null?0:area.length(),cursor,total(),skipped,energy);
    }
    @Override public int size(){return inventory.size();}
    @Override public boolean isEmpty(){return inventory.stream().allMatch(ItemStack::isEmpty);}
    @Override public ItemStack getStack(int i){return inventory.get(i);}
    @Override public ItemStack removeStack(int i,int amount){ItemStack result=Inventories.splitStack(inventory,i,amount);if(!result.isEmpty())markDirty();return result;}
    @Override public ItemStack removeStack(int i){ItemStack result=Inventories.removeStack(inventory,i);if(!result.isEmpty())markDirty();return result;}
    @Override public void setStack(int i,ItemStack s){inventory.set(i,s);if(s.getCount()>s.getMaxCount())s.setCount(s.getMaxCount());markDirty();}
    @Override public boolean canPlayerUse(PlayerEntity p){return world!=null&&world.getBlockEntity(pos)==this&&p.squaredDistanceTo(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64;}
    @Override public void clear(){inventory.clear();markDirty();}
    @Override public boolean isValid(int i,ItemStack s){return !quarry||i==0&&fuelValue(s)>0;}
    @Override public int[] getAvailableSlots(Direction side){return quarry?(side==Direction.UP?new int[]{0}:side==Direction.DOWN?IntStream.range(1,size()).toArray():IntStream.range(0,size()).toArray()):IntStream.range(0,size()).toArray();}
    @Override public boolean canInsert(int i,ItemStack s,Direction side){return isValid(i,s)&&(!quarry||side!=Direction.DOWN);}
    @Override public boolean canExtract(int i,ItemStack s,Direction side){return !quarry||i>0&&side!=Direction.UP;}
    @Override public Text getDisplayName(){return quarry?Text.translatable("container.deep_engineering.quarry"):Text.translatable("container.deep_engineering.storage",page+1,size()/54);}
    @Override public ScreenHandler createMenu(int sync,PlayerInventory player,PlayerEntity p){
        final int offset=page*54;
        Inventory view=new Inventory(){
            public int size(){return 54;}
            public boolean isEmpty(){for(int i=0;i<54;i++)if(!getStack(i).isEmpty())return false;return true;}
            public ItemStack getStack(int i){return IndustryEntity.this.getStack(offset+i);}
            public ItemStack removeStack(int i,int count){return IndustryEntity.this.removeStack(offset+i,count);}
            public ItemStack removeStack(int i){return IndustryEntity.this.removeStack(offset+i);}
            public void setStack(int i,ItemStack s){IndustryEntity.this.setStack(offset+i,s);}
            public void markDirty(){IndustryEntity.this.markDirty();}
            public boolean canPlayerUse(PlayerEntity p){return IndustryEntity.this.canPlayerUse(p);}
            public void clear(){for(int i=0;i<54;i++)setStack(i,ItemStack.EMPTY);}
            public boolean isValid(int i,ItemStack s){return IndustryEntity.this.isValid(offset+i,s);}
        };
        return GenericContainerScreenHandler.createGeneric9x6(sync,player,view);
    }
}
