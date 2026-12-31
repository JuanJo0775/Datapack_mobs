# Sustitución de incursiones por monstruos — Implementation Plan (v2, post-ADR)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Sustituir las criaturas de las oleadas de incursión (Raid) vanilla de Minecraft 26.4.1 por monstruos hostiles, conservando íntegro el sistema de activación, progresión y finalización de la incursión, sin tocar Trials/Trial Spawners/Ominous Trials, y con composición por bioma, equipamiento progresivo, jockeys y monturas regionales del Overworld.

**Architecture:** Opción A aprobada (ADR v2): entidades custom que extienden `Raider`, registradas como `EntityType<? extends Raider>`, usadas en `Raid.spawnGroup` vía mixin sustituyendo los `RaiderType` vanilla. Alcance: exclusivamente incursiones de aldeas del Overworld. Sin Nether. Sin striders. Sin Zombie Nautilus Jockey.

**Tech Stack:** Minecraft Java 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.1+26.4.1, Java 25, Gradle, Mixin.

**Spec:** `C:\Users\jjnar\Downloads\especificacion_incursion_monstruos.txt` y `docs/adr/2026-12-31-arquitectura-sustitucion-raid.md` (ADR v2 aprobado).

## Global Constraints

- Versión objetivo: Minecraft Java Edition 26.4.1 (Fabric). No se asume ofuscación (26.1+ no está ofuscada).
- Dependencias: `minecraft 26.4.1`, `fabric-api 0.170.1+26.4.1`, `fabric-loader 0.20.1`, Java >= 25.
- No modificar nombres, modelos ni texturas de entidades vanilla.
- No tocar el sistema de activación: botella ominosa, Bad Omen, Raid Omen, Trial Omen permanecen intactos.
- No modificar Trial Chambers, Trial Spawners, Ominous Trial Spawners ni sus oleadas/reglas/recompensas.
- No modificar spawns naturales generales del mundo ni garrisones de estructuras.
- La mecánica de defensa del asentamiento (campana/cuerno) coexiste e independizse de la Raid; la botella ominosa nunca invoca defensores.
- `mixins.datapack_mobs.json` y `fabric.mod.json` se actualizan solo con mixins/dependencias verificadas.
- Build: `./gradlew clean build` → BUILD SUCCESSFUL. El agente no ejecuta builds; la persona copia el JAR a `mods/` y prueba en juego.
- No se registra ningún hook activo que altere el comportamiento de Raid hasta existir una implementación mínima coherente y probada.
- No se inventan nombres de métodos, eventos, tags, mixins ni APIs. Cada propuesta debe estar respaldada por código fuente o documentación verificable de 26.4.1.
- Alcance: exclusivamente Overworld y aldeas. Sin Nether. Sin striders. Sin Zombie Nautilus Jockey.

## Review Focus

1. **Registro y seguimiento de entidades custom `Raider`:** ¿el mixin sobre `spawnGroup` sustituye correctamente el `EntityType` sin romper `groupRaiderMap`, `getTotalRaidersAlive()`, `removeFromRaid()`, `tick()`, victoria/derrota?
2. **IA de cada monstruo:** ¿cada entidad custom reproduce correctamente explosión (creeper), persecución/ataque cuerpo a cuerpo (zombi), arco (esqueleto), salto/contacto (slime), tridente (ahogado), trepa paredes (araña)?
3. **No comportamiento de Illager:** ¿las entidades custom no heredan comportamiento de saqueador (patrulla, celebración, estandarte, buffs de raid)?
4. **Jockeys y monturas:** ¿montura y jinete se registran correctamente en `groupRaiderMap`? ¿qué pasa al morir uno u otro? ¿no hay entidades huérfanas?
5. **Aislamiento de Trials:** ¿el mixin no afecta a TrialSpawner, OminousTrialSpawner, Trial Chambers ni Ominous Trials?

## Fase A — Investigación (COMPLETADA)

| Área | Estado | Archivo |
|------|--------|---------|
| A1 — Raid | ✅ Verificado contra bytecode 26.4.1 | `docs/research/2026-12-31-raid-investigacion.md` |
| A2 — Trials | ⚠️ Sin informe dedicado (subagente cancelado); aislamiento verificado en A1 | `docs/research/2026-12-31-trials-aislamiento.md` (pendiente) |
| A3 — Criaturas y jockeys | ✅ Confirmado vía web (wiki Minecraft) | `docs/research/2026-12-31-criaturas-jockeys.md` |
| A4 — Equipamiento | ✅ Verificado contra bytecode 26.4.1 | `docs/research/2026-12-31-equipamiento-matriz.md` |
| A5 — ADR arquitectura | ✅ Aprobado (v2) | `docs/adr/2026-12-31-arquitectura-sustitucion-raid.md` |

## Fase B — Implementación

### Task B1: Registro de entidades custom `Raider` e infraestructura base

**Files:**
- Create: `src/main/java/com/datapackmobs/raid/ModEntities.java`
- Create: `src/main/java/com/datapackmobs/raid/BaseRaiderMob.java`
- Create: `src/main/java/com/datapackmobs/raid/RaidMobRegistry.java`
- Modify: `src/main/java/com/datapackmobs/DatapackMobsMod.java` (registro de entidades)
- Modify: `src/main/resources/fabric.mod.json` (si se requieren cambios de metadata)
- Test: `src/test/java/com/datapackmobs/raid/ModEntitiesTest.java`

**Interfaces:**
- `ModEntities.register()` — registra todos los `EntityType<? extends Raider>` en `Registries.ENTITY_TYPE`.
- `BaseRaiderMob` — clase abstracta base para todas las entidades custom `Raider`. Implementa `registerGoals` vacía (sobrescrita por cada monstruo), `createAttributes`, `getDrops`, `xpReward`.
- `RaidMobRegistry` — mapeo de `RaiderType` vanilla → `EntityType<? extends Raider>` custom por etapa y bioma.

- [ ] **Step 1: Crear `BaseRaiderMob`**
  - Clase abstracta que extiende `Raider`.
  - Implementa `createAttributes()` con `MAX_HEALTH`, `ARMOR`, `ATTACK_DAMAGE`, `MOVEMENT_SPEED`, `FOLLOW_RANGE`, `KNOCKBACK_RESISTANCE`.
  - Implementa `registerGoals()` vacía (cada subclase la sobrescribe).
  - `removeWhenFarAway()` retorna `false` (heredado de `Raider`).
  - `requiresCustomPersistence()` retorna `true` (heredado de `Raider`).
  - No registra comportamiento de Illager (no añade goals de patrulla de saqueador, celebración, estandarte, buffs).

- [ ] **Step 2: Crear `ModEntities` con registro de entidades**
  - Registra `EntityType` para: Zombie-like, Skeleton-like, Creeper-like, Spider-like, Slime-like, Drowned-like.
  - Cada `EntityType` construido con `EntityType.Builder.of(BaseRaiderMob::new, Mob.Category.MONSTER)`.
  - `EntitySpawnReason.EVENT` compatible.

- [ ] **Step 3: Crear `RaidMobRegistry`**
  - Mapeo de `RaiderType` (PILLAGER, VINDICATOR, EVOKER, WITCH, RAVAGER) → `EntityType<? extends Raider>` custom por etapa y bioma.
  - Método `getReplacement(RaiderType, int waveStage, RegionType region) -> EntityType<? extends Raider>`.

- [ ] **Step 4: Registrar en `DatapackMobsMod.onInitialize`**
  - Llamar a `ModEntities.register()` en `onInitialize`.

- [ ] **Step 5: Ejecutar pruebas unitarias y verificar que pasan**

- [ ] **Step 6: Commit de infraestructura base**

### Task B2: Entidad custom Zombie-like (Raider con IA de zombi)

**Files:**
- Create: `src/main/java/com/datapackmobs/raid/monster/ZombieLikeRaider.java`
- Test: `src/test/java/com/datapackmobs/raid/monster/ZombieLikeRaiderTest.java`

**Interfaces:**
- `ZombieLikeRaider extends BaseRaiderMob`
- `registerGoals()`: ataque cuerpo a cuerpo, `BreakDoorGoal` propio, sensibilidad solar (`isSunSensitive()` true), casco protege del sol.
- `populateDefaultEquipmentSlots()` y `populateDefaultEquipmentEnchantments()` adaptados a la matriz de equipamiento (A4).

- [ ] **Step 1: Escribir pruebas unitarias**
  - `isSunSensitive()` retorna true.
  - Tiene goal de ataque cuerpo a cuerpo.
  - Puede llevar armadura y espada/hacha.
  - No hereda comportamiento de Illager (no tiene goal de patrulla de saqueador).

- [ ] **Step 2: Implementar `ZombieLikeRaider`**
  - Extiende `BaseRaiderMob`.
  - `registerGoals()` añade `MeleeAttackGoal` y `BreakDoorGoal` propio.
  - `isSunSensitive()` retorna true.
  - Equipamiento: espada/hacha en mano principal, armadura según etapa.

- [ ] **Step 3: Ejecutar pruebas y verificar que pasan**

- [ ] **Step 4: Commit de entidad Zombie-like**

### Task B3: Entidad custom Skeleton-like (Raider con IA de esqueleto)

**Files:**
- Create: `src/main/java/com/datapackmobs/raid/monster/SkeletonLikeRaider.java`
- Test: `src/test/java/com/datapackmobs/raid/monster/SkeletonLikeRaiderTest.java`

**Interfaces:**
- `SkeletonLikeRaider extends BaseRaiderMob`
- `registerGoals()`: `RangedBowAttackGoal` (distancia), `MeleeAttackGoal` (cuerpo a cuerpo cercano), sensibilidad solar.
- `reassessWeaponGoal()`, `canUseNonMeleeWeapon()`, `getPreferredWeaponType()` propios.

- [ ] **Step 1: Escribir pruebas unitarias**
  - Tiene `RangedBowAttackGoal` para distancia.
  - Tiene `MeleeAttackGoal` para cuerpo a cuerpo.
  - `isSunSensitive()` retorna true.
  - Puede llevar arco en mano principal.

- [ ] **Step 2: Implementar `SkeletonLikeRaider`**
  - Extiende `BaseRaiderMob`.
  - `registerGoals()` añade `RangedBowAttackGoal` y `MeleeAttackGoal`.
  - `isSunSensitive()` retorna true.
  - Equipamiento: arco, flecha.

- [ ] **Step 3: Ejecutar pruebas y verificar que pasan**

- [ ] **Step 4: Commit de entidad Skeleton-like**

### Task B4: Entidad custom Creeper-like (Raider con IA de creeper/explosión)

**Files:**
- Create: `src/main/java/com/datapackmobs/raid/monster/CreeperLikeRaider.java`
- Test: `src/test/java/com/datapackmobs/raid/monster/CreeperLikeRaiderTest.java`

**Interfaces:**
- `CreeperLikeRaider extends BaseRaiderMob`
- `registerGoals()`: detección objetivo, cuenta atrás de explosión, detonación, daño de área.
- No lleva armas (el creeper no usa armas).

- [ ] **Step 1: Escribir pruebas unitarias**
  - No lleva armas (mano principal vacía).
  - Tiene comportamiento de explosión (cuenta atrás, detonación).
  - Daño de área al detonar.

- [ ] **Step 2: Implementar `CreeperLikeRaider`**
  - Extiende `BaseRaiderMob`.
  - `registerGoals()` añade goal de detección y explosión propio.
  - No añade goal de ataque con arma.

- [ ] **Step 3: Ejecutar pruebas y verificar que pasan**

- [ ] **Step 4: Commit de entidad Creeper-like**

### Task B5: Entidad custom Spider-like (Raider con IA de araña)

**Files:**
- Create: `src/main/java/com/datapackmobs/raid/monster/SpiderLikeRaider.java`
- Test: `src/test/java/com/datapackmobs/raid/monster/SpiderLikeRaiderTest.java`

**Interfaces:**
- `SpiderLikeRaider extends BaseRaiderMob`
- `registerGoals()`: ataque por salto/mordisco, neutralidad por luz alta, navegación que permita trepar paredes.
- No lleva armas.

- [ ] **Step 1: Escribir pruebas unitarias**
  - Tiene `SpiderAttackGoal` propio.
  - Comportamiento de neutralidad por luz alta.
  - Navegación permite trepar paredes.

- [ ] **Step 2: Implementar `SpiderLikeRaider`**
  - Extiende `BaseRaiderMob`.
  - `registerGoals()` añade `SpiderAttackGoal` propio y comportamiento de neutralidad por luz.

- [ ] **Step 3: Ejecutar pruebas y verificar que pasan**

- [ ] **Step 4: Commit de entidad Spider-like**

### Task B6: Entidad custom Slime-like (Raider con IA de slime)

**Files:**
- Create: `src/main/java/com/datapackmobs/raid/monster/SlimeLikeRaider.java`
- Test: `src/test/java/com/datapackmobs/raid/monster/SlimeLikeRaiderTest.java`

**Interfaces:**
- `SlimeLikeRaider extends BaseRaiderMob`
- `registerGoals()`: salto, contacto directo, daño, división en slimes más pequeños al morir.
- No lleva armas.

- [ ] **Step 1: Escribir pruebas unitarias**
  - Tiene comportamiento de salto y contacto.
  - Daño por contacto directo.
  - División al morir (lógica propia).

- [ ] **Step 2: Implementar `SlimeLikeRaider`**
  - Extiende `BaseRaiderMob`.
  - `registerGoals()` añade goal de salto y contacto propio.

- [ ] **Step 3: Ejecutar pruebas y verificar que pasan**

- [ ] **Step 4: Commit de entidad Slime-like**

### Task B7: Entidad custom Drowned-like (Raider con IA de ahogado)

**Files:**
- Create: `src/main/java/com/datapackmobs/raid/monster/DrownedLikeRaider.java`
- Test: `src/test/java/com/datapackmobs/raid/monster/DrownedLikeRaiderTest.java`

**Interfaces:**
- `DrownedLikeRaider extends BaseRaiderMob`
- `registerGoals()`: `DrownedTridentAttackGoal` (a distancia), `DrownedAttackGoal` (cuerpo a cuerpo), comportamiento en agua.
- Implementa `RangedAttackMob` para tridente.

- [ ] **Step 1: Escribir pruebas unitarias**
  - Tiene `DrownedTridentAttackGoal` para tridente a distancia.
  - Tiene `DrownedAttackGoal` para cuerpo a cuerpo.
  - Comportamiento en agua (movimiento acuático).

- [ ] **Step 2: Implementar `DrownedLikeRaider`**
  - Extiende `BaseRaiderMob`.
  - `registerGoals()` añade `DrownedTridentAttackGoal` y `DrownedAttackGoal` propios.
  - Implementa `RangedAttackMob`.

- [ ] **Step 3: Ejecutar pruebas y verificar que pasan**

- [ ] **Step 4: Commit de entidad Drowned-like**

### Task B8: Mixin sobre `Raid.spawnGroup` para sustituir EntityType

**Files:**
- Create: `src/main/java/com/datapackmobs/raid/mixin/RaidSpawnGroupMixin.java`
- Modify: `src/main/resources/mixins.datapack_mobs.json` (añadir mixin)
- Modify: `src/main/resources/datapack_mobs.accesswidener` (exponer `spawnGroup` si es necesario)
- Test: `src/test/java/com/datapackmobs/raid/mixin/RaidSpawnGroupMixinTest.java`

**Interfaces:**
- `RaidSpawnGroupMixin` — inyección en `Raid.spawnGroup(ServerLevel, BlockPos)` que sustituye `raiderType.entityType` por el `EntityType<? extends Raider>` custom según bioma, etapa y región.

- [ ] **Step 1: Escribir pruebas unitarias**
  - El mixin sustituye `EntityType.ZOMBY` por `ZombieLikeRaider` cuando corresponde.
  - El mixin sustituye `EntityType.SKELETON` por `SkeletonLikeRaider` cuando corresponde.
  - No se generan `RaiderType` vanilla (Pillager, Vindicator, Evoker, Witch, Ravager) en oleadas sustituidas.

- [ ] **Step 2: Implementar `RaidSpawnGroupMixin`**
  - `@Mixin(Raid.class)` con `@Inject` en `spawnGroup` o re-target del método.
  - Usa `RaidMobRegistry.getReplacement()` para obtener el `EntityType` custom.
  - Mantiene el `checkcast Raider` (el custom extiende `Raider`).
  - Mantiene `joinRaid`, `addWaveMob`, `applyRaidBuffs`, `setPatrolLeader` (configurados para no ser comportamiento de Illager).

- [ ] **Step 3: Registrar mixin en `mixins.datapack_mobs.json`**
  - Añadir `raid.mixin.RaidSpawnGroupMixin` a la lista de mixins.
  - Actualizar `datapack_mobs.accesswidener` si se requiere acceso a `spawnGroup` privado.

- [ ] **Step 4: Ejecutar pruebas y verificar que pasan**

- [ ] **Step 5: Commit del mixin de spawnGroup**

### Task B9: Composición de oleadas por bioma y etapa

**Files:**
- Create: `src/main/java/com/datapackmobs/raid/RaidWaveComposition.java`
- Create: `src/main/java/com/datapackmobs/raid/BiomeRegion.java`
- Test: `src/test/java/com/datapackmobs/raid/RaidWaveCompositionTest.java`
- Test: `src/test/java/com/datapackmobs/raid/BiomeRegionTest.java`

**Interfaces:**
- `BiomeRegion.classify(ServerLevel, BlockPos) -> RegionType` (DESERT, TEMPERATE, COLD, COASTAL + condiciones ambientales: agua/costa, lava).
- `RaidWaveComposition.selectWaveEntities(int waveStage, RegionType region, boolean nearWater, boolean nearLava) -> List<EntityType<? extends Raider>>`.
- Devuelve solo entidades custom `Raider` (nunca Illagers vanilla).

- [ ] **Step 1: Escribir pruebas unitarias de `BiomeRegion`**
  - Bioma desierto → DESERT.
  - Bioma nevado → COLD.
  - Bioma cerca de agua → COASTAL (condición ambiental, no mutuamente excluyente).
  - Punto de referencia estable (centro de incursión) para evitar saltos en límites de bioma.

- [ ] **Step 2: Implementar `BiomeRegion.classify`**
  - Consulta bioma del centro de la incursión o zona representativa.
  - Detecta cercanía al agua/costa/lava como condiciones ambientales adicionales.
  - Devuelve `RegionType` estable durante la incursión.

- [ ] **Step 3: Escribir pruebas unitarias de `RaidWaveComposition`**
  - Etapa 1 en desierto: devuelve monstruos con identidad desértica (ningún Illager).
  - Etapa 1 en llanuras: zombis, esqueletos, creepers, arañas.
  - Etapa 1 en frío: zombis, esqueletos con casco.
  - Etapa 1 en costa: incluye ahogados con mayor probabilidad.
  - Ninguna devolución contiene Illager (Pillager, Vindicator, Evoker, Witch, Ravager).

- [ ] **Step 4: Implementar `RaidWaveComposition.selectWaveEntities`**
  - Base común de monstruos + variantes contextuales por región.
  - Desierto: camello husk jockey (husk sobre camel husk) como montura especial.
  - Llanuras/templadas: caballos zombis/esqueletos con jinete, jockeys pollo/oveja.
  - Frío/nevado: cascos, caballos esqueleto.
  - Costa: ahogados, variantes con tridente.
  - Progresión: etapas iniciales sin armadura o ligera; intermedias cobre/hierro moderado; avanzadas hierro y encantamientos bajos; final mejor equipamiento.

- [ ] **Step 5: Ejecutar pruebas y verificar que pasan**

- [ ] **Step 6: Commit de composición de oleadas**

### Task B10: Equipamiento progresivo por oleada

**Files:**
- Create: `src/main/java/com/datapackmobs/raid/WaveEquipment.java`
- Modify: `src/main/java/com/datapackmobs/raid/monster/ZombieLikeRaider.java` (aplicar equipamiento)
- Modify: `src/main/java/com/datapackmobs/raid/monster/SkeletonLikeRaider.java` (aplicar equipamiento)
- Modify: `src/main/java/com/datapackmobs/raid/monster/DrownedLikeRaider.java` (aplicar equipamiento)
- Test: `src/test/java/com/datapackmobs/raid/WaveEquipmentTest.java`

**Interfaces:**
- `WaveEquipment.equip(LivingEntity mob, int waveStage, RegionType region)`
- `WaveEquipment.isCompatible(EntityType<?>, ItemStack)` (validar que la criatura puede usar el equipo).
- `WaveEquipment.enchant(ItemStack, int waveStage)` (solo encantamientos compatibles y útiles).

- [ ] **Step 1: Escribir pruebas unitarias de `WaveEquipment`**
  - Etapa 1: armadura de cuero o cota de malla, pocos encantamientos.
  - Etapa avanzada: armadura de hierro, armas mejoradas, encantamientos bajos/moderados.
  - Zombis/esqueletos/ahogados susceptibles al sol reciben casco de protección solar.
  - No se asigna equipamiento incompatible (ej. arco a un Creeper, encantamiento sin efecto).
  - Creeper, Spider, Slime no reciben armas (no las usan).

- [ ] **Step 2: Implementar `WaveEquipment`**
  - Progresión vinculada a la etapa real de la raid.
  - Tipo de criatura determina equipo utilizable (matriz de A4).
  - Encantamientos compatibles con el objeto y su función; evitar decorativos sin efecto.
  - Calidad del equipo varía dentro de una misma oleada.
  - Respeta dificultad del mundo (`DifficultyInstance.getSpecialMultiplier()`), no solo número de oleada.
  - Cualquier casco en `HEAD` protege a Zombie/Skeleton/Stray del sol (`RestrictSunGoal`).

- [ ] **Step 3: Integrar aplicación de equipo en cada entidad custom**
  - `ZombieLikeRaider`, `SkeletonLikeRaider`, `DrownedLikeRaider` aplican `WaveEquipment.equip` en `populateDefaultEquipmentSlots`.

- [ ] **Step 4: Ejecutar pruebas y verificar que pasan**

- [ ] **Step 5: Commit de equipamiento**

### Task B11: Jockeys y monturas del Overworld

**Files:**
- Create: `src/main/java/com/datapackmobs/raid/jockey/JockeyMount.java`
- Modify: `src/main/java/com/datapackmobs/raid/RaidWaveComposition.java` (aplicar jockeys según bioma)
- Test: `src/test/java/com/datapackmobs/raid/jockey/JockeyMountTest.java`

**Interfaces:**
- `JockeyMount.spawnMountedUnit(ServerLevel, EntityType<? extends Raider> mount, EntityType<? extends Raider> rider, BlockPos, RegionType) -> boolean`
- `JockeyMount.isValidCombo(EntityType<?>, EntityType<?>)`
- `JockeyMount.shouldSpawnJockey(RegionType, int waveStage, RandomSource) -> boolean` (probabilidades por bioma).

- [ ] **Step 1: Escribir pruebas unitarias de `JockeyMount`**
  - Pollo jockey: puede aparecer en cualquier bioma.
  - Oveja jockey: cualquier bioma, menor probabilidad (implementación propia, no vanilla).
  - Caballo zombi/esqueleto con jinete: combinación válida en desiertos y templadas.
  - Camel husk jockey: desiertos.
  - Combinación inválida retorna false.

- [ ] **Step 2: Implementar `JockeyMount`**
  - Generar montura y jinete como unidad coherente (`startRiding`).
  - Ambos extienden `Raider` y se registran como independientes en `groupRaiderMap`.
  - Verificar compatibilidad de montura y jinete.
  - Evitar monturas vacías si la variante está definida como jockey.
  - Conteo de la unidad montada como dos entradas en `groupRaiderMap` (referencia ravager vanilla).
  - Muerte de montura o jinete sin romper el seguimiento de la raid ni dejar huérfanos.

- [ ] **Step 3: Integrar en `RaidWaveComposition`**
  - Al seleccionar criaturas de oleada, aplicar jockeys según bioma, etapa y entorno (Overworld solo).

- [ ] **Step 4: Ejecutar pruebas y verificar que pasan**

- [ ] **Step 5: Commit de jockeys y monturas**

### Task B12: Integración final con el punto de extensión de Raid

**Files:**
- Modify: `src/main/java/com/datapackmobs/raid/mixin/RaidSpawnGroupMixin.java` (conectar composición + equipamiento + jockeys)
- Modify: `src/main/java/com/datapackmobs/DatapackMobsMod.java` (ajuste final de registro)
- Test: `src/test/java/com/datapackmobs/raid/RaidMobReplacerTest.java`

**Interfaces:**
- `RaidSpawnGroupMixin` conecta `RaidWaveComposition`, `WaveEquipment` y `JockeyMount` al mixin de `spawnGroup`.

- [ ] **Step 1: Escribir pruebas de integración**
  - Al activar una incursión y llegar a una oleada, ninguna entidad generada es Illager (Pillager/Vindicator/Evoker/Witch/Ravager vanilla).
  - Las oleadas progresan y terminan correctamente.
  - El conteo de enemigos restantes y la detección de fin de oleada funcionan con monstruos custom `Raider`.
  - Guardado/carga y descarga/recarga de chunks no duplica oleadas ni deja huérfanos.

- [ ] **Step 2: Implementar la integración final**
  - Conectar `RaidWaveComposition`, `WaveEquipment` y `JockeyMount` al mixin de `spawnGroup`.
  - Sustituir Illagers de TODOS los tipos de miembro de oleada (no solo dos tipos).
  - Verificar que las condiciones de victoria/derrota y recompensas se conservan.

- [ ] **Step 3: Ejecutar pruebas y verificar que pasan**

- [ ] **Step 4: Commit de integración final**

### Task B13: Aislamiento de Trials y pruebas completas

**Files:**
- Test: `src/test/java/com/datapackmobs/raid/TrialIsolationTest.java`
- Modify: `docs/especificacion_ia_aliada_minecraft_26_4.md` (agregar sección de incursiones de monstruos)
- Modify: `HANDOFF.md` (actualizar)

**Interfaces:**
- Ninguna nueva (verificación de aislamiento y documentación).

- [ ] **Step 1: Escribir pruebas de aislamiento de Trials**
  - Verificar que el mixin de `Raid.spawnGroup` no se aplica a `TrialSpawner` ni `OminousTrialSpawner`.
  - Verificar que Trial Chambers, Trial Spawners y Ominous Trials funcionan igual que antes (oleadas, generación, recompensas).

- [ ] **Step 2: Documentar la nueva mecánica**
  - Agregar a `docs/especificacion_ia_aliada_minecraft_26_4.md` una sección completa con la especificación de sustitución de incursiones (integrar `especificacion_incursion_monstruos.txt`).
  - Incluir composición por bioma, equipamiento progresivo, jockeys, monturas, reglas de aislamiento y plan de pruebas.

- [ ] **Step 3: Ejecutar pruebas de aislamiento y verificar que pasan**

- [ ] **Step 4: Commit de documentación y aislamiento**

### Task B14: Build y revisión final

**Files:**
- Build: `./gradlew clean build` (ejecutado por la persona)
- Test: ninguno (build de verificación)

- [ ] **Step 1: Ejecutar build completo**
  - `./gradlew clean build` → BUILD SUCCESSFUL.
  - Verificar que no hay advertencias de mixin no encontrado.

- [ ] **Step 2: Revisar cambios y preparar para revisión final**
  - Verificar `git status`, `git diff`, `git log`.
  - Confirmar que no se tocaron Trials, Trial Spawners, Ominous Trials, ni la mecánica de defensa.
  - Agregar explícitamente los archivos de esta implementación (evitar `git add -A`).

- [ ] **Step 3: Commit final**

```bash
git add docs/adr/2026-12-31-arquitectura-sustitucion-raid.md docs/superpowers/plans/2026-12-31-sustitucion-incursiones-monstruos.md src/main/java/com/datapackmobs/raid/ src/main/resources/mixins.datapack_mobs.json src/main/resources/datapack_mobs.accesswidener
git commit -m "feat(raid): implementar sustitución de oleadas de incursión por monstruos hostiles (Opción A)"
```

## Self-Review (lista verificada contra el spec y el ADR v2)

1. **Cobertura del spec:** Cada sección de `especificacion_incursion_monstruos.txt` tiene al menos una tarea: objetivo/alcance (B1-B12), conservación de Raid vanilla (B8, B12), sustitución de criaturas (B2-B7, B12), composición regional/por bioma (B9, B12), jockeys/monturas (B11, B12), equipamiento progresivo (B10, B12), herramientas/armas/encantamientos (B10), integración con defensa del jugador (separación, no se toca — B12), investigación previa (Fase A completada), arquitectura/aislamiento (B8, B13), plan de pruebas (B2-B13), principios de trabajo (tareas divididas por responsabilidad).

2. **Step scan:** Cada paso permite escribir exactamente una cosa razonable. No hay "TBD", "handle edge cases" ni líneas que decidan nada.

3. **Consistencia de tipos:** `RegionType`, `RaidWaveComposition.selectWaveEntities`, `WaveEquipment.equip`, `JockeyMount.spawnMountedUnit`, `BaseRaiderMob` se definen una vez y se reutilizan en tareas posteriores.

4. **Review Focus:** Los 5 modos de fallo del ADR tienen cada una una tarea y prueba asociada (B1 registro/seguimiento, B2-B7 IA de monstruos, B5 no-comportamiento-Illager, B11 jockeys, B13 aislamiento Trials).

5. **Proporción:** El plan es un desglose de tareas con interfaces y pasos, no una transcripción del código.

## Ejecución

Dado que las tareas dependen en cadena de interfaces (B1 define la infraestructura que B2-B7 consumen; B8 define el mixin que B12 conecta), recomiendo el enfoque **Native** (implemento yo cada tarea en esta sesión, con una revisión final), porque el plan ya define todas las interfaces y los pasos son independientes y pequeños. Más rápido y barato que subagente+revisor por tarea.

**No he comenzado a implementar nada.** Este plan está listo para tu revisión. Una vez lo apruebes, procederé a ejecutar la Fase B tarea por tarea.

¿El plan actualizado captura lo que necesitas? ¿Apruebas pasar a la implementación (Fase B)?
