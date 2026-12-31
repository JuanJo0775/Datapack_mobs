package com.datapackmobs.goal;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.target.NearestHealableRaiderTargetGoal;

/**
 * Instala el conjunto de objetivos de targeting aliado en una entidad.
 *
 * <p>Usa la API pública {@link GoalSelector#removeAllGoals(java.util.function.Predicate)}
 * en lugar de reflexión sobre campos internos. Se conserva el objetivo de curación
 * de la Witch para que pueda seguir apoyando a los raiders heridos.
 */
public final class AlliedGoals {

    private AlliedGoals() {
    }

    public static void install(Mob pMob, GoalSelector pTargetSelector) {
        pTargetSelector.removeAllGoals(
            goal -> !(goal instanceof NearestHealableRaiderTargetGoal));

        // Defensa mutua: si un aliado cercano esta peleando contra un monstruo,
        // esta unidad se une. Prioridad 0 (antes de retaliacion y target).
        pTargetSelector.addGoal(0, new AlliedDefendAllyGoal(pMob));
        // Respuesta individual y temporal; nunca alerta a otras unidades.
        pTargetSelector.addGoal(1, new AlliedRetaliationGoal((PathfinderMob) pMob));
        pTargetSelector.addGoal(3, new AlliedTargetGoal(pMob));
    }
}
