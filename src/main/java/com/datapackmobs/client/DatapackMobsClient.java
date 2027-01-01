package com.datapackmobs.client;

import com.datapackmobs.client.renderer.ChickenMountRenderer;
import com.datapackmobs.client.renderer.CamelHuskMountRenderer;
import com.datapackmobs.client.renderer.CreeperLikeRaiderRenderer;
import com.datapackmobs.client.renderer.DrownedLikeRaiderRenderer;
import com.datapackmobs.client.renderer.HuskLikeRaiderRenderer;
import com.datapackmobs.client.renderer.SkeletonHorseMountRenderer;
import com.datapackmobs.client.renderer.SkeletonLikeRaiderRenderer;
import com.datapackmobs.client.renderer.SlimeLikeRaiderRenderer;
import com.datapackmobs.client.renderer.SheepMountRenderer;
import com.datapackmobs.client.renderer.SpiderLikeRaiderRenderer;
import com.datapackmobs.client.renderer.SpiderMountRenderer;
import com.datapackmobs.client.renderer.ZombieHorseMountRenderer;
import com.datapackmobs.client.renderer.ZombieLikeRaiderRenderer;
import com.datapackmobs.raid.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;

/**
 * Punto de entrada del lado cliente del mod Datapack Mobs.
 *
 * <p>Registra los renderers de las 12 entidades custom (monstruos de incursión
 * y monturas) en el registry vanilla {@code ENTITY_RENDERER}. Los renderers
 * reutilizan modelos, render states y texturas vanilla, por lo que no se
 * necesitan assets propios.
 */
@Environment(EnvType.CLIENT)
public final class DatapackMobsClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // Monstruos de incursión.
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER,
            ModEntities.ZOMBIE_LIKE_RAIDER, ZombieLikeRaiderRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER,
            ModEntities.HUSK_LIKE_RAIDER, HuskLikeRaiderRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER,
            ModEntities.DROWNED_LIKE_RAIDER, DrownedLikeRaiderRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER,
            ModEntities.SKELETON_LIKE_RAIDER, SkeletonLikeRaiderRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER,
            ModEntities.CREEPER_LIKE_RAIDER, CreeperLikeRaiderRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER,
            ModEntities.SPIDER_LIKE_RAIDER, SpiderLikeRaiderRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER,
            ModEntities.SLIME_LIKE_RAIDER, SlimeLikeRaiderRenderer::new);

        // Monturas de jockeys.
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER,
            ModEntities.CHICKEN_MOUNT_RAIDER, ChickenMountRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER,
            ModEntities.SHEEP_MOUNT_RAIDER, SheepMountRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER,
            ModEntities.ZOMBIE_HORSE_MOUNT_RAIDER, ZombieHorseMountRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER,
            ModEntities.SKELETON_HORSE_MOUNT_RAIDER, SkeletonHorseMountRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER,
            ModEntities.CAMEL_HUSK_MOUNT_RAIDER, CamelHuskMountRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER,
            ModEntities.SPIDER_MOUNT_RAIDER, SpiderMountRenderer::new);
    }
}