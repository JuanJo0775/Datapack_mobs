package com.datapackmobs.raid.mount;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.phys.Vec3;

/**
 * Goal de montura de incursión: la montura persigue el objetivo del jinete (su pasajero
 * controlador) o, si no lo tiene, sigue la dirección de su mirada. Se registra en
 * prioridad 0 para ganar el flag {@code MOVE} a cualquier goal de movimiento heredado de
 * {@link Raider} / {@code PatrollingMonster}.
 *
 * <p>Usa {@code getFirstPassenger()} directamente en lugar de {@code getControllingPassenger()}
 * (que devuelve {@code null} salvo override), de modo que funciona aunque la montura no
 * sobrescriba el controlador.
 */
public class RideAlongGoal extends Goal {

    private final Raider mount;
    private final double speedModifier;

    public RideAlongGoal(Raider pMount, double pSpeedModifier) {
        this.mount = pMount;
        this.speedModifier = pSpeedModifier;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return this.mount.getFirstPassenger() instanceof Mob;
    }

    @Override
    public void tick() {
        // getTarget() pertenece a Mob (vía Targeting), no a LivingEntity: el jinete de una
        // incursión siempre es un Raider (que extiende Mob).
        if (!(this.mount.getFirstPassenger() instanceof Mob rider)) {
            return;
        }

        LivingEntity target = rider.getTarget();
        if (target != null && target.isAlive()) {
            this.mount.getNavigation().moveTo(target.getX(), target.getY(), target.getZ(), this.speedModifier);
        } else if (this.mount.getNavigation().isDone()) {
            Raid raid = this.mount.getCurrentRaid();
            if (this.mount.hasActiveRaid() && raid != null && !raid.isOver()) {
                // Sin objetivo del jinete: la montura conduce a la pareja hacia el centro de
                // la incursión (la oleada spawnea ~98 bloques lejos). Una vez cerca, el jinete
                // adquiere objetivo y se vuelve a la rama de persecución.
                Vec3 posTowards = DefaultRandomPos.getPosTowards(
                    this.mount, 15, 4, Vec3.atBottomCenterOf(raid.getCenter()), (float) (Math.PI / 2)
                );
                if (posTowards != null) {
                    this.mount.getNavigation().moveTo(posTowards.x, posTowards.y, posTowards.z, this.speedModifier);
                }
            } else {
                Vec3 look = rider.getLookAngle();
                Vec3 dest = rider.position().add(look.x * 8.0D, 0.0D, look.z * 8.0D);
                this.mount.getNavigation().moveTo(dest.x, dest.y, dest.z, this.speedModifier);
            }
        }
    }
}