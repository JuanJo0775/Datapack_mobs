package com.datapackmobs.raid.mixin;

import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Credita como héroe de la incursión a los jugadores cercanos al centro durante la raid.
 *
 * <p>Vanilla solo mete en {@code heroesOfTheVillage} a quien MATA un raider, y al ganar la
 * raid solo esos receives el efecto "Heroado del pueblo" + el logro {@code RAID_WIN}. Con los
 * defensores del mod haciendo la matanza, el jugador (que llamó a los defensores) no mataba
 * nada y no recibía nada. Este mixin añade a {@code heroesOfTheVillage} a los jugadores a
 * ~64 bloques del centro mientras la raid está activa, de modo que al ganar también reciben
 * el efecto y el logro.
 */
@Mixin(Raid.class)
public abstract class RaidHeroCreditMixin {

    /** Radio (al cuadrado, 64 bloques) para creditar a un jugador como héroe de la raid. */
    private static final double HERO_CREDIT_RANGE_SQR = 4096.0D;

    @Shadow
    private Set<UUID> heroesOfTheVillage;

    @Inject(method = "tick", at = @At("HEAD"))
    private void datapackmobs$creditNearbyPlayers(ServerLevel level, CallbackInfo ci) {
        // Los metodos de Raid no son visibles en compile-time dentro del mixin (la
        // clase mixin no hereda de Raid): se accede mediante cast, patron estandar.
        Raid raid = (Raid) (Object) this;
        if (!raid.isActive() || raid.isOver()) {
            return;
        }
        BlockPos center = raid.getCenter();
        if (center == null) {
            return;
        }
        Vec3 centerVec = Vec3.atBottomCenterOf(center);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(centerVec) <= HERO_CREDIT_RANGE_SQR) {
                heroesOfTheVillage.add(player.getUUID());
            }
        }
    }
}