package com.deepengineering;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Direction;

// Opt-in CI smoke check after the real client finishes loading its resource packs.
final class ClientSmoke {
    private static boolean done;
    static void install(){
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(done||!(client.currentScreen instanceof TitleScreen)||client.getOverlay()!=null)return;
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
