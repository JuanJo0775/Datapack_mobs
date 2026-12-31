package com.datapackmobs.goal;

import com.datapackmobs.defense.DefenseTags;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Retirada natural de los defensores convocados por el evento del asentamiento.
 *
 * <p>Mientras la entidad tenga la etiqueta de retirada, este objetivo toma el
 * control del movimiento para alejarla del centro del asentamiento. El
 * gestor del evento elimina la entidad cuando ya se ha alejado lo suficiente
 * o cuando expira el tiempo maximo de retirada.
 */
public class AlliedRetreatGoal extends Goal {

    private static final double RETREAT_DISTANCE = 32.0D;
    private static final int REPATH_INTERVAL_TICKS = 40;

    private final Mob mob;
    private final Vec3 center;
    private int nextRepathTick;

    public AlliedRetreatGoal(Mob pMob, Vec3 pCenter) {
        this.mob = pMob;
        this.center = pCenter;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return this.mob.entityTags().contains(DefenseTags.RETREAT)
            && this.mob.distanceToSqr(this.center) < RETREAT_DISTANCE * RETREAT_DISTANCE;
    }

    @Override
    public void start() {
        this.nextRepathTick = 0;
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public void tick() {
        if (--this.nextRepathTick > 0) {
            return;
        }
        this.nextRepathTick = REPATH_INTERVAL_TICKS;

        Vec3 away = this.mob.position().subtract(this.center);
        double dx = away.x;
        double dz = away.z;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 0.1D) {
            double angle = this.mob.getRandom().nextDouble() * Math.PI * 2.0D;
            dx = Math.cos(angle);
            dz = Math.sin(angle);
        } else {
            dx /= length;
            dz /= length;
        }

        Vec3 current = this.mob.position();
        double targetX = current.x + dx * 16.0D;
        double targetZ = current.z + dz * 16.0D;
        int blockX = Mth.floor(targetX);
        int blockZ = Mth.floor(targetZ);
        BlockPos targetPos = new BlockPos(
            blockX,
            this.mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, blockX, blockZ),
            blockZ);

        this.mob.getNavigation().moveTo(targetX, targetPos.getY(), targetZ, 1.15D);
        this.mob.getLookControl().setLookAt(targetX, targetPos.getY() + 1.0D, targetZ);
    }

    @Override
    public void stop() {
        this.mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
