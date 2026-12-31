package com.datapackmobs.raid;

import com.datapackmobs.DatapackMobsMod;
import com.datapackmobs.raid.monster.CreeperLikeRaider;
import com.datapackmobs.raid.monster.DrownedLikeRaider;
import com.datapackmobs.raid.monster.SkeletonLikeRaider;
import com.datapackmobs.raid.monster.SlimeLikeRaider;
import com.datapackmobs.raid.monster.SpiderLikeRaider;
import com.datapackmobs.raid.monster.ZombieLikeRaider;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Raider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Registro de entidades personalizadas que extienden {@link Raider} y se utilizan
 * como sustitutas de monstruos en las oleadas de incursión.
 *
 * <p>Todas las entidades se registran con {@link net.minecraft.world.entity.EntitySpawnReason#EVENT}
 * compatible y categoria {@link MobCategory#MONSTER}.
 *
 * <p>El registro se realiza en {@link DatapackMobsMod#onInitialize()} usando
 * {@link Registry#register(Registry, net.minecraft.resources.Identifier, Object)}
 * de Fabric API.
 */
public final class ModEntities {

    private static final Logger LOGGER = LoggerFactory.getLogger(ModEntities.class);

    private ModEntities() {
    }

    public static final EntityType<ZombieLikeRaider> ZOMBIE_LIKE_RAIDER =
        register("zombie_like_raider", ZombieLikeRaider::new);

    public static final EntityType<SkeletonLikeRaider> SKELETON_LIKE_RAIDER =
        register("skeleton_like_raider", SkeletonLikeRaider::new);

    public static final EntityType<CreeperLikeRaider> CREEPER_LIKE_RAIDER =
        register("creeper_like_raider", CreeperLikeRaider::new);

    public static final EntityType<SpiderLikeRaider> SPIDER_LIKE_RAIDER =
        register("spider_like_raider", SpiderLikeRaider::new);

    public static final EntityType<SlimeLikeRaider> SLIME_LIKE_RAIDER =
        register("slime_like_raider", SlimeLikeRaider::new);

    public static final EntityType<DrownedLikeRaider> DROWNED_LIKE_RAIDER =
        register("drowned_like_raider", DrownedLikeRaider::new);

    private static <T extends Raider> EntityType<T> register(
        String pName, EntityType.EntityFactory<T> pFactory
    ) {
        EntityType<T> type = EntityType.Builder.of(pFactory, MobCategory.MONSTER)
            .sized(0.6F, 1.8F)
            .build(Identifier.tryParse(DatapackMobsMod.MOD_ID + ":" + pName));
        Registry.register(Registries.ENTITY_TYPE, Identifier.tryParse(DatapackMobsMod.MOD_ID + ":" + pName), type);
        LOGGER.debug("ModEntities: registrada entidad custom Raider {}", pName);
        return type;
    }

    public static void register() {
        // El registro se ejecuta al llamar desde DatapackMobsMod.onInitialize().
        // Cada EntityType ya se registró en su declaración estática.
        LOGGER.debug("ModEntities: {} entidades custom Raider disponibles", 6);
    }
}
