package com.datapackmobs.client.renderer;

import com.datapackmobs.raid.mount.CamelHuskMount;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.animal.camel.AdultCamelModel;
import net.minecraft.client.model.animal.camel.CamelModel;
import net.minecraft.client.model.animal.camel.CamelSaddleModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.SimpleEquipmentLayer;
import net.minecraft.client.renderer.entity.state.CamelRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;

/**
 * Renderer de {@link CamelHuskMount} (montura camello husk): reutiliza el
 * modelo adulto de camello vanilla con la capa de silla husk y la textura
 * camel_husk vanilla.
 */
@Environment(EnvType.CLIENT)
public class CamelHuskMountRenderer
        extends MobRenderer<CamelHuskMount, CamelRenderState, CamelModel> {
    private static final Identifier CAMEL_HUSK_LOCATION =
        Identifier.withDefaultNamespace("textures/entity/camel/camel_husk.png");

    public CamelHuskMountRenderer(EntityRendererProvider.Context context) {
        super(context, new AdultCamelModel(context.bakeLayer(ModelLayers.CAMEL)), 0.7F);
        this.addLayer(new SimpleEquipmentLayer<>(
            this,
            context.getEquipmentRenderer(),
            EquipmentClientInfo.LayerType.CAMEL_HUSK_SADDLE,
            state -> state.saddle,
            new CamelSaddleModel(context.bakeLayer(ModelLayers.CAMEL_HUSK_SADDLE)),
            null));
    }

    @Override
    public CamelRenderState createRenderState() {
        return new CamelRenderState();
    }

    @Override
    public void extractRenderState(CamelHuskMount entity, CamelRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.isRidden = entity.isVehicle();
        // state.saddle queda en ItemStack.EMPTY por defecto; las animaciones de
        // sentarse/dash se activan solas si la entidad las expone.
    }

    @Override
    public Identifier getTextureLocation(CamelRenderState state) {
        return CAMEL_HUSK_LOCATION;
    }
}