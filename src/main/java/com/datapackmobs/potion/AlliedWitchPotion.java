package com.datapackmobs.potion;

import com.datapackmobs.hostility.AlliedHostilityRules;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;

/**
 * Tabla de decision de pociones de la Witch aliada (Fase 1B).
 *
 * <p>Reglas verificadas contra el bytecode de Minecraft 26.4.1:
 * <ul>
 *   <li>Instant Health (Healing) cura a entidades vivas normales y dana a
 *       no muertos ({@code isInvertedHealAndHarm()}).</li>
 *   <li>Instant Damage (Harming) dana a entidades vivas normales y cura a
 *       no muertos. Por tanto nunca se usa contra no muertos.</li>
 *   <li>Regeneration no afecta a no muertos (tag
 *       {@code immune_to_regeneration}); cura a vivos normales.</li>
 *   <li>Poison no afecta a inmunes a veneno (tag {@code immune_to_poison}:
 *       no muertos, aranas, etc.) y solo baja la vida hasta 1.</li>
 *   <li>Slowness y Weakness son efectos de utilidad; Weakness puede ser
 *       ignorada por inmunes (tag {@code immune_to_weakness}).</li>
 * </ul>
 *
 * <table>
 *   <caption>Decision por objetivo</caption>
 *   <tr><th>Situacion</th><th>Pocion</th><th>Motivo</th></tr>
 *   <tr><td>Aliado herido &lt;= 4 vida</td><td>Healing</td>
 *       <td>Cura inmediata; bloqueado si un enemigo vivo cercano fuera a ser
 *           curado o si un no-muerto aliado pasivo fuera a ser danado.</td></tr>
 *   <tr><td>Aliado herido &gt; 4 vida, sin Regeneration</td><td>Regeneration</td>
 *       <td>Cura sostenida; bloqueado si un enemigo vivo cercano fuera a ser
 *           curado o si el aliado ya tiene Regeneration.</td></tr>
 *   <tr><td>Enemigo no muerto</td><td>Healing</td>
 *       <td>Le dana; bloqueado si un enemigo vivo cercano fuera a ser curado.
 *           Alternativas seguras: Slowness / Weakness. Nunca Harming,
 *           Regeneration ni Poison.</td></tr>
 *   <tr><td>Enemigo vivo a distancia (&gt;= 8)</td><td>Slowness</td>
 *       <td>Frena el acercamiento, como vanilla, si no lo tiene ya.</td></tr>
 *   <tr><td>Enemigo vivo sano (&gt;= 8 vida)</td><td>Poison</td>
 *       <td>Solo si no es inmune y no esta ya envenenado.</td></tr>
 *   <tr><td>Enemigo vivo cuerpo a cuerpo (&lt;= 3)</td><td>Weakness</td>
 *       <td>Probabilidad 0.25 como vanilla, si no es inmune ni lo tiene ya.</td></tr>
 *   <tr><td>Enemigo vivo restante</td><td>Harming</td>
 *       <td>Dano directo; bloqueado si un no-muerto enemigo cercano fuera a
 *           ser curado. Si se bloquea se intentan Slowness/Weakness.</td></tr>
 *   <tr><td>Jugador que provoca (respuesta limitada)</td>
 *       <td>Slowness o Weakness</td>
 *       <td>Sin dano directo; se lanza como maximo una vez por provocacion y
 *           se limpia el objetivo. Bloqueado si hay no-hostiles cerca.</td></tr>
 * </table>
 *
 * <p>Seguridad de area: el radio real de una splash potion es 4.0 bloques
 * ({@code AbstractThrownPotion.SPLASH_RANGE}). Para compensar el movimiento
 * del objetivo y el punto de impacto se comprueba un margen de 2 bloques.
 * Cualquier potion ofensiva se cancela si dentro de ese margen hay una
 * entidad protegida, pasiva o neutral; ademas se comprueba que la pocion
 * elegida no cure a enemigos ni dane a aliados. La auto-curacion vanilla de
 * la Witch (beber pociones en {@code aiStep}) no se modifica.
 */
public enum AlliedWitchPotion {

    HEAL_ALLY_HEALING(Potions.HEALING, false),
    HEAL_ALLY_REGENERATION(Potions.REGENERATION, false),
    ATTACK_UNDEAD_HEALING(Potions.HEALING, true),
    ATTACK_LIVING_SLOWNESS(Potions.SLOWNESS, true),
    ATTACK_LIVING_POISON(Potions.POISON, true),
    ATTACK_LIVING_WEAKNESS(Potions.WEAKNESS, true),
    ATTACK_LIVING_HARMING(Potions.HARMING, true),
    RETALIATE_SLOWNESS(Potions.SLOWNESS, false),
    RETALIATE_WEAKNESS(Potions.WEAKNESS, false);

    /** Por debajo de esta fraccion de vida se considera que un aliado esta herido. */
    public static final float HEAL_THRESHOLD_FRACTION = 0.75F;

    /** Margen extra de seguridad sobre SPLASH_RANGE (4.0) para evitar dano/curas colaterales. */
    private static final double SPLASH_SAFETY_MARGIN = 0.5D;

    private final Holder<Potion> potion;
    private final boolean offensive;

    AlliedWitchPotion(Holder<Potion> pPotion, boolean pOffensive) {
        this.potion = pPotion;
        this.offensive = pOffensive;
    }

    public Holder<Potion> potion() {
        return this.potion;
    }

    public boolean isOffensive() {
        return this.offensive;
    }

    /**
     * Entidades vivas dentro del radio de seguridad alrededor del objetivo,
     * excluyendo a la propia Witch y al objetivo.
     */
    public static List<LivingEntity> nearbySplashTargets(Witch pWitch, LivingEntity pCenter) {
        double radius = AbstractThrownPotion.SPLASH_RANGE + SPLASH_SAFETY_MARGIN;
        double radiusSq = radius * radius;
        return pWitch.level().getEntitiesOfClass(
            LivingEntity.class,
            pCenter.getBoundingBox().inflate(radius),
            entity -> entity != pWitch
                && entity != pCenter
                && entity.isAlive()
                && pCenter.distanceToSqr(entity) <= radiusSq);
    }

    /**
     * Elige una pocion de soporte para un aliado herido. Devuelve null si no
     * es seguro lanzar (por ejemplo, curaria a un enemigo vivo cercano).
     */
    public static AlliedWitchPotion selectForAlly(LivingEntity pAlly, List<LivingEntity> pNearby) {
        if (pAlly == null || !pAlly.isAlive() || pAlly.isInvertedHealAndHarm()) {
            return null;
        }
        if (hasLivingHostileNearby(pNearby)) {
            return null;
        }
        if (pAlly.getHealth() <= 4.0F) {
            if (hasProtectedUndeadNearby(pNearby)) {
                return null;
            }
            return HEAL_ALLY_HEALING;
        }
        if (pAlly.hasEffect(MobEffects.REGENERATION)
            || !canBeAffected(pAlly, MobEffects.REGENERATION)) {
            return null;
        }
        return HEAL_ALLY_REGENERATION;
    }

    /**
     * Elige una pocion ofensiva contra un monstruo hostil, evitando curar
     * no muertos con Harming, curar vivos con Healing, usar Poison en inmunes
     * y salpicar a aliados/protegidos.
     */
    public static AlliedWitchPotion selectForEnemy(
        Witch pWitch,
        LivingEntity pTarget,
        List<LivingEntity> pNearby
    ) {
        if (pTarget == null || !pTarget.isAlive() || hasForbiddenBystander(pNearby)) {
            return null;
        }

        if (pTarget.isInvertedHealAndHarm()) {
            // Healing dana a no muertos; solo es seguro si no cura a ningun
            // otro enemigo vivo que este dentro del radio.
            if (!hasLivingHostileNearby(pNearby)) {
                return ATTACK_UNDEAD_HEALING;
            }
            if (!pTarget.hasEffect(MobEffects.SLOWNESS)
                && canBeAffected(pTarget, MobEffects.SLOWNESS)) {
                return ATTACK_LIVING_SLOWNESS;
            }
            if (!pTarget.hasEffect(MobEffects.WEAKNESS)
                && canBeAffected(pTarget, MobEffects.WEAKNESS)) {
                return ATTACK_LIVING_WEAKNESS;
            }
            return null;
        }

        double distanceSq = pWitch.distanceToSqr(pTarget);

        if (distanceSq >= 64.0D
            && !pTarget.hasEffect(MobEffects.SLOWNESS)
            && canBeAffected(pTarget, MobEffects.SLOWNESS)) {
            return ATTACK_LIVING_SLOWNESS;
        }
        if (pTarget.getHealth() >= 8.0F
            && !pTarget.hasEffect(MobEffects.POISON)
            && canBeAffected(pTarget, MobEffects.POISON)) {
            return ATTACK_LIVING_POISON;
        }
        if (distanceSq <= 9.0D
            && !pTarget.hasEffect(MobEffects.WEAKNESS)
            && canBeAffected(pTarget, MobEffects.WEAKNESS)
            && pWitch.getRandom().nextFloat() < 0.25F) {
            return ATTACK_LIVING_WEAKNESS;
        }
        if (!hasUndeadHostileNearby(pNearby)) {
            return ATTACK_LIVING_HARMING;
        }
        // Harming curaria a no muertos cercanos: usar solo utilidad segura.
        if (!pTarget.hasEffect(MobEffects.SLOWNESS)
            && canBeAffected(pTarget, MobEffects.SLOWNESS)) {
            return ATTACK_LIVING_SLOWNESS;
        }
        if (!pTarget.hasEffect(MobEffects.WEAKNESS)
            && canBeAffected(pTarget, MobEffects.WEAKNESS)) {
            return ATTACK_LIVING_WEAKNESS;
        }
        return null;
    }

    /**
     * Respuesta limitada de la Witch a un jugador que la ha provocado:
     * solo debuff sin dano directo y sin salpicar a aliados/protegidos.
     */
    public static AlliedWitchPotion selectForRetaliation(
        LivingEntity pTarget,
        List<LivingEntity> pNearby
    ) {
        if (pTarget == null || !pTarget.isAlive() || hasForbiddenBystander(pNearby)) {
            return null;
        }
        if (!pTarget.hasEffect(MobEffects.SLOWNESS)
            && canBeAffected(pTarget, MobEffects.SLOWNESS)) {
            return RETALIATE_SLOWNESS;
        }
        if (!pTarget.hasEffect(MobEffects.WEAKNESS)
            && canBeAffected(pTarget, MobEffects.WEAKNESS)) {
            return RETALIATE_WEAKNESS;
        }
        return null;
    }

    private static boolean canBeAffected(LivingEntity pTarget, Holder<MobEffect> pEffect) {
        return pTarget.canBeAffected(new MobEffectInstance(pEffect, 1));
    }

    private static boolean hasForbiddenBystander(List<LivingEntity> pNearby) {
        for (LivingEntity entity : pNearby) {
            // Cualquier entidad que no sea un monstruo hostil valido esta
            // protegida o es pasiva/neutral: no debe recibir una splash ofensiva.
            if (!AlliedHostilityRules.isHostileMonster(entity)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasLivingHostileNearby(List<LivingEntity> pNearby) {
        for (LivingEntity entity : pNearby) {
            if (AlliedHostilityRules.isHostileMonster(entity)
                && !entity.isInvertedHealAndHarm()) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasUndeadHostileNearby(List<LivingEntity> pNearby) {
        for (LivingEntity entity : pNearby) {
            if (AlliedHostilityRules.isHostileMonster(entity)
                && entity.isInvertedHealAndHarm()) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasProtectedUndeadNearby(List<LivingEntity> pNearby) {
        for (LivingEntity entity : pNearby) {
            if (!AlliedHostilityRules.isHostileMonster(entity)
                && entity.isInvertedHealAndHarm()) {
                return true;
            }
        }
        return false;
    }
}
