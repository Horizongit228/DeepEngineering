package com.deepengineering;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.render.RenderLayer;
public final class DeepEngineeringClient implements ClientModInitializer {
    @Override public void onInitializeClient(){
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getTranslucent(),DeepEngineering.ITEM_PIPE,
            DeepEngineering.EXTRACTION_PIPE,DeepEngineering.EXPRESS_PIPE,DeepEngineering.FLUID_PIPE,DeepEngineering.POWER_PIPE);
    }
}
