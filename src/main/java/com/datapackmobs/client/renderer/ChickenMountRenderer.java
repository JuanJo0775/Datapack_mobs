package com.datapackmobs.client.renderer;

import com.datapackmobs.raid.mount.ChickenMount;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.animal.chicken.AdultChickenModel;
import net.minecraft.client.model.animal.chicken.ChickenModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.ChickenRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renderer de {@link ChickenMount} (montura de pollo): reutiliza el modelo
 * adulto de pollo vanilla y la textura templada. El estado de variante no se
 * usa porque la textura es fija.
 */
@Environment(EnvType.CLIENT)
public class ChickenMountRenderer
        extends MobRenderer<ChickenMount, ChickenRenderState, ChickenModel> {
    private static final Identifier CHICKEN_LOCATION =
        Identifier.withDefaultNamespace("textures/entity/chicken/chicken_temperate.png");

    public ChickenMountRenderer(EntityRendererProvider.Context context) {
        super(context, new AdultChickenModel(context.bakeLayer(ModelLayers.CHICKEN)), 0.3F);
    }

    @Override
    public ChickenRenderState createRenderState() {
        return new ChickenRenderState();
    }

    @Override
    public void extractRenderState(ChickenMount entity, ChickenRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        // Aleteo continuo basado en los ticks de la entidad; sin variación de velocidad.
        state.flap = entity.tickCount + partialTicks;
        state.flapSpeed = 0.0F;
        // ChickenVariant es un record resuelto desde registry y esta entidad no
        // lo usa: la textura devuelta por getTextureLocation es fija.
        state.variant = null;
    }

    @Override
    public Identifier getTextureLocation(ChickenRenderState state) {
        return CHICKEN_LOCATION;
    }
}