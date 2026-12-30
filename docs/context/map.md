# Mapa del proyecto — Datapack_mobs

| Área | Rutas | Código / ADR / Requisitos |
| --- | --- | --- |
| Especificación | `docs/especificacion_ia_aliada_minecraft_26_4.md` | Requisitos fases 0–11, política de hostilidad, catálogo de enemigos, plan de pruebas. |
| Contexto | `docs/context/` | `soul.md`, `glossary.md`, `map.md` (este archivo). |
| Decisiones de arquitectura | `docs/adr/` | ADR 0001 (stack), ADR 0002 (repo/ramas/SonarQube, pendiente). |
| Código fuente (mod Fabric) | `src/main/java/…` | Por crear: AI goals, mixins, registro de entidades, fabric.mod.json. |
| Recursos del mod | `src/main/resources/…` | Por crear: `fabric.mod.json`, `mixins.datapack_mobs.json`. |
| Build | `build.gradle`, `gradle.properties` | Por crear: configuración de Fabric Loom. |
| Mundo de prueba | No en este repo | Mundo separado de Minecraft, con backup. |
| Repo remoto público | `https://github.com/JuanJo0775/Datapack_mobs.git` | Rama `dev` (default) y `main`; protección de ramas pendiente en GitHub. |
