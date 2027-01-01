package com.datapackmobs.raid.monster;

import com.datapackmobs.raid.BaseRaiderMob;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Monstruo custom de incursión con comportamiento de creeper: se hincha cuando el objetivo
 * está cerca y explota (daño de área). No lleva armas ni armadura.
 *
 * <p>La explosión replica {@code Creeper.explodeCreeper()} (private, no reutilizable) usando
 * {@link Level#explode} con {@link Level.ExplosionInteraction#MOB}. Antes de {@code discard()}
 * se retira de la raid con {@code removeFromRaid(..., false)} para no corromper {@code totalHealth}
 * cuando {@code Raid.updateRaiders} detecte la entidad eliminada.
 */
public class CreeperLikeRaider extends BaseRaiderMob {

    private int swell;
    private int oldSwell;
    private int maxSwell = 30;
    private int explosionRadius = 3;
    private int swellDir;

    public CreeperLikeRaider(EntityType<? extends Raider> pType, Level pLevel) {
        super(pType, pLevel);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MOVEMENT_SPEED, 0.25D);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(2, new HurtByTargetGoal(this));
    }

    @Override
    public void tick() {
        if (this.isAlive()) {
            this.oldSwell = this.swell;

            LivingEntity target = this.getTarget();
            if (target != null && !target.isDeadOrDying() && this.distanceToSqr(target) < 9.0) {
                this.swellDir = 1;
            } else if (target == null || this.distanceToSqr(target) > 49.0) {
                this.swellDir = -1;
            }

            if (this.swellDir > 0 && this.swell == 0) {
                this.playSound(SoundEvents.CREEPER_PRIMED, 1.0F, 0.5F);
            }

            this.swell += this.swellDir;
            if (this.swell < 0) {
                this.swell = 0;
            }
            if (this.swell >= this.maxSwell) {
                this.swell = this.maxSwell;
                this.explode();
            }
        }

        super.tick();
    }

    private void explode() {
        if (this.level() instanceof ServerLevel level) {
            Raid raid = this.getCurrentRaid();
            if (raid != null) {
                raid.removeFromRaid(level, this, false);
            }
            this.dead = true;
            level.explode(this, this.getX(), this.getY(), this.getZ(), this.explosionRadius, Level.ExplosionInteraction.MOB);
            this.discard();
        }
    }

    /** Progreso de hinchado 0..1 para el renderer (animación de inflamación). */
    public float getSwelling(float pPartialTicks) {
        return Mth.lerp(pPartialTicks, this.oldSwell, this.swell) / (float) (this.maxSwell - 2);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource pSource) {
        return SoundEvents.CREEPER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CREEPER_DEATH;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pPos, BlockState pBlockState) {
        // Los creepers no emiten sonido de pasos.
    }
}