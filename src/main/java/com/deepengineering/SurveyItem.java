package com.deepengineering;

import java.util.Arrays;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class SurveyItem extends Item {
    public SurveyItem(Settings settings){super(settings);}
    private static NbtCompound data(ItemStack stack){return stack.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt();}
    private static void save(ItemStack stack,NbtCompound nbt){stack.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(nbt));}
    static boolean apply(ItemStack stack,IndustryEntity quarry,PlayerEntity player){
        NbtCompound n=data(stack);World world=player.getWorld();
        if(!n.getString("Dimension").equals(world.getRegistryKey().getValue().toString())||
            !quarry.configure(n.getIntArray("Vertices"),n.getInt("Top")-1,n.contains("Bottom")?n.getInt("Bottom"):world.getBottomY())){
            player.sendMessage(Text.translatable("survey.deep_engineering.invalid"),true);return false;
        }
        player.sendMessage(quarry.status(),true);return true;
    }
    @Override public ActionResult useOnBlock(ItemUsageContext ctx){
        World world=ctx.getWorld();PlayerEntity p=ctx.getPlayer();BlockPos pos=ctx.getBlockPos();
        if(p==null||!p.getAbilities().allowModifyWorld)return ActionResult.FAIL;
        if(world.getBlockEntity(pos) instanceof IndustryEntity q&&q.isQuarry()){
            if(!world.isClient&&world.canPlayerModifyAt(p,pos))apply(ctx.getStack(),q,p);
            return ActionResult.success(world.isClient);
        }
        boolean marker=world.getBlockState(pos).isOf(DeepEngineering.QUARRY_MARKER);
        if(!marker&&!p.isSneaking())return ActionResult.PASS;
        if(world.isClient)return ActionResult.SUCCESS;
        if(!world.canPlayerModifyAt(p,pos))return ActionResult.FAIL;
        NbtCompound n=data(ctx.getStack());String dim=world.getRegistryKey().getValue().toString();
        if(marker){
            if(p.isSneaking()||!dim.equals(n.getString("Dimension"))){n=new NbtCompound();n.putString("Dimension",dim);n.putInt("Top",pos.getY());}
            int[] v=n.getIntArray("Vertices");if(v.length==0)n.putInt("Top",pos.getY());
            if(v.length>=64||n.getInt("Top")!=pos.getY()){
                p.sendMessage(Text.translatable("survey.deep_engineering.level"),true);return ActionResult.FAIL;
            }
            for(int i=0;i<v.length;i+=2)if(v[i]==pos.getX()&&v[i+1]==pos.getZ())return ActionResult.FAIL;
            v=Arrays.copyOf(v,v.length+2);v[v.length-2]=pos.getX();v[v.length-1]=pos.getZ();
            n.putIntArray("Vertices",v);n.putString("Dimension",dim);save(ctx.getStack(),n);
            p.sendMessage(Text.translatable("survey.deep_engineering.point",v.length/2,pos.getX(),pos.getZ()),true);
        }else{
            if(!dim.equals(n.getString("Dimension"))||n.getIntArray("Vertices").length<4||pos.getY()>=n.getInt("Top")){
                p.sendMessage(Text.translatable("survey.deep_engineering.invalid"),true);return ActionResult.FAIL;
            }
            n.putInt("Bottom",pos.getY());save(ctx.getStack(),n);
            p.sendMessage(Text.translatable("survey.deep_engineering.depth",pos.getY()),true);
        }
        return ActionResult.CONSUME;
    }
}
