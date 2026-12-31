package com.datapackmobs.goal;

import com.datapackmobs.hostility.AlliedHostilityRules;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.phys.AABB;

/**
 * Objetivo de IA que hace que una entidad illager aliada ataque únicamente
 * monstruos hostiles naturales (Zombie, Skeleton, Creeper, Spider, Slime, etc.),
 * sin atacar a jugadores, aldeanos, Iron Golems ni a otros aliados del mod.
 *
 * <p>Sobrescribe {@code findTarget()} para buscar directamente el monstruo
 * hostil más cercano, en vez de tomar el {@link LivingEntity} más cercano
 * (que podría ser un aldeano o animal) y filtrarlo después. Así los aliados
 * adquieren objetivo enemigo aunque haya aldeanos entre ellos y el monstruo.
 *
 * <p>Solo selecciona objetivos con línea de visión clara y a una distancia
 * vertical razonable, evitando atacar monstruos bajo tierra o en cuevas
 * inaccesibles.
 */
public class AlliedTargetGoal extends NearestAttackableTargetGoal<LivingEntity> {

    /** Diferencia vertical máxima (bloques) para considerar un objetivo alcanzable. */
    private static final double MAX_VERTICAL_DIFF = 6.0D;

    public AlliedTargetGoal(Mob pMob) {
        super(pMob, LivingEntity.class, 10, true, false,
            (entity, level) -> AlliedHostilityRules.isHostileMonster(entity));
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
            if (!AlliedHostilityRules.isHostileMonster(entity)) {
                continue;
            }
            if (!this.mob.canAttack(entity)) {
                continue;
            }
            if (!AlliedHostilityRules.isAllowedTarget(this.mob, entity)) {
                continue;
            }
            if (!AlliedHostilityRules.isWithinEventLeash(this.mob, entity)) {
                continue;
            }
            // Línea de visión clara: no atacar a través de paredes ni bajo tierra.
            if (!this.mob.hasLineOfSight(entity)) {
                continue;
            }
            // Distancia vertical razonable: no atacar monstruos en cuevas bajo el suelo.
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
        if (AlliedHostilityRules.isRetreating(this.mob)) {
            return false;
        }
        if (!super.canUse()) {
            return false;
        }
        if (this.target != null
            && AlliedHostilityRules.isHostileMonster(this.target)
            && AlliedHostilityRules.isWithinEventLeash(this.mob, this.target)) {
            return true;
        }
        this.target = null;
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        if (AlliedHostilityRules.isRetreating(this.mob)) {
            return false;
        }
        return super.canContinueToUse()
            && this.target != null
            && AlliedHostilityRules.isHostileMonster(this.target)
            && AlliedHostilityRules.isWithinEventLeash(this.mob, this.target)
            && this.mob.hasLineOfSight(this.target)
            && Math.abs(this.mob.getY() - this.target.getY()) <= MAX_VERTICAL_DIFF;
    }
}
