package com.datapackmobs.client.renderer;

import com.datapackmobs.raid.mount.ZombieHorseMount;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.animal.equine.HorseModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.EquineRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renderer de {@link ZombieHorseMount} (montura caballo zombi): reutiliza el
 * modelo y la textura de caballo no muerto vanilla. La silla y la armadura
 * corporal quedan vacías salvo que la entidad las exponga.
 */
@Environment(EnvType.CLIENT)
public class ZombieHorseMountRenderer
        extends MobRenderer<ZombieHorseMount, EquineRenderState, HorseModel> {
    private static final Identifier ZOMBIE_HORSE_LOCATION =
        Identifier.withDefaultNamespace("textures/entity/horse/horse_zombie.png");

    public ZombieHorseMountRenderer(EntityRendererProvider.Context context) {
        super(context, new HorseModel(context.bakeLayer(ModelLayers.ZOMBIE_HORSE)), 0.75F);
    }

    @Override
    public EquineRenderState createRenderState() {
        return new EquineRenderState();
    }

    @Override
    public void extractRenderState(ZombieHorseMount entity, EquineRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.isRidden = entity.isVehicle();
        // state.saddle y state.bodyArmorItem quedan en ItemStack.EMPTY por defecto.
    }

    @Override
    public Identifier getTextureLocation(EquineRenderState state) {
        return ZOMBIE_HORSE_LOCATION;
    }
}