package com.datapackmobs.goal;

import com.datapackmobs.hostility.AlliedHostilityRules;
import com.datapackmobs.potion.AlliedWitchPotion;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.phys.AABB;

/**
 * Objetivo de soporte de la Witch aliada: adquiere temporalmente como
 * objetivo a un aliado herido para que {@code RangedAttackGoal} le lance una
 * pocion contextual. {@code performRangedAttack} limpia el objetivo tras
 * lanzar o descartar el apoyo, y este goal aplica su propio cooldown para
 * evitar bucles de target y spam de pociones.
 */
public class AlliedHealAllyGoal extends Goal {

    private static final int HEAL_COOLDOWN_TICKS = 100;
    private static final int SEARCH_INTERVAL_TICKS = 20;
    private static final int MAX_CHASE_TICKS = 200;

    private final Witch witch;
    private LivingEntity ally;
    private long nextHealTime;
    private long nextSearchTime;
    private long chaseStartTime;

    public AlliedHealAllyGoal(Witch pWitch) {
        this.witch = pWitch;
        this.setFlags(EnumSet.of(Goal.Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        long now = this.witch.level().getGameTime();
        if (AlliedHostilityRules.isRetreating(this.witch)) {
            return false;
        }
        if (now < this.nextHealTime || now < this.nextSearchTime) {
            return false;
        }
        if (this.witch.isDrinkingPotion()) {
            this.nextSearchTime = now + SEARCH_INTERVAL_TICKS;
            return false;
        }
        if (this.witch.getTarget() != null) {
            return false;
        }
        this.nextSearchTime = now + SEARCH_INTERVAL_TICKS;

        LivingEntity candidate = this.findBestAlly();
        if (candidate == null) {
            return false;
        }
        this.ally = candidate;
        return true;
    }

    @Override
    public void start() {
        long now = this.witch.level().getGameTime();
        this.chaseStartTime = now;
        this.nextHealTime = now + HEAL_COOLDOWN_TICKS;
        this.witch.setTarget(this.ally);
    }

    @Override
    public boolean canContinueToUse() {
        if (AlliedHostilityRules.isRetreating(this.witch)) {
            return false;
        }
        if (this.ally == null || !this.ally.isAlive()) {
            return false;
        }
        if (this.witch.getTarget() != this.ally) {
            return false;
        }
        if (this.witch.level().getGameTime() - this.chaseStartTime > MAX_CHASE_TICKS) {
            return false;
        }
        return this.isValidAlly(this.ally);
    }

    @Override
    public void stop() {
        if (this.ally != null && this.witch.getTarget() == this.ally) {
            this.witch.setTarget(null);
        }
        this.ally = null;
        this.nextHealTime = this.witch.level().getGameTime() + HEAL_COOLDOWN_TICKS;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private LivingEntity findBestAlly() {
        double range = Math.max(8.0D, this.witch.getAttributeValue(Attributes.FOLLOW_RANGE));
        AABB searchBox = this.witch.getBoundingBox().inflate(range, 8.0D, range);
        LivingEntity best = null;
        double bestDistanceSq = Double.MAX_VALUE;
        for (LivingEntity candidate : this.witch.level().getEntitiesOfClass(
            LivingEntity.class, searchBox, this::isValidAlly
        )) {
            double distanceSq = this.witch.distanceToSqr(candidate);
            if (distanceSq < bestDistanceSq) {
                bestDistanceSq = distanceSq;
                best = candidate;
            }
        }
        return best;
    }

    private boolean isValidAlly(LivingEntity pEntity) {
        return pEntity != null
            && pEntity != this.witch
            && pEntity.isAlive()
            && AlliedHostilityRules.isHealableFriendly(pEntity)
            && !pEntity.isInvertedHealAndHarm()
            && pEntity.getHealth() < pEntity.getMaxHealth() * AlliedWitchPotion.HEAL_THRESHOLD_FRACTION;
    }
}
