# Investigación: Equipamiento, materiales de armadura, encantamientos y compatibilidad de mobs — Minecraft 26.4.1 (Fabric)

**Proyecto:** `Datapack_mobs` (`com.datapackmobs`, Minecraft 26.4.1, Fabric Loom 1.20.2, Fabric API 0.170.1+26.4.1)
**Fecha:** 2026-12-31
**Autor:** subagente de investigación (encargado por sesión principal)
**Estado del informe:** EVIDENCIA extraída del código fuente real de Minecraft 26.4.1 (jar descompilado en caché de fabric-loom, nombres Mojang sin ofuscar) + deducciones de bytecode (`javap`).

> **Nota sobre la versión:** Minecraft 26.1+ ya no está ofuscado, por lo que no hay mappings Yarn; las clases, métodos y campos llevan los nombres reales de Mojang. Esto facilita la verificación directa contra el jar `minecraft-merged-...-26.4.1.jar` en `.gradle/loom-cache/.../minecraftMaven/net/minecraft/minecraft-merged-11758013b2/26.4.1/`.

---

## 1. Materiales de armadura reales en 26.4.1

Fuente: `net.minecraft.world.item.equipment.ArmorMaterials` (interfaz) y `net.minecraft.world.item.equipment.ArmorMaterial` (record). Se descompiló el bloque `static{}` con `javap -c`, que construye cada material llamando al constructor
`ArmorMaterial(int durabilidad, Map<ArmorType,Integer> defensa, int valorEncantamiento, Holder<SoundEvent> sonidoEquipado, float dureza, float resistenciaAlRechazo, TagKey<Item> ingredienteReparacion, ResourceKey<EquipmentAsset> assetId)`.

`ArmorType` define 5 ranuras: `HELMET`, `CHESTPLATE`, `LEGGINGS`, `BOOTS`, `BODY` (`net.minecraft.world.item.equipment.ArmorType`).

### Lista completa de materiales de armadura (VERIFICADO)

| # | Material (campo `ArmorMaterials`) | Durabilidad base | Defensa (Casco, Pechera, Pantalones, Botas, Cuerpo) | Encantabilidad | Dureza | Resist. al rechazo | ¿Mobs pueden usarlo? |
|---|---|---:|---:|---:|---:|---:|---|
| 1 | `LEATHER` (cuero) | 5 | 1, 1, 2, 3, 1 | 15 | 0.0 | 0.0 | Sí |
| 2 | `COPPER` (cobre) | 11 | 1, 3, 4, 2, 4 | 8 | 0.0 | 0.0 | **Sí** |
| 3 | `CHAINMAIL` (cota de malla) | 15 | 1, 4, 5, 2, 4 | 12 | 0.0 | 0.0 | Sí |
| 4 | `IRON` (hierro) | 15 | 2, 5, 6, 2, 5 | 9 | 0.0 | 0.0 | Sí |
| 5 | `GOLD` (oro) | 7 | 1, 3, 5, 2, 7 | 25 | 0.0 | 0.0 | Sí |
| 6 | `DIAMOND` (diamante) | 33 | 3, 6, 8, 3, 11 | 10 | 2.0 | 0.0 | Sí |
| 7 | `TURTLE_SCUTE` (escama de tortuga) | 25 | 2, 5, 6, 2, 5 | 9 | 0.0 | 0.0 | Sí (solo casco útil) |
| 8 | `NETHERITE` | 37 | 3, 6, 8, 3, 19 | 15 | 3.0 | 0.1 | Sí |
| 9 | `ARMADILLO_SCUTE` (escama de armadillo) | 4 | 3, 6, 8, 3, 11 | 10 | 0.0 | 0.0 | Sí |

**Respuesta definitiva a la pregunta clave:** **SÍ existe armadura de cobre en 26.4.1.**
- El campo `ArmorMaterials.COPPER` está definido y se construye con `makeDefense(1,3,4,2,4)`, valor de encantamiento 8, sonido `ARMOR_EQUIP_COPPER`, tag de reparación `ItemTags.REPAIRS_COPPER_ARMOR` y asset `EquipmentAssets.COPPER`.
- Además, `Mob.getEquipmentForSlot(EquipmentSlot, int)` referencia `Items.COPPER_HELMET` (índice de material `1` → cobre), por lo que el cobre forma parte de la tabla de equipamiento aleatorio al spawnear mobs.
- No se asume: se leyó directamente del bytecode de `ArmorMaterials.static{}` y de `Items`/`Mob`.

**Jerarquía de protección (por defensa total del set, aproximada):**
Cuero (~8) < Cobre (~14) ≈ Malla (~16) < Hierro (~20) ≈ Escama Tortuga (~20) < Diamante (~31) ≈ Armadillo (~31) < Netherite (~39, + dureza 3.0 y rechazo 0.1).

Nota: el oro tiene la mayor encantabilidad (25) pero la menor durabilidad (7) y defensa baja. El netherite es el único con dureza (3.0) y resistencia al rechazo (0.1).

### ¿Pueden los mobs usar armadura?
Sí. Cualquier `LivingEntity` que implemente `EquipmentUser` puede tener armadura asignada en ranuras `HEAD`, `CHEST`, `LEGS`, `FEET` (y `BODY`) mediante `setItemSlot(EquipmentSlot, ItemStack)`. El equipamiento aleatorio vanilla usa exactamente esto. No hay restricción de "clase de material" por mob en el código: si le pones un casco de diamante mediante `setItemSlot`, el mob lo llevará. La limitación real es la **IA** (ver sección 4) y la protección solar (sección 6).

---

## 2. Qué equipo puede llevar cada criatura hostil

Fuentes: clases de cada mob (`monster.zombie.*`, `monster.skeleton.*`, `monster.spider.Spider`, `monster.cubemob.Slime`, `monster.Creeper`) y `net.minecraft.world.entity.Mob` / `LivingEntity` / `EquipmentUser`.

### Capacidad por criatura (VERIFICADO por firmas de métodos)

| Criatura | Clase (paquete 26.4.1) | ¿Lleva armadura? | ¿Lleva armas? | ¿Lleva herramientas? | ¿IA usa el equipo? | Observaciones |
|---|---|---:|---:|---:|---:|---|
| Zombie | `monster.zombie.Zombie` | **Sí** | Espada / hacha (mano principal) | No (no tiene sentido) | Sí (golpe con arma en mano) | `isSunSensitive()=true` (arde al sol). `BreakDoorGoal`. |
| Skeleton | `monster.skeleton.Skeleton` (extende `AbstractSkeleton`) | **Sí** | Arco (`bowGoal`) + arma cuerpo a cuerpo (`meleeGoal`) | No | Sí (dispara arco; golpea si se acerca) | Sun-sensitive. `RangedBowAttackGoal`. |
| Stray | `monster.skeleton.Stray` (extende `AbstractSkeleton`) | **Sí** | Arco (flechas de lentitud) + cuerpo a cuerpo | No | Sí | `getArrow()` devuelve flecha con efecto de lentitud. |
| Drowned | `monster.zombie.Drowned` (extende Zombie, implementa `RangedAttackMob`) | **Sí** | Tridente (`DrownedTridentAttackGoal`) + cuerpo a cuerpo (`DrownedAttackGoal`) | No | Sí (lanza tridente a distancia) | Hereda `isSunSensitive()=true` de Zombie, pero es acuático. `getPreferredWeaponType()`, `populateDefaultEquipmentSlots`, `canReplaceCurrentItem`, `wantsToPickUp`, `NAUTILUS_SHELL_CHANCE`. |
| Husk | `monster.zombie.Husk` (extende Zombie) | **Sí** | Espada / hacha (mano principal) | No | Sí | **`isSunSensitive()=false`** (no arde al sol — bytecode `iconst_0`). |
| Creeper | `monster.monster.Creeper` | Técnicamente sí (cualquier `LivingEntity`) | **No** (sin goal que use objeto en mano) | No | **No** | Solo explosión. `registerGoals` no añade goal de ataque con arma. Darle un arma no tiene efecto de IA. |
| Spider | `monster.spider.Spider` | Técnicamente sí | **No** (`SpiderAttackGoal` no basa daño en objeto) | No | **No** | Neutral de día; no usa armas en mano. |
| Slime | `monster.cubemob.Slime` (extende `AbstractCubeMob`, implementa `Enemy`) | Técnicamente sí | **No** | No | **No** | Ataca saltando/golpeando directamente, sin arma. |

**Interfaz de equipamiento común:** `net.minecraft.world.entity.EquipmentUser` expone `setItemSlot(EquipmentSlot, ItemStack)`, `getItemBySlot(EquipmentSlot)`, `setDropChance(EquipmentSlot, float)` y métodos `equip(...)` por `EquipmentTable` / botín. `Mob` implementa `EquipmentUser`.

**Ranuras de equipamiento (`EquipmentSlot`):** `MAINHAND`, `OFFHAND`, `FEET`, `LEGS`, `CHEST`, `HEAD`, `BODY`, `SADDLE` (8 ranuras).

---

## 3. Qué equipo puede utilizar efectivamente la IA de cada criatura

Esta es la restricción más importante para el datapack: **no asignar un objeto que la criatura no sepa usar**.

### Armas por criatura (basado en `registerGoals` / `addBehaviourGoals`)

- **Zombie:** `registerGoals` añade goals de ataque cuerpo a cuerpo. El daño en `doHurtTarget` usa el objeto de la mano principal (espada/hacha). ✅ Puede usar espada o hacha.
- **Skeleton / Stray:** `AbstractSkeleton.registerGoals` instancia `RangedBowAttackGoal` (`bowGoal`) y `MeleeAttackGoal` (`meleeGoal`), y llama `reassessWeaponGoal()` para alternar entre arco y cuerpo a cuerpo según distancia. `canUseNonMeleeWeapon(ItemStack)` y `getPreferredWeaponType()` (devuelve `TagKey<Item>`) rigen el arma preferida. ✅ Arco (a distancia) + espada (cuerpo a cuerpo).
- **Drowned:** `Drowned.addBehaviourGoals` añade `DrownedTridentAttackGoal` (ranged) y `DrownedAttackGoal` (melee). Implementa `RangedAttackMob` (`performRangedAttack`). ✅ Tridente.
- **Husk:** hereda de Zombie, mismo comportamiento cuerpo a cuerpo. ✅ Espada/hacha.
- **Creeper:** `registerGoals` solo gestiona la explosión (no hay goal de ataque con arma en mano). ❌ No usa armas.
- **Spider:** `SpiderAttackGoal` ataca sin depender del objeto de la mano. ❌ No usa armas efectivamente.
- **Slime:** `AbstractCubeMob` ataca por salto/contacto. ❌ No usa armas.

### Herramientas
Ninguno de los 8 mobs tiene un goal que use una herramienta (pala, pico, azada) de forma funcional. Una herramienta en la mano sería solo estética o contaría como arma cuerpo a cuerpo genérica (daño bajo). **Recomendación del datapack:** no asignar herramientas como "arma principal"; usar espada/hacha (zombis/husks), arco (esqueletos/strays) o tridente (ahogados).

---

## 4. Matriz de compatibilidad: criatura → equipamiento / encantamientos

### A. Armas compatibles por criatura (IA real)

| Criatura | Mano principal (arma) | Munición / secundario | Notas |
|---|---|---|---|
| Zombie | `sword`, `axe` | — | Golpe cuerpo a cuerpo |
| Skeleton | `bow` (dispara) | flecha | `RangedBowAttackGoal` |
| Stray | `bow` | flecha de lentosis | `getArrow()` con efecto lentitud |
| Drowned | `trident` (lanza) | — | `DrownedTridentAttackGoal`, `RangedAttackMob` |
| Husk | `sword`, `axe` | — | Hereda de Zombie |
| Creeper | — | — | Sin IA de arma |
| Spider | — | — | Sin IA de arma |
| Slime | — | — | Sin IA de arma |

### B. Armaduras compatibles (cualquier `LivingEntity` puede llevarlas; solo las con IA de daño se benefician realmente)

Todas las 9 materias pueden equiparse en `HEAD`/`CHEST`/`LEGS`/`FEET`/`BODY`. La protección por armadura se aplica mediante `LivingEntity.getDamageAfterArmorAbsorb(...)`. Sin embargo, solo tiene sentido de progresión para mobs que reciben daño y tienen ranuras de armadura pobladas por la IA: **Zombie, Skeleton, Stray, Drowned, Husk**. Creeper/Spider/Slime no spawn con armadura ni la equipan solos.

### C. Encantamientos compatibles por tipo de objeto (VERIFICADO de `Enchantments`)

`net.minecraft.world.item.enchantment.Enchantments` declara 48 `ResourceKey<Enchantment>`. Cada `Enchantment` tiene una `EnchantmentDefinition` con `supportedItems` (conjunto de ítems soportados), `primaryItems`, `EquipmentSlotGroup...`, `minLevel`, `maxLevel`, `weight`, y un `exclusiveSet` (encantamientos mutuamente excluyentes). `Enchantment.isSupportedItem(ItemStack)` y `matchingSlot(EquipmentSlot)` definen la compatibilidad real.

**Agrupación práctica por tipo de objeto:**

| Tipo de objeto | Encantamientos compatibles y útiles | Comentario |
|---|---|---|
| **Armadura** (casco/pechera/pantalones/botas) | `PROTECTION`, `FIRE_PROTECTION`, `FEATHER_FALLING`, `BLAST_PROTECTION`, `PROJECTILE_PROTECTION`, `THORNS`, `RESPIRATION`, `DEPTH_STRIDER`, `FROST_WALKER`, `SOUL_SPEED`, `SWIFT_SNEAK`, `UNBREAKING`, `MENDING`, y maldiciones `BINDING_CURSE`, `VANISHING_CURSE` | Las 4 protecciones son mutuamente excluyentes (`exclusiveSet`). `UNBREAKING` y `MENDING` aplican a casi todo. |
| **Espada / Hacha** | `SHARPNESS`, `SMITE`, `BANE_OF_ARTHROPODS`, `KNOCKBACK`, `FIRE_ASPECT`, `LOOTING`, `SWEEPING_EDGE`, `UNBREAKING`, `MENDING` | `SHARPNESS`/`SMITE`/`BANE_OF_ARTHROPODS` mutuamente excluyentes. `LOOTING` aumenta botín (útil en granjas — ver sección 8). |
| **Arco** | `POWER`, `PUNCH`, `FLAME`, `INFINITY`, `UNBREAKING`, `MENDING` | `INFINITY` y `MENDING` no son excluyentes entre sí pero `INFINITY` consume sin flechas. |
| **Tridente** | `LOYALTY`, `IMPALING`, `RIPTIDE`, `CHANNELING`, `UNBREAKING`, `MENDING` | `LOYALTY`/`RIPTIDE`/`CHANNELING` parcialmente excluyentes. `IMPALING` extra daño a entidades acuáticas. |
| **Herramientas** (pico/pala/azada) | `EFFICIENCY`, `SILK_TOUCH`, `FORTUNE`, `UNBREAKING`, `MENDING` | No recomendadas para mobs (no las usan). |
| **Ballesta** | `MULTISHOT`, `QUICK_CHARGE`, `PIERCING`, `UNBREAKING`, `MENDING` | Ningún mob objetivo usa ballesta nativamente. |
| **Caña de pescar** | `LUCK_OF_THE_SEA`, `LURE`, `UNBREAKING`, `MENDING` | N/A para mobs de incursión. |
| **Nuevo (mace / carga de viento)** | `DENSITY`, `BREACH`, `WIND_BURST`, `LUNGE` | Encantamientos de combate nuevos de 26.x; verificar `supportedItems` antes de usarlos en armas de mobs. |

**Encantamientos a EVITAR (sin efecto útil en mobs de incursión o no aplicables):**
- Maldiciones `BINDING_CURSE`, `VANISHING_CURSE` (solo perjudican al jugador que lo lleva; sin efecto en mob).
- `SOUL_SPEED`, `DEPTH_STRIDER`, `FROST_WALKER`, `SWIFT_SNEAK`, `RESPIRATION` en armadura de mob terrestre: efecto situacional o nulo para una oleada.
- `LUCK_OF_THE_SEA`, `LURE` (caña), `MULTISHOT`/`QUICK_CHARGE`/`PIERCING` (ballesta), `EFFICIENCY`/`SILK_TOUCH`/`FORTUNE` (herramientas): el mob no las usa.
- Cualquier encantamiento cuyo `isSupportedItem(item)` devuelva `false` para ese objeto.

**Nota sobre niveles:** `Enchantment.getMinLevel()`/`getMaxLevel()` y `Enchantment.MAX_LEVEL`. La generación vanilla usa `EnchantmentHelper.enchantItemFromProvider(stack, registryAccess, VanillaEnchantmentProviders.MOB_SPAWN_EQUIPMENT, difficultyInstance, random)`, que elige un encantamiento **apropiado al objeto** desde un proveedor curado (evita encantamientos sin efecto). El datapack debería reutilizar este proveedor o uno equivalente filtrado.

---

## 5. Protección solar (criaturas no-muertas / susceptibles)

### Qué arde al sol (VERIFICADO por bytecode)

- `Zombie.isSunSensitive()` → `iconst_1` = **true**. Arde al sol. ✅ VERIFICADO.
- `Husk.isSunSensitive()` → `iconst_0` = **false**. No arde (zombie del desierto). ✅ VERIFICADO.
- `AbstractSkeleton.registerGoals` instancia `RestrictSunGoal` y `FleeSunGoal`. Los esqueletos son susceptibles al sol. ✅ VERIFICADO (esqueleto registra los goals solares).
- `Drowned` extiende `Zombie` → hereda `isSunSensitive()=true`, pero es acuático (no arde mientras está en el agua; `isUnderWater()` en `Entity`).
- `Stray` extiende `AbstractSkeleton` → susceptible al sol (hereda goals).

### ¿Qué casco protege realmente? (VERIFICADO)

`net.minecraft.world.entity.ai.goal.RestrictSunGoal.canUse()` (bytecode) devuelve `true` **solo si**:
1. `Level.isBrightOutside()` == true (hay sol), **Y**
2. `mob.getItemBySlot(EquipmentSlot.HEAD)` está **vacío** (`ItemStack.isEmpty()`), **Y**
3. el mob tiene navegación por suelo (`GroundPathNavigation`).

O sea: **si el mob lleva cualquier casco en la ranura HEAD, `canUse()` devuelve false y el mob no se restringe a la sombra / no sufre la penalización solar.** El método `LivingEntity.hurtHelmet(DamageSource, float)` y el tag `DamageTypeTags.DAMAGES_HELMET` confirman que el casco absorbe el daño relacionado (se desgasta el casco en lugar del mob).

**Conclusión:** cualquier casco (cuero, cobre, hierro, diamante, netherite, escama de tortuga) en la ranura `HEAD` protege al Zombie/Skeleton/Stray de quemarse al sol. Sin casco, queman de día.

| Criatura | ¿Sensible al sol? | ¿Protege el casco? | Comentario |
|---|---:|---:|---|
| Zombie | Sí | Sí | Arde sin casco de día |
| Skeleton | Sí | Sí | Arde sin casco de día |
| Stray | Sí | Sí | Hereda de AbstractSkeleton |
| Drowned | Sí (hereda) | Sí | Pero está en agua la mayor parte del tiempo |
| Husk | **No** | N/A | No arde (`iconst_0`) |
| Creeper | No | N/A | No es no-muerto |
| Spider | No | N/A | Neutral de día |
| Slime | No | N/A | No arde |

---

## 6. Cómo se asignan probabilidades de equipo en mobs vanilla (VERIFICADO)

Fuente: `net.minecraft.world.entity.Mob` — `populateDefaultEquipmentSlots`, `populateDefaultEquipmentEnchantments`, `enchantSpawnedEquipment`, `finalizeSpawn`, `getEquipmentForSlot`, y campos `DropChances`/`canPickUpLoot`.

### 6.1 Generación aleatoria al spawnear (`finalizeSpawn` → `populateDefaultEquipmentSlots`)

`Mob.populateDefaultEquipmentSlots(RandomSource, DifficultyInstance)`:

1. **¿Equipa algo?** `if (random.nextFloat() >= 0.15f * difficulty.getSpecialMultiplier()) return;` → ~15% de probabilidad base en dificultad máxima (escalada por `specialMultiplier`, 0 en fácil, 1 en difícil+). Si falla, no lleva nada.
2. **Índice de material `i`:** `i = random.nextInt(3)` (0,1,2), luego bucle `for (int j=1; j<=3; j++) if (random.nextFloat() > 0.1087f) i++;`. Con ~89% de probabilidad de incrementar en cada intento, `i` tiende a 3. Material según `i` en `getEquipmentForSlot(slot, i)`:
   - `i == 0` → **cuero** (p. ej. `Items.LEATHER_HELMET`)
   - `i == 1` → **cobre** (p. ej. `Items.COPPER_HELMET`) ← cobre entra en la tabla aleatoria
   - `i == 2` → **oro** (`Items.GOLDEN_HELMET`)
   - `i >= 3` → **hierro** (default)
   Así, los mobs que spawn con armadura reciben mayoritariamente hierro, pero puede salir cobre u oro.
3. **Cadena de piezas:** se itera `EQUIPMENT_POPULATION_ORDER` (ranuras HEAD/CHEST/LEGS/FEET). La primera ranura se equipa siempre; cada ranura siguiente se equipa con probabilidad `1 - variable`, donde `variable = 0.1f` si dificultad == HARD, `0.25f` en otro caso. Es decir, en difícil hay ~90% de continuar la cadena (sets más completos); en fácil/normal ~75%.

### 6.2 Encantamiento natural al spawnear (`populateDefaultEquipmentEnchantments`)

- Arma (MAINHAND): `enchantSpawnedWeapon` con probabilidad base `0.25f`.
- Armadura (ranuras de tipo `HUMANOID_ARMOR`): `enchantSpawnedArmor` con probabilidad base `0.5f`.
- En cada caso: `if (random.nextFloat() >= baseChance * difficulty.getSpecialMultiplier()) return;` (sin encantamiento si falla).
- Si pasa: `EnchantmentHelper.enchantItemFromProvider(stack, registryAccess, VanillaEnchantmentProviders.MOB_SPAWN_EQUIPMENT, difficulty, random)` → aplica **un encantamiento aleatorio apropiado al objeto** desde el proveedor curado `MOB_SPAWN_EQUIPMENT`, luego `setItemSlot`.

**Implicación para el datapack:** vanilla ya evita encantamientos sin efecto al usar `MOB_SPAWN_EQUIPMENT`. Se debería reutilizar ese proveedor (o construir uno equivalente) en lugar de encantar al azar entre los 48 encantamientos.

### 6.3 Drop al morir, experiencia y exploits de granja de objetos

Fuente: `Mob` (campos `dropChances: DropChances`, `canPickUpLoot`), `DropChances.byEquipment(EquipmentSlot): float`, `DropChances.isPreserved(EquipmentSlot): boolean`, `DropChances.withGuaranteedDrop(...)`, y `EnchantmentHelper.processEquipmentDropChance(ServerLevel, LivingEntity, DamageSource, float): float`.

- Cada ranura de equipo tiene una **probabilidad de drop** independiente (`DropChances.DEFAULT` por defecto). `isPreserved(slot)` indica si el equipo se conserva (no se droppea).
- `canPickUpLoot` (por defecto `false` para la mayoría; `Tag_CAN_PICK_UP_LOOT`): si es true, el mob recoge objetos del suelo y se los equipa.
- Al morir, `processEquipmentDropChance` ajusta la probabilidad de drop según el daño/fuente (verificada contra `EnchantmentHelper`).
- **Experiencia:** `Mob.xpReward` y `getBaseExperienceReward(ServerLevel)`; `EnchantmentHelper.processMobExperience(ServerLevel, Entity, Entity, int)` y `modifyMobExperience(...)` (el encantamiento `MENDING`/experiencia puede modificar la XP; el looting afecta botín no XP directamente).
- **Exploto de granja de objetos:** un mob con `canPickUpLoot=true` y `DropChances` bajos puede recoger equipo del jugador y no soltarlo al morir, o entregar equipo encantado "gratis". Para una granja de objetos controlada, conviene fijar `setDropChance(slot, 1.0f)` para equipo deseado y `canPickUpLoot=false`, o usar `isPreserved` para evitar que el mob se quede con el botín del jugador.

---

## 7. Cómo respetar la dificultad del mundo sin perder progresión de oleada

La progresión de oleada del datapack **no debe anular** `DifficultyInstance` del mundo, sino usarla como multiplicador, igual que hace vanilla:

- `Difficulty.getSpecialMultiplier()` devuelve 0 (pacífica/fácil), ~0.25 (normal), 1.0 (difícil+). Es el mismo factor que multiplica la probabilidad de equipamiento (`0.15 * specialMultiplier`) y de encantamiento (`baseChance * specialMultiplier`) en vanilla.
- **Sugerencia:** definir la progresión por oleada como una tabla base (oleada 1 = cuero/malla sin encantamiento; oleada 3 = hierro + 1 encantamiento; oleada 7 = netherite/diamante + encantamientos relevantes) y **multiplicar** las probabilidades de equipamiento/encantamiento por `specialMultiplier`, de modo que en fácil las oleadas avancen pero con equipo más débil y menos encantado, y en difícil se comporte como vanilla o mejor.
- No forzar diamante/netherite en oleada 1 aunque el mundo sea difícil; usar la dificultad solo para ajustar la **probabilidad** y el **nivel de encantamiento**, no el material base de la oleada.

---

## 8. Progresión sugerida por oleada (para el datapack de incursión)

Basada en la evidencia anterior, se sugiere sustituir los mobs de oleada de Raid por monstruos hostiles con equipamiento progresivo. Los materiales disponibles incluyen cobre (real en 26.4.1), por lo que se puede usar como escalón intermedio entre cuero y hierro.

| Fase | Oleadas | Material armadura | Arma por mob | Encantamientos | Probabilidad de equipar (ref. vanilla) | Notas |
|---|---|---|---|---|---:|---|
| Inicial | 1-2 | Cuero / cota de malla | Zombie/Husk: espada; Skeleton/Stray: arco; Drowned: tridente | Ninguno o 1 bajo (`PROTECTION`/`POWER`/`SHARPNESS` nivel I) | ~15% armadura, ~25% arma | Casco para proteger del sol a Zombie/Skeleton/Stray |
| Intermedia | 3-5 | Cobre → Hierro | Espada/hacha de hierro; arco con `POWER`; tridente con `LOYALTY` | 1-2 encantamientos nivel I-II (`PROTECTION`, `SHARPNESS`, `POWER`, `UNBREAKING`) | ~30-50% armadura, ~50% arma | Usar `MOB_SPAWN_EQUIPMENT` o equivalente |
| Avanzada | 6+ | Hierro → Diamante / Netherite | Espada/hacha de diamante; arco `POWER`+`PUNCH`; tridente `LOYALTY`+`IMPALING` | 2-4 encantamientos nivel II-III (`PROTECTION`, `FIRE_PROTECTION`, `SHARPNESS`/`SMITE`, `LOOTING`, `UNBREAKING`, `MENDING`) | hasta ~90% armadura (difícil), encantamiento armadura ~50% | Netherite solo en oleadas finales y dificultad alta |

**Reglas de compatibilidad a respetar (matriz):**
- No darle arma a Creeper, Spider o Slime (la IA no la usa).
- No encantar con herramientas (Efficiency/Silk Touch/Fortune) ni ballesta/caña (ningún mob las usa nativamente).
- No usar maldiciones ni encantamientos situacionales sin efecto (Soul Speed, Respiración, etc.) en mobs terrestres de oleada.
- Casco obligatorio en Zombie/Skeleton/Stray si la oleada es de día, para que no quemen.
- Husk no necesita casco solar (no es sun-sensitive).
- Drowned solo tiene sentido en oleadas con agua; su tridente es su arma distintiva.

---

## 9. Evidencia de código de 26.4.1 (clases, firmas y valores)

Toda la evidencia proviene del jar `minecraft-merged-...-26.4.1.jar` en `.gradle/loom-cache/minecraftMaven/net/minecraft/minecraft-merged-11758013b2/26.4.1/`, descompilado con `javap -p -c -classpath <dir>`. Nombres Mojang reales (sin ofuscar).

| Qué | Clase / miembro | Evidencia |
|---|---|---|
| Materiales de armadura | `net.minecraft.world.item.equipment.ArmorMaterials` | 9 campos `public static final ArmorMaterial`: LEATHER, COPPER, CHAINMAIL, IRON, GOLD, DIAMOND, TURTLE_SCUTE, NETHERITE, ARMADILLO_SCUTE. Constructor `ArmorMaterial(int, Map, int, Holder, float, float, TagKey, ResourceKey)`. |
| Cobre real | `ArmorMaterials.COPPER` + `Items.COPPER_HELMET` | COPPER construido con `makeDefense(1,3,4,2,4)`, encantabilidad 8, `ARMOR_EQUIP_COPPER`, `REPAIRS_COPPER_ARMOR`. `Mob.getEquipmentForSlot` retorna `Items.COPPER_HELMET` para índice de material 1. |
| Ranuras de equipo | `net.minecraft.world.entity.EquipmentSlot` | MAINHAND, OFFHAND, FEET, LEGS, CHEST, HEAD, BODY, SADDLE. |
| Tipos de armadura | `net.minecraft.world.item.equipment.ArmorType` | HELMET, CHESTPLATE, LEGGINGS, BOOTS, BODY. |
| Interfaz de equipamiento | `net.minecraft.world.entity.EquipmentUser` | `setItemSlot`, `getItemBySlot`, `setDropChance`, `equip(EquipmentTable...)`, `equip(ResourceKey<LootTable>,...)`. |
| Mob: constantes de equipo | `net.minecraft.world.entity.Mob` | `MAX_WEARING_ARMOR_CHANCE`, `WEARING_ARMOR_UPGRADE_MATERIAL_CHANCE`, `WEARING_ARMOR_UPGRADE_MATERIAL_ATTEMPTS`, `MAX_ENCHANTED_ARMOR_CHANCE`, `MAX_ENCHANTED_WEAPON_CHANCE`, `EQUIPMENT_POPULATION_ORDER`, `canPickUpLoot`, `dropChances: DropChances`. |
| Mob: equipamiento al spawnear | `Mob.populateDefaultEquipmentSlots(RandomSource, DifficultyInstance)` | Base `0.15f * specialMultiplier`; material por índice (0=cuero,1=cobre,2=oro,3+=hierro); cadena de piezas con continuidad 0.75/0.9 (difícil). |
| Mob: encantamiento al spawnear | `Mob.populateDefaultEquipmentEnchantments(...)` / `enchantSpawnedEquipment(...)` | Arma `0.25f`, armadura `0.5f` (× `specialMultiplier`); usa `VanillaEnchantmentProviders.MOB_SPAWN_EQUIPMENT` vía `EnchantmentHelper.enchantItemFromProvider`. |
| Mob: spawn/drop | `Mob.finalizeSpawn(...)`, `DropChances`, `DropChances.byEquipment`, `DropChances.isPreserved`, `DropChances.withGuaranteedDrop` | Drop por ranura, preservación, `canPickUpLoot`. |
| XP al morir | `Mob.xpReward`, `Mob.getBaseExperienceReward(ServerLevel)`; `EnchantmentHelper.processMobExperience(...)`, `modifyMobExperience(...)` | |
| Zombie | `monster.zombie.Zombie` | `isSunSensitive() → iconst_1 (true)`, `BreakDoorGoal`, `ZombieGroupData`. |
| Husk | `monster.zombie.Husk` | `isSunSensitive() → iconst_0 (false)` (no arde). |
| Drowned | `monster.zombie.Drowned` | `implements RangedAttackMob`; `DrownedTridentAttackGoal`, `DrownedAttackGoal`; `populateDefaultEquipmentSlots`, `canReplaceCurrentItem`, `getPreferredWeaponType`, `wantsToPickUp`, `NAUTILUS_SHELL_CHANCE`. |
| Skeleton/Stray | `monster.skeleton.AbstractSkeleton`, `Skeleton`, `Stray` | `bowGoal: RangedBowAttackGoal`, `meleeGoal: MeleeAttackGoal`; `reassessWeaponGoal()`, `canUseNonMeleeWeapon`, `getPreferredWeaponType`, `onEquipItem`, `wantsToPickUp`; `registerGoals` añade `RestrictSunGoal` + `FleeSunGoal`. Stray `getArrow()` → flecha de lentitud. |
| Creeper | `monster.monster.Creeper` | Solo explosión; sin goal de ataque con arma en mano. |
| Spider | `monster.spider.Spider` | `SpiderAttackGoal` sin uso de objeto en mano. |
| Slime | `monster.cubemob.Slime` | `AbstractCubeMob`; sin uso de arma. |
| Sol + casco | `net.minecraft.world.entity.ai.goal.RestrictSunGoal.canUse()` | Solo si `isBrightOutside()` Y `HEAD` vacío Y navegación por suelo → **casco en HEAD desactiva la restricción solar (protege)**. `LivingEntity.hurtHelmet(...)`, `DamageTypeTags.DAMAGES_HELMET`. |
| Encantamientos | `net.minecraft.world.item.enchantment.Enchantments` | 48 claves (PROTECTION…LUNGE). `Enchantment` record con `definition` (supportedItems, primaryItems, min/max level, weight, exclusiveSet), `isSupportedItem`, `matchingSlot`, `areCompatible`. |
| Encantamiento natural | `EnchantmentHelper.enchantItemFromProvider(..., VanillaEnchantmentProviders.MOB_SPAWN_EQUIPMENT, ...)` | Proveedor curado que evita encantamientos sin efecto. |

---

## 10. Qué está verificado y qué es hipótesis

### ✅ Verificado directamente del código de 26.4.1 (bytecode `javap`)

1. Existen exactamente 9 materiales de armadura en `ArmorMaterials`, incluyendo **COPPER** y **ARMADILLO_SCUTE**; no hay un décimo.
2. `Items.COPPER_HELMET` existe y es devuelto por `Mob.getEquipmentForSlot` para el índice de material 1 (cobre).
3. Valores de durabilidad, defensa (via `makeDefense`), encantabilidad, dureza y rechazo de cada material (tabla en sección 1).
4. `EquipmentSlot` tiene 8 ranuras (incluye `BODY` y `SADDLE`); `ArmorType` tiene 5 tipos.
5. `Mob` implementa `EquipmentUser`; `setItemSlot`/`getItemBySlot`/`setDropChance` existen.
6. Probabilidades de equipamiento al spawnear: base 0.15 × `specialMultiplier`; material por índice (0 cuero, 1 cobre, 2 oro, 3+ hierro); cadena de piezas 0.75/0.9.
7. Probabilidades de encantamiento al spawnear: arma 0.25 × `specialMultiplier`, armadura 0.5 × `specialMultiplier`, usando `VanillaEnchantmentProviders.MOB_SPAWN_EQUIPMENT`.
8. `Zombie.isSunSensitive()=true`, `Husk.isSunSensitive()=false` (bytecode `iconst_1` / `iconst_0`).
9. `AbstractSkeleton` registra `RestrictSunGoal` + `FleeSunGoal` + `bowGoal` + `meleeGoal`.
10. `RestrictSunGoal.canUse()` requiere `isBrightOutside()` Y `HEAD` vacío → casco protege del sol.
11. `Drowned` usa `DrownedTridentAttackGoal` + `DrownedAttackGoal` (`RangedAttackMob`).
12. Creeper/Spider/Slime no tienen goals de ataque que usen objeto en mano.
13. Lista de 48 encantamientos en `Enchantments`; mecanismo `exclusiveSet` / `isSupportedItem` / `matchingSlot`.
14. `DropChances`, `canPickUpLoot`, `isPreserved`, `processEquipmentDropChance`, `xpReward`, `processMobExperience`.

### ⚠️ Hipótesis (no verificado contra el código en esta sesión)

- Los valores exactos `public static final float` de `MAX_WEARING_ARMOR_CHANCE`, `WEARING_ARMOR_UPGRADE_MATERIAL_CHANCE`, etc., no se leyeron del bloque `static{}` de `Mob` (solo se confirmaron que existen como campos). Se infieren de la lógica de `populateDefaultEquipmentSlots`, pero los literales exactos requerirían leer el `static{}` de `Mob`.
- La composición exacta del proveedor `VanillaEnchantmentProviders.MOB_SPAWN_EQUIPMENT` (qué encantamientos y pesos incluye) no se inspeccionó; se asume que filtra por `supportedItems` del encantamiento.
- Qué tan dañino es `LOOTING` para la economía de una granja de objetos (exploit) no se midió; solo se identificó el mecanismo (`DropChances`, `canPickUpLoot`).
- La interacción exacta de `Drowned` con el sol (¿arde si sale del agua en día?) no se rastreó hasta el `tick` de daño solar; se sabe que hereda `isSunSensitive()=true` pero es acuático.
- Los encantamientos nuevos `DENSITY`, `BREACH`, `WIND_BURST`, `LUNGE` no se verificaron contra `supportedItems` específicos de arma de mob; se listan como existentes en `Enchantments`.

---

## Recomendación de implementación para el datapack

1. Usar `setItemSlot(EquipmentSlot, ItemStack)` (o botín/loottable por oleada) para equipar mobs; respetar la matriz de sección 4 (arma solo si la IA la usa).
2. Reutilizar la lógica de probabilidades de `Mob.populateDefaultEquipmentSlots` / `populateDefaultEquipmentEnchantments` como referencia, multiplicando por `DifficultyInstance.getSpecialMultiplier()` para respetar la dificultad del mundo.
3. Elegir encantamientos desde un proveedor curado equivalente a `VanillaEnchantmentProviders.MOB_SPAWN_EQUIPMENT`, filtrando por `isSupportedItem` y evitando pares de `exclusiveSet` simultáneos.
4. Poner casco a Zombie/Skeleton/Stray en oleadas de día; no es necesario para Husk.
5. Fijar `DropChances` y `canPickUpLoot` conscientemente para evitar exploits de granja de objetos.
