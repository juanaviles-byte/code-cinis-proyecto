# Changelog

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/).
Se actualiza al cerrar cada etapa.

## [Sin publicar]

### 0.3.2. L2 y R2 ya no quedan pegados

- Si el clic del ratón se soltaba con una pantalla abierta, Minecraft lo daba por apretado y el mando no soltaba usar (L2) o
  atacar (R2). Ahora se mira el botón real con GLFW. El JAR es el 0.3.1 con solo ese método cambiado.

### 0.3.0. Code Cinis de fábrica, gatillo con aviso y freno de la cámara (TD-014)

#### Añadido
- Puente: `boton` (qué botón del perfil activo tiene una tecla) y `apunta` (L2 a medio recorrido). `animo` y `siente`
  quedan reservados: se reciben y no hacen nada. `contrato-puente.txt` actualizado.
- Gatillo con aviso: L2 entre 0,12 y 0,45 durante 150 ms. El disparo sigue en 0,5.
- Freno de la cámara con una criatura en la mira y el stick a menos del 60 %; de 0 a 50 % (de fábrica 25 %).
- Sección `assist` por perfil y en la pantalla de sensibilidad.
- Medida del coste por fotograma en el cliente de desarrollo (`-Darcanecontroller.measure=true`).

#### Cambiado
- Fábrica: cruceta ↓ ← → y panel táctil a Code Cinis (`activate_book`, `bookmark_wheel`, `beast_wheel`, `open_book`).
- `RetiredBindings` revisa el mod de cada reemplazo y suma Ars Nouveau; respaldo `.antes-de-0.3.0`.
- `KeyEventPolicy`: solo Jade.
- `COMPATIBILITY.md` rehecho con los 37 mods de CodeCinisPrueba; el de la 0.2.0 pasa a `docs/reports/`.
- README: botones, ayudas e instalación sin Iron's Spells, Ars Nouveau ni la instancia AV.

#### Quitado
- Cursor libre (`FreeCursor`, `RadialPointer`): ningún mod que queda suelta el ratón sin abrir pantalla.

### 0.2.0. Puente con Code Cinis

Pedido por el usuario el 2026-12-25. Cambio mínimo (TD-013). Falta la prueba con el mando real.

#### Añadido
- Una pantalla de otro mod puede pedir los botones como papeles (aceptar, volver, abrir…). Las demás siguen igual.
- Si Code Cinis está instalado e Iron's Spells no, los botones que apuntaban a Iron's Spells pasan a Code Cinis. Antes se
  copia la configuración en `arcanecontroller-client.toml.antes-de-codecinis`.

### Etapa 9. Entrega (0.1.0)

Cerrada y aprobada por el usuario el 2026-12-22 (etiqueta `stage-9`). Sin cambios de código.

#### Añadido
- `README.md`: emparejar el mando, instalar, actualizar, quitar y tabla de controles de fábrica.

#### Verificado
- Contenido del JAR (T-9-01) y regresión en la instancia con 54 mods (T-9-03, salvo M-10).

### Etapa 8. Compatibilidad y estabilidad

Cerrada y aprobada por el usuario el 2026-12-22 (etiqueta `stage-8`).

#### Añadido
- `KeyEventPolicy` y `KeyEventBridge`: las teclas de Ars Nouveau, Occultism, Runic Skills, Jade y Blood Magic responden
  al mando (TD-012).
- Cruceta → abre la rueda de hechizos de Ars Nouveau.
- Aviso en el registro si la opción «Pantalla táctil» de Minecraft está activada.

#### Corregido (durante las pruebas)
- Con «Pantalla táctil», usar a la vez el mando y el ratón podía dejar todos los clics bloqueados hasta reiniciar.

#### Verificado
- En la instancia con 54 mods: Iron's Spells, Ars Nouveau, Mouse Tweaks, JEI, Sophisticated Backpacks, mapa de Xaero,
  Curios, Occultism y Runic Skills, con el alcance de `COMPATIBILITY.md`.

### Etapa 7. Configuración

Cerrada y aprobada por el usuario el 2026-12-22 (etiqueta `stage-7`).

#### Añadido
- Pantalla de configuración (botón «Config» de la lista de mods), manejable con el mando: asignación de botones con
  buscador, sensibilidad, zonas muertas, inversión de ejes y restablecer (TD-011).
- Tres perfiles en `arcanecontroller-client.toml` (`profiles.active`, `[profile2.*]`, `[profile3.*]`).
- Acciones `profile.next` y `config.open`, comunes a los tres perfiles.
- `core.config`: `Profile`, `ProfileSet`, `TuningSetting` y `SettingsValidator`.
- Textos en español e inglés.

#### Corregido (durante las pruebas)
- «Siguiente perfil» solo quedaba asignado en un perfil y no se podía volver con el mando.
- Al guardar ya no se relee el archivo, que el vigilante de Forge puede estar recargando en otro hilo.

#### Verificado
- T-7-01 a T-7-09, M-15, R-01 a R-05 y entrada mixta breve (R-07), por Bluetooth (`TEST_RESULTS.md`).

### Etapa 6. Inventario e interfaz

Cerrada y aprobada por el usuario el 2026-12-22 (etiqueta `stage-6`).

#### Añadido
- Capa de pantalla (TD-010):
  - el stick izquierdo mueve el puntero real (`glfwSetCursorPos`) y el derecho desplaza;
  - Cruz y Cuadrado = clic izquierdo y derecho (`MouseHandler#onPress`, `PressLedger` en modo PULSE);
  - Triángulo = mover pila (`slotClicked` con `QUICK_MOVE`; cuarto AT, aprobado por el usuario);
  - la cruceta salta entre ranuras, pestañas del creativo y botones, también los de las listas de opciones;
  - L1/R1 = una muesca de la rueda; Círculo y Options cierran.
- `core.navigation`: `GridNavigator` (U-12), `PointerArbiter` (U-18), `RadialPointer` (U-25) y `ScrollRepeater`
  (U-26).
- `input.PointerBackend`, implementado en `GlfwControllerBackend`.
- `client.screen`: `ScreenPointer`, `ScreenActions`, `ScreenGeometry` y `FreeCursor` (cursor libre para menús radiales
  sin pantalla).
- Acciones de pantalla en `bindings.screen`: `mouse.left`, `mouse.right`, `quick_move`, `scroll.up`, `scroll.down` y
  `navigate.*`. Sección `[screen]` del `.toml`: `pointerSpeed` y `scrollRate`.
- `InputSafety` también reinicia al cambiar de pantalla.

#### Cambiado
- Esquema del juego (decisión del usuario): el clic del panel táctil, mantenido, abre la rueda de hechizos de Iron's
  Spells (se elige con el stick derecho); el mapa de Xaero pasa a PS.

#### Corregido (durante las pruebas)
- La cruceta no llegaba a las pestañas del inventario creativo ni a las opciones dentro de listas («Gráficos…»).

#### Verificado
- `glfwSetCursorPos` actualiza `MouseHandler#xpos/ypos` en Windows (Pendiente de prueba en TD-004).
- T-6-01 a T-6-08, M-07, M-08 (buscador del creativo), M-13, M-14, M-16, R-01 a R-05 y R-07, por Bluetooth
  (`TEST_RESULTS.md`).
- Pendiente de prueba en la etapa 8 (E-AV): T-6-09 y T-6-10 (rueda de Iron's Spells), C-02 y C-04 (Mouse Tweaks,
  JEI, mochilas) y T-5-13.

### Etapa 5. Acciones del juego

Cerrada y aprobada por el usuario el 2026-12-16 (etiqueta `stage-5`).

#### Añadido
- `core.model.DigitalInput`: los 15 botones, L2 y R2 como botones (`TriggerProcessor`, histéresis 0,5/0,4) y el clic
  del panel táctil del DS4 (botón en bruto 13).
- `core.binding`: `Layer`, `GameAction`, `BindingParser` (U-11), `BindingSet`, `DefaultBindings`,
  `ActionAggregator` y `ScrollStep`. `PressLedger` con los modos HOLD, TOGGLE y PULSE; PULSE cubre los botones del
  ratón (U-16 completa).
- `client.action`: `ActionRouter` (teclas, rueda, pausa y cerrar pantalla), `MouseEmulator` (R1/L1 por
  `MouseHandler#onScroll`) y `KeyMappingDriver` ampliado (busca la tecla por nombre, también las de los mods).
- `InputSafety` con capas (juego / pantalla).
- Asignaciones en `arcanecontroller-client.toml`: `bindings.game` y `bindings.screen` (`BOTÓN=acción`),
  recargables con el juego abierto.
- Esquema por defecto acordado con el usuario:
  - R2 = atacar, L2 = usar, R1/L1 = ranura siguiente/anterior.
  - Círculo = soltar, Cuadrado = cambiar de mano, Triángulo = inventario, Options = pausa.
  - Cruceta ↑ = perspectiva.
  - Cruceta ↓ = lanzar hechizo (Iron's Spells); cruceta ← mantenida + R1/L1 = cambiar de hechizo (Iron's Spells).
  - Share = mochila (Sophisticated Backpacks); panel táctil = mapa (Xaero's World Map).
  - Con una pantalla abierta: Círculo y Options cierran, como Esc.
- TD-009; T-5-09 a T-5-13 en `TEST_PLAN.md`.

#### Corregido
- Un DS4 apagado por Bluetooth seguía presente en GLFW con su último estado: el jugador seguía andando o atacando.
  Ahora, si el mando no cambia nada en 1 s, cuenta como en reposo (M-11).

#### Verificado
- T-5-01 a T-5-08, T-5-10 a T-5-12, M-02 a M-05, M-09 a M-11 y R-01 a R-04, por Bluetooth (`TEST_RESULTS.md`).
- En el bytecode: cómo consume Minecraft atacar, usar y la rueda. En los JAR de la instancia del usuario: cómo
  leen sus teclas Iron's Spells, Sophisticated Backpacks, Xaero y Ars Nouveau.

#### Pendiente
- T-5-13 (teclas de los mods) en la instancia del usuario. Ars Nouveau (hechizo siguiente/anterior) necesita un
  módulo de `compat`, porque solo escucha el teclado físico.

### Etapa 4. Movimiento y cámara

Cerrada y aprobada por el usuario el 2026-12-16 (etiqueta `stage-4`).

#### Añadido
- `core.processing`: `Deadzone`, `ResponseCurve`, `StickProcessor`, `StickVector`, `TriggerProcessor` (aún sin uso
  en el juego), `CameraMath` y `MovementMerger`, con las pruebas U-06 a U-10 y U-19.
- `core.binding.PressLedger` y el rearme de `ButtonEdgeTracker`, adelantados de la etapa 5 y reducidos a saltar,
  correr y agacharse (U-16 sin el ratón, U-17; TD-008). `ControllerService#rearm()`.
- `core.config.MotionSettings` (ajustes de sticks y cámara).
- `client`: `MovementHandler` (`MovementInputUpdateEvent`, prioridad del teclado, frenado al agacharse con Swift
  Sneak), `CameraController` (`Entity#turn` por fotograma, en grados por segundo), `KeyMappingDriver` (Cruz =
  saltar, L3 = correr, R3 = agacharse, con modo alternar) e `InputSafety` (el mando solo actúa con datos reales,
  foco, sin pantalla y con jugador; al cambiar suelta lo suyo y rearma).
- Configuración en `arcanecontroller-client.toml`, recargable con el juego abierto: `movement.deadzone`,
  `camera.deadzone`, `camera.horizontalSpeed`, `camera.verticalSpeed`, `camera.responseExponent`,
  `camera.invertX`, `camera.invertY` y `sticks.outerDeadzone`.
- TD-008; T-4-10 y T-4-11 en `TEST_PLAN.md`.

#### Cambiado
- Al recuperar el foco o al conectarse el mando, un botón ya apretado no actúa hasta soltarlo y volver a pulsarlo.

#### Verificado
- Moverse, girar, saltar, correr, agacharse, volar y nadar con el DS4 por Bluetooth, junto con el teclado y el
  ratón (T-4-01 a T-4-08, T-4-11, M-01, M-06, R-01 a R-03).

### Etapa 3. Detección del mando

Cerrada y aprobada por el usuario el 2026-12-15 (etiqueta `stage-3`). Decisión del usuario: solo Bluetooth (USB descartado).

#### Añadido
- `core`: `GuidParser`, `ControllerSelector`, `ConnectionTracker`, `StallDetector`, `SignalCheck`,
  `ControllerModPolicy`, `ButtonEdgeTracker`, `LogThrottle` y el modelo (`GamepadSnapshot`, `ControllerInfo`,
  `DeviceIds`, `Ds4Model`, `RawJoystickState`), con las pruebas U-01 a U-05, U-15, U-22 y U-24.
- `input`: `ControllerBackend`, `GlfwControllerBackend` (única clase con `org.lwjgl.glfw`) y `ControllerService`
  (sondeo cada 1 s sin mando, lectura por fotograma, fallo en cerrado), con la prueba U-23.
- `compat.ControllerModDetector`: con Controllable, Controlify u otro modid configurado no se lee el mando.
- `client`: configuración mínima `arcanecontroller-client.toml` (volcado, fallo simulado, forzar, modid extra),
  `Diagnostics` (registro con límite de frecuencia y volcado de ejes y botones) y los manejadores de
  `RenderTickEvent`/`ClientTickEvent` con guardia de hilo.
- TD-007 (detección, diagnóstico y configuración mínima); U-22 a U-24 y T-3-11 en `TEST_PLAN.md`.

#### Corregido (tras las pruebas)
- Un DS4 emparejado por Bluetooth y apagado ya no se anuncia como conectado ni se usa: GLFW lo enumera con todo a
  cero (`DIEDFL_ALLDEVICES`).
- El volcado ya no se llena con la oscilación de los sticks en reposo (umbral de 0,05).

#### Verificado
- El DS4 v2 por Bluetooth se lee con GLFW de Minecraft: GUID `030000004c050000cc09…`, gamepad «PS4 Controller»,
  15 botones y 6 ejes (T-3-01 a T-3-11).

### Etapa 2. Estructura del proyecto

Cerrada y aprobada por el usuario el 2026-12-15 (etiqueta `stage-2`).

#### Añadido
- Proyecto Gradle a partir del MDK oficial de Forge 1.20.1-47.4.28: wrapper (Gradle 8.8 fijado por SHA-256),
  ForgeGradle 6.0.54, mapeos Parchment 2023.09.03-1.20.1 con Librarian 1.2.0, solo la ejecución `client` (TD-006).
- `mods.toml` con el modid `arcanecontroller` y `displayTest="IGNORE_ALL_VERSION"`.
- `META-INF/accesstransformer.cfg` con los tres AT aprobados, declarado en `build.gradle`.
- Paquetes de TD-004 (`com.arcanecontroller`): `ArcaneController` (`@Mod`), `client.ClientBootstrap`,
  `core.model.GamepadButton` y `GamepadAxis`, y un `package-info` por paquete.
- JUnit 5.14.5 y las pruebas U-20 (modelo del mando) y U-21 (pureza de `core`); T-2-06 en `TEST_PLAN.md`.

#### Cambiado
- TD-004 y TD-005: visibilidad de los miembros que eran Probable, el factor ×0,15 de `Entity#turn`, el
  `releaseAll` de `Minecraft#setScreen` y el orden `ClientTickEvent` → `handleKeybinds`, verificados en bytecode
  (T-2-05).

### Etapa 1. Auditoría e investigación

Cerrada y aprobada por el usuario el 2026-12-15 (etiqueta `stage-1`).

#### Añadido
- 1a: estructura del proyecto, manifiesto (`PROJECT_SPEC.md`), `CLAUDE.md`, esqueleto de la documentación
  y repositorio Git.
- 1a: lista de mods de la instalación (`docs/inputs/mods.txt`) y datos de la instalación
  (`docs/inputs/install-info.md`) para la subetapa 1b.
- 1b: análisis de los 48 mods de la instalación en `COMPATIBILITY.md` (identificación, dependencias,
  archivos dudosos, mods de riesgo para Arcane Controller e información que falta).
- 1b: `latest.log` de la instancia analizado (`docs/inputs/latest-log-resumen.md`): 54 mods cargan en
  Forge 47.4.28. `mods.txt` actualizado a los 54 archivos instalados.
- 1c: comparación de tecnologías de lectura del mando (GLFW, JInput, SDL, HID directo, XInput/WGI) en
  `TECHNICAL_DECISIONS.md` (TD-002, aprobada: GLFW del LWJGL 3.3.1 de Minecraft, sin nativos nuevos). Datos del mando del usuario
  (DS4 CUH-ZCT2U por Bluetooth) en `docs/inputs/install-info.md`.
- 1d: arquitectura del mod (`core/`, `input/`, `client/`, `compat/`) en `TECHNICAL_DECISIONS.md` (TD-004,
  aprobada), con los eventos de Forge 47.4.28 y los miembros de Minecraft 1.20.1 verificados en las fuentes de
  Forge, sus parches y los mapeos de Mojang; tres Access Transformers opcionales y ningún Mixin.
- 1d: `TEST_PLAN.md` completo: pruebas unitarias de `core/` (U-01 a U-15), manuales por etapa (Bluetooth
  primero; USB pendiente), de compatibilidad por grupos de riesgo (C-01 a C-12) y de regresión.
- 1d: convivencia del teclado, el ratón y el mando (TD-005, aprobada), a petición del usuario: propiedad de
  las pulsaciones, prioridad del teclado en el movimiento, dispositivo activo del puntero, reinicio seguro con
  rearme y guardia de hilo; pruebas U-16 a U-19, M-01 a M-16 y R-07.
- 1d: informe de la etapa 1 en `docs/reports/etapa-1-informe.md`.

#### Cambiado
- 1d: en `COMPATIBILITY.md`, la vía de inventario pasa de «clic de ranura» a la ruta normal del ratón con salto
  entre ranuras (motivo en TD-004); los grupos de riesgo remiten a las pruebas C-01 a C-12.
