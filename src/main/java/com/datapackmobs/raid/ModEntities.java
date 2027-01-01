package com.datapackmobs.raid;

import com.datapackmobs.DatapackMobsMod;
import com.datapackmobs.raid.monster.CreeperLikeRaider;
import com.datapackmobs.raid.monster.DrownedLikeRaider;
import com.datapackmobs.raid.monster.HuskLikeRaider;
import com.datapackmobs.raid.monster.SkeletonLikeRaider;
import com.datapackmobs.raid.monster.SlimeLikeRaider;
import com.datapackmobs.raid.monster.SpiderLikeRaider;
import com.datapackmobs.raid.monster.ZombieLikeRaider;
import com.datapackmobs.raid.mount.CamelHuskMount;
import com.datapackmobs.raid.mount.ChickenMount;
import com.datapackmobs.raid.mount.SheepMount;
import com.datapackmobs.raid.mount.SkeletonHorseMount;
import com.datapackmobs.raid.mount.SpiderMount;
import com.datapackmobs.raid.mount.ZombieHorseMount;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.raid.Raider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Registro de las 12 entidades custom que extienden {@link Raider} y sustituyen a los
 * Illagers en las oleadas de incursión: 7 monstruos del Overworld (+ husk) y 5 monturas
 * de jockey regional.
 *
 * <p>El registro usa la API real de 26.4.1 (verificado contra fuente y bytecode):
 * {@link Registry#register} sobre {@link BuiltInRegistries#ENTITY_TYPE} con una
 * {@link ResourceKey} creada vía {@link ResourceKey#create}, y los atributos base con
 * {@link FabricDefaultAttributeRegistry#register}. Todo ocurre desde
 * {@code ModInitializer.onInitialize}, antes de que {@code fabric-registry-sync-v0}
 * congele los registries built-in.
 *
 * <p>Los IDs de {@code zombie_like_raider}, {@code skeleton_like_raider} y
 * {@code drowned_like_raider} deben coincidir exactamente con los del tag
 * {@code data/minecraft/tags/entity_type/burn_in_daylight.json} (una referencia inexistente
 * descarta el tag completo).
 */
public final class ModEntities {

    private static final Logger LOGGER = LoggerFactory.getLogger(ModEntities.class);
    private static final String MOD_ID = DatapackMobsMod.MOD_ID;

    private ModEntities() {
    }

    // --- Monstruos (dimensiones vanilla equivalents) ---

    public static final EntityType<ZombieLikeRaider> ZOMBIE_LIKE_RAIDER = register(
        "zombie_like_raider",
        builder(ZombieLikeRaider::new, 0.6F, 1.95F, 1.74F)
    );

    public static final EntityType<HuskLikeRaider> HUSK_LIKE_RAIDER = register(
        "husk_like_raider",
        builder(HuskLikeRaider::new, 0.6F, 1.95F, 1.74F)
    );

    public static final EntityType<SkeletonLikeRaider> SKELETON_LIKE_RAIDER = register(
        "skeleton_like_raider",
        builder(SkeletonLikeRaider::new, 0.6F, 1.99F, 1.74F)
    );

    public static final EntityType<CreeperLikeRaider> CREEPER_LIKE_RAIDER = register(
        "creeper_like_raider",
        builder(CreeperLikeRaider::new, 0.6F, 1.7F, 1.54F)
    );

    public static final EntityType<SpiderLikeRaider> SPIDER_LIKE_RAIDER = register(
        "spider_like_raider",
        builder(SpiderLikeRaider::new, 1.4F, 0.9F, 0.65F)
    );

    public static final EntityType<SlimeLikeRaider> SLIME_LIKE_RAIDER = register(
        "slime_like_raider",
        builder(SlimeLikeRaider::new, 0.52F, 0.52F, 0.325F)
    );

    public static final EntityType<DrownedLikeRaider> DROWNED_LIKE_RAIDER = register(
        "drowned_like_raider",
        builder(DrownedLikeRaider::new, 0.6F, 1.95F, 1.74F)
    );

    // --- Monturas de jockey (dimensiones + punto de montaje vanilla) ---

    public static final EntityType<ChickenMount> CHICKEN_MOUNT_RAIDER = register(
        "chicken_mount_raider",
        EntityType.Builder.of(ChickenMount::new, MobCategory.MONSTER)
            .sized(0.4F, 0.7F).eyeHeight(0.644F).clientTrackingRange(10)
    );

    public static final EntityType<SheepMount> SHEEP_MOUNT_RAIDER = register(
        "sheep_mount_raider",
        EntityType.Builder.of(SheepMount::new, MobCategory.MONSTER)
            .sized(0.9F, 1.3F).eyeHeight(1.235F).clientTrackingRange(10)
    );

    public static final EntityType<ZombieHorseMount> ZOMBIE_HORSE_MOUNT_RAIDER = register(
        "zombie_horse_mount_raider",
        EntityType.Builder.of(ZombieHorseMount::new, MobCategory.MONSTER)
            .sized(1.3964844F, 1.6F).eyeHeight(1.52F).clientTrackingRange(10)
    );

    public static final EntityType<SkeletonHorseMount> SKELETON_HORSE_MOUNT_RAIDER = register(
        "skeleton_horse_mount_raider",
        EntityType.Builder.of(SkeletonHorseMount::new, MobCategory.MONSTER)
            .sized(1.3964844F, 1.6F).eyeHeight(1.52F).clientTrackingRange(10)
    );

    public static final EntityType<CamelHuskMount> CAMEL_HUSK_MOUNT_RAIDER = register(
        "camel_husk_mount_raider",
        EntityType.Builder.of(CamelHuskMount::new, MobCategory.MONSTER)
            .sized(1.7F, 2.375F).eyeHeight(2.275F).clientTrackingRange(10)
    );

    public static final EntityType<SpiderMount> SPIDER_MOUNT_RAIDER = register(
        "spider_mount_raider",
        EntityType.Builder.of(SpiderMount::new, MobCategory.MONSTER)
            .sized(1.4F, 0.9F).eyeHeight(0.65F).clientTrackingRange(10)
    );

    /** Builder base para monstruos humanoides/medium (categoría MONSTER). */
    private static <T extends Raider> EntityType.Builder<T> builder(
        EntityType.EntityFactory<T> pFactory,
        float pWidth,
        float pHeight,
        float pEyeHeight
    ) {
        return EntityType.Builder.of(pFactory, MobCategory.MONSTER)
            .sized(pWidth, pHeight)
            .eyeHeight(pEyeHeight)
            .clientTrackingRange(8);
    }

    /**
     * Crea la {@link ResourceKey} y registra el {@link EntityType} en el registry
     * built-in de entidades. Devuelve el tipo registrado (no el builder).
     */
    private static <T extends Raider> EntityType<T> register(String pPath, EntityType.Builder<T> pBuilder) {
        ResourceKey<EntityType<?>> key =
            ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(MOD_ID, pPath));
        EntityType<T> type = pBuilder.build(key);
        Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type);
        LOGGER.debug("ModEntities: registrada entidad custom Raider '{}'", pPath);
        return type;
    }

    /**
     * Registra los atributos base de las 12 entidades. Debe llamarse desde
     * {@code ModInitializer.onInitialize} (después de la carga de la clase, que ya
     * registró los {@link EntityType}).
     */
    public static void register() {
        FabricDefaultAttributeRegistry.register(ZOMBIE_LIKE_RAIDER, ZombieLikeRaider.createAttributes());
        FabricDefaultAttributeRegistry.register(HUSK_LIKE_RAIDER, HuskLikeRaider.createAttributes());
        FabricDefaultAttributeRegistry.register(SKELETON_LIKE_RAIDER, SkeletonLikeRaider.createAttributes());
        FabricDefaultAttributeRegistry.register(CREEPER_LIKE_RAIDER, CreeperLikeRaider.createAttributes());
        FabricDefaultAttributeRegistry.register(SPIDER_LIKE_RAIDER, SpiderLikeRaider.createAttributes());
        FabricDefaultAttributeRegistry.register(SLIME_LIKE_RAIDER, SlimeLikeRaider.createAttributes());
        FabricDefaultAttributeRegistry.register(DROWNED_LIKE_RAIDER, DrownedLikeRaider.createAttributes());

        FabricDefaultAttributeRegistry.register(CHICKEN_MOUNT_RAIDER, ChickenMount.createAttributes());
        FabricDefaultAttributeRegistry.register(SHEEP_MOUNT_RAIDER, SheepMount.createAttributes());
        FabricDefaultAttributeRegistry.register(ZOMBIE_HORSE_MOUNT_RAIDER, ZombieHorseMount.createAttributes());
        FabricDefaultAttributeRegistry.register(SKELETON_HORSE_MOUNT_RAIDER, SkeletonHorseMount.createAttributes());
        FabricDefaultAttributeRegistry.register(CAMEL_HUSK_MOUNT_RAIDER, CamelHuskMount.createAttributes());
        FabricDefaultAttributeRegistry.register(SPIDER_MOUNT_RAIDER, SpiderMount.createAttributes());

        LOGGER.debug("ModEntities: atributos registrados para 13 entidades custom Raider");
    }
}