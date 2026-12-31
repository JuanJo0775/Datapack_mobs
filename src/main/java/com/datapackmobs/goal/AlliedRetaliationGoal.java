package com.datapackmobs.goal;

import com.datapackmobs.hostility.AlliedHostilityRules;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.player.Player;

/**
 * Respuesta individual ante daño recibido.
 *
 * <p>Sustituye a {@code HurtByTargetGoal} para aplicar la política aliada:
 * <ul>
 *   <li>Contra monstruos hostiles: responde de inmediato y de forma normal.</li>
 *   <li>Contra un jugador: solo responden Pillager, Vindicator y Witch, con
 *       una ventana limitada ({@value #PLAYER_RETALIATION_TICKS} ticks desde el
 *       último golpe) y un cooldown posterior
 *       ({@value #PLAYER_RETALIATION_COOLDOWN_TICKS} ticks). Evoker y Ravager
 *       no persiguen al jugador; el Evoker conserva su huida vanilla.</li>
 *   <li>Contra aliados, aldeanos, golems o entidades neutrales: se ignora.</li>
 * </ul>
 * Nunca se alerta a otras unidades cercanas.
 */
public class AlliedRetaliationGoal extends TargetGoal {

    public static final int PLAYER_RETALIATION_TICKS =
        AlliedHostilityRules.PLAYER_RETALIATION_WINDOW_TICKS;
    public static final int PLAYER_RETALIATION_COOLDOWN_TICKS = 200;
    private static final int MONSTER_UNSEEN_MEMORY_TICKS = 300;

    private int lastHandledTimestamp = Integer.MIN_VALUE;
    private LivingEntity retaliationTarget;
    private long retaliationEndTime;
    private long nextPlayerRetaliationTime;
    private boolean retaliatingAgainstPlayer;

    public AlliedRetaliationGoal(PathfinderMob pMob) {
        super(pMob, true);
        this.setFlags(EnumSet.of(Goal.Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        int timestamp = this.mob.getLastHurtByMobTimestamp();
        LivingEntity attacker = this.mob.getLastHurtByMob();
        if (attacker == null || timestamp == this.lastHandledTimestamp) {
            return false;
        }
        // Cualquier golpe se marca como atendido aunque no genere represalia,
        // para que no se dispare más tarde al terminar un cooldown.
        this.lastHandledTimestamp = timestamp;
        if (AlliedHostilityRules.isRetreating(this.mob)) {
            return false;
        }
        if (!attacker.isAlive() || this.mob.isAlliedTo(attacker)) {
            return false;
        }

        if (AlliedHostilityRules.isHostileMonster(attacker)) {
            if (!this.mob.canAttack(attacker)
                || !this.isWithinFollowRange(attacker)
                || !AlliedHostilityRules.isWithinEventLeash(this.mob, attacker)) {
                return false;
            }
            this.retaliatingAgainstPlayer = false;
            this.retaliationTarget = attacker;
            return true;
        }

        if (attacker instanceof Player) {
            if (!AlliedHostilityRules.canRetaliateAgainstPlayer(this.mob)) {
                return false;
            }
            long now = this.mob.level().getGameTime();
            if (now < this.nextPlayerRetaliationTime
                || !this.mob.canAttack(attacker)
                || !this.isWithinFollowRange(attacker)) {
                return false;
            }
            this.retaliatingAgainstPlayer = true;
            this.retaliationTarget = attacker;
            this.retaliationEndTime = now + PLAYER_RETALIATION_TICKS;
            return true;
        }

        // Aldeanos, golems, neutrales y otras entidades protegidas se ignoran.
        return false;
    }

    @Override
    public void start() {
        this.mob.setTarget(this.retaliationTarget);
        this.targetMob = this.retaliationTarget;
        if (this.retaliatingAgainstPlayer) {
            this.retaliationEndTime = this.mob.level().getGameTime()
                + PLAYER_RETALIATION_TICKS;
            this.unseenMemoryTicks = PLAYER_RETALIATION_TICKS;
        } else {
            this.unseenMemoryTicks = MONSTER_UNSEEN_MEMORY_TICKS;
        }
        super.start();
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity current = this.mob.getTarget();
        if (current == null
            || current != this.retaliationTarget
            || !current.isAlive()) {
            return false;
        }

        long now = this.mob.level().getGameTime();
        int timestamp = this.mob.getLastHurtByMobTimestamp();
        if (timestamp != this.lastHandledTimestamp) {
            LivingEntity newAttacker = this.mob.getLastHurtByMob();
            if (newAttacker == this.retaliationTarget
                && (this.retaliatingAgainstPlayer
                    || AlliedHostilityRules.isHostileMonster(newAttacker))) {
                // El mismo atacante sigue golpeando: se actualiza el registro
                // sin reiniciar el goal; si es un jugador se extiende la ventana.
                this.lastHandledTimestamp = timestamp;
                if (this.retaliatingAgainstPlayer) {
                    this.retaliationEndTime = now + PLAYER_RETALIATION_TICKS;
                }
            } else if (newAttacker != null
                && AlliedHostilityRules.isHostileMonster(newAttacker)) {
                // Otro monstruo acaba de golpear: cambiar de prioridad cuanto antes.
                return false;
            }
        }

        if (this.retaliatingAgainstPlayer && now >= this.retaliationEndTime) {
            return false;
        }
        return super.canContinueToUse();
    }

    @Override
    public void stop() {
        if (this.retaliatingAgainstPlayer) {
            this.nextPlayerRetaliationTime = this.mob.level().getGameTime()
                + PLAYER_RETALIATION_COOLDOWN_TICKS;
        }
        this.retaliatingAgainstPlayer = false;
        this.retaliationTarget = null;
        super.stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private boolean isWithinFollowRange(LivingEntity pTarget) {
        double followRange = this.mob.getAttributeValue(Attributes.FOLLOW_RANGE);
        return this.mob.distanceToSqr(pTarget) <= followRange * followRange;
    }
}
