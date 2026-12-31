# Compatibilidad con otros mods

Documento vivo. Cada mod nuevo de Aventura Arcana se agrega aquí sin rehacer el análisis anterior.
Se actualiza al cerrar cada etapa.

## Leyenda de estados

| Estado | Significado |
| --- | --- |
| Verificado | Probado en el juego con Arcane Controller, sin problemas. |
| Probable | Sin pruebas, pero con evidencia técnica sólida de que no interfiere. |
| Hipótesis | Suposición razonada que aún no tiene evidencia. |
| Pendiente de prueba | Puede interferir; requiere prueba en el juego. |
| Incompatible confirmado | Conflicto reproducido y documentado. |

La columna «Estado» mide la compatibilidad con Arcane Controller. **Verificado** vale solo para lo que se probó en el
juego con los 54 mods cargados (etapa 8, 2026-12-22; el alcance está en la fila); lo demás de ese mod sigue sin probar.
La columna «Ident.» va aparte: dice con qué seguridad se conocen el mod y su versión. «Verificado (log)» significa que
`latest.log` muestra el mod cargado en Forge 47.4.28 con Minecraft 1.20.1.

## Categorías de riesgo

Entrada · Interfaz · Inventario · Cámara · Eventos del jugador · Renderizado · Biblioteca/API · Contenido · Otro

Nivel de riesgo para Arcane Controller: **Alto** (lee entradas o reacciona a ellas de forma propia; probable
choque) · **Medio** (pantallas o mecánicas que exigen cursor, rueda o teclas concretas) · **Bajo** (interfaz o
HUD secundarios) · **Ninguno** (sin relación conocida con entradas, interfaz ni cámara).

## Fuentes de esta versión (subetapa 1b, 2026-12-15)

- `docs/inputs/mods.txt`: 54 nombres de archivo de `.minecraft\versions\AV\mods`, entregados por el usuario el
  2026-12-15 (la primera lista, de 48, estaba incompleta por un error al adjuntarla). No se abrió ningún `.jar`.
- **`latest.log`** de la instancia «AV», pegado por el usuario en el chat; resumen en
  `docs/inputs/latest-log-resumen.md`. Muestra los mismos **54** archivos que `mods.txt`. Todos cargaron, y se
  jugaron dos mundos sin crash.
- `docs/inputs/install-info.md`: TLauncher, 3 GB de RAM.
- Conocimiento previo de los mods (**C**), no comprobado contra los JAR.
- Búsquedas web del 2026-12-15 (**W**): páginas de CurseForge/Modrinth de
  [Ars 'n Spells](https://www.curseforge.com/minecraft/mc-mods/ars-n-spells),
  [Runic Skills](https://www.curseforge.com/minecraft/mc-mods/runic-skills),
  [Villagers Reborn](https://www.curseforge.com/minecraft/mc-mods/villagers-reborn),
  [Relics](https://www.curseforge.com/minecraft/mc-mods/relics-mod),
  [The Aether](https://modrinth.com/mod/aether/version/1.20.1-1.4.0-neoforge),
  [MezzConfig](https://modrinth.com/project/BqdrjTih),
  [MezzConfig GUI Reforged](https://www.modpackindex.com/mod/212023/mezzconfig-gui-reforged),
  [JEI 15.20.0.130 para Forge 1.20.1](https://www.curseforge.com/minecraft/mc-mods/jei/files/7920915) y
  [Artifacts 9.5.0](https://www.curseforge.com/minecraft/mc-mods/artifacts/files/5297660).

Códigos de la columna «Evidencia»: **N** = nombre de archivo · **L** = `latest.log` · **C** = conocimiento
previo · **W** = búsqueda web · **B** = bytecode del JAR del usuario (`javap`, solo lectura, con su permiso;
etapas 5 y 6, copias en `C:\Users\PC\Desktop\mods`).

## Mods analizados

Los modid marcados con `?` se deducen del nombre o del conocimiento previo; los demás aparecen en el registro
(comprobaciones de versión, espacios de nombres de recursos o archivos de Mixin).

| # | Archivo | Mod | modid | Versión | Ident. | Categoría | Riesgo | Estado | Motivo | Evidencia | Fecha |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | `aether-1.20.1-1.5.2-neoforge.jar` | The Aether | `aether` | 1.20.1-1.5.2-neoforge | Verificado (log) | Contenido · Interfaz · Inventario | Medio | Pendiente de prueba | Pese a la etiqueta «neoforge», carga en Forge 47.4.28. Incluye Cumulus 1.0.1 (cambia el menú principal) y Nitrogen 1.0.12. Pantalla de accesorios ligada al inventario. | N, L, W | 2026-12-15 |
| 2 | `Apotheosis-1.20.1-7.4.8.jar` | Apotheosis | `apotheosis` | 7.4.8 | Verificado (log) | Contenido · Interfaz · Inventario | Medio | Pendiente de prueba | Pantallas propias (reforja, rescate, tallado de gemas, encantamientos ampliados) y tooltips largos. | N, L, C | 2026-12-15 |
| 3 | `ApothicAttributes-1.20.1-1.3.7.jar` | Apothic Attributes | `attributeslib` | 1.3.7 | Verificado (log) | Biblioteca/API · Interfaz · Inventario | Medio | Pendiente de prueba | Panel de atributos con botón dentro de la pantalla de inventario. Dependencia de Apotheosis. | N, L, C | 2026-12-15 |
| 4 | `architectury-9.2.14-forge.jar` | Architectury API | `architectury` | 9.2.14 | Verificado (log) | Biblioteca/API · Entrada | Bajo | Probable | Capa multicargador. Expone eventos de entrada del cliente sobre los de Forge; no lee el mando. La requiere Artifacts 9.x (W). | N, L, W | 2026-12-15 |
| 5 | `ars_n_spells-3.4.6.jar` | Ars 'n Spells | `ars_n_spells` | 3.4.6 | Verificado (log) | Contenido · Interfaz | Bajo | Probable | Puente entre Ars Nouveau e Iron's Spells: maná compartido (modo `iss_primary`), Spell Loom y glifos importados. Tiene pantalla de configuración. | N, L, W | 2026-12-15 |
| 6 | `ars_nouveau-1.20.1-4.12.7-all.jar` | Ars Nouveau | `ars_nouveau` | 4.12.7 | Verificado (log) | Entrada · Interfaz · Cámara | Alto | Verificado | Teclas propias y menú radial de selección de hechizos manejado con el ratón; libro de hechizos con interfaz de glifos. El JAR `-all` empaqueta dependencias (probablemente las copias de GeckoLib y Curios que avisa JarJar). **Etapa 8 (E-AV):** Rueda (cruceta →), glifos con el puntero, lanzar con L2. | N, L, C | 2026-12-22 |
| 7 | `artifacts-forge-9.5.20.jar` | Artifacts | `artifacts` | 9.5.20 | Verificado (log) | Eventos del jugador · Entrada | Medio | Pendiente de prueba | Objetos que dependen de teclas de movimiento (doble salto, por ejemplo). Requiere Curios, Architectury y Cloth Config (W). ExpandAbility 9.0.4 va dentro de otro JAR (L), probablemente de este. | N, L, W | 2026-12-15 |
| 8 | `BloodMagic-1.18-1.20.1-3.3.8-50.jar` | Blood Magic | `bloodmagic` | 3.3.8-50 (según el nombre) | Verificado (log) | Contenido · Interfaz · Entrada | Medio | Pendiente de prueba | **Registra teclas propias** (L). Sigilos con cambio de modo; guía en Patchouli; pantallas propias. | N, L, C | 2026-12-15 |
| 9 | `blue_skies-1.20.1-1.3.31.jar` | Blue Skies | `blue_skies` | 1.3.31 | Verificado (log) | Contenido | Ninguno | Probable | Dimensiones y criaturas. Requiere Structure Gel API. | N, L, C | 2026-12-15 |
| 10 | `Botania-1.20.1-456-FORGE.jar` | Botania | `botania` | 1.20.1-456 | Verificado (log) | Contenido · Interfaz · Cámara | Medio | Pendiente de prueba | Lexicon en Patchouli; el «crafting halo» elige ranura según la mirada; HUD de maná. | N, L, C | 2026-12-15 |
| 11 | `cfm-forge-1.20.1-7.0.0-pre36.jar` | MrCrayfish's Furniture Mod | `cfm` | 7.0.0-pre36 (prelanzamiento) | Verificado (log) | Contenido · Interfaz | Bajo | Pendiente de prueba | Muebles con pantallas propias. Requiere Framework. | N, L, C | 2026-12-15 |
| 12 | `cloth-config-11.1.136-forge.jar` | Cloth Config API | `cloth_config`? | 11.1.136 | Verificado (log) | Biblioteca/API · Interfaz | Bajo | Pendiente de prueba | Pantallas de configuración pensadas para ratón. La requiere Artifacts (W). | N, L, W | 2026-12-15 |
| 13 | `curios-forge-5.14.1+1.20.1.jar` | Curios API | `curios` | 5.14.1 | Verificado (log) | Inventario · Interfaz · Entrada | Alto | Verificado | Pantalla de ranuras extra (menú nuevo: `enableLegacyMenu = false`, 23 ranuras) con botón en el inventario y tecla propia. **Etapa 8 (E-AV):** Abre con un botón del mando y con G. | N, L, C | 2026-12-22 |
| 14 | `DungeonsArise-1.20.x-2.1.58-release.jar` | When Dungeons Arise | `dungeons_arise`? | 2.1.58 | Verificado (log) | Contenido | Ninguno | Probable | Solo estructuras. | N, L, C | 2026-12-15 |
| 15 | `embeddium-0.3.31+mc1.20.1.jar` | Embeddium | `embeddium`? | 0.3.31 | Verificado (log) | Renderizado · Interfaz | Bajo | Pendiente de prueba | Reemplaza el renderizado y la pantalla de opciones de vídeo. El HUD de Arcane Controller debe usar la API de superposiciones de Forge. | N, L, C | 2026-12-15 |
| 16 | `ferritecore-6.0.1-forge.jar` | FerriteCore | `ferritecore`? | 6.0.1 | Verificado (log) | Otro (memoria) | Ninguno | Probable | Optimización de memoria. | N, L, C | 2026-12-15 |
| 17 | `framework-forge-1.20.1-0.8.0.jar` | Framework (MrCrayfish) | `framework`? | 0.8.0 | Verificado (log) | Biblioteca/API | Bajo | Probable | Requerido por cfm y Refurbished Furniture. También lo usa Controllable (C), que ya no está instalado. | N, L, C | 2026-12-15 |
| 18 | `geckolib-forge-1.20.1-4.8.6.jar` | GeckoLib | `geckolib` | 4.8.6 | Verificado (log) | Biblioteca/API · Renderizado | Ninguno | Probable | Animación de modelos. Otro JAR trae su propia copia; Forge usa este archivo (L). | N, L, C | 2026-12-15 |
| 19 | `gravestone-forge-1.20.1-1.0.35.jar` | Gravestone Mod | `gravestone` | 1.20.1-1.0.35 | Verificado (log) | Contenido · Interfaz | Bajo | Probable | Tumba al morir; pantalla simple para ver los objetos. | N, L, C | 2026-12-15 |
| 20 | `ImmediatelyFast-1.2.4+1.20.1.jar` | ImmediatelyFast | `immediatelyfast`? | 1.2.4 | Verificado (log) | Renderizado | Bajo | Pendiente de prueba | Funciona en Forge (L). Optimiza el dibujo del HUD y de las pantallas; con esta GPU desactiva «fast buffer upload». | N, L, C | 2026-12-15 |
| 21 | `irons_lib-1.20.1-2.4.0.jar` | Iron's Lib | `irons_lib`? | 2.4.0 | Verificado (log, carga) · Hipótesis (contenido) | Biblioteca/API | Bajo | Hipótesis | Biblioteca del autor de Iron's Spells; se desconoce si incluye código de entrada o interfaz. | N, L, C | 2026-12-15 |
| 22 | `irons_spellbooks-1.20.1-3.16.4.jar` | Iron's Spells 'n Spellbooks | `irons_spellbooks` | 3.16.4 | Verificado (log) | Entrada · Interfaz · Cámara · Eventos del jugador | Alto | Verificado | Rueda de hechizos con tecla mantenida y selección moviendo el ratón; teclas de lanzamiento rápido; hechizos de canalización con «usar» mantenido. Requiere Curios, GeckoLib, playerAnimator e Iron's Lib. Etapa 6 (javap, TD-010): la rueda (`SpellWheelOverlay`) suelta el ratón y elige por el ángulo de `MouseHandler#xpos/ypos` respecto al centro; con el mando, panel táctil mantenido (`key.irons_spellbooks.spell_wheel`) + stick derecho (`FreeCursor`). Probable; T-6-09 en la etapa 8. **Etapa 8 (E-AV):** Rueda, lanzar y cambiar hechizo. | N, L, C, B | 2026-12-22 |
| 23 | `Jade-1.20.1-Forge-11.13.3.jar` | Jade | `jade`? | 11.13.3 | Verificado (log) | Interfaz (HUD) · Entrada | Bajo | Pendiente de prueba | Tooltip del bloque mirado, con teclas propias; posible solapamiento con indicaciones en pantalla. | N, L, C | 2026-12-15 |
| 24 | `jei-1.20.1-forge-15.75.0.244.jar` | Just Enough Items | `jei` | 15.75.0.244 | Verificado (log) · origen: CurseForge, según el usuario | Interfaz · Inventario · Entrada | Alto | Verificado | Es código de JEI (`mezz.jei.*`) y funciona con MezzConfig. El usuario lo descargó de CurseForge. Lista de objetos y buscador de texto sobre las pantallas de inventario; muchas teclas propias. Etapa 6 (javap): sus clics pasan por los eventos de pantalla de Forge, que el mando emite (`onPress`); sus teclas propias y algunas funciones leen la tecla física o `hasShiftDown`, que el mando no emite. El buscador no recibe nada del mando (Verificado con el del creativo, M-08). C-02/C-04 en la etapa 8. **Etapa 8 (E-AV):** Lista, recetas y buscador; el mando no escribe. | N, L, W, B | 2026-12-22 |
| 25 | `mezz_config_gui-1.20.1-forge-mc1.20.1-0.7.2.jar` | MezzConfig GUI | `mezz_config_gui`? | 0.7.2 | Verificado (log, carga) · Pendiente (origen) | Biblioteca/API · Interfaz | Bajo | Pendiente de prueba | Pantalla de configuración de JEI. | N, L, W | 2026-12-15 |
| 26 | `mezz_config-1.20.1-forge-0.7.3.jar` | MezzConfig | `mezz_config` | 0.7.3 | Verificado (log, carga) · Pendiente (origen) | Biblioteca/API | Ninguno | Probable | Biblioteca de configuración que usa este JEI (L: atlas `mezz_config`). | N, L, W | 2026-12-15 |
| 27 | `modernfix-forge-5.28.9-mc1.20.1.jar` | ModernFix | `modernfix` | 5.28.9 | Verificado (log) | Otro (rendimiento) | Ninguno | Probable | Optimizaciones de arranque y memoria (115 opciones, ninguna cambiada). | N, L, C | 2026-12-15 |
| 28 | `modonomicon-1.20.1-forge-1.79.3.jar` | Modonomicon | `modonomicon` | 1.79.3 | Verificado (log) | Biblioteca/API · Interfaz | Medio | Pendiente de prueba | Libros con un mapa de entradas que se arrastra y se acerca con el ratón. Lo usa Occultism. | N, L, C | 2026-12-15 |
| 29 | `MouseTweaks-forge-mc1.20.1-2.25.1.jar` | Mouse Tweaks | `mousetweaks`? | 2.25.1 | Verificado (log) | Inventario · Entrada | Alto | Verificado | Intercepta clics, arrastres y rueda en el inventario; puede alterar lo que haga Arcane Controller si simula el ratón allí. Etapa 6 (javap): escucha `ScreenEvent.MouseButtonPressed/Released/Dragged.Pre` y `MouseScrolled.Post`, la misma ruta que los clics, el arrastre y la rueda del mando (Probable); sus funciones con Mayúsculas leen la tecla física y no están disponibles desde el mando. C-02 en la etapa 8. **Etapa 8 (E-AV):** Tomar, partir, repartir y mover pilas; L1/R1 mueven de uno en uno. | N, L, C, B | 2026-12-22 |
| 30 | `mowziesmobs-1.8.2.jar` | Mowzie's Mobs | `mowziesmobs` | 1.8.2 | Verificado (log) | Contenido · Cámara · Eventos del jugador | Medio | Pendiente de prueba | Sacudidas de cámara y efectos que inmovilizan al jugador. Requiere GeckoLib. Dos modelos con error en el registro, sin relación con la entrada. | N, L, C | 2026-12-15 |
| 31 | `occultism-1.20.1-1.158.0.jar` | Occultism | `occultism` | 1.158.0 | Verificado (log) | Entrada · Interfaz · Inventario | Medio | Verificado | Teclas propias, almacén con buscador de texto y guía en Modonomicon. Requiere Modonomicon y SmartBrainLib (C). **Etapa 8 (E-AV):** Solo la mochila con un botón; el almacén y sus textos, sin probar. | N, L, C | 2026-12-22 |
| 32 | `OctoLib-FORGE-0.5.0.2-1.20.1.jar` | OctoLib | `octolib` | 0.5.0.2 | Verificado (log) | Biblioteca/API | Bajo | Probable | Biblioteca de Octo Studios; la requiere Relics (W). | N, L, W | 2026-12-15 |
| 33 | `Patchouli-1.20.1-85-FORGE.jar` | Patchouli | `patchouli`? | 1.20.1-85 | Verificado (log) | Biblioteca/API · Interfaz | Medio | Pendiente de prueba | Libros-guía con enlaces y botones para el ratón. Lo usan Botania y Blood Magic (C). | N, L, C | 2026-12-15 |
| 34 | `Placebo-1.20.1-8.6.3.jar` | Placebo | `placebo`? | 8.6.3 | Verificado (log) | Biblioteca/API | Ninguno | Probable | Biblioteca de Apotheosis. | N, L, C | 2026-12-15 |
| 35 | `player-animation-lib-forge-1.0.2-rc1+1.20.jar` | playerAnimator | `playeranimator`? | 1.0.2-rc1 | Verificado (log) | Biblioteca/API · Renderizado | Bajo | Probable | Anima el modelo del jugador; lo requiere Iron's Spells. | N, L, C | 2026-12-15 |
| 36 | `refurbished_furniture-forge-1.20.1-1.0.20.jar` | MrCrayfish's Furniture Mod: Refurbished | `refurbished_furniture` | 1.0.20 | Verificado (log) | Contenido · Interfaz | Bajo | Pendiente de prueba | Muebles con pantallas propias (ordenador, televisor). Requiere Framework. | N, L, C | 2026-12-15 |
| 37 | `relics-1.20.1-0.8.0.13.jar` | Relics | `relics`? | 0.8.0.13 | Verificado (log) | Entrada · Interfaz · Inventario | Alto | Pendiente de prueba | Habilidades activas con teclas propias y selección por rueda o tecla mantenida (C); pantalla de investigación y mejora. Requiere Curios y OctoLib (W). | N, L, W | 2026-12-15 |
| 38 | `runicskills-2.4.5.jar` | Runic Skills | `runicskills` | 2.4.5 | Verificado (log) | Interfaz · Inventario · Eventos del jugador | Medio | Verificado | Progresión RPG por habilidades (W), del mismo autor que Ars 'n Spells. **Cambia cómo se representan las cantidades de objetos** (hasta 1 048 576, con ganchos en NBT y paquetes; L). Su configuración usa YACL, que sí está instalado (L). **Etapa 8 (E-AV):** Solo abrir la pantalla con un botón; pilas mayores de 64, sin probar. | N, L, W | 2026-12-22 |
| 39 | `SmartBrainLib-forge-1.20.1-1.15.jar` | SmartBrainLib | `smartbrainlib`? | 1.15 | Verificado (log) | Biblioteca/API | Ninguno | Probable | Biblioteca de IA de criaturas. | N, L, C | 2026-12-15 |
| 40 | `sophisticatedbackpacks-1.20.1-3.26.27.2293.jar` | Sophisticated Backpacks | `sophisticatedbackpacks` | 3.26.27.2293 | Verificado (log) | Inventario · Entrada · Interfaz | Alto | Verificado | Tecla para abrir la mochila, pantallas grandes con desplazamiento, pestañas de mejoras, botones de ordenar y transferir. Requiere Sophisticated Core. Etapa 6 (javap): clics por los eventos de pantalla; transferir todo y otros botones leen `hasShiftDown`/`hasControlDown` físicos (no disponibles desde el mando). Tecla de la mochila: Share. C-02/C-04 en la etapa 8. **Etapa 8 (E-AV):** Abrir con Share y mover, partir y repartir pilas; filtros, sin probar. | N, L, C, B | 2026-12-22 |
| 41 | `sophisticatedcore-1.20.1-1.5.47.2523.jar` | Sophisticated Core | `sophisticatedcore`? | 1.5.47.2523 | Verificado (log) | Biblioteca/API · Inventario | Alto | Verificado | Base de las pantallas de almacenamiento, con manejo propio de clics en ranuras. **Etapa 8 (E-AV):** Con Sophisticated Backpacks. | N, L, C | 2026-12-22 |
| 42 | `structure_gel-1.20.1-2.16.2.jar` | Structure Gel API | `structure_gel` | 2.16.2 (BETA según su comprobación de versión) | Verificado (log) | Biblioteca/API | Ninguno | Probable | Biblioteca de estructuras; la requiere Blue Skies. | N, L, C | 2026-12-15 |
| 43 | `tl_skin_cape_forge_1.20_1.20.1-1.32.jar` | TLSkinCape (de TLauncher) | No identificado | 1.32 | Verificado (log) | Otro (aspectos y capas) · Renderizado | Bajo | Probable | Lo añade TLauncher. Inyecta un conector de Mixins propio (`org.tlauncher.MixinConnector`). No toca entradas (C). | N, L, C | 2026-12-15 |
| 44 | `travelersbackpack-forge-1.20.1-9.1.59.jar` | Traveler's Backpack | `travelersbackpack` | 9.1.59 | Verificado (log) | Inventario · Entrada · Interfaz | Alto | Pendiente de prueba | Tecla para abrir la mochila; cambio de herramienta o modo con rueda y agacharse (C); pantalla con tanques. | N, L, C | 2026-12-15 |
| 45 | `twilightforest-1.20.1-4.3.2508-universal.jar` | The Twilight Forest | `twilightforest` | 4.3.2508 | Verificado (log) | Contenido · Interfaz | Bajo | Probable | Dimensión y jefes; mesa de descrafteo con pantalla propia. | N, L, C | 2026-12-15 |
| 46 | `villagersreborn-1.0.9b.jar` | Villagers Reborn | `villagersreborn`? | 1.0.9b | Verificado (log, carga) | Contenido · Interfaz | Medio | Pendiente de prueba | Aldeanos con aspecto humano, relaciones y familia (W); probablemente con pantallas de diálogo. | N, L, W | 2026-12-15 |
| 47 | `xaerominimap-forge-1.20.1-26.6.0.jar` | Xaero's Minimap | `xaerominimap` | 26.6.0 | Verificado (log) | Interfaz (HUD) · Entrada | Medio | Pendiente de prueba | Muchas teclas propias y HUD en una esquina. Usa XaeroLib 1.7.3, incluida dentro de otro JAR (L). | N, L, C | 2026-12-15 |
| 48 | `xaeroworldmap-forge-1.20.1-1.47.0.jar` | Xaero's World Map | `xaeroworldmap` | 1.47.0 | Verificado (log) | Interfaz · Entrada | Medio | Verificado | Mapa a pantalla completa que se arrastra con el ratón y se acerca con la rueda; tecla propia. **Etapa 8 (E-AV):** Abrir con PS, mover el puntero y zoom; puntos de ruta, sin probar. | N, L, C | 2026-12-22 |
| 49 | `Bountiful-6.0.4+1.20.1-forge.jar` | Bountiful | `bountiful` | 6.0.4 | Verificado (log) | Contenido · Interfaz | Bajo | Pendiente de prueba | Tablón de recompensas en las aldeas, con pantalla propia. Usa Kambrik y Kotlin for Forge (C). | L, C | 2026-12-15 |
| 50 | `Kambrik-6.1.1+1.20.1-forge.jar` | Kambrik | `kambrik`? | 6.1.1 | Verificado (log) | Biblioteca/API | Ninguno | Probable | Biblioteca en Kotlin (paquete `io.ejekta.kambrik`), del autor de Bountiful. | L, C | 2026-12-15 |
| 51 | `kotlinforforge-4.3.0-all.jar` | Kotlin for Forge | `kotlinforforge`? | 4.3.0 | Verificado (log) | Biblioteca/API | Ninguno | Probable | Proveedor de lenguaje Kotlin (incluye `kfflang`, `kffmod` y `kfflib` 4.3.0). | L | 2026-12-15 |
| 52 | `L_Enders_Cataclysm-3.31.jar` | L_Ender's Cataclysm | `cataclysm` | 3.31 | Verificado (log) | Contenido · Cámara · Eventos del jugador | Medio | Pendiente de prueba | Jefes con ataques que sacuden la cámara (C) y armas especiales. Requiere Lionfish API. | L, C | 2026-12-15 |
| 53 | `lionfishapi-3.0.jar` | Lionfish API | `lionfishapi`? | 3.0 | Verificado (log) | Biblioteca/API · Renderizado | Ninguno | Probable | Biblioteca de L_Ender's Cataclysm. | L, C | 2026-12-15 |
| 54 | `yet_another_config_lib_v3-3.6.6+1.20.1-forge.jar` | YetAnotherConfigLib (YACL) | `yet_another_config_lib_v3`? | 3.6.6 | Verificado (log) | Biblioteca/API · Interfaz | Bajo | Pendiente de prueba | Pantallas de configuración pensadas para ratón; la usa Runic Skills (W). | L, W | 2026-12-15 |

Resumen: 54 archivos. Riesgo alto: 9 · medio: 15 · bajo: 18 · ninguno: 12.
Estado: 10 Verificado, 23 Pendiente de prueba, 20 Probable, 1 Hipótesis, 0 Incompatible confirmado.

C-12: los 54 mods cargan a la vez que Arcane Controller y varias sesiones de juego acabaron sin errores suyos en el
registro. No cambia el estado de cada mod: dice que no hubo fallos visibles, no que se probaran sus funciones.

## Lista de mods: resuelto

La primera `mods.txt` tenía 48 archivos; el registro mostraba 54. El usuario aclaró que fue un error al
adjuntar la lista y entregó la carpeta completa: son los 54 de la tabla (filas 49 a 54: Bountiful, Kambrik,
Kotlin for Forge, L_Ender's Cataclysm, Lionfish API y YACL). `mods.txt` y el registro coinciden (**Verificado**).

## Dependencias, bibliotecas y API

| Biblioteca o API | La usan (en esta lista) | Fuente |
| --- | --- | --- |
| Curios API | Aether, Ars Nouveau, Artifacts, Relics, Iron's Spells; probablemente Botania, Blood Magic y Occultism | C, W |
| GeckoLib | Iron's Spells, Ars Nouveau, Mowzie's Mobs; quizá otros | C |
| playerAnimator, Iron's Lib | Iron's Spells | C |
| Architectury API, Cloth Config API | Artifacts | W |
| Framework | MrCrayfish's Furniture Mod, Refurbished Furniture | C |
| Placebo, Apothic Attributes | Apotheosis | C |
| Structure Gel API | Blue Skies | C, L |
| Patchouli | Botania, Blood Magic | C |
| Modonomicon, SmartBrainLib | Occultism | C |
| OctoLib | Relics | W |
| Sophisticated Core | Sophisticated Backpacks | C, L |
| MezzConfig (+ GUI) | Este JEI | L |
| YACL | Runic Skills (pantalla de configuración) | W, L |
| Kambrik, Kotlin for Forge | Bountiful | C, L |
| Lionfish API | L_Ender's Cataclysm | C |

**Dependencias incluidas dentro de otros JAR (jar-in-jar), confirmadas por el registro:** XaeroLib 1.7.3,
Cumulus 1.0.1 y Nitrogen 1.0.12 (del Aether), ExpandAbility 9.0.4, `kffmod`/`kfflang`/`kfflib` 4.3.0 (de
Kotlin for Forge), MixinExtras, `forge-Reflect`, TwelveMonkeys ImageIO, commonmark, snakeyaml, `mclib-20` y una
biblioteca JSON. Qué JAR incluye cada una no figura en el registro, salvo cuando el nombre lo deja claro.
Además, algún JAR trae sus propias copias de GeckoLib y Curios; Forge usa los archivos sueltos (**Verificado
(log)**).

Ninguna dependencia obligatoria falta: los 54 mods cargaron y se jugó sin crash (**Verificado (log)**).

Mods de rendimiento: Embeddium, ImmediatelyFast, ModernFix y FerriteCore conviven sin errores en el registro.
Embeddium e ImmediatelyFast cambian cómo se dibujan el HUD y las pantallas, así que las superposiciones de
Arcane Controller deben probarse con ellos.

## Duplicados y archivos dudosos

**Duplicados exactos: ninguno** (los 54 archivos cargan con modid distinto).

Coincidencias funcionales (no son duplicados, pero conviene vigilarlas):

| Archivos | Observación | Estado |
| --- | --- | --- |
| `cfm-…-7.0.0-pre36` y `refurbished_furniture-…-1.0.20` | Dos mods de muebles de MrCrayfish con Framework 0.8.0. Conviven en el registro. | Verificado (log) que cargan juntos |
| `sophisticatedbackpacks` y `travelersbackpack` | Dos mods de mochilas. Probablemente ambos usan **B** por defecto (C): un conflicto de teclas que ya existe con el teclado, ajeno a Arcane Controller. | Hipótesis |
| `mezz_config-…-0.7.3` y `mezz_config_gui-…-0.7.2` | Biblioteca y su interfaz con versiones distintas; funcionan juntas en el registro. | Verificado (log) que cargan |

Archivos dudosos, revisados con el registro:

1. **`aether-1.20.1-1.5.2-neoforge.jar`. Resuelto:** carga en Forge 47.4.28, con sus dimensiones, su integración
   con JEI y Jade, y su comprobación de versión «UP_TO_DATE». La etiqueta «neoforge» es la nomenclatura del
   Aether para 1.20.1. Para Arcane Controller no cambia nada: no usaremos APIs de NeoForge.
2. **`tl_skin_cape_forge_1.20_1.20.1-1.32.jar`.** Lo instala TLauncher. El registro confirma la versión 1.32 y
   que TLauncher **inyecta un conector de Mixins** (`org.tlauncher.MixinConnector`). No toca entradas
   (**Probable**), pero es un factor más que descartar ante un crash. La instancia de pruebas de Arcane Controller
   debería lanzarse también con TLauncher para reproducir el entorno real. Decidir si se mantiene le corresponde
   al usuario.
3. **`jei-1.20.1-forge-15.75.0.244.jar` y los dos `mezz_config`. Resuelto:** el registro muestra código real de
   JEI (`mezz.jei.*`, versión 15.75.0.244) que funciona con MezzConfig. Según el usuario (2026-12-15), lo descargó
   de CurseForge. Mi búsqueda web solo encontró hasta la 15.20.0.130; no fue exhaustiva y no contradice al
   usuario. Si alguna vez falla, conviene revisar en CurseForge qué versión de JEI pide MezzConfig.
4. **`BloodMagic-1.18-1.20.1-3.3.8-50.jar`. Resuelto en lo esencial:** carga en 1.20.1 y registra teclas propias.
   La versión exacta solo consta en el nombre.
5. **`ImmediatelyFast-1.2.4+1.20.1.jar`. Resuelto:** «Initializing ImmediatelyFast 1.2.4+1.20.1» en Forge.
6. **Sin versión de Minecraft en el nombre** (`ars_n_spells`, `artifacts`, `mowziesmobs`, `runicskills`,
   `villagersreborn`, `L_Enders_Cataclysm`, `lionfishapi`). **Resuelto:** todos cargan en Forge 1.20.1.
7. **Prelanzamientos o candidatas** (`cfm-…-pre36`, `player-animation-lib-…-rc1`): cargan sin errores en el
   registro.

## Mods que intervienen en entrada, interfaz, inventario, cámara o eventos del jugador

Agrupados por el tipo de choque previsible con Arcane Controller. Cada grupo tiene su prueba de compatibilidad
en `TEST_PLAN.md` (columna «Prueba», definida en la subetapa 1d).

| Tipo de choque | Mods | Riesgo | Qué habrá que probar | Prueba |
| --- | --- | --- | --- | --- |
| Menús radiales o de selección que se manejan **moviendo el ratón** | Iron's Spells (rueda de hechizos), Ars Nouveau (selección de hechizos), Relics (selección de habilidades) | Alto | Que el stick pueda elegir opciones con el menú abierto y que la cámara no gire a la vez. | C-01 |
| **Interceptan clics y rueda** en pantallas de inventario | Mouse Tweaks, JEI, Sophisticated Core/Backpacks | Alto | Tomar, soltar, repartir y mover objetos con el mando sin que Mouse Tweaks duplique o anule acciones; que JEI no robe el foco. | C-02 |
| **Cantidades de objetos no estándar** | Runic Skills (cantidades de hasta 1 048 576), Sophisticated Backpacks (mejoras de pila) | Medio | Que repartir y mover pilas con el mando respete esas cantidades. | C-03 |
| **Campos de texto** que capturan el teclado | JEI (buscador), Occultism (almacén), Sophisticated Backpacks (filtros), Xaero (nombres de puntos de ruta) | Alto | Que el mando no escriba ni bloquee teclas cuando un campo tiene el foco, y que haya forma de salir de él. | C-04 |
| **Teclas propias** (`KeyMapping`) | Curios, Iron's Spells, Ars Nouveau, Relics, Occultism, Blood Magic (L), Sophisticated Backpacks, Traveler's Backpack, Jade, JEI, Xaero (ambos), Runic Skills (sin confirmar) | Alto | Que puedan asignarse a botones del mando y respeten los conflictos de teclas existentes; que sus atajos de teclado sigan funcionando con el mando en uso (TD-005). | C-05, M-12 |
| **Rueda del ratón combinada con agacharse u otra tecla** | Traveler's Backpack, Blood Magic (C), Iron's Spells (C, sin confirmar) | Medio | Que exista una forma de emitir «rueda» desde el mando. | C-06 |
| Pantallas que **no son de inventario** y piden cursor | Patchouli, Modonomicon, Xaero's World Map, Cloth Config, YACL, MezzConfig GUI, Embeddium (opciones de vídeo), The Aether (Cumulus, menú principal), Apothic Attributes, Twilight Forest, cfm, Refurbished Furniture, Gravestone, Villagers Reborn, Bountiful | Medio | Navegación con cursor virtual o equivalente; arrastre y zoom en los mapas. | C-07 |
| **Cámara** | Botania (crafting halo según la mirada), Mowzie's Mobs y L_Ender's Cataclysm (sacudidas, inmovilización) | Medio | Que la cámara del mando no pelee con los efectos ni rompa mecánicas basadas en la mirada. | C-08 |
| **Movimiento y eventos del jugador** | Artifacts (doble salto y otras mecánicas ligadas a teclas de movimiento), Mowzie's Mobs, Iron's Spells (canalizar manteniendo «usar») | Medio | Que salto, sprint, agacharse y «usar» sostenido se comporten como con el teclado. | C-09 |
| **HUD y renderizado** | Jade, Xaero's Minimap, Embeddium, ImmediatelyFast, Botania (HUD de maná), Iron's Spells / Ars 'n Spells (barra de maná) | Bajo | Que las indicaciones en pantalla de Arcane Controller no se solapen y se dibujen bien con los optimizadores. | C-10 |

Observación para el diseño (1d): casi todos estos mods leen el estado de las teclas de Minecraft
(`KeyMapping`) o los eventos de ratón de Forge. Arcane Controller actuará a través de esas mismas vías (TD-004).
En las fuentes de Forge 47.4.28 está **Verificado** que los eventos de ratón (`InputEvent.MouseButton`,
`ScreenEvent.MouseButtonPressed`, `InputEvent.MouseScrollingEvent`) se lanzan desde `MouseHandler` y que
`KeyMapping#isDown()` respeta los contextos de conflicto de Forge. Que cada mod funcione así sigue siendo
**Hipótesis** hasta las pruebas C-01 a C-12.

Etapa 4 (2026-12-15, TD-008): la cámara del mando usa `Entity#turn`, la misma vía que el ratón, y saltar, correr y
agacharse pulsan `keyJump`, `keySprint` y `keyShift` como el teclado. Es lo que esperan los grupos C-08 (cámara) y
C-09 (movimiento). Solo se ha probado en E-DEV, sin otros mods: para esos mods sigue siendo **Hipótesis** hasta las
pruebas en E-AV (etapa 8).

Etapa 8 (2026-12-22, TD-012): Ars Nouveau, Occultism, Runic Skills, Jade y Blood Magic solo miran sus teclas al llegar
`InputEvent.Key`. `compat.KeyEventBridge` se lo envía; **Verificado** en el juego con los tres primeros, **Probable** en
Jade y Blood Magic. Con esto deja de aplicarse el «Incompatible confirmado» de Ars Nouveau del párrafo siguiente.
Sin probar: C-03, C-06, C-08, C-09 y C-10; Relics (C-01); y en parte C-04, C-05 y C-07.

Opción «Pantalla táctil» de Minecraft (TD-010): con ella, los inventarios solo mueven objetos arrastrándolos. Debe
estar apagada para usar el mando.

Etapa 5 (2026-12-16, TD-009): lectura de teclas comprobada en el bytecode de los JAR de la instancia `versions\AV`
(solo lectura). Iron's Spells (lanzar, modificador de la barra), Sophisticated Backpacks (abrir) y Xaero's World Map
(abrir el mapa) leen sus `KeyMapping` con `consumeClick`/`isDown`: deberían recibir el mando (**Probable**, prueba
T-5-13 en E-AV). Ars Nouveau (hechizo siguiente/anterior y su HUD de selección) compara el código de la tecla física
en `InputEvent.Key`: **Incompatible confirmado** por la vía genérica; necesitará un módulo de `compat` (vía 4,
etapa 8). Sophisticated Backpacks y Traveler's Backpack comparten la tecla B: el usuario quitará Traveler's de su
instancia; ningún mod depende de él.

## Condiciones del equipo que afectan al diseño (según `latest.log`)

- **Rendimiento justo:** 83 s hasta el menú, avisos «Can't keep up» de hasta 65 ticks, distancia de visión 5,
  3 GB de RAM y GPU integrada Intel Iris Plus. Arcane Controller debe ser ligero: nada pesado por tick y sin
  bloquear el hilo principal (ya es regla del proyecto).
- **Ventana pequeña:** 925 × 530 al arrancar. Las indicaciones en pantalla y el cursor virtual deben funcionar a
  baja resolución y con distintas escalas de interfaz.
- **Java 17.0.15 de Microsoft** y **Forge 47.4.28** confirmados en la instancia.

## Vías de compatibilidad previstas

Recogidas en **TD-004** (`TECHNICAL_DECISIONS.md`, aprobada en la 1d). Los métodos citados están verificados
en las fuentes de Forge 47.4.28 y los mapeos de Mojang; que cada mod funcione así es **Hipótesis** hasta probarlo.

1. **Compatibilidad genérica, sin código específico (cubre la mayoría).** Arcane Controller actúa sobre las
   teclas registradas en Minecraft (`KeyMapping`). Así, cualquier tecla de otro mod (Blood Magic, Curios,
   mochilas, Iron's Spells, Xaero…) puede asignarse a un botón del mando desde la configuración, sin conocer ese
   mod. Lo mismo vale para la rueda del ratón, emulada desde el mando.
2. **Inventario por la ruta normal del ratón, con salto entre ranuras** (cambiado en la 1d). El puntero salta de
   ranura en ranura y el clic pasa por `MouseHandler`, con los eventos de Forge que usan JEI, Curios y las
   mochilas. Usar solo `AbstractContainerScreen#slotClicked` (idea de la 1b) se saltaría esas pantallas y
   eventos; queda como **reserva** si Mouse Tweaks interfiere (prueba C-02).
3. **Cursor virtual para pantallas especiales** (libros, mapas, menús radiales, configuración): el stick mueve
   el puntero del ratón y los botones hacen clic. Así funcionan sin integración específica.
4. **Módulos opcionales en `compat/`**, solo si una prueba demuestra que lo genérico no basta. Se activan solo
   si el mod está cargado y nunca son dependencias obligatorias. Por ejemplo: un ajuste para la rueda de
   hechizos de Iron's Spells o navegación por la lista de JEI. Si un módulo necesita la API de otro mod, añadirla
   como dependencia de compilación requiere la aprobación del usuario.

Aplicado a los mods consultados por el usuario:

- **Blood Magic:** sus teclas se asignarían como cualquier otra (vía 1); sus guías en Patchouli usarían el
  cursor virtual (vía 3). No se prevé un módulo específico.
- **Mouse Tweaks:** verá los clics del mando como clics normales. Un clic simple debería comportarse como en
  vanilla (**Hipótesis**, prueba C-02); si no, se usa la reserva de la vía 2. Si se quisieran sus funciones (repartir objetos
  arrastrando, mover pilas con la rueda) desde el mando, habría que reimplementarlas en Arcane Controller, sin
  depender de Mouse Tweaks ni cambiar su configuración.

## Otros mods de mando

| Mod | Presente | Antecedentes | Medida en Arcane Controller |
| --- | --- | --- | --- |
| Controllable | No (`mods.txt` y `latest.log`) | Provocaba crashes en esta instalación, según el usuario. Sin registro del crash, la causa no puede atribuirse. Su dependencia Framework sigue instalada, pero la usan otros dos mods. | **Implementado en la etapa 3** (`compat.ControllerModDetector`): con `ModList` (modid `controllable`, Probable) no se lee el mando y se avisa en el registro; `compat.forceEnable` lo anula. Mecanismo **Verificado** con un modid simulado (T-3-11); el aviso en el HUD queda para más adelante. |
| Controlify | No (`mods.txt` y `latest.log`) | Provocaba crashes en esta instalación, según el usuario. Sin registro, causa desconocida. | **Implementado en la etapa 3**, igual que Controllable (modid `controlify`, Probable). Se pueden añadir más modid en `compat.extraControllerModIds`. |

El registro no muestra ningún otro mod de mando; Xaero informa «No Vivecraft» (**Verificado (log)**).

Programas externos (etapa 3, 2026-12-15): `joy.cpl` puede leer el DS4 a la vez que el juego sin congelarlo (T-3-07,
**Verificado**). DS4Windows y Steam no están instalados; con ellos, el riesgo de TD-002 sigue siendo **Probable**.

## Información que falta

1. Opcional: un registro de un crash con Controllable o Controlify, si se conserva o puede reproducirse en una
   instancia aparte. Ayudaría a evitar el mismo fallo; no es imprescindible.
2. Una instancia de pruebas separada con los 54 mods (copia de «AV» o Prism Launcher) para las pruebas C-01 a
   C-12 (entorno E-AV de `TEST_PLAN.md`). No hace falta hasta la etapa 5.

Ya no faltan: versión de Forge (47.4.28), versión de Java (17.0.15 de Microsoft), `latest.log`, el origen de JEI ni la lista completa de mods.

## Cómo agregar un mod nuevo

1. Añadir el nombre del archivo a `docs/inputs/mods.txt` (o entregar una lista nueva con fecha).
2. Identificar modid y versión (preferiblemente desde `latest.log`; si no, desde el nombre del archivo,
   indicándolo).
3. Clasificar su categoría y su estado según las leyendas.
   Si tiene teclas propias, mirar si las lee en cada tick o solo en `InputEvent.Key`: en el segundo caso, su prefijo
   debe añadirse a `core.binding.KeyEventPolicy` (TD-012).
4. Si es Pendiente de prueba, añadir un caso en `TEST_PLAN.md`.
5. Registrar el resultado en `TEST_RESULTS.md` y actualizar esta tabla.
