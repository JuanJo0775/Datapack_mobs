# Proyecto: IA aliada para Pillagers, Vindicators, Evokers, Witches y Ravagers

## Especificación de investigación, diseño e implementación para un agente de programación

**Estado:** Documento de partida sujeto a verificación local y técnica\
**Plataforma objetivo inicial:** Minecraft Java Edition 26.4.1 (mantener
compatibilidad cercana con 26.4 cuando sea viable)\
**Loader de entorno:** Fabric, dado que el entorno de mods existente
depende de Fabric\
**Entrega inicial:** Modificación de comportamiento de IA en el juego;
conservar nombres, modelos, texturas e identidad de las entidades\
**Regla central:** Este documento no reemplaza la investigación del
agente. Cada dato técnico debe comprobarse contra el código/artefactos
de la versión concreta y documentación actual.

------------------------------------------------------------------------

# 1. Propósito y visión

Cambiar el comportamiento de ciertas entidades vanilla para que
funcionen como fuerzas aliadas de protección, manteniendo sus nombres y
apariencia originales:

-   Pillager
-   Vindicator (Vindicador)
-   Evoker (Evocador)
-   Witch (Bruja)
-   Ravager (Ravager; también conocido coloquialmente como bestia de los
    illagers)

Estas entidades deben dejar de tratar al jugador y a los aldeanos como
enemigos por defecto. Deben priorizar monstruos que son naturalmente
hostiles al jugador, proteger el entorno de aldeanos y colaborar entre
sí de manera coherente.

La primera entrega es deliberadamente limitada: que la IA de estas
entidades invoque/aparezca en el mundo y **no ataque al jugador ni a los
aldeanos**, sin introducir aún un rediseño de las raids. El sistema de
combate aliado completo puede crecer por fases, pero la IA no debe ser
alterada de manera improvisada.

No renombrar las entidades a "soldados" ni aplicar cambios visuales que
las distingan de sus entidades vanilla.

## 1.1 Principios de diseño

1.  **Verificación antes de implementación.** El agente debe investigar
    cada comportamiento, API, clase, método, tag y versión antes de
    actuar.
2.  **No obediencia ciega a este MD.** Si el documento contiene un dato
    falso, incompleto o incompatible, el agente debe reportarlo,
    demostrarlo con fuentes y proponer una corrección.
3.  **Compatibilidad consciente.** Considerar los mods Fabric
    instalados, sus dependencias, sus cambios sobre entidades,
    estructuras, raids y combate.
4.  **Separación de fases.** No implementar el rediseño de raids como
    parte de la primera entrega.
5.  **Aislamiento de desarrollo.** Herramientas, dependencias, workspace
    y mundo de pruebas deben estar en ubicaciones controladas y locales
    al proyecto cuando sea posible.
6.  **No tocar el juego instalado.** Los archivos propios de Minecraft,
    sus bibliotecas y sus assets deben tratarse como solo lectura.
    Prohibido modificarlos, sobrescribirlos o eliminarlos.
7.  **Reversibilidad.** La instalación del mod debe consistir en copiar
    el JAR final a la carpeta `mods` correcta, y la desinstalación en
    retirar únicamente ese JAR.
8.  **Pruebas reproducibles.** Cada cambio de IA debe probarse en un
    mundo de pruebas separado, con backup y condiciones documentadas.
9.  **No introducir complejidad sin motivo.** SOLID, patrones, TDD y
    arquitectura modular se aplican cuando aportan claridad o
    mantenibilidad; no se fuerza una arquitectura excesiva para una
    función pequeña.
10. **Vanilla primero, extensibilidad después.** Priorizar los monstruos
    vanilla identificados por tags válidos en la versión objetivo;
    evaluar una estrategia extensible para monstruos añadidos por mods
    sin prometer compatibilidad universal.

------------------------------------------------------------------------

# 2. Alcance y fases

## Fase 0 --- Auditoría y factibilidad (obligatoria antes de codificar)

-   Identificar instalación de Minecraft y versión activa exacta.
-   Identificar el perfil Fabric utilizado y versión de Loader.
-   Enumerar mods presentes en la instancia activa, sus versiones y
    dependencias.
-   Determinar qué mods pueden alterar entidades, objetivos de IA,
    raids, pillagers, vindicators, evokers, witches, vexes o ravagers.
-   Revisar si hay mods de estructuras/outposts y registrar conflictos
    potenciales.
-   Revisar el formato vigente de datapacks, registries, tags y sistema
    de comandos.
-   Comparar opciones: datapack vanilla, datapack distribuido dentro de
    un JAR compatible con Fabric, y mod Fabric nativo.
-   Crear un workspace aislado y un mundo de prueba independiente.
-   No escribir dentro de la carpeta de instalación de Minecraft ni en
    los archivos de mods existentes durante esta fase.

**Salida de Fase 0:** informe de compatibilidad y decisión
arquitectónica motivada, no una elección por preferencia.

## Fase 1 --- Conducta mínima de no hostilidad (entrega prioritaria)

Criterio mínimo solicitado:

-   Pillagers, Vindicators, Evokers, Witches y Ravagers no deben iniciar
    ataques contra jugadores.
-   No deben iniciar ataques contra aldeanos.
-   Evokers no deben invocar Vexes que ataquen jugadores o aldeanos.
-   Ravagers no deben atacar jugadores, aldeanos ni Iron Golems.
-   No se rediseña la raid: se mantiene el sistema vanilla salvo lo
    imprescindible para que las unidades modificadas no ataquen a los
    protegidos.
-   Las entidades deben poder seguir apareciendo/invocándose mediante
    los mecanismos vanilla existentes, incluyendo contextos de raids si
    la modificación no los deshabilita.
-   No se cambian nombres, modelos ni texturas.

Esta fase no obliga a completar aún todos los roles tácticos. Sin
embargo, el agente debe confirmar que el comportamiento no-hostil se
mantiene en situaciones de provocación, daño accidental, daño de área,
adquisición de objetivo, llamadas de alerta entre unidades y spawn de
auxiliares.

## Fase 1B --- Comportamiento de combate aliado (diseño y desarrollo posterior a la mínima)

Roles deseados a evaluar e implementar con pruebas:

### Pillager

-   Mantener su ataque a distancia con ballesta.
-   Priorizar monstruos hostiles al jugador.
-   No atacar jugador, aldeanos, Iron Golems ni aliados Illager.
-   Verificar cómo seleccionar objetivos y conservar la lógica de
    recarga/tiro nativa.

### Vindicator

-   Mantener su rol de combate cuerpo a cuerpo con hacha.
-   Priorizar monstruos hostiles al jugador.
-   No atacar jugador, aldeanos, Iron Golems ni aliados.

### Evoker

-   Mantener ataques mágicos y capacidad de invocar Vexes.
-   Sus fangs deben causar daño a monstruos enemigos, no a
    aldeanos/jugadores/aliados.
-   Vexes invocados deben adquirir como objetivos únicamente monstruos
    hostiles al jugador.
-   Revisar las reglas de asociación Vex--Evoker y las reacciones de
    Vexes ante daño recibido para evitar que un ataque incidental
    convierta a los aliados en enemigos.
-   Probar que los Vexes no persigan aldeanos ni jugadores, incluidos
    casos de objetivo previo, daño indirecto y ataques accidentales.

### Witch

La Bruja debe actuar como unidad de soporte y ataque con lógica
contextual de pociones:

-   Curar o dar Regeneration a aliados dañados (Pillager, Vindicator,
    Evoker, Ravager y otros aliados que se definan).
-   Dar Regeneration/protección a aldeanos según política que se defina
    y según disponibilidad de efectos vanilla apropiados.
-   Mantener su capacidad de lanzar pociones ofensivas contra enemigos.
-   Seleccionar la poción según el tipo de entidad objetivo y el efecto
    real de la poción:
    -   No muertos (por ejemplo, Zombies y Skeletons):
        Healing/Regeneration puede dañarlos; Instant Damage/Harming
        puede curarlos. La Bruja debe evitar decisiones
        contraproducentes.
    -   Entidades no undead: escoger efectos dañinos adecuados, teniendo
        en cuenta inmunidades y utilidad real.
-   Conservar su capacidad de beber pociones de auto-curación/defensa.
-   No curar accidentalmente a los enemigos ni atacar a aliados con
    splash potions.
-   Verificar el comportamiento vanilla de Witch y sus excepciones, y no
    asumir que su lógica de raids equivale a la nueva IA aliada.

**Nota de diseño:** el agente debe elaborar una tabla de decisión de
pociones (tipo de target, condición, poción/efecto deseado, efecto real,
resultado esperado, casos excluidos) antes de implementar.

### Ravager

-   No atacar jugadores, aldeanos ni Iron Golems.
-   Tratarse como una unidad aliada con comportamiento coherente con
    Pillager/Vindicator.
-   No destruir cultivos, hojas, bloques o construcciones protegidas en
    el alcance inicial; revisar `mobGriefing` y comportamientos de
    destrucción nativos.
-   En la fase de combate, evaluar si es una unidad de carga/carro de
    guerra y cómo su roar/knockback puede perjudicar aliados.
-   No imponer que sea montado ni cambiar sus mecánicas de asiento si no
    es necesario.

## Fase 2 --- Rediseño de raids (fuera de la primera entrega)

Objetivo futuro: convertir raids de un evento que ataca aldeas en un
evento de defensa o aparición de enemigos que el jugador/aldeanos puedan
enfrentar.

Ideas todavía no decididas: - Un evento que invoque cantidades
superiores a lo normal de monstruos hostiles. - Que el jugador pueda
iniciar o invocar el evento. - Que se conserve el concepto de
waves/progresión sin la condición de ataque Illager contra aldeanos. -
Revisar el efecto asociado a iniciar raids (Raid Omen/Bad Omen según
nomenclatura de la versión) y decidir si se reinterpreta, se reemplaza o
se deja intacto.

No implementar estas ideas como requisitos cerrados. Investigar primero
arquitectura vanilla de raid, activación, waves, participantes, bossbar,
condiciones de victoria/derrota y compatibilidad.

------------------------------------------------------------------------

# 3. Política de hostilidad y provocación

El comportamiento debe aproximarse a la protección de Iron Golems, pero
**no copiar su política completa**.

## 3.1 Protegidos

-   Jugador: protegido por defecto.
-   Aldeanos: protegidos.
-   Iron Golems: aliados/protegidos.
-   Entidades del conjunto aliado: protegidas entre sí.
-   Otras entidades amistosas/no hostiles: no deben convertirse en
    objetivos sin una regla explícita.

## 3.2 Provocación por jugador

Política acordada:

-   Si el jugador golpea una de estas unidades, **solo la unidad
    golpeada** puede responder contra ese jugador.
-   No debe propagarse la provocación a un grupo, horda o unidades
    cercanas.
-   No debe activarse una lógica equivalente a "golpeaste un aldeano,
    por tanto toda la guardia te ataca".
-   No debe activarse alerta en cascada entre Evokers u otros aliados.
-   Se debe evaluar la respuesta apropiada por clase:
    -   Pillager y Vindicator: respuesta de combate razonable.
    -   Evoker y Witch: respuesta limitada, evitando que su poder de
        magia/pociones resulte desproporcionado.
    -   Ravager: respuesta limitada y segura.
-   La provocación no debe durar indefinidamente. Definir duración,
    pérdida de target y recuperación a estado aliado.
-   Debe probarse golpe directo, daño indirecto, proyectil, fuego,
    explosión y daño de área.

El diseño de agresión individual, el cooldown y el límite de retaliación
deben documentarse antes de codificar. No inventar el balance final sin
una propuesta validable.

## 3.3 Aldeanos golpeados

-   Golpear a un aldeano no debe convertir a Pillagers, Vindicators,
    Evokers, Witches o Ravagers en perseguidores del jugador.
-   Esta regla distingue explícitamente a las unidades modificadas de
    Iron Golems.

------------------------------------------------------------------------

# 4. Catálogo inicial de enemigos

Primer grupo de objetivos enemigos:

-   Zombies y variantes undead hostiles relevantes.
-   Skeletons y variantes undead hostiles relevantes.
-   Creepers.
-   Spiders y variantes hostiles relevantes.
-   Slimes hostiles.
-   En general, entidades que atacan al jugador por naturaleza, sin que
    el jugador tenga que provocarlas.

Excluir explícitamente: - Endermen: neutrales; atacan por provocación. -
Otros mobs neutrales, pasivos, domesticados o amistosos, salvo que se
documente una razón específica y se apruebe.

## 4.1 Selección de objetivos mediante tags

El agente debe investigar tags de entidades disponibles para Minecraft
26.4.1, incluyendo tags vanilla relacionados con `monster`/hostilidad, y
decidir si son suficientemente exactos.

No usar un tag general sin analizar falsos positivos: puede contener
entidades con conductas especiales, neutrales en ciertas circunstancias,
o entidades que no deberían atacarse.

Para mobs modded: - No prometer automáticamente cobertura para todas las
entidades modded. - Identificar un mecanismo de extensión basado en
tags/data packs si es válido. - Evaluar compatibilidad de datapack tags
y orden de carga. - No agregar targets desconocidos por heurística
insegura.

------------------------------------------------------------------------

# 5. Elección de implementación: evaluar, no asumir

## Opción A --- Datapack vanilla

Investigar si puede: - Ajustar targeting/AI goals de las entidades
existentes en la versión objetivo. - Evitar ataques y reacciones a
daño. - Cambiar objetivos de Vexes y Ravagers. - Manejar la selección
contextual de pociones de Witch. - Controlar retaliación individual y
evitar alertas colectivas.

No declarar factible por el mero hecho de que el datapack puede usar
funciones, tags, predicates y comandos. Demostrar qué cambios de IA
admite el formato vigente y cuáles no.

## Opción B --- Datapack empaquetado/distribuido como JAR en un entorno Fabric

Investigar el mecanismo exacto, restricciones, compatibilidad y ciclo de
carga. No asumir que cualquier JAR con estructura de datapack se
reconoce como mod ni que sirve para modificar AI goals nativos.

## Opción C --- Mod Fabric nativo

Investigar: - Template oficial y versiones para Minecraft 26.4.1. -
Fabric Loader, Fabric API y Loom recomendados en la fecha de
implementación. - APIs/eventos disponibles. - Acceso a AI goals/target
goals y límites de API pública. - Uso de Mixins solo si es necesario y
con targets verificados. - Riesgo de colisiones con otros mods que
también alteren goals. - Tests automatizados, GameTests o alternativas
verificadas en esta versión.

**Decisión:** seleccionar la opción más adecuada para el comportamiento
requerido y la compatibilidad con la instancia Fabric existente. Es
aceptable concluir que la fase 1 puede ser datapack y las fases
avanzadas requieren Fabric, o que conviene Fabric desde el inicio; la
conclusión debe estar demostrada.

------------------------------------------------------------------------

# 6. Auditoría local de mods y protección del entorno

## 6.1 Auditoría de mods

El agente deberá generar un inventario que incluya: - Nombre/id del
mod. - Versión. - Dependencias. - Loader. - Ubicación de archivo (solo
registrar; no alterar). - Indicios de cambios en
entidades/AI/raids/structures. - Riesgo de conflicto (bajo/medio/alto)
con explicación y fuente o evidencia. - Compatibilidad confirmada,
desconocida o potencialmente conflictiva.

Priorizar inspección de: - Mods de estructuras/outposts. - Mods que
cambien Pillagers/Illagers/Ravagers. - Mods de combate, IA, raids,
aldeanos, entidades o spawn. - Mods de datapacks/overrides.

No retirar, reemplazar, actualizar o reconfigurar mods del usuario sin
aprobación explícita.

## 6.2 Regla de solo lectura para Minecraft

Archivos del juego instalado, versiones, libraries, assets, launcher y
mods existentes: - Solo lectura. - No escribir. - No eliminar. - No
mover. - No sobrescribir. - No editar archivos jar originales. - No
extraer y reempaquetar encima de originales.

Si hace falta inspección, usar herramientas de lectura, copias
temporales fuera de la instalación o análisis de metadatos. Los archivos
temporales deben ser ubicados en el workspace y limpiados únicamente
dentro de ese workspace.

## 6.3 Workspace local

-   Crear proyecto aislado, por ejemplo bajo una carpeta de desarrollo
    que el usuario confirme.
-   Preferir Gradle Wrapper del proyecto en lugar de una instalación
    global.
-   Preferir JDK local/aislado compatible con la versión objetivo,
    verificar versión requerida por Mojang/Fabric.
-   Instalar validadores y herramientas de datapack localmente al
    proyecto cuando sea viable.
-   Evitar cambios a PATH, variables globales, registro, configuraciones
    globales de IDE o instalaciones de Node/JDK sin consentimiento.
-   Mantener un README con requisitos, versiones y comandos
    reproducibles.
-   Un mundo de prueba separado, nunca el mundo principal.
-   Backups de mundo antes de pruebas relevantes.

## 6.4 Entrega e instalación

-   Construir el JAR con el sistema de build del proyecto.
-   Validar su metadata, dependencias, compatibilidad, contenido y logs
    de arranque.
-   Entregar un archivo final identificado con versión.
-   Copiar únicamente el JAR propio a la carpeta `mods` de la instancia
    indicada por el usuario, solo tras autorización.
-   No modificar Minecraft ni otros mods.
-   Desinstalación: retirar únicamente el JAR del proyecto, restaurar
    configuración del proyecto si se creó y explicar qué queda fuera de
    la limpieza.
-   No afirmar que se ha limpiado o instalado algo hasta verificar el
    resultado.

------------------------------------------------------------------------

# 7. Plan de pruebas y criterios de aceptación

## 7.1 Pruebas de Fase 1 (mínimo)

1.  Pillager invocado/spawned: no inicia ataque contra jugador.
2.  Pillager: no inicia ataque contra aldeano.
3.  Vindicator: no inicia ataque contra jugador o aldeano.
4.  Evoker: no ataca jugador/aldeano ni genera fangs dañinos contra
    ellos.
5.  Witch: no lanza pociones ofensivas a jugador/aldeano.
6.  Ravager: no embiste, muerde ni ruge dañando jugador/aldeano/Iron
    Golem.
7.  Spawn dentro de contexto de raid: las entidades siguen apareciendo
    según el comportamiento que se haya acordado preservar.
8.  Vexes invocados por Evoker: no atacan jugador ni aldeano.
9.  Jugador golpea una unidad: solo esa unidad reacciona; otras no se
    suman.
10. Jugador golpea aldeano: las unidades modificadas no lo atacan.
11. Daño incidental entre aliados: no crea hostilidad en cascada.
12. Guardado/reinicio del mundo: comportamiento persiste sin datos
    corruptos.
13. Logs de cliente y servidor: sin excepciones ni errores relevantes.
14. Compatibilidad con los mods identificados en auditoría: cada
    conflicto se documenta.

## 7.2 Pruebas de Fase 1B (combate aliado)

-   Pillager/Vindicator adquieren y atacan objetivos válidos.
-   No seleccionan Endermen neutrales ni mobs pasivos.
-   Los targets modded son seleccionados únicamente si existe una regla
    de extensión explícita y probada.
-   Witch distingue correctamente undead de no-undead.
-   Witch evita curar enemigos mediante pociones dañinas.
-   Witch cura aliados con condiciones de salud/cooldown especificadas.
-   Evoker fangs dañan enemigos, no aliados.
-   Vexes heredan la política de target aliado.
-   Ravager no destruye bloques fuera de la política acordada.
-   No se produce target loop, spam de pociones, aggro colectivo ni lag
    desproporcionado.

## 7.3 Automatización y validación

Investigar herramientas útiles para la versión vigente, sin instalar
globalmente por defecto: - Validación de JSON y metadata. - Validación
de archivos `mcfunction` si se adopta datapack. - Compilación
reproducible y verificación de dependencias si se adopta Fabric. - Tests
unitarios para reglas de target/poción cuando sean separables. -
GameTests o pruebas de integración in-game si el entorno lo soporta. -
Análisis de logs y pruebas de arranque.

Las herramientas propuestas en este documento son pistas, no mandatos:
verificar estado, compatibilidad y mantenimiento actuales.

------------------------------------------------------------------------

# 8. Gestión de riesgos

  -----------------------------------------------------------------------
  Riesgo                              Mitigación
  ----------------------------------- -----------------------------------
  Mojang cambia AI goals/registries   Verificar artefactos de la versión
  entre releases                      y crear matriz de compatibilidad
                                      por release

  Mixin apunta a método incorrecto    Confirmar mappings, descriptor y
                                      bytecode/clase de la versión;
                                      prueba de arranque

  Otro mod modifica el mismo goal     Auditoría de mods, detección de
                                      colisión y prueba con la instancia
                                      real

  Vexes atacan protegidos por target  Controlar tanto su AI target como
  propio o del Evoker                 el vínculo con Evoker y sus
                                      reacciones a daño

  Witch cura undead con pociones de   Tabla de decisión basada en undead
  daño                                flag/target class y efecto real

  Retaliación se propaga a aliados    Política individual; eliminar o
                                      controlar alertas grupales y probar
                                      daño incidental

  Ravager daña estructuras/aliados    Evaluar mobGriefing, roar,
  con roar                            knockback y objetivos

  Datapack no alcanza para modificar  No forzar solución por comandos;
  goals                               migrar a Fabric nativo con
                                      evidencia

  Entorno local se daña               Workspace aislado, mundo separado,
                                      backup, regla de instalación de
                                      solo lectura

  Versión/API se queda desactualizada Revalidar versions y docs antes de
                                      cada actualización de Minecraft
  -----------------------------------------------------------------------

------------------------------------------------------------------------

# 9. Actualización a futuras versiones

El objetivo es mantenerse en las versiones recientes de Minecraft, no
fijar el proyecto para siempre a 26.4.1.

Por cada nueva versión: 1. Confirmar release estable de Minecraft Java.
2. Confirmar versión de Fabric Loader/API/Loom compatibles. 3. Examinar
cambios técnicos de Mojang y registries/data pack format. 4. Comparar
clases, métodos y AI goals de entidades modificadas. 5. Revisar cambios
de tags y comportamientos. 6. Repetir auditoría de compatibilidad con
mods. 7. Ejecutar pruebas de regresión en mundo aislado. 8. Actualizar
metadata/build y documentación. 9. No copiar la actualización al perfil
de juego principal hasta que pruebas estén aprobadas.

------------------------------------------------------------------------

# 10. Instrucciones al agente de programación

Antes de hacer cualquier cambio:

1.  Leer este documento completo.
2.  Verificar versión de Minecraft y Fabric instalada.
3.  Investigar fuentes primarias y código de la versión concreta.
4.  Inspeccionar el entorno y mods en modo lectura.
5.  Presentar un informe de hallazgos, contradicciones y factibilidad.
6.  Proponer una arquitectura y plan por etapas.
7.  Solicitar confirmación antes de:
    -   instalar herramientas fuera del workspace;
    -   modificar configuraciones globales;
    -   escribir o copiar dentro de la instancia de Minecraft;
    -   cambiar, actualizar o eliminar mods existentes;
    -   alterar mundos de usuario;
    -   implementar cambios que excedan el alcance aprobado.

Durante implementación: - No inventar clases, métodos, tags, APIs,
versiones ni paths. - No aceptar como evidencia suficiente una respuesta
de IA, snippet antiguo o wiki sin cotejo. - Registrar fuentes y
versiones usadas. - Seguir TDD cuando sea útil y viable: prueba que
falle, implementación, prueba que pase y refactor. - Mantener cambios
pequeños, legibles y reversibles. - Respetar SOLID y patrones adecuados,
evitando sobreingeniería. - En caso de duda sobre un comportamiento
peligroso, detenerse y consultar.

Al concluir: - Entregar resumen de cambios. - Indicar archivos
modificados/creados dentro del workspace. - Indicar comandos
reproducibles de build y tests. - Reportar pruebas que pasaron y que no
se pudieron ejecutar. - Entregar JAR con ruta exacta comprobada. -
Explicar instalación y desinstalación. - No declarar éxito sin evidencia
de build/test/arranque.

------------------------------------------------------------------------

# 11. Referencias técnicas iniciales

Estas fuentes se revisaron como orientación inicial. El agente debe
volver a consultarlas durante la implementación, comprobar que siguen
vigentes y complementarlas con fuentes oficiales/código de Minecraft de
la versión objetivo.

## Minecraft Java 26.4 y 26.4.1

-   Minecraft Java Edition 26.4 --- notas oficiales:
    https://www.minecraft.net/en-us/article/minecraft-java-edition-26-4
-   Minecraft Java Edition 26.4.1 --- notas oficiales:
    https://www.minecraft.net/pt-pt/article/minecraft-java-edition-26-4-1
-   Misode Generators (versiones, datos y formatos):
    https://misode.github.io/

## Fabric

-   Fabric Develop --- versions recomendadas, documentación y template
    generator: https://fabricmc.net/develop/
-   Fabric Template Mod Generator:
    https://fabricmc.net/develop/template/
-   Fabric API version 0.170.1+26.4.1 (verificar versión latest al
    momento de build):
    https://modrinth.com/mod/fabric-api/version/0.170.1%2B26.4.1
-   Fabric API changelog/releases:
    https://github.com/FabricMC/fabric-api/releases

## Datapack tooling

-   SpyglassMC Language Server: https://spyglassmc.com/
-   Misode Generators: https://misode.github.io/

## Comportamientos vanilla para orientar la investigación

-   Witch: https://minecraft.wiki/w/Witch
-   Healing: https://minecraft.wiki/w/Healing
-   Instant Damage: https://minecraft.wiki/w/Instant_Damage
-   Evoker: https://minecraft.wiki/w/Evoker
-   Vex: https://minecraft.wiki/w/Vex
-   Vindicator: https://minecraft.wiki/w/Vindicator
-   Pillager: https://minecraft.wiki/w/Pillager
-   Ravager: https://minecraft.wiki/w/Ravager

**Advertencia:** La wiki sirve como guía de comportamiento, no como
sustituto de la inspección del código y datos de la versión exacta. Las
páginas pueden describir versiones anteriores o contener secciones no
verificadas.
