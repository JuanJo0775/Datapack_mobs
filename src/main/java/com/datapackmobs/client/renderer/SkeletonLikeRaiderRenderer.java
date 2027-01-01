package com.datapackmobs.client.renderer;

import com.datapackmobs.raid.monster.SkeletonLikeRaider;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.skeleton.SkeletonModel;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.SkeletonRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Items;

/**
 * Renderer de {@link SkeletonLikeRaider}: reutiliza el modelo de esqueleto,
 * el render state de esqueleto y la textura vanilla. Detecta el arco en la
 * mano principal para la pose de disparo.
 */
@Environment(EnvType.CLIENT)
public class SkeletonLikeRaiderRenderer
        extends HumanoidMobRenderer<SkeletonLikeRaider, SkeletonRenderState, SkeletonModel<SkeletonRenderState>> {
    private static final Identifier SKELETON_LOCATION =
        Identifier.withDefaultNamespace("textures/entity/skeleton/skeleton.png");

    public SkeletonLikeRaiderRenderer(EntityRendererProvider.Context context) {
        super(context,
            new SkeletonModel<SkeletonRenderState>(context.bakeLayer(ModelLayers.SKELETON)),
            0.5F);

        ArmorModelSet<SkeletonModel<SkeletonRenderState>> armor =
            ArmorModelSet.bake(ModelLayers.SKELETON_ARMOR, context.getModelSet(), SkeletonModel::new);
        this.addLayer(new HumanoidArmorLayer<>(this, armor, context.getEquipmentRenderer()));
    }

    @Override
    public SkeletonRenderState createRenderState() {
        return new SkeletonRenderState();
    }

    @Override
    public void extractRenderState(SkeletonLikeRaider entity, SkeletonRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.isAggressive = entity.isAggressive();
        // Esta entidad no tiene animación de temblor propia.
        state.isShaking = false;
        state.isHoldingBow = entity.getMainHandItem().is(Items.BOW);
    }

    @Override
    protected HumanoidModel.ArmPose getArmPose(SkeletonLikeRaider mob, HumanoidArm arm) {
        return mob.getMainArm() == arm && mob.isAggressive() && mob.getMainHandItem().is(Items.BOW)
            ? HumanoidModel.ArmPose.BOW_AND_ARROW
            : super.getArmPose(mob, arm);
    }

    @Override
    public Identifier getTextureLocation(SkeletonRenderState state) {
        return SKELETON_LOCATION;
    }
}