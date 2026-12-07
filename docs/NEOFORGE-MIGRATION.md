# Thaumcraft en NeoForge 26.3

Este port usa Minecraft 26.3, NeoForge 26.3.0.119 y Java 25. Para compilar y verificar el JAR, ejecuta `./gradlew build`. El JAR queda en `build/libs`. Las ejecuciones de desarrollo usan `run/neoforge/client` y `run/neoforge/server`.

## Migrar una partida de Forge 26.3

Cierra Minecraft o detén el servidor antes de copiar la partida. Desde el repositorio, indica la ruta de origen y un directorio de destino nuevo cuyo directorio padre exista.

```sh
./gradlew migrateForgeWorld --args='"/ruta/partida-forge" "/ruta/partida-neoforge"'
```

La tarea conserva el mundo de origen y prepara la copia en el destino. Transfiere los datos persistentes de Thaumcraft en jugadores y entidades, incluidos investigación, warp y accesorios, y copia la configuración de servidor de Thaumcraft a `syncedconfig`. Si encuentra valores distintos para la misma clave de Thaumcraft, cancela la conversión y muestra la ubicación del conflicto.

Abre la copia con NeoForge. Los demás mods del mundo necesitan sus propias versiones compatibles con NeoForge y sus instrucciones de migración.
