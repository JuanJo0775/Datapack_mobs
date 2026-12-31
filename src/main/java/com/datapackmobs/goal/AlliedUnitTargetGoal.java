package com.datapackmobs.goal;

import com.datapackmobs.AlliedUnit;
import com.datapackmobs.hostility.AlliedHostilityRules;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.phys.AABB;

/**
 * Objetivo de IA para monstruos hostiles (Zombie, Skeleton, Creeper, Spider,
 * Slime, Ravager, etc.) que ataquen a unidades aliadas (Pillager, Vindicator,
 * Evoker, Witch, Ravager, SnowGolem, Vex), igual que atacan a aldeanos.
 *
 * <p>No usa {@link AlliedHostilityRules#isAllowedTarget} porque esa regla
 * está diseñada para aliados atacando monstruos; aquí el monstruo ataca a un
 * aliado, que es un objetivo válido para el monstruo.
 *
 * <p>Solo selecciona objetivos con línea de visión clara y a una distancia
 * vertical razonable, evitando atacar a aliados bajo tierra o en cuevas
 * inaccesibles.
 */
public class AlliedUnitTargetGoal extends NearestAttackableTargetGoal<LivingEntity> {

    /** Diferencia vertical máxima (bloques) para considerar un objetivo alcanzable. */
    private static final double MAX_VERTICAL_DIFF = 6.0D;

    public AlliedUnitTargetGoal(Mob pMob) {
        super(pMob, LivingEntity.class, 10, true, false,
            (entity, level) -> entity instanceof AlliedUnit);
    }

    @Override
    protected void findTarget() {
        net.minecraft.world.level.Level level = this.mob.level();
        if (!(level instanceof ServerLevel serverLevel)) {
            this.target = null;
            return;
        }
        double followDistance = this.getFollowDistance();
        AABB searchArea = this.getTargetSearchArea(followDistance);
        List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(
            LivingEntity.class, searchArea, entity -> entity.isAlive());
        LivingEntity best = null;
        double bestDistanceSq = Double.MAX_VALUE;
        for (LivingEntity entity : candidates) {
            if (entity == this.mob) {
                continue;
            }
            // Solo unidades aliadas son objetivos válidos para el monstruo.
            if (!(entity instanceof AlliedUnit)) {
                continue;
            }
            if (!this.mob.canAttack(entity)) {
                continue;
            }
            // El monstruo puede atacar a cualquier aliado, sin restricciones
            // de isAllowedTarget (que está pensada para aliados vs monstruos).
            if (!AlliedHostilityRules.isWithinEventLeash(this.mob, entity)) {
                continue;
            }
            // Línea de visión clara: no atacar a través de paredes ni bajo tierra.
            if (!this.mob.hasLineOfSight(entity)) {
                continue;
            }
            // Distancia vertical razonable: no atacar aliados en cuevas bajo el suelo.
            double verticalDiff = Math.abs(this.mob.getY() - entity.getY());
            if (verticalDiff > MAX_VERTICAL_DIFF) {
                continue;
            }
            double distanceSq = this.mob.distanceToSqr(entity);
            if (distanceSq < bestDistanceSq) {
                bestDistanceSq = distanceSq;
                best = entity;
            }
        }
        this.target = best;
    }

    @Override
    public boolean canUse() {
        if (!super.canUse()) {
            return false;
        }
        if (this.target != null && this.target instanceof AlliedUnit) {
            return true;
        }
        this.target = null;
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return super.canContinueToUse()
            && this.target != null
            && this.target instanceof AlliedUnit
            && this.mob.hasLineOfSight(this.target)
            && Math.abs(this.mob.getY() - this.target.getY()) <= MAX_VERTICAL_DIFF;
    }
}
