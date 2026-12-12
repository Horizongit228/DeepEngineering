package com.deepengineering;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

public final class QuarryHeadRenderer implements BlockEntityRenderer<IndustryEntity> {
    public QuarryHeadRenderer(BlockEntityRendererFactory.Context context){}
    @Override public boolean rendersOutsideBoundingBox(IndustryEntity e){return e.isQuarry();}
    @Override public int getRenderDistance(){return 768;}
    @Override public boolean isInRenderDistance(IndustryEntity e,Vec3d camera){
        BlockPos head=e.visualHead();return head!=null&&Vec3d.ofCenter(head).squaredDistanceTo(camera)<192*192;
    }
    @Override public void render(IndustryEntity e,float delta,MatrixStack matrices,VertexConsumerProvider consumers,int light,int overlay){
        BlockPos target=e.visualHead();
        if(!e.isQuarry()||target==null||e.getWorld()==null||!e.getWorld().isChunkLoaded(target))return;
        BlockPos prior=e.previousVisualHead(),origin=e.getPos();
        double alpha=Math.max(0,Math.min(1,(e.getWorld().getTime()+delta-e.visualChanged())/4.0));
        if(prior==null||prior.getSquaredDistance(target)>256){prior=target;alpha=1;}
        double x=prior.getX()+(target.getX()-prior.getX())*alpha-origin.getX()+.5;
        double y=prior.getY()+(target.getY()-prior.getY())*alpha-origin.getY()+.65;
        double z=prior.getZ()+(target.getZ()-prior.getZ())*alpha-origin.getZ()+.5;
        var renderer=MinecraftClient.getInstance().getBlockRenderManager();
        int at=WorldRenderer.getLightmapCoordinates(e.getWorld(),target.up());
        matrices.push();matrices.translate(x,y,z);
        // Spindle, concentric cutters and steel chassis are a separate baked 3D model.
        matrices.push();
        if(e.visualActive())matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((e.getWorld().getTime()+delta)*24f%360));
        matrices.translate(-.5,-.35,-.5);
        renderer.renderBlockAsEntity(DeepEngineering.QUARRY_HEAD.getDefaultState(),matrices,consumers,at,overlay);
        matrices.pop();
        double cable=Math.max(0,Math.min(384,e.visualTop()+2-origin.getY()-y));
        if(cable>.05){
            matrices.push();matrices.translate(-.035,.25,-.035);matrices.scale(.07f,(float)cable,.07f);
            renderer.renderBlockAsEntity(net.minecraft.block.Blocks.IRON_BLOCK.getDefaultState(),matrices,consumers,at,overlay);
            matrices.pop();
        }
        matrices.pop();
    }
}
