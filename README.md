# Datapack Mobs — mod Fabric para Minecraft 26.4.1

Mod que altera el comportamiento de IA de entidades illager (Pillager,
Vindicator, Evoker, Witch y Ravager) para que actúen como fuerzas aliadas
de protección hasta la Fase 1B, sin modificar nombres, modelos ni texturas
de las entidades vanilla.

## Requisitos

- Java JDK 25 (Temurin u otro distribuidor)
- Gradle Wrapper (se incluye en este repositorio)
- Fabric Loader 0.20.1
- Fabric API 0.170.1+26.4.1 (o 0.170.0+26.4.1 instalada en tu instancia)
- Minecraft 26.4.1

## Instalación y build

```bash
# Clonar el repositorio
git clone https://github.com/JuanJo0775/Datapack_mobs.git
cd Datapack_mobs

# Entrar al worktree de desarrollo (o trabajar directamente en la rama)
git worktree add ../Datapack_mobs_fabric scaffold-wt
cd ../Datapack_mobs_fabric

# Compilar el mod
./gradlew build   # Linux / macOS
gradlew.bat build # Windows
```

El JAR resultante se genera en `build/libs/`. Copialo a la carpeta `mods` de tu
instancia de Fabric para probarlo. Es reversible: retíralo de `mods` para
desactivarlo.

## Versiones

| Componente | Versión |
|------------|---------|
| Minecraft | 26.4.1 |
| Java (JDK) | 25 |
| Gradle Wrapper | 9.9.0 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.170.1+26.4.1 |
| Fabric Loom | 1.20.2 |

## Reglas del proyecto

- Minecraft y los mods existentes: solo lectura. No se tocan.
- Nuestro JAR solo se copia a `mods` tras tu autorización.
- Sin cambios a nombres, modelos ni texturas de entidades vanilla.
- Mundo de prueba separado con backup.

## Licencia

MIT
