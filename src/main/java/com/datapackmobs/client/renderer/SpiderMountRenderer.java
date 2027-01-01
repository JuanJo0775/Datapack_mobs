package com.datapackmobs.client.renderer;

import com.datapackmobs.raid.mount.SpiderMount;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.spider.SpiderModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.SpiderEyesLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renderer de {@link SpiderMount} (montura de araña del spider jockey):
 * reutiliza el modelo de araña (con su capa de ojos) y la textura vanilla.
 * Al igual que la araña vanilla, voltea 180 grados para caminar por techos.
 */
@Environment(EnvType.CLIENT)
public class SpiderMountRenderer
        extends MobRenderer<SpiderMount, LivingEntityRenderState, SpiderModel> {
    private static final Identifier SPIDER_LOCATION =
        Identifier.withDefaultNamespace("textures/entity/spider/spider.png");

    public SpiderMountRenderer(EntityRendererProvider.Context context) {
        super(context, new SpiderModel(context.bakeLayer(ModelLayers.SPIDER)), 0.8F);
        this.addLayer(new SpiderEyesLayer<>(this));
    }

    @Override
    protected float getFlipDegrees() {
        return 180.0F;
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return SPIDER_LOCATION;
    }
}