package com.datapackmobs.hostility;

import com.datapackmobs.AlliedUnit;
import com.datapackmobs.defense.DefenseTags;
import com.datapackmobs.raid.BaseRaiderMob;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.monster.illager.Vindicator;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.phys.Vec3;

/**
 * Reglas de hostilidad y provocación para entidades aliadas del mod.
 *
 * <p>Define quiénes son considerados protegidos (no se les ataca) y
 * quiénes son considerados enemigos (se les ataca en Fase 1B).
 */
public final class AlliedHostilityRules {

    /** Ventana maxima de retaliacion contra un jugador desde el ultimo golpe. */
    public static final int PLAYER_RETALIATION_WINDOW_TICKS = 100;

    /** Distancia maxima desde el centro del evento a la que un defensor persigue. */
    public static final double DEFENSE_CHASE_RADIUS = 64.0D;

    private AlliedHostilityRules() {
    }

    /**
     * Retorna true si la entidad es un protegido (jugador, aldeano,
     * Iron Golem, o cualquier entidad aliada del mod, incluidos los Vexes
     * invocados por un Evoker aliado y los Snow Golems aliados).
     */
    public static boolean isProtected(LivingEntity pEntity) {
        return pEntity instanceof AlliedUnit
            || pEntity instanceof Player
            || pEntity instanceof AbstractVillager
            || pEntity instanceof IronGolem;
    }

    /**
     * Retorna true si la entidad es un aliado o protegido al que la Witch puede
     * dar soporte con pociones: illagers aliados (incluido Ravager), Vexes
     * aliados, Iron Golems y aldeanos. Los jugadores quedan fuera de la
     * curacion automatica.
     */
    public static boolean isHealableFriendly(LivingEntity pEntity) {
        return pEntity instanceof AlliedUnit
            || pEntity instanceof IronGolem
            || pEntity instanceof AbstractVillager;
    }

    /**
     * Retorna true si la entidad es un monstruo hostil natural (objetivo válido
     * en Fase 1B). Excluye neutrales (Endermen, zombificados/piglins, etc.),
     * aliados del mod, otros raiders y Vexes.
     */
    public static boolean isHostileMonster(LivingEntity pEntity) {
        if (!(pEntity instanceof Enemy)) {
            return false;
        }
        // Los illagers aliados, Vexes aliados y la Witch/Ravager aliada extienden Raider y no son hostiles.
        if (pEntity instanceof AlliedUnit) {
            return false;
        }
        // Los monstruos custom de incursion (BaseRaiderMob) son hostiles aunque extiendan Raider:
        // deben ser objetivo valido de los defensores convocados (spec 14.9).
        if (pEntity instanceof BaseRaiderMob) {
            return true;
        }
        // El resto de Raiders vanilla (illagers no aliados) se excluyen: no son objetivo de defensores.
        if (pEntity instanceof Raider) {
            return false;
        }
        // Los mobs neutrales solo atacan si se les provoca.
        if (pEntity instanceof NeutralMob) {
            return false;
        }
        // Endermen son neutrales (redundante con NeutralMob, se conserva por claridad).
        if (pEntity instanceof Enderman) {
            return false;
        }
        return true;
    }

    /**
     * Retorna true si la provocación desde un jugador hacia una entidad aliada
     * debe ser individual (solo la unidad golpeada responde, no hay cascada).
     */
    public static boolean isIndividualProvocation(LivingEntity pAttacker, LivingEntity pTarget) {
        return pAttacker instanceof Player && pTarget instanceof AlliedUnit;
    }

    /**
     * Retorna true si una entidad aliada debe considerarse del mismo bando que
     * otra (no se deben atacar entre sí).
     */
    public static boolean areSameFaction(LivingEntity pA, LivingEntity pB) {
        return pA instanceof AlliedUnit && pB instanceof AlliedUnit;
    }

    /** True si la entidad pertenece a la retirada de un evento de defensa. */
    public static boolean isRetreating(LivingEntity pEntity) {
        return pEntity != null && pEntity.entityTags().contains(DefenseTags.RETREAT);
    }

    /**
     * Limita el alcance de persecucion de los defensores convocados por un
     * evento de defensa a {@value #DEFENSE_CHASE_RADIUS} bloques del centro.
     * Las entidades naturales no tienen esa restriccion.
     */
    public static boolean isWithinEventLeash(LivingEntity pMob, LivingEntity pTarget) {
        if (pMob == null || pTarget == null) {
            return false;
        }
        Optional<BlockPos> center = DefenseTags.findCenter(pMob);
        if (center.isEmpty()) {
            return true;
        }
        double radiusSq = DEFENSE_CHASE_RADIUS * DEFENSE_CHASE_RADIUS;
        return pTarget.position().distanceToSqr(Vec3.atCenterOf(center.get())) <= radiusSq;
    }

    /**
     * Clases que pueden responder de forma limitada a un jugador que las ha
     * golpeado: Pillager y Vindicator combaten con su arma normal; Witch solo
     * aplica debuffs sin dano directo. Evoker no persigue al jugador (conserva
     * su huida vanilla y sus fangs no le danan) y Ravager no lo persigue para
     * mantener una respuesta segura. La ventana y el cooldown los aplica
     * {@code AlliedRetaliationGoal}.
     */
    public static boolean canRetaliateAgainstPlayer(LivingEntity pEntity) {
        return pEntity instanceof Pillager
            || pEntity instanceof Vindicator
            || pEntity instanceof Witch;
    }

    /**
     * Regla central de objetivos para una unidad aliada. Evita que cualquier
     * goal vanilla, dato guardado o mod externo asigne objetivos protegidos,
     * neutrales o jugadores no provocadores.
     */
    public static boolean isAllowedTarget(LivingEntity pMob, LivingEntity pTarget) {
        if (pTarget == null || pTarget == pMob) {
            return false;
        }
        if (isRetreating(pMob)) {
            return false;
        }
        if (!isWithinEventLeash(pMob, pTarget)) {
            return false;
        }
        if (isHostileMonster(pTarget)) {
            return true;
        }
        // La Witch usa objetivos aliados solo para support (curar/proteger).
        if (pMob instanceof Witch && isHealableFriendly(pTarget)) {
            return true;
        }
        // Retaliacion individual y temporal contra un jugador que golpeo.
        if (pTarget instanceof Player) {
            return canRetaliateAgainstPlayer(pMob)
                && pTarget == pMob.getLastHurtByMob()
                && pMob.tickCount - pMob.getLastHurtByMobTimestamp()
                    <= PLAYER_RETALIATION_WINDOW_TICKS;
        }
        return false;
    }
}
