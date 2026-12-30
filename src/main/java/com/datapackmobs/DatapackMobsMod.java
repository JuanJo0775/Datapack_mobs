package com.datapackmobs;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Punto de entrada del mod Datapack Mobs para Minecraft 26.4.1.
 *
 * <p>Este mod altera el comportamiento de IA de entidades illager (Pillager,
 * Vindicator, Evoker, Witch y Ravager) para que actúen como fuerzas aliadas
 * de protección hasta la Fase 1B, sin modificar nombres, modelos ni texturas
 * de las entidades vanilla.
 */
public class DatapackMobsMod implements ModInitializer {

    public static final String MOD_ID = "datapack_mobs";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Datapack Mobs mod initialized (Minecraft 26.4.1 / Fabric Loader 0.20.1)");
    }

}
