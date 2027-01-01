package com.datapackmobs.raid;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.PathfindToRaidGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;

/**
 * Clase base abstracta para todas las entidades personalizadas que extienden
 * {@link Raider} y sustituyen a los Illagers en las oleadas de incursión.
 *
 * <p>Provee únicamente la integración con el sistema vanilla de {@code Raid}
 * ({@code groupRaiderMap}, conteo, progresión, persistencia y re-asociación al
 * cargar chunks). No hereda los goals de Illager ni de patrulla porque
 * {@link #registerGoals()} no llama a {@code super.registerGoals()}.
 *
 * <p>Cada subclase implementa su propia IA característica del monstruo que
 * representa y su atributo estático {@code createAttributes()}.
 */
public abstract class BaseRaiderMob extends Raider {

    protected BaseRaiderMob(EntityType<? extends Raider> pType, Level pLevel) {
        super(pType, pLevel);
    }

    /**
     * Atributos base comunes a los monstruos de raid custom.
     */
    public static AttributeSupplier.Builder createBaseAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 20.0D)
            .add(Attributes.ARMOR, 0.0D)
            .add(Attributes.ATTACK_DAMAGE, 3.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.23D)
            .add(Attributes.ATTACK_SPEED, 1.0D)
            .add(Attributes.FOLLOW_RANGE, 35.0D)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.0D);
    }

    /**
     * No llama a {@code super.registerGoals()} para no heredar los goals de Illager
     * (estandarte de líder, celebración, patrulla lejana de {@code PatrollingMonster}).
     *
     * <p>SÍ añade {@link PathfindToRaidGoal}: la oleada spawnea a ~98 bloques del centro de
     * la incursión ({@code Raid.findRandomSpawnPos}) y, sin este goal, los monstruos se
     * quedarían lejos (su targeting llega a ~35 bloques) y la incursión parecería vacía
     * aunque la barra del jefe muestre vida. El goal los lleva hacia el centro (la aldea)
     * mientras no tengan objetivo ni estén ya dentro de una aldea; al acercarse, los goals
     * de ataque/targeting de cada subclase toman el control.
     */
    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(3, new PathfindToRaidGoal<>(this));
        // PathfindToRaidGoal se detiene en el borde de la aldea (isVillage); este goal empuja
        // al mob hasta el centro de la incursión para que persiga a aldeanos/defensores.
        // Velocidad 1.25x: la oleada spawnea lejos (~98 bloques) y así llegan antes a la aldea.
        this.goalSelector.addGoal(4, new AdvanceToRaidCenterGoal(this, 1.25D));
    }

    /**
     * Las entidades custom no pueden ser líderes de incursión: evita convertirse
     * en portadoras del estandarte ominoso y conserva el flujo de la raid.
     */
    @Override
    public boolean canBeLeader() {
        return false;
    }

    @Override
    public SoundEvent getCelebrateSound() {
        return SoundEvents.RAVAGER_CELEBRATE;
    }

    /**
     * Punto de aplicación del equipamiento progresivo por oleada. Vanilla llama
     * a este método desde {@code Raid.joinRaid} con el número de oleada (1-based)
     * después de {@code finalizeSpawn} y con la raid ya asignada.
     */
    @Override
    public void applyRaidBuffs(ServerLevel pLevel, int pWave, boolean pIsCaptain) {
        WaveEquipment.equipForWave(this, pLevel, pWave);
    }
}
