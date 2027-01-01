package com.datapackmobs.client.renderer;

import com.datapackmobs.raid.monster.DrownedLikeRaider;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.zombie.DrownedModel;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.DrownedOuterLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renderer de {@link DrownedLikeRaider}: reutiliza el modelo de ahogado
 * (incluida su capa exterior), el render state de zombi y las texturas
 * vanilla. Nunca son babies.
 */
@Environment(EnvType.CLIENT)
public class DrownedLikeRaiderRenderer
        extends HumanoidMobRenderer<DrownedLikeRaider, ZombieRenderState, DrownedModel> {
    private static final Identifier DROWNED_LOCATION =
        Identifier.withDefaultNamespace("textures/entity/zombie/drowned.png");

    public DrownedLikeRaiderRenderer(EntityRendererProvider.Context context) {
        super(context, new DrownedModel(context.bakeLayer(ModelLayers.DROWNED)), 0.5F);

        ArmorModelSet<DrownedModel> armor =
            ArmorModelSet.bake(ModelLayers.DROWNED_ARMOR, context.getModelSet(), DrownedModel::new);
        this.addLayer(new HumanoidArmorLayer<>(this, armor, context.getEquipmentRenderer()));
        this.addLayer(new DrownedOuterLayer(this, context.getModelSet()));
    }

    @Override
    public ZombieRenderState createRenderState() {
        return new ZombieRenderState();
    }

    @Override
    public void extractRenderState(DrownedLikeRaider entity, ZombieRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.isAggressive = entity.isAggressive();
        // Esta entidad ya es ahogada: sin temblor de conversión.
        state.isConverting = false;
    }

    @Override
    public Identifier getTextureLocation(ZombieRenderState state) {
        return DROWNED_LOCATION;
    }
}