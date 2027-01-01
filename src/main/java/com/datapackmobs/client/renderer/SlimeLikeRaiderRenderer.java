package com.datapackmobs.client.renderer;

import com.datapackmobs.raid.monster.SlimeLikeRaider;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.slime.SlimeModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.layers.SlimeOuterLayer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renderer de {@link SlimeLikeRaider}: reutiliza el modelo de slime (con su
 * capa exterior) y la textura vanilla. El tamaño y el aplastamiento son los
 * valores por defecto hasta que la entidad expone los suyos propios.
 */
@Environment(EnvType.CLIENT)
public class SlimeLikeRaiderRenderer
        extends MobRenderer<SlimeLikeRaider, SlimeRenderState, SlimeModel> {

    public SlimeLikeRaiderRenderer(EntityRendererProvider.Context context) {
        super(context, new SlimeModel(context.bakeLayer(ModelLayers.SLIME)), 0.25F);
        this.addLayer(new SlimeOuterLayer(this, context.getModelSet()));
    }

    @Override
    protected void scale(SlimeRenderState state, PoseStack poseStack) {
        poseStack.scale(0.999F, 0.999F, 0.999F);
        poseStack.translate(0.0F, 0.001F, 0.0F);
        float size = state.size;
        float ss = state.squish / (size * 0.5F + 1.0F);
        float w = 1.0F / (ss + 1.0F);
        poseStack.scale(w * size, 1.0F / w * size, w * size);
    }

    @Override
    public SlimeRenderState createRenderState() {
        return new SlimeRenderState();
    }

    @Override
    public void extractRenderState(SlimeLikeRaider entity, SlimeRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        // TODO: usar el tamaño propio de SlimeLikeRaider cuando lo exponga.
        state.size = 1;
        // TODO: interpolar el aplastamiento propio de SlimeLikeRaider cuando lo exponga.
        state.squish = 0.0F;
    }

    @Override
    public Identifier getTextureLocation(SlimeRenderState state) {
        return SlimeRenderer.SLIME_LOCATION;
    }
}