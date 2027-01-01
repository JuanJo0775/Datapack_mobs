package com.datapackmobs.client.renderer;

import com.datapackmobs.raid.monster.CreeperLikeRaider;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.creeper.CreeperModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.CreeperRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renderer de {@link CreeperLikeRaider}: reutiliza el modelo, render state y
 * textura de creeper vanilla, incluida la escala de hinchazón al explotar.
 */
@Environment(EnvType.CLIENT)
public class CreeperLikeRaiderRenderer
        extends MobRenderer<CreeperLikeRaider, CreeperRenderState, CreeperModel> {
    private static final Identifier CREEPER_LOCATION =
        Identifier.withDefaultNamespace("textures/entity/creeper/creeper.png");

    public CreeperLikeRaiderRenderer(EntityRendererProvider.Context context) {
        super(context, new CreeperModel(context.bakeLayer(ModelLayers.CREEPER)), 0.5F);
    }

    @Override
    protected void scale(CreeperRenderState state, PoseStack poseStack) {
        float g = state.swelling;
        float wobble = 1.0F + (float) Math.sin(g * 100.0F) * g * 0.01F;
        g = Math.clamp(g, 0.0F, 1.0F);
        g *= g;
        g *= g;
        float s = (1.0F + g * 0.4F) * wobble;
        float hs = (1.0F + g * 0.1F) / wobble;
        poseStack.scale(s, hs, s);
    }

    @Override
    protected float getWhiteOverlayProgress(CreeperRenderState state) {
        float step = state.swelling;
        return (int) (step * 10.0F) % 2 == 0 ? 0.0F : Math.clamp(step, 0.5F, 1.0F);
    }

    @Override
    public CreeperRenderState createRenderState() {
        return new CreeperRenderState();
    }

    @Override
    public void extractRenderState(CreeperLikeRaider entity, CreeperRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        // TODO: sustituir por entity.getSwelling(partialTicks) si CreeperLikeRaider
        // expone la lógica de mecha (todavía no la tiene).
        state.swelling = 0.0F;
        // TODO: sustituir si la entidad expone si estáPowered por rayo.
        state.isPowered = false;
    }

    @Override
    public Identifier getTextureLocation(CreeperRenderState state) {
        return CREEPER_LOCATION;
    }
}