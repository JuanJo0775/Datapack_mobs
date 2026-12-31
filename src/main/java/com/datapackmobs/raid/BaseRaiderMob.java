package com.datapackmobs.raid;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Raider;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Clase base abstracta para todas las entidades personalizadas que extienden {@link Raider}
 * y se utilizan como sustitutas de monstruos en las oleadas de incursión.
 *
 * <p>Esta clase provee la integración técnica con el sistema de Raid vanilla
 * ({@code groupRaiderMap}, {@code getTotalRaidersAlive()}, {@code removeFromRaid()},
 * persistencia y auto-registro al cargar chunks) sin heredar comportamiento
 * de Illager (patrulla de saqueador, celebración, estandarte, buffs de raid).
 *
 * <p>Cada subclase debe implementar su propio {@link #registerGoals()} con
 * la IA característica del monstruo que representa (zombi, esqueleto,
 * creeper, araña, slime, ahogado).
 */
public abstract class BaseRaiderMob extends Raider {

    private static final EntityDataAccessor<Boolean> DATA_CUSTOM_RAID =
        SynchedEntityData.defineId(BaseRaiderMob.class, EntityDataSerializers.BOOLEAN);

    protected BaseRaiderMob(EntityType<? extends Raider> pType, Level pLevel) {
        super(pType, pLevel);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_CUSTOM_RAID, true);
    }

    /**
     * Define los atributos base de la entidad. Cada subclase puede sobrescribir
     * para ajustar valores según el monstruo que represente.
     */
    public static AttributeSupplier.Builder createBaseAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 20.0D)
            .add(Attributes.ARMOR, 0.0D)
            .add(Attributes.ATTACK_DAMAGE, 2.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.25D)
            .add(Attributes.ATTACK_SPEED, 1.0D)
            .add(Attributes.FOLLOW_RANGE, 16.0D)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.0D);
    }

    @Override
    public void registerGoals() {
        // Intencionadamente vacío. Cada subclase debe implementar su propia IA.
        // No añadir comportamiento de Illager (patrulla, celebración, estandarte, buffs).
    }

    @Override
    public boolean canBeLeader() {
        // Las entidades personalizadas no son líderes de patrulla de Illager.
        return false;
    }

    @Override
    public void applyRaidBuffs(ServerLevelAccessor pLevel, int pWave, boolean pIsLeader) {
        // No aplicar buffs de Illager. Las entidades personalizadas no reciben
        // mejoras específicas de saqueador.
    }

    @Override
    public boolean isAlliedTo(LivingEntity pOther) {
        // Las entidades personalizadas no son aliadas de Illagers ni Raiders vanilla.
        return false;
    }

    @Override
    public Component getDisplayName() {
        return Component.literal(this.getType().getRegistryName().toString());
    }

    @Override
    public boolean isInvulnerableTo(DamageSource pSource) {
        return super.isInvulnerableTo(pSource);
    }

    @Override
    public boolean removeWhenFarAway(double pDistance) {
        // Heredado de Raider: devuelve false si está en una incursión (no se despieza por distancia).
        return super.removeWhenFarAway(pDistance);
    }

    @Override
    public boolean requiresCustomPersistence() {
        // Heredado de Raider: devuelve true si está en una incursión (se guarda con el chunk).
        return super.requiresCustomPersistence();
    }

    @Override
    public MobSpawnType getSpawnType() {
        return MobSpawnType.EVENT;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag pTag) {
        super.readAdditionalSaveData(pTag);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag pTag) {
        super.addAdditionalSaveData(pTag);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // Auto-registro: Raider.aiStep ya maneja la reconexión a la incursión
        // al cargar desde chunk si canJoinRaid y sin currentRaid.
    }

    @Override
    public Pose getPose() {
        return super.getPose();
    }

    public boolean isCustomRaidMob() {
        return this.entityData.get(DATA_CUSTOM_RAID);
    }
}
