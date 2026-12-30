package com.datapackmobs.hostility;

import com.datapackmobs.AlliedIllager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;

/**
 * Reglas de hostilidad y provocación para entidades aliadas del mod.
 *
 * <p>Define quiénes son considerados protegidos (no se les ataca) y
 * quiénes son considerados enemigos (se les ataca en Fase 1B).
 *
 * <p>Nota: se usa {@code instanceOf} con clases totalmente cualificadas
 * porque en Mojang mappings 26.1+ los campos estáticos de {@code EntityType}
 * (PLAYER, VILLAGER, etc.) no están expuestos como nombres de clase Java.
 */
public final class AlliedHostilityRules {

    private AlliedHostilityRules() {
    }

    /**
     * Retorna true si la entidad es un protegido (jugador, aldeano,
     * Iron Golem, o cualquier entidad aliada del mod).
     */
    public static boolean isProtected(LivingEntity pEntity) {
        String typeName = pEntity.getType().toString();
        return pEntity instanceof AlliedIllager
            || "minecraft:player".equals(typeName)
            || "minecraft:villager".equals(typeName)
            || "minecraft:iron_golem".equals(typeName);
    }

    /**
     * Retorna true si la entidad es un monstruo hostil natural (objetivo válido
     * en Fase 1B). Excluye a Endermen (neutrales), a otros illagers y a
     * entidades aliadas del mod.
     */
    public static boolean isHostileMonster(LivingEntity pEntity) {
        if (!(pEntity instanceof Monster)) {
            return false;
        }
        if (pEntity instanceof AlliedIllager) {
            return false;
        }
        String typeName = pEntity.getType().toString();
        // Endermen son neutrales, no hostiles por naturaleza
        return !"minecraft:enderman".equals(typeName);
    }

    /**
     * Retorna true si la provocación desde un jugador hacia una entidad aliada
     * debe ser individual (solo la unidad golpeada responde, no hay cascada).
     */
    public static boolean isIndividualProvocation(LivingEntity pAttacker, LivingEntity pTarget) {
        return "minecraft:player".equals(pAttacker.getType().toString())
            && pTarget instanceof AlliedIllager;
    }
}
