package com.datapackmobs.mixin;

import com.datapackmobs.AlliedUnit;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hace que todas las unidades aliadas del mod se consideren aliadas entre sí
 * mediante el mecanismo vanilla {@code considersEntityAsAlly}. Así los fangs,
 * los checks de targeting y las comprobaciones de daño incidental tratan a
 * Pillagers, Vindicators, Evokers, Witches, Ravagers y Vexes aliados como un
 * mismo bando sin depender de equipos de scoreboard.
 */
@Mixin(Entity.class)
public abstract class EntityMixin {

    @Inject(method = "considersEntityAsAlly", at = @At("HEAD"), cancellable = true)
    private void datapackmobs$alliedUnitsConsiderEachOtherAllies(
        Entity pEntity,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if ((Object) this instanceof AlliedUnit && pEntity instanceof AlliedUnit) {
            cir.setReturnValue(true);
        }
    }
}
