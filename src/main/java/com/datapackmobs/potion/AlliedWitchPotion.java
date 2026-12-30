package com.datapackmobs.potion;

import net.minecraft.world.entity.LivingEntity;

/**
 * Tabla de decisión de pociones para la Witch aliada.
 *
 * <p>Define qué poción usar según el tipo de objetivo y su condición.
 * La Witch actúa como unidad de soporte:
 * <ul>
 *   <li>Curación (Regeneración) para aliados vivos dañados</li>
 *   <li>Daño instantáneo contra enemigos vivos</li>
 *   <li>Auto-curación cuando está dañada</li>
 * </ul>
 */
public enum AlliedWitchPotion {

    /**
     * Curar a un aliado vivo (no undead) con Regeneración.
     */
    HEAL_ALLY("minecraft:regeneration", false, true),

    /**
     * Dañar a un enemigo con daño instantáneo.
     */
    HARM_WITH_DAMAGE("minecraft:instant_damage", false, true),

    /**
     * Auto-curación de la Witch.
     */
    SELF_HEAL("minecraft:regeneration", false, false);

    public final String potionId;
    public final boolean isOffensive;

    AlliedWitchPotion(String pPotionId, boolean pTargetsUndead, boolean pOffensive) {
        this.potionId = pPotionId;
        this.isOffensive = pOffensive;
    }

    /**
     * Decide si esta poción es apropiada para el objetivo dado.
     */
    public boolean isAppropriateFor(LivingEntity pTarget) {
        return true;
    }

    /**
     * Determina si la poción es ofensiva (ataca) o defensiva (cura).
     */
    public boolean isOffensive() {
        return isOffensive;
    }
}
