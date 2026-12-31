package com.datapackmobs.goal;

import com.datapackmobs.AlliedUnit;
import com.datapackmobs.hostility.AlliedHostilityRules;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.phys.AABB;

/**
 * Objetivo de defensa mutua entre unidades aliadas.
 *
 * <p>Cuando una unidad aliada cercana ya tiene como objetivo a un monstruo
 * hostil (porque ese monstruo la atacó o porque ella lo seleccionó), esta
 * unidad se une a la pelea atacando al mismo monstruo. Así los aliados se
 * defienden entre sí cuando un monstruo ataca a uno de los suyos, sin que la
 * provocación de un jugador se propague en cascada (esa regla sigue siendo
 * individual mediante {@link com.datapackmobs.goal.AlliedRetaliationGoal}).
 *
 * <p>Solo selecciona objetivos con línea de visión clara y distancia vertical
 * razonable, evitando atacar monstruos bajo tierra o en cuevas inaccesibles.
 */
public class AlliedDefendAllyGoal extends TargetGoal {

    private static final double DEFEND_RADIUS = 16.0D;

    /** Diferencia vertical máxima (bloques) para considerar un objetivo alcanzable. */
    private static final double MAX_VERTICAL_DIFF = 6.0D;

    public AlliedDefendAllyGoal(Mob pMob) {
        super(pMob, false);
        this.setFlags(EnumSet.of(Goal.Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (AlliedHostilityRules.isRetreating(this.mob)) {
            return false;
        }
        if (this.mob.getTarget() != null) {
            // Ya tiene objetivo propio: no lo interrumpimos.
            return false;
        }
        LivingEntity defendTarget = this.findAllyTarget();
        if (defendTarget == null) {
            return false;
        }
        this.targetMob = defendTarget;
        return true;
    }

    @Override
    public void start() {
        if (this.targetMob != null) {
            this.mob.setTarget(this.targetMob);
        }
        super.start();
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity current = this.mob.getTarget();
        if (current == null || current != this.targetMob || !current.isAlive()) {
            this.targetMob = null;
            return false;
        }
        if (!this.mob.hasLineOfSight(current)
            || Math.abs(this.mob.getY() - current.getY()) > MAX_VERTICAL_DIFF) {
            this.targetMob = null;
            return false;
        }
        return AlliedHostilityRules.isHostileMonster(current)
            && AlliedHostilityRules.isWithinEventLeash(this.mob, current)
            && super.canContinueToUse();
    }

    @Override
    public void stop() {
        this.targetMob = null;
        super.stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private LivingEntity findAllyTarget() {
        double radiusSq = DEFEND_RADIUS * DEFEND_RADIUS;
        AABB searchBox = this.mob.getBoundingBox().inflate(DEFEND_RADIUS, 8.0D, DEFEND_RADIUS);
        LivingEntity best = null;
        double bestDistanceSq = Double.MAX_VALUE;
        for (LivingEntity entity : this.mob.level().getEntitiesOfClass(
            LivingEntity.class, searchBox, entity -> entity != this.mob && entity.isAlive()
        )) {
            if (!(entity instanceof Mob allyMob)) {
                continue;
            }
            if (!(allyMob instanceof AlliedUnit)) {
                continue;
            }
            LivingEntity allyTarget = allyMob.getTarget();
            if (allyTarget == null || allyTarget == this.mob || !allyTarget.isAlive()) {
                continue;
            }
            if (!AlliedHostilityRules.isHostileMonster(allyTarget)) {
                continue;
            }
            if (!this.mob.canAttack(allyTarget)) {
                continue;
            }
            if (!AlliedHostilityRules.isAllowedTarget(this.mob, allyTarget)) {
                continue;
            }
            if (!AlliedHostilityRules.isWithinEventLeash(this.mob, allyTarget)) {
                continue;
            }
            if (!this.mob.hasLineOfSight(allyTarget)) {
                continue;
            }
            double verticalDiff = Math.abs(this.mob.getY() - allyTarget.getY());
            if (verticalDiff > MAX_VERTICAL_DIFF) {
                continue;
            }
            double distanceSq = this.mob.distanceToSqr(allyTarget);
            if (distanceSq < bestDistanceSq) {
                bestDistanceSq = distanceSq;
                best = allyTarget;
            }
        }
        return best;
    }
}
