package com.datapackmobs.client.renderer;

import com.datapackmobs.raid.mount.SheepMount;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.animal.sheep.SheepModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.SheepWoolLayer;
import net.minecraft.client.renderer.entity.layers.SheepWoolUndercoatLayer;
import net.minecraft.client.renderer.entity.state.SheepRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;

/**
 * Renderer de {@link SheepMount} (montura de oveja): reutiliza el modelo de
 * oveja vanilla con sus capas de lana y la textura vanilla. La lana es
 * siempre blanca y la oveja nunca está esquilada.
 */
@Environment(EnvType.CLIENT)
public class SheepMountRenderer
        extends MobRenderer<SheepMount, SheepRenderState, SheepModel> {
    private static final Identifier SHEEP_LOCATION =
        Identifier.withDefaultNamespace("textures/entity/sheep/sheep.png");

    public SheepMountRenderer(EntityRendererProvider.Context context) {
        super(context, new SheepModel(context.bakeLayer(ModelLayers.SHEEP)), 0.7F);
        this.addLayer(new SheepWoolUndercoatLayer(this, context.getModelSet()));
        this.addLayer(new SheepWoolLayer(this, context.getModelSet()));
    }

    @Override
    public SheepRenderState createRenderState() {
        return new SheepRenderState();
    }

    @Override
    public void extractRenderState(SheepMount entity, SheepRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        // Montura siempre con lana blanca, sin esquilar y sin nombre jeb_.
        state.woolColor = DyeColor.WHITE;
        state.isSheared = false;
        state.isJebSheep = false;
        // Sin animación de pastoreo.
        state.headEatPositionScale = 0.0F;
        state.headEatAngleScale = 0.0F;
    }

    @Override
    public Identifier getTextureLocation(SheepRenderState state) {
        return SHEEP_LOCATION;
    }
}