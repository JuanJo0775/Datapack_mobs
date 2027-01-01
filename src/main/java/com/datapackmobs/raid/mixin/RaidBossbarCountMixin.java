package com.datapackmobs.raid.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.entity.raid.Raid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Muestra la cantidad de invasores vivos en el nombre del bossbar de la incursión.
 *
 * <p>Vanilla solo añade el conteo ("– N más", {@code event.minecraft.raid.raiders_remaining})
 * cuando quedan {@code <= 2} raiders. Aquí se muestra siempre que haya raiders vivos de la
 * incursión, y se refresca en cada alta/baja ({@code updateBossbar} se llama en
 * {@code addWaveMob}/{@code removeFromRaid}), de modo que el conteo va bajando al eliminar
 * monstruos. La barra (progreso = vida) la sigue gestionando vanilla.
 *
 * <p>No interfiere con los nombres de victoria/derrota ni con la cuenta atrás entre oleadas
 * (cuando {@code raidersAlive == 0} no se toca el nombre).
 */
@Mixin(Raid.class)
public abstract class RaidBossbarCountMixin {

    @Shadow
    private ServerBossEvent raidEvent;

    @Inject(method = "updateBossbar", at = @At("TAIL"))
    private void datapackmobs$showInvaderCount(CallbackInfo ci) {
        Raid self = (Raid) (Object) this;
        if (self.isOver() || !self.isActive()) {
            return;
        }
        int alive = self.getTotalRaidersAlive();
        if (alive <= 0) {
            return;
        }
        this.raidEvent.setName(
            Component.translatable("event.minecraft.raid").copy()
                .append(" - ")
                .append(Component.translatable("event.minecraft.raid.raiders_remaining", alive))
        );
    }
}