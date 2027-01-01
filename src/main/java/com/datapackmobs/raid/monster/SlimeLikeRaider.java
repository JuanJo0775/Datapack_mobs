package com.datapackmobs.raid.monster;

import com.datapackmobs.raid.BaseRaiderMob;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;

/**
 * Monstruo custom de incursión con comportamiento de slime: se acerca al objetivo saltando
 * y dañe por contacto. No lleva armas ni armadura.
 *
 * <p>Se omite deliberadamente la división al morir (recomendación del informe de
 * investigación): los hijos creados vía {@code convertTo} no entrarían en la raid y romperían
 * el conteo de oleadas / crearían huérfanos. Tampoco se escala el tamaño dinámicamente para
 * mantener el hitbox y el conteo estables.
 */
public class SlimeLikeRaider extends BaseRaiderMob {

    public SlimeLikeRaider(EntityType<? extends Raider> pType, Level pLevel) {
        super(pType, pLevel);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 12.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.30D)
            .add(Attributes.ATTACK_DAMAGE, 2.0D);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(2, new SlimeHopGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    @Override
    public void playerTouch(Player pPlayer) {
        if (this.isEffectiveAi()) {
            this.dealContactDamage(pPlayer);
        }
    }

    @Override
    public void push(Entity pEntity) {
        super.push(pEntity);
        if (pEntity instanceof IronGolem && this.isEffectiveAi()) {
            this.dealContactDamage((LivingEntity) pEntity);
        }
    }

    private void dealContactDamage(LivingEntity pTarget) {
        if (this.level() instanceof ServerLevel level
            && this.isAlive()
            && this.isWithinMeleeAttackRange(pTarget)
            && this.hasLineOfSight(pTarget)) {
            DamageSource damageSource = this.damageSources().mobAttack(this);
            if (pTarget.hurtServer(level, damageSource, (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE))) {
                this.playSound(SoundEvents.SLIME_ATTACK, 1.0F,
                    (this.getRandom().nextFloat() - this.getRandom().nextFloat()) * 0.2F + 1.0F);
            }
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource pSource) {
        return SoundEvents.SLIME_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH;
    }

    /**
     * Movimiento de slime: persigue al objetivo y salta periódicamente. Usa la navegación
     * estándar más un salto rítmico para dar el toque "slime" sin el {@code MoveControl}
     * completo de {@code AbstractCubeMob} (no heredar de esa clase al ser {@code Raider}).
     */
    private static class SlimeHopGoal extends Goal {

        private final SlimeLikeRaider slime;
        private int jumpDelay;

        private SlimeHopGoal(SlimeLikeRaider pSlime) {
            this.slime = pSlime;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP));
            this.jumpDelay = pSlime.getRandom().nextInt(20) + 10;
        }

        @Override
        public boolean canUse() {
            return this.slime.getTarget() != null;
        }

        @Override
        public void tick() {
            LivingEntity target = this.slime.getTarget();
            if (target == null) {
                return;
            }

            this.slime.getNavigation().moveTo(target.getX(), target.getY(), target.getZ(), 1.0D);

            if (this.slime.onGround() && --this.jumpDelay <= 0) {
                this.jumpDelay = this.slime.getRandom().nextInt(20) + 10;
                this.slime.getJumpControl().jump();
                this.slime.playSound(SoundEvents.SLIME_JUMP, 1.0F, 1.0F);
            }
        }
    }
}