package com.datapackmobs.client.renderer;

import com.datapackmobs.raid.mount.SkeletonHorseMount;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.animal.equine.HorseModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.EquineRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renderer de {@link SkeletonHorseMount} (montura caballo esqueleto):
 * reutiliza el modelo y la textura de caballo no muerto vanilla. La silla
 * queda vacía salvo que la entidad la exponga.
 */
@Environment(EnvType.CLIENT)
public class SkeletonHorseMountRenderer
        extends MobRenderer<SkeletonHorseMount, EquineRenderState, HorseModel> {
    private static final Identifier SKELETON_HORSE_LOCATION =
        Identifier.withDefaultNamespace("textures/entity/horse/horse_skeleton.png");

    public SkeletonHorseMountRenderer(EntityRendererProvider.Context context) {
        super(context, new HorseModel(context.bakeLayer(ModelLayers.SKELETON_HORSE)), 0.75F);
    }

    @Override
    public EquineRenderState createRenderState() {
        return new EquineRenderState();
    }

    @Override
    public void extractRenderState(SkeletonHorseMount entity, EquineRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.isRidden = entity.isVehicle();
        // state.saddle y state.bodyArmorItem quedan en ItemStack.EMPTY por defecto.
    }

    @Override
    public Identifier getTextureLocation(EquineRenderState state) {
        return SKELETON_HORSE_LOCATION;
    }
}