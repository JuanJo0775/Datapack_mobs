package com.datapackmobs;

import com.datapackmobs.defense.DefenseEventManager;
import com.datapackmobs.hostility.DefenseAlliesSupport;
import com.datapackmobs.hostility.ZombieConversionHandler;
import com.datapackmobs.raid.ModEntities;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Punto de entrada del mod Datapack Mobs para Minecraft 26.4.1.
 *
 * <p>Este mod altera el comportamiento de IA de entidades illager (Pillager,
 * Vindicator, Evoker, Witch y Ravager) para que actúen como fuerzas aliadas
 * de protección hasta la Fase 1B, sin modificar nombres, modelos ni texturas
 * de las entidades vanilla.
 *
 * <p>Además, implementa la sustitución de criaturas de las oleadas de incursión
 * (Raid) por monstruos hostiles del Overworld (Fase B), conservando el sistema
 * vanilla de activación, progresión y finalización de la incursión.
 */
public class DatapackMobsMod implements ModInitializer {

    public static final String MOD_ID = "datapack_mobs";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ServerTickEvents.END_LEVEL_TICK.register(DefenseEventManager::onEndLevelTick);
        DefenseAlliesSupport.register();
        ZombieConversionHandler.register();
        ModEntities.register();
        LOGGER.info("Datapack Mobs mod initialized (Minecraft 26.4.1 / Fabric Loader 0.20.1)");
    }

}
