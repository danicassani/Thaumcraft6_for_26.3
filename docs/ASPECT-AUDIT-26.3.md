# Aspectos y escaneo en Minecraft 26.3

## Referencia

La referencia de Thaumcraft es el JAR de Azanor `Thaumcraft-1.12.2-6.1.BETA26.jar`, identificado por su `mcmod.info` y SHA-256 `9425f8643581b27ff8845b087c8bc6fc10425a32942f1a3f0e265ce6b38f7b5f`. Se consultaron las clases del JAR y sus copias de referencia en el repositorio. [Publicación del autor en CurseForge](https://www.curseforge.com/minecraft/mc-mods/thaumcraft/files)

- [ConfigAspects](../src/main/java/thaumcraft/common/config/ConfigAspects.java) registra composiciones fijas, valores copiados de otros materiales y aspectos añadidos a recetas. También asigna aspectos a entidades y define cómo calcular pociones.
- [ThaumcraftCraftingManager](../src/main/java/thaumcraft/common/lib/crafting/ThaumcraftCraftingManager.java) calcula la composición de las recetas y aplica reglas adicionales para herramientas, armas, armadura, tintes y encantamientos. [AspectEventProxy](../src/main/java/thaumcraft/api/aspects/AspectEventProxy.java) distingue el registro fijo del aditivo.
- [Aspect](../src/main/java/thaumcraft/api/aspects/Aspect.java) define el nombre, por ejemplo `Praecantatio`, y la descripción traducible. El Thaumonomicon original muestra ambos.

La fuente original combina asignaciones y fórmulas. Las recetas y etiquetas reconstruidas en 26.3 usan los ingredientes que existen en esa versión. La auditoría compara las asignaciones portables y deja trazabilidad por ítem. Los resultados inferidos pueden variar al cambiar los ingredientes o la versión del juego. Los componentes variables, como los encantamientos, los fuegos artificiales y los datos de las cabezas, requieren comprobaciones por variante. La prueba de pociones sí incluye variantes con agua y curación.

## Cambios

- Los nombres canónicos se muestran en el libro, el resultado del escaneo y el equipo que usa nombres de aspectos, como cristales y viales. Los tooltips del libro conservan la descripción localizada.
- Los picos, hachas, palas y azadas clásicos tienen un mínimo de Instrumentum por material. Madera y oro reciben 4, piedra 8, hierro 12 y diamante 16. Las tijeras reciben 16. El cobre y la netherita usan mínimos de 8 y 20 como adaptación. La regla de espada aporta Aversio y la de armadura aporta Praemunio.
- El catálogo incorpora asignaciones explícitas y complementos de receta de BETA26, entre ellos las esponjas seca y mojada, las puertas, el horno y los raíles. Los cubos llenos parten de la composición del cubo vacío. Las pociones se calculan a partir de sus reactivos y registran por separado cada efecto y formato.
- Las familias de madera usan una composición común por tipo de objeto. Las 22 barcas y balsas, incluidas las versiones con cofre, tienen Motus 15 y Aqua 10. Los botones tienen Machina 5, también los de piedra y piedra negra pulida. Puertas, trampillas, puertas de valla y placas de presión incorporan los aspectos funcionales de sus equivalentes de BETA26. Se mantienen los aspectos propios de maderas mágicas como Auram en los tablones de árbol de plata.
- Los gatos reciben Bestia 10 y Perditio 10 del `Ozelot` de 1.12.2, que representaba también a los gatos domesticados. El gato y el ocelote tienen identidades de escaneo independientes en 26.3.
- [BlockCrucible](../src/main/java/thaumcraft/common/blocks/crafting/BlockCrucible.java) gestionaba el agua y los ingredientes en el mundo. Los aspectos contenidos se mostraban con gafas en el mundo. El port deja de abrir una pantalla de inventario y muestra iconos y cantidades al inspeccionar un crisol con esencia. La entrada directa por clic derecho en el original se ha retirado por petición del usuario. Hay que arrojar los ingredientes al crisol caliente. Se mantiene el cubo de agua y el vaciado con la mano vacía al agacharse.

## Inventario y pendientes

El [informe del registro de 26.3](ASPECT-AUDIT-26.3.json) contiene cada tipo de ítem de Minecraft con su composición efectiva y la procedencia. `tc6-explicit` identifica una asignación original fija. `tc6-derived-from-material` y `tc6-recipe-extras` identifican reglas originales cuyo resultado depende de la composición calculada en el port. `tc6-equipment-or-dye-rule` y `tc6-potion-rule` identifican fórmulas tomadas de BETA26. `item-family-rule` indica que se aplica una composición común por tipo de objeto. Las otras procedencias reflejan adaptaciones del port, etiquetas, equivalencias o recetas.

El servidor enumeró 1.657 tipos de Minecraft y 355 de Thaumcraft. Entre los de Minecraft, 1.553 tienen aspectos con su pila predeterminada.

La lista para la siguiente actualización está en tres campos del mismo informe.

- `entity_types_without_scan` contiene entidades sin composición o disparador. Incluye criaturas como el ajolote, la abeja y el gólem de cobre, así como vehículos, proyectiles y entidades técnicas.
- `blocks_without_scan_stack` contiene bloques cuyo estado predeterminado carece de una representación para el taumómetro. Incluye portales, fuego y macetas con plantas, además de piezas técnicas de multibloques. Se excluyen el aire y los casos que ya tienen tratamiento especial, como el agua y las algas.
- `items_studiable_without_aspects` contiene los ítems que sí se pueden estudiar pero aún no revelan una composición. Incluye huevos creativos, bloques técnicos y otros casos que requieren una regla propia.

La tabla de asignaciones puede regenerarse con `python3 tools/generate_vanilla_tc6_aspects.py /ruta/al/client.jar` usando el cliente de Minecraft 26.3. La prueba `-PbookProbe=aspect-coverage` genera `aspect-coverage.json` en el directorio de ejecución y valida el escaneo de cada pila predeterminada. Se verifica la progresión hasta el nitor por separado, con objetos arrojados por un jugador y recogidos por el crisol en la simulación del servidor.
