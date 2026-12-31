package com.datapackmobs.goal;

import com.datapackmobs.hostility.AlliedHostilityRules;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Objetivo de patrulla para defensores del asentamiento que no tienen objetivo
 * de combate. Hace que el defensor vaga por puntos por los alrededores del
 * asentamiento en lugar de quedarse quieto mirando una esquina.
 *
 * <p>Se desactiva automáticamente cuando la entidad adquiere un objetivo de
 * combate o comienza la retirada.
 */
public class AlliedPatrolGoal extends Goal {

    private static final double PATROL_RADIUS_MIN = 16.0D;
    private static final double PATROL_RADIUS_MAX = 40.0D;
    private static final int REPATH_INTERVAL_TICKS = 80;

    private final Mob mob;
    private final Vec3 center;
    private int nextRepathTick;
    private Vec3 patrolTarget;

    public AlliedPatrolGoal(Mob pMob, Vec3 pCenter) {
        this.mob = pMob;
        this.center = pCenter;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (AlliedHostilityRules.isRetreating(this.mob)) {
            return false;
        }
        if (this.mob.getTarget() != null) {
            return false;
        }
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public void start() {
        this.nextRepathTick = 0;
        this.patrolTarget = null;
    }

    @Override
    public void tick() {
        if (--this.nextRepathTick > 0) {
            return;
        }
        this.nextRepathTick = REPATH_INTERVAL_TICKS;

        if (this.patrolTarget == null
            || this.mob.distanceToSqr(this.patrolTarget) <= 4.0D) {
            this.patrolTarget = findPatrolPos();
        }

        if (this.patrolTarget != null) {
            this.mob.getNavigation().moveTo(
                this.patrolTarget.x, this.patrolTarget.y, this.patrolTarget.z, 1.0D);
            this.mob.getLookControl().setLookAt(this.patrolTarget.x, this.patrolTarget.y, this.patrolTarget.z);
        }
    }

    @Override
    public void stop() {
        this.mob.getNavigation().stop();
        this.patrolTarget = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private Vec3 findPatrolPos() {
        double angle = this.mob.getRandom().nextDouble() * Math.PI * 2.0D;
        double radius = PATROL_RADIUS_MIN
            + this.mob.getRandom().nextDouble() * (PATROL_RADIUS_MAX - PATROL_RADIUS_MIN);
        int x = (int) (this.center.x + Math.cos(angle) * radius);
        int z = (int) (this.center.z + Math.sin(angle) * radius);
        int y = this.mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new Vec3(x + 0.5D, y + 0.5D, z + 0.5D);
    }
}
