package com.datapackmobs.raid.monster;

import com.datapackmobs.raid.BaseRaiderMob;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Monstruo custom de incursión con comportamiento de zombi: persecución y ataque
 * cuerpo a cuerpo. Extiende {@link Raider} solo para la integración con el sistema
 * de incursiones; no hereda comportamiento de Illager.
 *
 * <p>La quemadura solar la aporta el tag {@code minecraft:burn_in_daylight}
 * (ver {@code data/minecraft/tags/entity_type/burn_in_daylight.json}), que incluye a
 * {@code datapack_mobs:zombie_like_raider}; un casco en {@code HEAD} la bloquea.
 */
public class ZombieLikeRaider extends BaseRaiderMob {

    /**
     * Dato sincronizado que indica si esta entidad es un bebé, replicando el patrón
     * vanilla de {@code net.minecraft.world.entity.monster.zombie.Zombie}
     * ({@code DATA_BABY_ID}). Se sincroniza cliente-servidor para que el renderer
     * pueda elegir el modelo/textura de bebé.
     */
    private static final EntityDataAccessor<Boolean> DATA_BABY =
        SynchedEntityData.defineId(ZombieLikeRaider.class, EntityDataSerializers.BOOLEAN);

    /**
     * Dimensiones del bebé zombi vanilla: {@code EntityDimensions.scalable(0.49F, 0.98F)},
     * exactamente el {@code BABY_DIMENSIONS} de {@code Zombie} (sin eye height ni
     * attachments personalizados). Al ser {@code scalable}, el renderer las escala según
     * el tamaño de la entidad.
     */
    private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.49F, 0.98F);

    public ZombieLikeRaider(EntityType<? extends Raider> pType, Level pLevel) {
        super(pType, pLevel);
    }

    /**
     * Registra el dato sincronizado {@link #DATA_BABY} con valor inicial {@code false}.
     * Llama a {@code super} porque {@code Raider}/{@code Mob} también definen sus datos.
     */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BABY, false);
    }

    /**
     * Indica si esta entidad es un bebé. Sobrescribe a {@code LivingEntity#isBaby()}
     * (que devuelve {@code false} por defecto), igual que hace {@code Zombie}.
     */
    @Override
    public boolean isBaby() {
        return this.getEntityData().get(DATA_BABY);
    }

    /**
     * Marca o desmarca la entidad como bebé. Sobrescribe a {@code Mob#setBaby(boolean)}
     * (vacío en vanilla), igual que hace {@code Zombie}.
     */
    @Override
    public void setBaby(boolean baby) {
        this.getEntityData().set(DATA_BABY, baby);
    }

    /**
     * Devuelve {@link #BABY_DIMENSIONS} cuando es bebé y de lo contrario delega en el
     * comportamiento por defecto, réplica exacta de {@code Zombie#getDefaultDimensions}.
     */
    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return this.isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    /**
     * Al actualizarse el dato {@link #DATA_BABY} (por ejemplo, al sincronizarse desde el
     * servidor), refresca las dimensiones para que el hitbox cambie al tamaño de bebé,
     * igual que {@code Zombie#onSyncedDataUpdated}.
     */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        if (DATA_BABY.equals(accessor)) {
            this.refreshDimensions();
        }

        super.onSyncedDataUpdated(accessor);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.FOLLOW_RANGE, 35.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.23D)
            .add(Attributes.ATTACK_DAMAGE, 3.0D)
            .add(Attributes.ARMOR, 2.0D);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0D, false));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, false));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ZOMBIE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource pSource) {
        return SoundEvents.ZOMBIE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ZOMBIE_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pPos, BlockState pBlockState) {
        this.playSound(SoundEvents.ZOMBIE_STEP, 0.15F, 1.0F);
    }
}