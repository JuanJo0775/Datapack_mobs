package com.datapackmobs.potion;

/**
 * Tabla de decisión de pociones para la Witch aliada.
 *
 * <p>Define qué poción usar según el tipo de objetivo y su condición.
 * Los no-muertos (undead) reciben daño de pociones de curación y se curan
 * con pociones de daño instantáneo.
 */
public enum AlliedWitchPotion {

    /**
     * Curar a un aliado vivo (no undead) con Regeneración.
     */
    HEAL_ALLY("minecraft:regeneration", false, true),

    /**
     * Dañar a un enemigo no-muerto con curación (les hace daño).
     */
    HARM_UNDEAD_WITH_HEALING("minecraft:instant_health", true, true),

    /**
     * Dañar a un enemigo vivo con daño instantáneo.
     */
    HARM_LIVING_WITH_DAMAGE("minecraft:instant_damage", false, true),

    /**
     * Auto-curación de la Witch.
     */
    SELF_HEAL("minecraft:regeneration", false, false);

    public final String potionId;
    public final boolean targetsUndead;
    public final boolean isOffensive;

    AlliedWitchPotion(String pPotionId, boolean pTargetsUndead, boolean pOffensive) {
        this.potionId = pPotionId;
        this.targetsUndead = pTargetsUndead;
        this.isOffensive = pOffensive;
    }

    /**
     * Decide si esta poción es apropiada para el objetivo dado.
     * Esta implementación base devuelve true; las subclases o la lógica
     * de la Witch refinaran la decisión basada en el tipo de entidad.
     */
    public boolean isAppropriateFor(net.minecraft.world.entity.LivingEntity pTarget) {
        return true;
    }
}
