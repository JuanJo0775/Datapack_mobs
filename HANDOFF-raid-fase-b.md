# Handoff: Sustitución de oleadas de Raid por monstruos hostiles (Fase B) — 2026-12-31

> Handoff de la **Fase B** (sustituir las oleadas de incursión vanilla por monstruos
> hostiles del Overworld). La Fase 1B/2 (illagers aliados + evento de defensa) está en
> `HANDOFF.md` y **no** se toca aquí. Objetivo: que cualquier sesión pueda continuar sin
> reinvestigar APIs ya verificadas.

> **ESTADO 2027-01-01:** el **núcleo de la Fase B está escrito y compila**
> (`BUILD SUCCESSFUL`, JAR `build/libs/datapack_mobs-1.0.0.jar`). El §3.2 (antes "Pendiente")
> ya está **implementado**. Queda: prueba en juego (§10), CTO review y cerrar docs. Las APIs
> de los §§4–7 siguen vigentes como referencia verificada.

## 1. Objetivo y alcance (spec §14, ADR 0003)

Sustituir **todos** los Illagers de las oleadas de Raid (`Pillager`, `Vindicator`, `Evoker`,
`Witch`, `Ravager`) por monstruos hostiles del Overworld mediante entidades custom que
extienden `Raider`, conservando íntegro el sistema vanilla de activación (botella ominosa /
Bad Omen / Raid Omen), oleadas, conteo, progreso, victoria/derrota, recompensas,
persistencia y recarga de chunks.

- **Solo incursiones de aldeas del Overworld.** Prohibido Nether, striders, zombified
  piglins, hoglins y Zombie Nautilus Jockey.
- **Trials / Trial Spawners / Ominous Trials / Trial Chambers: intactos** (el mixin solo toca
  `Raid.spawnGroup`, verificado aislado).
- El evento de defensa (campana/cuerno) es independiente; la botella ominosa nunca invoca
  defensores.
- Composición por bioma/región: desierto (zombis/esqueletos/camel husk jockey), templado
  (zombis/esqueletos/creepers/arañas + jockeys), frío (husks/esqueletos/caballos esqueleto),
  costa/agua (ahogados/tridentes). Agua/costa/lava son **flags ambientales** que coexisten con
  el bioma principal (no mutuamente excluyentes).
- Jockeys/monturas Overworld: pollo (cualquier bioma), oveja (personalizada, menor
  probabilidad), caballo zombi/esqueleto con jinete, camel husk con jinete en desierto.
- Equipamiento progresivo por oleada: cuero/cota de malla inicial → cobre/hierro + armas +
  encantamientos después; cascos con protección solar real en `HEAD`; respetar
  `DifficultyInstance.getSpecialMultiplier()`; controlar `DropChances`/`canPickUpLoot`.

## 2. Decisión arquitectónica (APROBADA — spec §14.11)

**Opción A:** entidades custom `EntityType<? extends Raider>` integradas vía mixin sobre
`Raid.spawnGroup(ServerLevel, BlockPos)`. Montura y jinete son **dos entradas `Raider`
independientes** en `groupRaiderMap` (patrón vanilla del ravager + su jinete), cada una con su
`removeFromRaid` al morir; el superviviente sigue como raider normal (sin huérfanos).

## 3. Estado del código (working tree, rama `dev`, sin commitear)

### 3.1 Ya escrito y consistente

| Archivo | Estado |
|---|---|
| `raid/RegionType.java` | OK — enum `DESERT`, `TEMPERATE`, `COLD` (costa/lava NO son región). |
| `raid/RaidEnvironment.java` | OK — `record RaidEnvironment(RegionType primary, boolean nearWater, boolean nearLava)` + `temperate()`. |
| `raid/BiomeRegion.java` | OK — `classify(Level, BlockPos)` por clave de bioma + fallback temperatura/precipitación; escaneo agua radio 16, lava radio 12 (dy −3..2). |
| `raid/BaseRaiderMob.java` | OK — base abstracta `extends Raider`. `createBaseAttributes()`, `registerGoals()` vacío (sin `super`), `canBeLeader()=false`, `getCelebrateSound()=RAVAGER_CELEBRATE`, `applyRaidBuffs(...)→WaveEquipment.equipForWave(this, level, wave)`. **Depende de `WaveEquipment.equipForWave` (aún no existe).** |
| `raid/RaidWaveComposition.java` | OK — `pickReplacement(EntityType vanilla, int wave, RaidEnvironment, RandomSource)`; roles RANGED/MELEE/CASTER/SUPPORT/HEAVY; `Picker` ponderado con ajuste por etapa (creepers/slimes reducidos en oleadas 1-2); `isCustomRaiderType`. Referencia los 12 campos de `ModEntities`. |
| `raid/RaidMobRegistry.java` | OK — fachada `getReplacement(...)` → `RaidWaveComposition.pickReplacement`. |
| `raid/mixin/RaidSpawnGroupMixin.java` | **REESCRITO** — ver §4. |
| `resources/mixins.datapack_mobs.raid.json` | NUEVO — `"package": "com.datapackmobs.raid.mixin"`, `"mixins": ["RaidSpawnGroupMixin"]`. |
| `resources/mixins.datapack_mobs.json` | Quitada la entrada rota `raid.mixin.RaidSpawnGroupMixin`. |
| `resources/fabric.mod.json` | Añadido `"mixins.datapack_mobs.raid.json"` y entrypoint `"client": ["com.datapackmobs.client.DatapackMobsClient"]`. |
| `hostility/AlliedHostilityRules.java` | `isHostileMonster`: excluye `AlliedUnit`; **reconoce `BaseRaiderMob` como hostil** (return true) antes de excluir el resto de `Raider`. |
| `client/**` (13 archivos) | **COMPLETOS** — `DatapackMobsClient` + 12 renderers (ver §5). |

### 3.2 Pendiente (el proyecto NO compila hasta completar esto)

1. **`raid/ModEntities.java`** — reescribir por completo. El actual usa APIs inexistentes
   (`net.minecraft.core.Identifier`, `FabricRegistryBuilder.create(...).build()`,
   `Identifier.tryParse`). Debe: registrar 12 `EntityType` con
   `Registry.register(BuiltInRegistries.ENTITY_TYPE, Identifier, type)`, atributos con
   `FabricDefaultAttributeRegistry.register(...)`, factory `(type, level) -> new X(type, level)`.
   Campos necesarios (los referencian `RaidWaveComposition`, `RaidMobRegistry` y los renderers):
   `ZOMBIE_LIKE_RAIDER`, `HUSK_LIKE_RAIDER`, `SKELETON_LIKE_RAIDER`, `CREEPER_LIKE_RAIDER`,
   `SPIDER_LIKE_RAIDER`, `SLIME_LIKE_RAIDER`, `DROWNED_LIKE_RAIDER`, `CHICKEN_MOUNT_RAIDER`,
   `SHEEP_MOUNT_RAIDER`, `ZOMBIE_HORSE_MOUNT_RAIDER`, `SKELETON_HORSE_MOUNT_RAIDER`,
   `CAMEL_HUSK_MOUNT_RAIDER`.
2. **`raid/monster/` (7 clases)** — IA real (actualmente stubs casi vacíos):
   `ZombieLikeRaider`, `HuskLikeRaider` (¡falta crearla!), `SkeletonLikeRaider`,
   `CreeperLikeRaider`, `SpiderLikeRaider`, `SlimeLikeRaider`, `DrownedLikeRaider`.
3. **`raid/mount/` (5 clases)** — crear package nuevo: `ChickenMount`, `SheepMount`,
   `ZombieHorseMount`, `SkeletonHorseMount`, `CamelHuskMount` (todas `extends BaseRaiderMob`).
4. **`raid/WaveEquipment.java`** — implementar `equipForWave(LivingEntity, ServerLevel, int)`
   (lo llama `BaseRaiderMob.applyRaidBuffs`). Progresión por oleada + región + dificultad.
5. **`raid/JockeyMount.java`** — implementar `spawnWaveJockey(ServerLevel, Raid, int wave,
   BlockPos, RaidEnvironment, RandomSource)` (lo llama el mixin en TAIL). El `spawnMountedUnit`
   actual NO sirve (no usa `joinRaid`). Ver §4.3.
6. **Tag `data/minecraft/tags/entity_type/burn_in_daylight.json`** — IDs de zombie-like,
   skeleton-like, drowned-like (NO husk-like, NO creeper/spider/slime, NO monturas).
7. **Documentación** — actualizar `docs/adr/0003-raid.md` (pasar de "propuesta" a
   "aprobada/Implementada"), `.harness/task.md` (quitar el criterio obsoleto de strider en
   lava, línea ~19), y este HANDOFF al cerrar.

## 4. Mixin `Raid.spawnGroup` — diseño verificado (informe `mixin-jockey-research.md`)

### 4.1 Bytecode real de `Raid.spawnGroup(ServerLevel, BlockPos)` (privada)
- 4 invocaciones `invokevirtual EntityType.create(Level, EntitySpawnReason)Entity`, mismo
  descriptor, distinguibles por **ordinal** en Mixin 0.8.7 (`@At(ordinal=N)`):
  - **ordinal 0** (offset 106): creación principal de cada `RaiderType` (bucle VINDICATOR,
    EVOKER, PILLAGER, WITCH, RAVAGER). Si devuelve `null` → `break` del bucle.
  - **ordinal 1** (offset 194): `EntityTypes.PILLAGER.create` → rama RAVAGER si
    `groupNumber == getNumGroups(NORMAL)` (==5).
  - **ordinal 2** (offset 229): `EntityTypes.EVOKER.create` → RAVAGER,
    `groupNumber >= getNumGroups(HARD)` (>=7) y `ravagersSpawned == 0`.
  - **ordinal 3** (offset 247): `EntityTypes.VINDICATOR.create` → RAVAGER,
    `groupNumber >= 7` y `ravagersSpawned != 0`.
- La rama jinete se decide por `raiderType.entityType == EntityTypes.RAVAGER` (no por el tipo
  creado). Jinete vanilla: `joinRaid(level, groupNumber, ridingRaider, pos, false)` →
  `snapTo(pos,0,0)` → `startRiding(raider, false, false)`.
- Al final: `waveSpawnPos=empty`, `groupsSpawned++`, `updateBossbar()`, `setDirty(level)`.
  En **TAIL**, `groupsSpawned` ya está incrementado ⇒ `dm$wave == getGroupsSpawned()`.
- `getNumGroups`: PEACEFUL=0, EASY=3, NORMAL=5, HARD=7 (absolutos).
- Único llamador de `spawnGroup`: `Raid.tick`. No hace falta inyectar en `tick`.

### 4.2 Reglas del mixin (ya aplicadas en `RaidSpawnGroupMixin.java`)
- `@Mixin(Raid.class)`; `@Shadow @Final RandomSource random`; `@Shadow int groupsSpawned`.
- Estado por instancia con `@Unique` (NO estáticos): `dm$environment`, `dm$wave`.
- `@Inject HEAD (ServerLevel, BlockPos, CallbackInfo)`: `dm$wave = groupsSpawned + 1`;
  `dm$environment = BiomeRegion.classify(level, getCenter() != null ? getCenter() : pos)`.
- `@Redirect` con `ordinal=0` → sustituye creación principal:
  handler `(EntityType<?> original, Level level, EntitySpawnReason reason) -> Entity`
  (**`Level`, no `ServerLevel`**; Mixin 0.8.7 valida firma exacta). Devuelve
  `replacement.create(level, reason)`.
- `@Redirect` con `ordinal=1/2/3` → devuelven `null` para **suprimir al jinete Illager
  vanilla** (`ridingRaider == null` evita el join/mount). Los jockeys de la incursión son ahora
  los regionales de `JockeyMount` (TAIL).
- `@Inject TAIL (ServerLevel, BlockPos, CallbackInfo)` → `JockeyMount.spawnWaveJockey(...)`.
- **AccessWidener NO es necesario** para este mixin (ASM resuelve privados). El AW actual
  (`datapack_mobs.accesswidener`) está en formato XML (no Fabric) y no se declara en
  `fabric.mod.json`; se puede limpiar más adelante.
- Alternativa válida: `@WrapOperation` (MixinExtras 0.5.5 viene embebido en
  `fabric-loader-0.20.1.jar`). Se optó por `@Redirect` + ordinal (cero dependencias).

### 4.3 Patrón correcto para el jockey en TAIL (reemplaza al `spawnMountedUnit` actual)
```java
// wave = dm$wave (== getGroupsSpawned() tras el incremento)
Raider mount = ModEntities.X_MOUNT_RAIDER.create(level, EntitySpawnReason.EVENT);
Raider rider = ModEntities.Y_RAIDER.create(level, EntitySpawnReason.EVENT);
if (mount == null || rider == null) { return; } // no registrar nada si falla
raid.joinRaid(level, wave, mount, pos, false); // suma salud, finalizeSpawn, applyRaidBuffs, addFreshEntityWithPassengers
raid.joinRaid(level, wave, rider, pos, false);
rider.snapTo(pos, 0.0F, 0.0F);
rider.startRiding(mount, false, false);       // force=false, sendEvent=false (como vanilla ravager)
```
- `joinRaid` es público y suma la salud de ambos a `totalHealth` de la oleada ⇒ bossbar y
  conteo correctos. `getTotalRaidersAlive()` cuenta montura y jinete por separado.
- **No usar `discard()`/`kill()`** en raiders registrados vivos sin `removeFromRaid(...,false)`
  previo (corrompe `totalHealth` vía `updateRaiders`).
- Muerte de jinete o montura: `Raider.die` → `removeFromRaid(level, this, false)`; a los 20
  ticks `remove(KILLED)` → `setRemoved` desmonta al otro, que sigue vivo como raider normal.
  **No hace falta override de `die`/`remove`.**
- `EntitySpawnReason.EVENT` y `.JOCKEY` existen. Vanilla usa `EVENT` para todo.

## 5. Renderers cliente (COMPLETOS — subagente, verificados API por API)

`com/datapackmobs/client/DatapackMobsClient.java` registra 12 renderers con
`EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.X, Renderer::new)`.
Renderers en `com/datapackmobs/client/renderer/`: `ZombieLikeRaiderRenderer`,
`HuskLikeRaiderRenderer`, `DrownedLikeRaiderRenderer`, `SkeletonLikeRaiderRenderer`,
`CreeperLikeRaiderRenderer`, `SpiderLikeRaiderRenderer`, `SlimeLikeRaiderRenderer`,
`ChickenMountRenderer`, `SheepMountRenderer`, `ZombieHorseMountRenderer`,
`SkeletonHorseMountRenderer`, `CamelHuskMountRenderer`.
- Reutilizan modelos/render states/texturas vanilla (sin assets nuevos). Las entidades custom
  NO extienden las clases vanilla, así que no se pueden reutilizar los renderers vanilla
  (tipados a `Zombie`/`Chicken`/etc.).
- `ChickenRenderState.variant` es `@Nullable ChickenVariant` (un `record`, no enum) → `null`.
- `CreeperLikeRaiderRenderer`/`SlimeLikeRaiderRenderer` dejan `swelling`/`size`/`squish` con
  TODO: si se quiere animación real, exponer `getSwelling(partialTicks)` / tamaño en la entidad.
- **Dependen de** `HuskLikeRaider`, las 5 monturas de `raid/mount/` y los 6 campos de
  `ModEntities` que faltan (ver §3.2). Hasta entonces el package cliente no compila.

## 6. APIs de MC 26.4.1 YA VERIFICADAS (no reinvestigar)

### 6.1 Jerarquía y goals
- `Raider → PatrollingMonster → Monster → PathfinderMob → Mob → LivingEntity`.
  `Monster extends PathfinderMob implements Enemy`. ⇒ toda subclase de `Raider` **es**
  `PathfinderMob` y `Monster`.
- `Raider` abstractos a implementar: `applyRaidBuffs(ServerLevel,int,boolean)` y
  `getCelebrateSound()` (devuelve `SoundEvent`). `BaseRaiderMob` ya los implementa.
- Goals **reutilizables** (toman `Mob`/`PathfinderMob`): `MeleeAttackGoal(PathfinderMob,double,boolean[,int])`,
  `FloatGoal(Mob)`, `LookAtPlayerGoal(Mob,Class,float)`, `RandomLookAroundGoal(Mob)`,
  `WaterAvoidingRandomStrollGoal(PathfinderMob,double)`, `LeapAtTargetGoal(Mob,float)`,
  `RestrictSunGoal(PathfinderMob)`, `FleeSunGoal(PathfinderMob,double)`,
  `AvoidEntityGoal<T extends LivingEntity>(...)`, `HurtByTargetGoal(PathfinderMob,Class<?>...)`,
  `NearestAttackableTargetGoal<T>(Mob,Class<T>,boolean[,mustReach[,selector]])`.
- Goals que **requieren `RangedAttackMob`** (interfaz: `void performRangedAttack(LivingEntity,float)`;
  default `rangedAttackUncertainty(Level)`): `RangedBowAttackGoal<T extends Monster & RangedAttackMob>(T,double,int,float)`,
  `RangedAttackGoal(RangedAttackMob,double,int,float)`. ⇒ `SkeletonLikeRaider` y
  `DrownedLikeRaider` deben `implements RangedAttackMob`.
- Goals **NO reutilizables** (tipados a clase vanilla concreta): `SwellGoal(Creeper)`,
  `ZombieAttackGoal(Zombie,...)`, `Spider.SpiderAttackGoal` (privado),
  `AbstractCubeMob.CubeMobAttackGoal(AbstractCubeMob)`, `Drowned.DrownedTridentAttackGoal`
  (privado). Hay que implementar lógica propia para creeper (hinchado+explosión), araña
  (ataque/escalada), slime (salto/daño/división) y ahogado (tridente).
- `Mob.goalSelector` / `Mob.targetSelector` son `protected final GoalSelector`.
- `SynchedEntityData.defineId(Class<? extends SyncedDataHolder>, EntityDataSerializer<T>)`;
  `SynchedEntityData.Builder.define(accessor, value)`. (El `swell` de Creeper es un campo `int`
  normal, no sincronizado; `DATA_SWELL_DIR` sí.)

### 6.2 Combate / explosión / equipamiento
- `Level.explode(@Nullable Entity source, double x, double y, double z, float r, Level.ExplosionInteraction)`
  (y sobrecargas con `DamageSource`/`ExplosionDamageCalculator`/`boolean fire`).
  `Level.ExplosionInteraction.MOB` existe. ⇒ creeper custom puede explotar con esto.
- `Creeper.explodeCreeper()` es **private** (no reutilizable): replicar con `level.explode(...)`,
  `dead=true`, `discard()`.
- `AbstractCubeMob.remove(RemovalReason)` divide al morir con `convertTo(...)` (protected de
  `AgeableMob`) ⇒ **no accesible** desde una subclase de `Raider`. La división de slime requiere
  replicarse a mano (crear slimes más pequeños y, si quieres que cuenten, `joinRaid`arlos) o
  **omitirse** para evitar huérfanos/doble conteo. Decidir.
- `Mob.populateDefaultEquipmentSlots(RandomSource, DifficultyInstance)` (protected): armadura
  aleatoria con prob `0.15 * specialMultiplier`. `Mob.populateDefaultEquipmentEnchantments(ServerLevelAccessor,
  RandomSource, DifficultyInstance)` (public): encanta arma + armadura con el proveedor vanilla.
- `Mob.setDropChance(EquipmentSlot,float)`, `Mob.setGuaranteedDrop(slot)`,
  `Mob.setCanPickUpLoot(boolean)`, `Mob.getDropChances()`; `DropChances.DEFAULT_EQUIPMENT_DROP_CHANCE=0.085F`.
- `VanillaEnchantmentProviders.MOB_SPAWN_EQUIPMENT` existe (`ResourceKey<EnchantmentProvider>`).
  `EnchantmentHelper.enchantItemFromProvider(...)` / `updateEnchantments` / `setEnchantments`
  existen. **Pendiente de confirmación fina:** la forma más simple de encantar con ese proveedor
  desde código de mod.
- `DifficultyInstance.getSpecialMultiplier()`; `ServerLevel.getCurrentDifficultyAt(BlockPos)`;
  `Level.getRandom()`.

### 6.3 Registro / entidades / tags
- `Identifier` es `net.minecraft.resources.Identifier`: `fromNamespaceAndPath(String,String)`,
  `parse(String)`, `withDefaultNamespace(String)`. **No existe `tryParse`.**
- `Registry.register(Registry<V>, Identifier, T)`; usar `BuiltInRegistries.ENTITY_TYPE`.
  `EntityType.getKey(EntityType)` estático devuelve `Identifier`.
- `EntityType.Builder.of(EntityType.EntityFactory<T>, MobCategory)`; `.sized(w,h)`,
  `.eyeHeight(f)`, `.clientTrackingRange(i)`, `.updateInterval(i)`, `.fireImmune()`,
  `.build(ResourceKey<EntityType<?>>)`. `EntityFactory.create(EntityType<T>, Level)`.
- `FabricDefaultAttributeRegistry.register(EntityType<? extends LivingEntity>, AttributeSupplier.Builder|AttributeSupplier)`
  (paquete Fabric; **confirmar** firma/registro exacto al reescribir `ModEntities`).
- `Monster.createMonsterAttributes()` public static (ya usado en `BaseRaiderMob`).
- Quemadura solar: `Mob.aiStep()` quema si el `EntityType` está en `EntityTypeTags.BURN_IN_DAYLIGHT`;
  `burnUndead()` daña el casco `HEAD` si existe (o `igniteForSeconds(8)` si no);
  `sunProtectionSlot()=HEAD`. Tag vanilla `burn_in_daylight` incluye zombie/skeleton/stray/
  wither_skeleton/bogged/zombie_horse/zombie_villager/drowned/... (no husk). ⇒ añadir tag propio
  con los IDs custom zombie-like/skeleton-like/drowned-like. **Confirmar** orden de carga
  tag-vs-registro de entidades de mod (si el tag carga antes, podría no resolver los IDs;
  alternativa: registrar el tag en runtime tras `ModEntities`).
- `Biome.getBaseTemperature()`, `Biome.hasPrecipitation()`; `Level.getBiome(BlockPos)`→`Holder<Biome>`;
  `Holder.unwrapKey()`; `Level.getFluidState(BlockPos)`; `FluidTags.WATER`/`FluidTags.LAVA`.
- `EntityType.create(Level, EntitySpawnReason)` devuelve `@Nullable` (null en PEACEFUL salvo
  `isAllowedInPeaceful`). `EntitySpawnReason.EVENT`, `.JOCKEY` existen.
- `SoundEvents` confirmados: `ZOMBIE_{AMBIENT,HURT,DEATH,STEP}`, `HUSK_{AMBIENT,HURT,DEATH,STEP}`,
  `DROWNED_{AMBIENT,HURT,DEATH,STEP,SWIM,SHOOT,DEATH_WATER}`, `SKELETON_{AMBIENT,HURT,DEATH,STEP,SHOOT}`,
  `CREEPER_{PRIMED,HURT,DEATH}`, `SPIDER_{AMBIENT,HURT,DEATH,STEP}`,
  `SLIME_{HURT,DEATH,SQUISH,JUMP,ATTACK}` (+`_SMALL`), `CHICKEN_*`, `SHEEP_*`, `ZOMBIE_HORSE_*`,
  `SKELETON_HORSE_*`, `CAMEL_HUSK_*`, `RAVAGER_CELEBRATE`, `VILLAGER_CELEBRATE`.

### 6.4 Raid (públicos, verificados)
`Raid.getCenter()`, `getGroupsSpawned()`, `getNumGroups(Difficulty)`, `getTotalHealth()`,
`getAllRaiders()`, `getTotalRaidersAlive()`, `joinRaid(ServerLevel,int,Raider,@Nullable BlockPos,boolean)`,
`addWaveMob(ServerLevel,int,Raider,boolean)`, `removeFromRaid(ServerLevel,Raider,boolean)`,
`updateBossbar()`, `setLeader(int,Raider)`, `removeLeader(int)`, `getEnchantOdds()`, `isStarted()`,
`isActive()`. Privados (vía `@Shadow`): `groupsSpawned`, `numGroups`, `totalHealth`, `center`,
`random`, `groupRaiderMap`, `shouldSpawnBonusGroup()`.
`Raider`: `joinRaid` llama `addWaveMob(true)` → `setCurrentRaid`/`setWave`/`setCanJoinRaid(true)`/
`setTicksOutsideRaid(0)`; si `!exists && pos!=null`: `setPos(pos+0.5,1.0,+0.5)`,
`finalizeSpawn(level,difficulty,EVENT,null)`, `applyRaidBuffs(level,wave,false)`, `setOnGround(true)`,
`addFreshEntityWithPassengers`. `Raider.finalizeSpawn` pone
`canJoinRaid = !is(WITCH) || reason != NATURAL` (custom ⇒ true). `Raider.aiStep` re-registra al
cargar chunks si `canJoinRaid` y sin raid.

## 7. Informes de investigación (en `C:\Users\jjnar\AppData\Local\Temp\opencode\`)
- `mixin-jockey-research.md` — **COMPLETO** (mixin/Raid/jockeys/ciclo de vida). Base del §4.
- `renderer-research.md` — **COMPLETO** (renderers/client/freeze de registries). Base del §5.
- `mob-behavior-research.md` — **NO PRODUCIDO**: el subagente (modelo nvidia/Qwen) falló con
  `Can't reach integrate.api.nvidia.com (getaddrinfo ENOTFOUND)`. **Reintentar** o investigar a
  mano los puntos marcados "confirmar" arriba (registro Fabric, orden de carga del tag solar,
  encantamientos con proveedor, IA de monturas, división de slime, métodos abstractos exactos).
- Fuentes reales de MC 26.4.1 descomprimidas: `C:\Users\jjnar\AppData\Local\Temp\opencode\mc2641full\`.
- Bytecode: `.gradle\loom-cache\minecraftMaven\net\minecraft\minecraft-merged-11758013b2\26.4.1\minecraft-merged-11758013b2-26.4.1.jar`
  (para `javap -p -c`).

## 8. Flujo de trabajo (importante)
- **JuanJo compila; el agente NO lanza Gradle** ("se queda colgado cuando acaba"). Cuando el
  núcleo esté escrito, pedirle `.\gradlew.bat --no-daemon clean build --console=plain` y pásame
  los errores para corregir.
- Los subagentes de investigación/ejecución usan el modelo **nvidia/Qwen**
  (`nvidia/qwen/qwen4-35b-a3b`) para no agotar el límite del modelo por defecto. Todos tienen
  acceso al MCP browser. Ojo: la API de nvidia dio ENOTFOUND; reintentar si vuelve a fallar.
- No leer/imprimir/comitear secretos (`.env*`, claves, `secrets/`).

## 9. Próximos pasos concretos (orden sugerido)
1. Reintentar/terminar la investigación pendiente (§7) o confirmar a mano los "confirmar" de §6.
2. Reescribir `ModEntities` (12 EntityTypes + atributos + registro real).
3. Escribir las 7 clases de monstruo (IA real) + crear `HuskLikeRaider`.
4. Crear `raid/mount/` con las 5 monturas (IA: moverse hacia el objetivo del jinete).
5. Implementar `WaveEquipment.equipForWave` (progresión + cascos solares + drops + dificultad).
6. Implementar `JockeyMount.spawnWaveJockey` (patrón §4.3).
7. Añadir tag `burn_in_daylight.json` (+ assets/lang si aplica).
8. Pedir a JuanJo la compilación; corregir errores.
9. Actualizar ADR 0003 (→ aprobado/Implementada), `.harness/task.md` (quitar strider/lava) y este
   HANDOFF al cerrar. Validar con `node .harness/bin/harness.mjs verify` cuando compile.
   *(Pasos 1–7 y 9 hechos el 2027-01-01; queda el paso 8: prueba en juego.)*

## 10. Guía de prueba en juego (la hace JuanJo)

JAR: `build/libs/datapack_mobs-1.0.0.jar` → copiar a `%appdata%\.minecraft\mods\` (junto a
Fabric API 0.170.1+26.4.1). Entorno: Minecraft 26.4.1 + Fabric Loader 0.20.1 + Java 25.

### Preparación
- Mundo nuevo (o copia), dificultad Normal/Hard.
- Forzar incursión: beber una **botella ominosa** cerca de una aldea del Overworld (o dar
  `bad_omen` y entrar en la aldea). La botella ominosa **no** debe invocar defensores.

### Qué verificar (spec §14.12)
1. **Sustitución:** ninguna oleada genera Pillager/Vindicator/Evoker/Witch/Ravager; en su lugar
   zombis/esqueletos/creepers/arañas/slimes/ahogados (husks en desierto/frío).
2. **Progresión vanilla:** las oleadas aparecen, cuentan y progresan; la incursión termina
   (victoria al matar a todos / derrota si cae la aldea); bossbar y recompensas correctos.
3. **Biomas:** incursión en desierto, llanuras, frío y costa; la composición cambia según bioma y
   es **estable en límites de bioma** (no cambia a mitad de la incursión).
4. **Agua/costa:** cerca de agua hay más ahogados (algunos con tridente); lejos, menos.
5. **Jockeys:** pollo jockey (cualquier bioma), oveja jockey (menos frecuente), caballo
   zombi/esqueleto con jinete, camel husk con jinete (desierto). Montura+jinete cuentan como 2;
   al morir uno, el otro sigue_combatiendo; **sin huérfanos**.
6. **Equipamiento:** iniciales con cuero/malla y equipo básico; avanzada/final con hierro +
   encantamientos. Zombi/esqueleto/ahogado a veces con casco → **de día no arden con casco**;
   el husk **no** arde ni con ni sin casco.
7. **Creeper:** se hincha y explota (daño de área); al explotar sale de la cuenta de la oleada
   **sin corromper la bossbar** (no debe quedar el progreso negado o atascado).
8. **Aislamiento de Trials:** Trial Chambers, Trial Spawners y Ominous Trials funcionan
   exactamente como antes (spawn, oleadas, recompensas).
9. **Coexistencia con defensa:** convocar defensores (campana/cuerno) durante una incursión: los
   defensores atacan a los monstruos de raid; los Illagers aliados siguen protegiendo aldeanos;
   terminar una mecánica no finaliza la otra.
10. **Persistencia:** guardar/salir y recargar con una incursión activa: los raiders custom se
    conservan en su oleada (no se duplican ni se pierden al descargar/recargar chunks).

### Logs a revisar
- Arranque: debe registrar las 12 entidades (`ModEntities`) **sin** errores de mixin ni de
  registry congelado (`IllegalStateException: Registry is already frozen`).
- Si una oleada sale vacía o crashea: `logs/latest.log` (buscar `RaidSpawnGroupMixin`,
  `JockeyMount`, `WaveEquipment`, `ModEntities`).