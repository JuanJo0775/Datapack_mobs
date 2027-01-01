package com.datapackmobs.client.renderer;

import com.datapackmobs.raid.monster.ZombieLikeRaider;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.zombie.BabyZombieModel;
import net.minecraft.client.model.monster.zombie.ZombieModel;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renderer de {@link ZombieLikeRaider}: reutiliza el modelo, render state y texturas
 * de zombi vanilla, incluyendo el modo bebé (igual que {@code ZombieRenderer}/
 * {@code AbstractZombieRenderer}): modelo y armadura adultos para los grandes y
 * {@link BabyZombieModel} + textura {@code zombie_baby.png} para los bebés.
 *
 * <p>La elección adulto/bebé la hace {@code AgeableMobRenderer#submit} a partir de
 * {@code state.isBaby}, que {@code LivingEntityRenderer#extractRenderState} rellena
 * con {@code entity.isBaby()}.
 */
@Environment(EnvType.CLIENT)
public class ZombieLikeRaiderRenderer
        extends HumanoidMobRenderer<ZombieLikeRaider, ZombieRenderState, ZombieModel<ZombieRenderState>> {
    private static final Identifier ZOMBIE_LOCATION =
        Identifier.withDefaultNamespace("textures/entity/zombie/zombie.png");
    private static final Identifier BABY_ZOMBIE_LOCATION =
        Identifier.withDefaultNamespace("textures/entity/zombie/zombie_baby.png");

    public ZombieLikeRaiderRenderer(EntityRendererProvider.Context context) {
        super(
            context,
            new ZombieModel<ZombieRenderState>(context.bakeLayer(ModelLayers.ZOMBIE)),
            new BabyZombieModel<ZombieRenderState>(context.bakeLayer(ModelLayers.ZOMBIE_BABY)),
            0.5F
        );

        ArmorModelSet<ZombieModel<ZombieRenderState>> armor =
            ArmorModelSet.bake(ModelLayers.ZOMBIE_ARMOR, context.getModelSet(), ZombieModel::new);
        ArmorModelSet<ZombieModel<ZombieRenderState>> babyArmor =
            ArmorModelSet.bake(ModelLayers.ZOMBIE_BABY_ARMOR, context.getModelSet(), BabyZombieModel::new);
        this.addLayer(new HumanoidArmorLayer<>(this, armor, babyArmor, context.getEquipmentRenderer()));
    }

    @Override
    public ZombieRenderState createRenderState() {
        return new ZombieRenderState();
    }

    @Override
    public void extractRenderState(ZombieLikeRaider entity, ZombieRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.isAggressive = entity.isAggressive();
        // state.isBaby ya lo rellena LivingEntityRenderer#extractRenderState con
        // entity.isBaby(); se fija explícitamente para mayor claridad.
        state.isBaby = entity.isBaby();
        // Esta entidad nunca se convierte en ahogado: sin temblor de conversión.
        state.isConverting = false;
    }

    @Override
    public Identifier getTextureLocation(ZombieRenderState state) {
        return state.isBaby ? BABY_ZOMBIE_LOCATION : ZOMBIE_LOCATION;
    }
}