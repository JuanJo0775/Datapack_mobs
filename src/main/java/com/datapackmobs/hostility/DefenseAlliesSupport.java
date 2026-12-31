package com.datapackmobs.hostility;

import com.datapackmobs.AlliedUnit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;

/**
 * Respuesta inmediata de aliados cuando un monstruo ataca a un aliado o a un
 * aldeano.
 *
 * <p>{@link ServerLivingEntityEvents#AFTER_DAMAGE} se dispara cuando una
 * entidad recibe daño. Si la víctima es una unidad aliada o un aldeano y el
 * atacante es un monstruo hostil, las unidades aliadas y golems cercanos
 * adquieren al atacante como objetivo para defender a la víctima. Esta
 * respuesta es solo contra monstruos (nunca contra jugadores) y no se propaga
 * en cascada cuando el agresor es un jugador.
 *
 * <p>Optimizada: solo busca defensores en un AABB limitado alrededor de la
 * víctima, en lugar de iterar sobre todas las entidades del nivel.
 */
public final class DefenseAlliesSupport {

    private static final double DEFEND_RADIUS = 16.0D;

    private DefenseAlliesSupport() {
    }

    public static void register() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register(
            (entity, source, amount, totalDamage, isBlocked) -> {
                if (!(entity.level() instanceof ServerLevel serverLevel)) {
                    return;
                }
                LivingEntity victim = entity;
                Entity attackerEntity = source.getDirectEntity();
                if (attackerEntity == null || !attackerEntity.isAlive()
                    || !(attackerEntity instanceof LivingEntity attacker)) {
                    return;
                }
                // Solo reaccionamos contra monstruos hostiles, nunca contra jugadores.
                if (!AlliedHostilityRules.isHostileMonster(attacker)) {
                    return;
                }
                boolean victimIsAlly = victim instanceof AlliedUnit;
                boolean victimIsVillager = victim instanceof Villager;
                if (!victimIsAlly && !victimIsVillager) {
                    return;
                }
                defendNearby(serverLevel, victim, attacker);
            });
    }

    private static void defendNearby(ServerLevel pLevel, LivingEntity pVictim, LivingEntity pAttacker) {
        double radiusSq = DEFEND_RADIUS * DEFEND_RADIUS;
        int responded = 0;
        int maxResponders = 4;
        // Busca solo en un AABB limitado alrededor de la víctima (más liviano que getAllEntities()).
        AABB searchBox = pVictim.getBoundingBox().inflate(DEFEND_RADIUS, 8.0D, DEFEND_RADIUS);
        for (Entity entity : pLevel.getEntitiesOfClass(
            Mob.class, searchBox, e -> e.isAlive() && !e.isRemoved())) {
            if (responded >= maxResponders) {
                break;
            }
            Mob mob = (Mob) entity;
            if (mob == pVictim) {
                continue;
            }
            // Solo unidades aliadas y Iron Golems defienden.
            if (!(mob instanceof AlliedUnit) && !(mob instanceof IronGolem)) {
                continue;
            }
            if (mob.distanceToSqr(pVictim) > radiusSq) {
                continue;
            }
            if (mob.getTarget() != null) {
                // Ya tiene objetivo propio: no lo interrumpimos.
                continue;
            }
            if (!mob.canAttack(pAttacker)) {
                continue;
            }
            if (!AlliedHostilityRules.isAllowedTarget(mob, pAttacker)) {
                continue;
            }
            if (!AlliedHostilityRules.isWithinEventLeash(mob, pAttacker)) {
                continue;
            }
            mob.setTarget(pAttacker);
            responded++;
        }
    }
}
