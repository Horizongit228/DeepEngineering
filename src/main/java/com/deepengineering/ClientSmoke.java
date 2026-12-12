package com.deepengineering;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Direction;

// Opt-in CI smoke check after the real client finishes loading its resource packs.
final class ClientSmoke {
    private static boolean done;
    private static int readyTicks;
    static void install(){
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(done)return;
            // First launch may show the accessibility or onboarding screen instead of the title screen.
            if(client.getOverlay()!=null||client.currentScreen==null){readyTicks=0;return;}
            if(++readyTicks<20)return;
            System.out.println("DE_CLIENT_SMOKE_CHECK: "+client.currentScreen.getClass().getName());
            done=true;
            var missing=client.getBakedModelManager().getMissingModel();
            int count=0;
            for(var item:DeepEngineering.ITEMS.values()){
                if(item instanceof net.minecraft.item.BlockItem blockItem){
                    for(BlockState state:blockItem.getBlock().getStateManager().getStates()){
                        if(client.getBlockRenderManager().getModel(state)==missing)
                            throw new IllegalStateException("Missing baked model: "+state);
                        count++;
                    }
                }
            }
            if(client.getBlockRenderManager().getModel(DeepEngineering.QUARRY_HEAD.getDefaultState())==missing)
                throw new IllegalStateException("Missing cutting head model");
            System.out.println("DE_CLIENT_SMOKE_OK: "+(count+1)+" block-state models loaded");
            client.scheduleStop();
        });
    }
}
