package com.datapackmobs.raid.mixin;

import com.datapackmobs.raid.BiomeRegion;
import com.datapackmobs.raid.JockeyMount;
import com.datapackmobs.raid.RaidEnvironment;
import com.datapackmobs.raid.RaidMobRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin sobre {@link Raid} que sustituye cada creación de raider de
 * {@code Raid.spawnGroup(ServerLevel, BlockPos)} por un monstruo hostile del
 * Overworld que extiende {@link Raider}, y añade una unidad jockey/montura
 * regional al final de cada oleada.
 *
 * <p>El flujo vanilla (número de plazas por {@code RaiderType}, líder,
 * {@code joinRaid}, {@code groupRaiderMap}, {@code totalHealth},
 * {@code groupsSpawned++}, bossbar y {@code setDirty}) se conserva intacto:
 * solo cambia el {@link EntityType} que se instancia y se suprime el jinete
 * Illager vanilla del Ravager (los jockeys de la incursión son ahora los
 * regionales de {@link JockeyMount}).
 *
 * <p>Las cuatro invocaciones a {@code EntityType.create(Level, EntitySpawnReason)}
 * dentro de {@code spawnGroup} se distinguen por ordinal (verificado contra el
 * bytecode real de 26.4.1):
 * <ul>
 *   <li>ordinal 0: creación principal de cada {@code RaiderType} → se sustituye
 *       por el monstruo custom correspondiente.</li>
 *   <li>ordinal 1: jinete PILLAGER del Ravager (oleada = {@code getNumGroups(NORMAL)}).</li>
 *   <li>ordinal 2: jinete EVOKER del Ravager (oleada &ge; {@code getNumGroups(HARD)}, primer ravager).</li>
 *   <li>ordinal 3: jinete VINDICATOR del Ravager (oleada &ge; {@code getNumGroups(HARD)},ravagers siguientes).</li>
 * </ul>
 * Los ordinales 1–3 devuelven {@code null} para suprimir al jinete Illager
 * vanilla ({@code ridingRaider == null} evita el {@code joinRaid}/{@code startRiding}).
 *
 * <p>Aislamiento: este mixin solo apunta a {@code Raid.spawnGroup}. No toca
 * {@code TrialSpawner}, {@code OminousTrialSpawner} ni Trial Chambers.
 */
@Mixin(Raid.class)
public abstract class RaidSpawnGroupMixin {

    /** Descriptor exacto de la invocación a redirigir (verificado con javap). */
    private static final String CREATE_TARGET =
        "Lnet/minecraft/world/entity/EntityType;create(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/EntitySpawnReason;)Lnet/minecraft/world/entity/Entity;";

    @Shadow
    @Final
    private RandomSource random;

    @Shadow
    private int groupsSpawned;

    /** Entorno estable de la incursión, capturado al entrar en {@code spawnGroup}. */
    @Unique
    private RaidEnvironment dm$environment;

    /** Número de oleada vanilla (1-based) capturado al entrar en {@code spawnGroup}. */
    @Unique
    private int dm$wave;

    /** Nivel de incursión ({@code Raid.getRaidOmenLevel()}, 0–5) capturado al entrar. */
    @Unique
    private int dm$omenLevel;

    /**
     * Captura el contexto estable de la oleada al entrar en {@code spawnGroup}.
     * La región se calcula siempre desde el centro de la incursión para evitar
     * cambios inconsistentes en límites de bioma.
     */
    @Inject(method = "spawnGroup", at = @At("HEAD"))
    private void dm$beforeSpawnGroup(ServerLevel level, BlockPos pos, CallbackInfo ci) {
        this.dm$wave = this.groupsSpawned + 1;
        Raid self = (Raid) (Object) this;
        this.dm$omenLevel = self.getRaidOmenLevel();
        BlockPos reference = self.getCenter() != null ? self.getCenter() : pos;
        this.dm$environment = BiomeRegion.classify(level, reference);
    }

    /**
     * Sustituye la creación principal de cada {@code RaiderType} (ordinal 0)
     * por el monstruo custom que le corresponde según papel, región, oleada y
     * RNG de la raid. La firma del handler coincide exactamente con la
     * invocada: receptor {@code EntityType<?>}, {@code Level} (no
     * {@code ServerLevel}) y retorno {@code Entity}.
     */
    @Redirect(method = "spawnGroup", at = @At(value = "INVOKE", target = CREATE_TARGET, ordinal = 0))
    private Entity dm$redirectMainCreate(EntityType<?> originalType, Level level, EntitySpawnReason reason) {
        EntityType<? extends Raider> replacement = resolveReplacement(originalType);
        return replacement != null ? replacement.create(level, reason) : originalType.create(level, reason);
    }

    /** Suprime el jinete PILLAGER vanilla del Ravager (ordinal 1). */
    @Redirect(method = "spawnGroup", at = @At(value = "INVOKE", target = CREATE_TARGET, ordinal = 1))
    private Entity dm$suppressPillagerJockey(EntityType<?> originalType, Level level, EntitySpawnReason reason) {
        return null;
    }

    /** Suprime el jinete EVOKER vanilla del Ravager (ordinal 2). */
    @Redirect(method = "spawnGroup", at = @At(value = "INVOKE", target = CREATE_TARGET, ordinal = 2))
    private Entity dm$suppressEvokerJockey(EntityType<?> originalType, Level level, EntitySpawnReason reason) {
        return null;
    }

    /** Suprime el jinete VINDICATOR vanilla del Ravager (ordinal 3). */
    @Redirect(method = "spawnGroup", at = @At(value = "INVOKE", target = CREATE_TARGET, ordinal = 3))
    private Entity dm$suppressVindicatorJockey(EntityType<?> originalType, Level level, EntitySpawnReason reason) {
        return null;
    }

    /**
     * Al final de {@code spawnGroup} (con {@code groupsSpawned} ya incrementado,
     * por lo que {@code dm$wave == getGroupsSpawned()}) añade, si corresponde,
     * una unidad jockey/montura coherente de la región. Montura y jinete se
     * registran como dos {@link Raider} independientes en la misma oleada.
     */
    @Inject(method = "spawnGroup", at = @At("TAIL"))
    private void dm$afterSpawnGroup(ServerLevel level, BlockPos pos, CallbackInfo ci) {
        Raid self = (Raid) (Object) this;
        RaidEnvironment environment = this.dm$environment != null
            ? this.dm$environment
            : BiomeRegion.classify(level, self.getCenter() != null ? self.getCenter() : pos);
        JockeyMount.spawnWaveJockey(level, self, this.dm$wave, this.dm$omenLevel, pos, environment, this.random);
        JockeyMount.spawnBonusGroundMobs(level, self, this.dm$wave, this.dm$omenLevel, pos, environment, this.random);
    }

    private EntityType<? extends Raider> resolveReplacement(EntityType<?> originalType) {
        RaidEnvironment environment = this.dm$environment != null
            ? this.dm$environment
            : RaidEnvironment.temperate();
        return RaidMobRegistry.getReplacement(originalType, this.dm$wave, environment, this.dm$omenLevel, this.random);
    }

    /**
     * Distancia de spawn. {@code Raid.findRandomSpawnPos} usa un radio base de {@code 32.0F}
     * (≈98 bloques, demasiado lejos); se ajusta a {@code 23.0F} para que aparezcan a ~70
     * bloques del centro: <b>fuera</b> del perímetro de la aldea (no dentro), y desde ahí
     * {@code AdvanceToRaidCenterGoal} los lleva a entrar y atacar aldeanos/defensores. Afecta a
     * las dos apariciones de la constante (coseno y seno), así que el radio se reduce de forma
     * uniforme.
     */
    @ModifyConstant(method = "findRandomSpawnPos", constant = @Constant(floatValue = 32.0f))
    private float datapackmobs$reduceSpawnRadius(float original) {
        return 23.0f;
    }
}