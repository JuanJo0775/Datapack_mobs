package com.datapackmobs.mixin.ravager;

import com.datapackmobs.AlliedIllager;
import com.datapackmobs.goal.AlliedGoals;
import com.datapackmobs.hostility.AlliedHostilityRules;
import com.datapackmobs.mixin.MobAccessor;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Reemplaza los objetivos vanilla del Ravager (jugador, aldeano, Iron Golem,
 * alerta en grupo) por {@link AlliedGoals}: solo monstruos hostiles y
 * provocación individual. Además:
 * <ul>
 *   <li>El rugido solo daña y empuja a monstruos hostiles, nunca a jugadores,
 *       aldeanos, golems ni aliados.</li>
 *   <li>No destruye hojas/estructuras en el alcance inicial (se conserva el
 *       resto del comportamiento vanilla de carga y ataque).</li>
 * </ul>
 */
@Mixin(Ravager.class)
public abstract class RavagerMixin implements AlliedIllager {

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void registerAlliedGoals(CallbackInfo ci) {
        AlliedGoals.install((Ravager) (Object) this,
            ((MobAccessor) this).getTargetSelector());
    }

    /**
     * El Ravager vanilla rompe hojas al colisionar si mobGriefing está activo.
     * En el alcance inicial las unidades aliadas no destruyen bloques.
     */
    @Redirect(
        method = "aiStep",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;)Z"
        )
    )
    private boolean datapackmobs$preventRavagerBlockDestruction(
        ServerLevel pLevel,
        BlockPos pPos,
        boolean pDrop,
        Entity pEntity
    ) {
        return false;
    }

    @Redirect(
        method = "roar",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
        )
    )
    private List<LivingEntity> datapackmobs$filterRoarTargets(
        Level pLevel,
        Class<LivingEntity> pEntityClass,
        AABB pArea,
        Predicate<? super LivingEntity> pFilter
    ) {
        return pLevel.getEntitiesOfClass(
            pEntityClass,
            pArea,
            entity -> pFilter.test(entity)
                && AlliedHostilityRules.isHostileMonster(entity));
    }

    @Redirect(
        method = "applyRoarKnockbackClient",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
        )
    )
    private List<LivingEntity> datapackmobs$filterClientRoarTargets(
        Level pLevel,
        Class<LivingEntity> pEntityClass,
        AABB pArea,
        Predicate<? super LivingEntity> pFilter
    ) {
        return pLevel.getEntitiesOfClass(
            pEntityClass,
            pArea,
            entity -> pFilter.test(entity)
                && AlliedHostilityRules.isHostileMonster(entity));
    }
}
