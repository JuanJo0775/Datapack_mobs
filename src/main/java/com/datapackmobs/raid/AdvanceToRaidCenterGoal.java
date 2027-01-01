package com.datapackmobs.raid;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.phys.Vec3;

/**
 * Lleva al raider custom hasta el <b>centro</b> de la incursión (la aldea) en vez de
 * detenerse en el borde.
 *
 * <p>{@code PathfindToRaidGoal} (vanilla) deja de persguir en cuanto {@code isVillage(pos)}
 * es cierto, así que los monstruos se quedaban en el borde de la aldea. Este goal continúa
 * hacia {@link Raid#getCenter()} hasta quedar a {@link #STOP_DISTANCE_SQ} o menos del centro
 * (o hasta que el mob tenga objetivo, en cuyo caso mandan sus goals de ataque/targeting).
 *
 * <p>Se registra en prioridad 4 (por debajo de {@code PathfindToRaidGoal}, prio 3): este goal
 * solo actúa cuando {@code PathfindToRaidGoal} ya no puede (el mob está dentro de la aldea)
 * y aún está lejos del centro.
 */
public class AdvanceToRaidCenterGoal extends Goal {

    /** No seguir avanzando cuando el mob está a <= 8 bloques (al cuadrado) del centro. */
    private static final double STOP_DISTANCE_SQ = 64.0D;

    private final Raider mob;
    private final double speedModifier;
    private int repathCooldown;

    public AdvanceToRaidCenterGoal(Raider pMob, double pSpeedModifier) {
        this.mob = pMob;
        this.speedModifier = pSpeedModifier;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return this.hasRaidInProgress() && this.mob.getTarget() == null && this.distanceToCenterSq() > STOP_DISTANCE_SQ;
    }

    @Override
    public boolean canContinueToUse() {
        return this.hasRaidInProgress() && this.mob.getTarget() == null && this.distanceToCenterSq() > STOP_DISTANCE_SQ;
    }

    @Override
    public void tick() {
        if (this.repathCooldown-- > 0) {
            return;
        }
        this.repathCooldown = 20;

        Raid raid = this.mob.getCurrentRaid();
        if (raid == null) {
            return;
        }
        Vec3 center = Vec3.atBottomCenterOf(raid.getCenter());
        Vec3 posTowards = DefaultRandomPos.getPosTowards(this.mob, 15, 4, center, (float) (Math.PI / 2));
        if (posTowards != null) {
            this.mob.getNavigation().moveTo(posTowards.x, posTowards.y, posTowards.z, this.speedModifier);
        }
    }

    private boolean hasRaidInProgress() {
        Raid raid = this.mob.getCurrentRaid();
        return this.mob.hasActiveRaid() && raid != null && !raid.isOver();
    }

    private double distanceToCenterSq() {
        Raid raid = this.mob.getCurrentRaid();
        if (raid == null) {
            return 0.0D;
        }
        return this.mob.distanceToSqr(Vec3.atBottomCenterOf(raid.getCenter()));
    }
}