package com.datapackmobs.client.renderer;

import com.datapackmobs.raid.monster.HuskLikeRaider;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.zombie.ZombieModel;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renderer de {@link HuskLikeRaider}: reutiliza el modelo de zombi (capa
 * {@link ModelLayers#HUSK}), el render state de zombi y la textura de husk
 * vanilla. Nunca son babies.
 */
@Environment(EnvType.CLIENT)
public class HuskLikeRaiderRenderer
        extends HumanoidMobRenderer<HuskLikeRaider, ZombieRenderState, ZombieModel<ZombieRenderState>> {
    private static final Identifier HUSK_LOCATION =
        Identifier.withDefaultNamespace("textures/entity/zombie/husk.png");

    public HuskLikeRaiderRenderer(EntityRendererProvider.Context context) {
        super(context, new ZombieModel<ZombieRenderState>(context.bakeLayer(ModelLayers.HUSK)), 0.5F);

        ArmorModelSet<ZombieModel<ZombieRenderState>> armor =
            ArmorModelSet.bake(ModelLayers.HUSK_ARMOR, context.getModelSet(), ZombieModel::new);
        this.addLayer(new HumanoidArmorLayer<>(this, armor, context.getEquipmentRenderer()));
    }

    @Override
    public ZombieRenderState createRenderState() {
        return new ZombieRenderState();
    }

    @Override
    public void extractRenderState(HuskLikeRaider entity, ZombieRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.isAggressive = entity.isAggressive();
        // Esta entidad nunca se convierte en ahogado: sin temblor de conversión.
        state.isConverting = false;
    }

    @Override
    public Identifier getTextureLocation(ZombieRenderState state) {
        return HUSK_LOCATION;
    }
}