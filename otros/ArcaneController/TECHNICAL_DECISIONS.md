# Decisiones técnicas

Registro de las decisiones importantes del proyecto. Se actualiza cada vez que se toma una.

## Formato de cada entrada

```
## TD-NNN. Título
- Estado: Propuesta | Aprobada | Sustituida por TD-XXX | Rechazada
- Fecha: AAAA-MM-DD
- Contexto: qué problema se resuelve.
- Alternativas: opciones evaluadas, con pros y contras.
- Decisión: qué se eligió.
- Evidencia y fuentes: datos y enlaces oficiales que la respaldan.
- Consecuencias: qué implica, riesgos y límites.
```

---

## TD-001. Estructura del proyecto y ubicación

- Estado: Aprobada
- Fecha: 2026-12-15
- Contexto: el proyecto necesita una carpeta permanente y una estructura de documentos estable entre sesiones.
- Alternativas:
  - Carpeta temporal de la sesión: se borra con la sesión y su ruta (177 caracteres) es demasiado larga para
    ForgeGradle y la caché de Gradle en Windows.
  - Carpeta corta y permanente: `C:\dev\ArcaneController`.
- Decisión: `C:\dev\ArcaneController`, con los ocho documentos en la raíz, `docs/inputs/` para el material
  entregado por el usuario y `docs/reports/` para los informes de etapa. El código se añade en la etapa 2.
- Evidencia y fuentes: requisito de ruta del manifiesto (sección 1). `LongPathsEnabled=1` en Windows;
  `core.longpaths=true` configurado solo en este repositorio.
- Consecuencias: ninguna dependencia nueva.

## TD-002. Tecnología de lectura del mando

- Estado: **Aprobada** por el usuario el 2026-12-15 (subetapa 1c).
- Fecha: 2026-12-15
- Contexto: Arcane Controller tiene que leer un DualShock 4 (DS4) en Windows 11, con Java 17 y Forge 1.20.1,
  por USB y por Bluetooth, sin bloquear el hilo principal y sin las bibliotecas nativas que pudieron hacer
  crashear Controllable y Controlify en esta instalación. Las funciones exigidas (manifiesto, sección 2) son
  sticks, gatillos, botones y cruceta. Vibración, giroscopio, panel táctil y barra de luz **no** son requisitos.

### Qué trae ya Minecraft 1.20.1 (Verificado)

| Dato | Valor | Cómo se verificó |
| --- | --- | --- |
| LWJGL | **3.3.1, build 7** | Manifiesto de versión de Mojang `1.20.1.json` (SHA-1 `c91cc691…`, coincide con `version_manifest_v2.json`): `org.lwjgl:lwjgl:3.3.1`, `lwjgl-glfw:3.3.1` y nativos `natives-windows`. `MANIFEST.MF` de `lwjgl-3.3.1.jar`: `Implementation-Version: build 7`. |
| GLFW | **3.4.0 (versión previa, rama de LWJGL)**: cadena `3.4.0 Win32 WGL Null EGL OSMesa VisualC DLL` | `glfw.dll` x64 dentro de `lwjgl-glfw-3.3.1-natives-windows.jar` (SHA-1 `ed892f94…`, el que indica Mojang). El archivo `glfw.dll.git` da el commit `97da62a027794d9ff0f4512268cb9a73a8fb5073` de `LWJGL-CI/glfw`. No es GLFW 3.4 final (salió en 2024); es una compilación de 2022. |
| API de mando en LWJGL 3.3.1 | `glfwJoystickPresent`, `glfwJoystickIsGamepad`, `glfwGetGamepadState`, `glfwGetGamepadName`, `glfwGetJoystickGUID`, `glfwGetJoystickHats`, `glfwUpdateGamepadMappings`, `glfwSetJoystickCallback` | Nombres presentes en `org/lwjgl/glfw/GLFW.class` de `lwjgl-glfw-3.3.1.jar` (SHA-1 `cbac1b8d…`). |
| Mapeos de gamepad embebidos | 365 mapeos `platform:Windows` (copia de SDL_GameControllerDB). Incluye **DS4 v1** `030000004c050000c405…` (PID `05C4`, CUH-ZCT1), **DS4 v2** `030000004c050000cc09…` (PID `09CC`, CUH-ZCT2) y el **adaptador inalámbrico** `030000004c050000a00b…` (PID `0BA0`), con el mismo esquema: cruz=A, círculo=B, cuadrado=X, triángulo=Y, L2/R2 como ejes, PS=guide. El panel táctil (botón 13 en bruto) no está en el mapeo. | Cadenas del propio `glfw.dll`. |
| Otras bibliotecas útiles | **JNA 5.12.1** y `jna-platform` 5.12.1 en el classpath de Minecraft. No hay JInput ni SDL. | Manifiesto `1.20.1.json`. |
| Java de la versión | `java-runtime-gamma`, Java 17 | Manifiesto `1.20.1.json`. |

Detalles del código de GLFW en ese commit (`src/win32_joystick.c`, **Verificado** en la fuente):

- En Windows, GLFW lee los mandos XInput con XInput y el resto con **DirectInput 8**; el DS4 no es XInput, así
  que va por DirectInput.
- El GUID se genera «igual que SDL 2.0.5+» a partir del VID/PID del producto (`03000000<vid>0000<pid>…`), **sin
  distinguir el bus**: el DS4 por USB y por Bluetooth debería obtener el mismo GUID y, por tanto, el mismo mapeo
  (**Probable**; **Pendiente de prueba** por Bluetooth).
- No llama a `SetCooperativeLevel`, así que DirectInput queda en modo no exclusivo y en segundo plano: GLFW lee
  el mando aunque la ventana no tenga el foco (**Probable**). El mod tendrá que ignorar la entrada sin foco.
- `glfw3.h`: las funciones de joystick y gamepad **solo pueden llamarse desde el hilo principal**
  (`@thread_safety`). En Minecraft, el hilo principal es el de render, donde ya corren los eventos de tick y de
  render de Forge.

### Alternativas evaluadas

| Criterio | **A. GLFW (LWJGL de Minecraft)** | B. JInput 2.0.10 | C. SDL: `lwjgl-sdl` (SDL3) | D. SDL2: Jamepad 2.30.0.0 / sdl2gdx / libsdl4j | E. HID directo (hid4java 0.8.0, purejavahidapi) | F. XInput / Windows.Gaming.Input / GameInput |
| --- | --- | --- | --- | --- | --- | --- |
| Java 17 / Win 11 / Forge 1.20.1 | Sí; ya lo usa Minecraft (**Verificado**) | Java sí; Forge: hay que meter la biblioteca en el JAR (jar-in-jar) (**Probable**) | **No sin cambiar LWJGL**: el POM de `lwjgl-sdl` 3.4.3 exige `lwjgl` 3.4.3 y solo existe desde 3.4.0; Minecraft trae 3.3.1 (**Verificado**); mezclar módulos es **Probable** fallo de carga | Sí, con nativos propios (**Probable**) | Sí, vía JNA (**Probable**) | XInput: ya lo cubre GLFW. WGI/GameInput: API WinRT/C++, sin binding Java; habría que escribirlo con JNA/COM (**Probable**) |
| Reconoce el DS4 | Sí, como gamepad, con mapeos de v1, v2 y adaptador (**Verificado** en la DLL) | Solo como joystick genérico, sin mapeo: hay que hacer la tabla de botones (**Probable**) | Sí, driver HIDAPI propio, el mejor soporte (**Probable**) | Sí, igual que SDL (**Probable**) | Sí, si se parsean a mano los informes del DS4 (**Probable**) | DS4 no habla XInput; solo con DS4Windows o Steam emulando un mando de Xbox. WGI lo ve como `RawGameController`, no como `Gamepad` (**Probable**) |
| USB | Sí (**Probable**; sin probar: el usuario decidió el 2026-12-15 usar solo Bluetooth) | Sí (**Probable**) | Sí | Sí | Sí, informe 0x01 de 64 bytes | Según emulador |
| Bluetooth | Sí, por el HID de Windows con el informe simple 0x01: **Verificado** en la etapa 3 (DS4 v2, GUID `030000004c050000cc09…`, gamepad «PS4 Controller», 15 botones, 6 ejes). Se rompe si otro programa pasa el DS4 a informes extendidos (ver riesgos) | Igual que GLFW (DirectInput/raw input) | Sí, incluso en modo extendido | Sí | Sí, pero hay que activar y parsear el informe 0x11 (78 bytes, CRC32) | Según emulador |
| Conexión y desconexión en caliente | Sí (`WM_DEVICECHANGE`; consultar `glfwJoystickPresent`) | **No** de forma nativa: `DefaultControllerEnvironment.getControllers()` guarda la lista la primera vez (**Verificado** en la fuente) | Sí | Sí | Sí, con enumeración propia | Sí |
| Vibración, giroscopio, panel táctil, luz | No (GLFW 3.x no tiene vibración) | No | Sí | Sí (vibración; resto según binding) | Sí, todo | Vibración solo con XInput |
| Nativos nuevos | **Ninguno** | `jinput-dx8_64.dll` y `jinput-raw_64.dll` (`natives-all` 256 KB) | SDL3.dll (`natives-windows` 1,2 MB) + subir LWJGL | SDL2.dll + puente JNI (Jamepad: JAR de 3,3 MB) | `hidapi.dll` incluido en hid4java (JAR de 946 KB) o ninguno con purejavahidapi (usa la JNA de Minecraft) | WGI: ninguno, pero mucho código COM |
| Licencia | zlib (GLFW) y BSD-3 (LWJGL); ya distribuidas por Minecraft | BSD-3 (README del proyecto) | BSD-3 (LWJGL), zlib (SDL) | Apache-2.0 (POM de Jamepad), zlib (SDL2) | MIT (hid4java), BSD (purejavahidapi) | Propietaria de Windows (API del sistema) |
| Tamaño añadido al mod | 0 | ~460 KB | ~1,2 MB + LWJGL | ~3 MB | ~1 MB / ~100 KB | 0 + código |
| Rendimiento | Consulta de un mando por fotograma o tick, en el hilo principal: coste muy bajo (**Probable**; se medirá) | Similar | Similar; puede usar hilo propio | Similar | Hilo propio de lectura | Similar |
| Conflicto con Minecraft | Ninguno: misma biblioteca ya cargada; no duplica LWJGL ni GLFW | Bajo, pero JInput se carga por `java.library.path` o extrayendo DLL | **Alto**: dos LWJGL en el mismo proceso o cambiar el de Minecraft | Medio: otro SDL nativo en el proceso; es el tipo de pieza que comparten Controllable/Controlify (**Hipótesis**, sin registro del crash) | Medio: abre el HID del DS4 y puede chocar con Steam/DS4Windows | Alto coste de desarrollo |
| Mantenimiento | GLFW sigue activo; la versión la fija Minecraft | Proyecto poco activo: 2.0.10 es de enero de 2024 | Activo | Jamepad 2.30.0.0 (marzo de 2024) | hid4java 0.8.0 (abril de 2024) | — |

### Decisión propuesta

**A. GLFW a través del LWJGL 3.3.1 que ya carga Minecraft**, con la API de gamepad
(`glfwGetGamepadState`) y sin bibliotecas Java ni nativas nuevas.

Justificación:

1. Cubre todo lo que exige el manifiesto (sticks, gatillos, 15 botones de gamepad, cruceta) con el mapeo del DS4
   ya incluido en la DLL de Minecraft (**Verificado**).
2. No añade dependencias ni nativos: cumple la regla del proyecto y evita duplicar LWJGL/GLFW o cargar un SDL
   paralelo, el punto débil más probable de las alternativas (**Probable**).
3. Las demás opciones solo aportan vibración, giroscopio, panel táctil o luz, que no son requisitos, a cambio de
   nativos nuevos (B, D, E), un LWJGL incompatible (C) o mucho código de plataforma (E, F).
4. Si el mando falla, GLFW devuelve «no presente» y el juego sigue: no hay carga de nativos que pueda impedir el
   arranque.

Reglas de uso que pasarán a la arquitectura (1d), todas **Pendiente de prueba**:

- Llamar a GLFW **solo desde el hilo principal** (eventos de tick/render de Forge), una lectura por ciclo.
- Detectar conexión y desconexión **consultando** `glfwJoystickPresent`, sin registrar `glfwSetJoystickCallback`:
  esa función sustituye el callback global de GLFW y podría pisar el de otro mod.
- Elegir un único mando: preferir el que `glfwJoystickIsGamepad` reconozca como DS4 (GUID con VID `054C` y PID
  `05C4`/`09CC`/`0BA0`); si hay dos (DS4 real + mando virtual de Xbox), usar uno solo y avisar en el registro.
- Ignorar la entrada cuando la ventana no tenga el foco.
- `glfwUpdateGamepadMappings` queda como **opción futura** para clones del DS4 con otro PID; añadiría un archivo
  de texto (SDL_GameControllerDB, zlib), no un nativo, y necesitaría aprobación.

Alternativa de reserva: si las pruebas de la etapa 3 demostraran que GLFW no sirve por Bluetooth en el equipo
del usuario, la siguiente opción a evaluar sería **E con purejavahidapi sobre la JNA de Minecraft** (sin nativos
nuevos), antes que SDL. Exigiría una nueva entrada en este documento.

### Riesgos

| Riesgo | Clasificación | Mitigación |
| --- | --- | --- |
| **Bluetooth en modo extendido**: si SDL, Steam, DS4Windows u otro programa activa los informes extendidos del DS4 por Bluetooth, DirectInput deja de leerlo y GLFW lo vería congelado o sin datos hasta apagar el mando. SDL lo documenta: los informes extendidos «break DirectInput handling for applications that don't use SDL» y no se desactivan sin reiniciar el mando. | Verificado (documentación de SDL); que le pase a este equipo: Pendiente de prueba | Diagnóstico en el registro (mando presente pero sin cambios); instrucción al usuario: apagar y encender el mando, o cerrar el programa que lo activó. Probar Bluetooth con y sin Steam abierto. |
| **Steam abierto en segundo plano**: con la compatibilidad de configuración de PlayStation activada, Steam puede aplicar su configuración de escritorio (el mando mueve el ratón y pulsa teclas) mientras se juega desde TLauncher, y puede abrir el DS4 por HID. | Probable | Pedir al usuario si usa Steam Input; prueba con Steam cerrado y abierto; documentarlo en limitaciones. |
| **DS4Windows**: crea un mando virtual de Xbox 360 (XInput). Si no oculta el DS4 real, GLFW ve **dos** mandos y habría entrada doble; si lo oculta, GLFW solo ve el virtual (mapeo XInput, sin botón PS ni panel táctil). | Probable | Seleccionar un único mando y avisar; recomendar no usar DS4Windows con Arcane Controller o usarlo con ocultación. |
| GLFW de Minecraft es una versión previa de 3.4 de 2022: sus mapeos no incluyen mandos posteriores. | Verificado (fecha de la DLL y commit) | El DS4 original está incluido; para clones, mapeo propio opcional. |
| Lectura sin foco (DirectInput en segundo plano). | Probable | Ignorar la entrada sin foco. |
| Otro mod que use GLFW para mandos (por ejemplo, el callback global). | Hipótesis (ninguno en los 54 mods según `COMPATIBILITY.md`) | No usar el callback; detectar mods de mando y avisar. |
| El DS4 por Bluetooth en Windows 11 sin controladores extra se ve como «Wireless Controller» HID. | Verificado en `joy.cpl` (captura del usuario) | Falta comprobar en la etapa 3 que GLFW lo lea y lo reconozca como gamepad. |
| Sin vibración ni giroscopio. | Verificado (API de GLFW 3.x) | No son requisitos; si se pidieran, nueva decisión. |

### Datos del usuario (entregados el 2026-12-15)

| Dato | Respuesta | Consecuencia para TD-002 |
| --- | --- | --- |
| Modelo | **CUH-ZCT2U** (DS4 v2) | PID esperado `09CC`; su mapeo `030000004c050000cc09…` está en la DLL de Minecraft (**Verificado**). |
| Conexión | **Bluetooth**. El cable USB disponible es **solo de carga** | Por ahora solo se puede probar Bluetooth, el caso con más riesgo. USB queda **Pendiente de prueba** hasta tener un cable de datos. |
| Steam | **No instalado** | Descarta el riesgo de Steam Input y de que Steam active el modo ampliado por Bluetooth. |
| DS4Windows u otro programa | **Desconocido** por el usuario | `joy.cpl` muestra **un solo** dispositivo, sin mando virtual de Xbox: ningún emulador estaba activo en ese momento (**Probable**). Se confirmará en la etapa 3 con la lista de mandos que vea GLFW. |
| Nombre en `joy.cpl` | **«Wireless Controller»**, estado «Aceptar», conectado por Bluetooth (captura `docs/inputs/joycpl-bluetooth.png`) | Es el nombre del DS4 original con el controlador HID de Windows, sin programas extra (**Verificado** por la captura). Windows lo reconoce por Bluetooth como dispositivo de juego, que es la vía que usa DirectInput y, por tanto, GLFW (**Probable**). |

**Decisión del usuario (2026-12-15, al aprobar la etapa 3): el mando se usará solo por Bluetooth.** Las pruebas
por USB quedan **descartadas** (no pendientes); el soporte de USB no se declara ni se garantiza.

- Evidencia y fuentes (consultadas el 2026-12-15):
  - Manifiesto de versiones de Mojang: `https://piston-meta.mojang.com/mc/game/version_manifest_v2.json` y
    `https://piston-meta.mojang.com/v1/packages/c91cc6917f624154c5984cfb19bf40bb84c43dcc/1.20.1.json`.
  - JAR oficiales: `https://libraries.minecraft.net/org/lwjgl/lwjgl/3.3.1/lwjgl-3.3.1.jar`,
    `.../lwjgl-glfw/3.3.1/lwjgl-glfw-3.3.1.jar` y `.../lwjgl-glfw-3.3.1-natives-windows.jar` (SHA-1 comprobados).
  - Fuente de GLFW del commit de la DLL: `https://github.com/LWJGL-CI/glfw/blob/97da62a027794d9ff0f4512268cb9a73a8fb5073/src/win32_joystick.c`
    y `include/GLFW/glfw3.h`. Documentación de GLFW: `https://www.glfw.org/docs/latest/input_guide.html#joystick`.
  - SDL2, informes extendidos del DS4: `https://github.com/libsdl-org/SDL/blob/SDL2/include/SDL_hints.h`
    (`SDL_HINT_JOYSTICK_HIDAPI_PS4_RUMBLE`) y `src/joystick/hidapi/SDL_hidapi_ps4.c`.
  - Maven Central (versiones, fechas, tamaños y licencias de los POM): `org.lwjgl:lwjgl-sdl` 3.4.0–3.4.3,
    `net.java.jinput:jinput` 2.0.10, `com.badlogicgames.jamepad:jamepad` 2.30.0.0, `org.hid4java:hid4java` 0.8.0.
  - JInput: `https://github.com/jinput/jinput` (README, licencia BSD-3; `DefaultControllerEnvironment.java`).
- Consecuencias: ninguna dependencia ni biblioteca nativa nueva. El mod depende de la API GLFW de LWJGL 3.3.1, que
  fija Minecraft 1.20.1. No habrá vibración, giroscopio ni panel táctil mientras no se apruebe otra cosa. La
  lectura queda en el hilo principal y la arquitectura (1d) debe aislarla tras una interfaz para poder cambiar de
  backend sin tocar `core/`.

## TD-003. Política de Mixins

- Estado: Aprobada (por el manifiesto, sección 7)
- Fecha: 2026-12-15
- Contexto: los Mixins aumentan el riesgo de conflictos con otros mods.
- Decisión: no se usan Mixins por defecto. Cualquier excepción necesita una entrada propia en este
  documento con la justificación técnica, el objetivo exacto y los mods que podrían verse afectados.
- Consecuencias: se preferirán los eventos y las API de Forge.

## TD-004. Arquitectura del mod

- Estado: **Aprobada** por el usuario el 2026-12-15 (subetapa 1d), con los tres Access Transformers.
- Fecha: 2026-12-15
- Contexto: la sección 6 del manifiesto pide componentes independientes (detección, lectura, asignación,
  integración con los controles, movimiento, cámara, combate, interacción, inventario, configuración,
  reconexión, diagnóstico y compatibilidad) y lógica pura probada con JUnit. TD-002 fija el backend: GLFW del
  LWJGL 3.3.1 de Minecraft, solo desde el hilo principal, conexión por consulta, un único mando e ignorar la
  entrada sin foco. TD-003 prohíbe los Mixins salvo justificación. `COMPATIBILITY.md` muestra que casi todos los
  mods de riesgo leen `KeyMapping` o el ratón de Forge.

### Principios

1. **El mando actúa como el teclado y el ratón, no al lado de ellos.** Cada acción del mando se traduce en lo
   mismo que haría el jugador con el teclado o el ratón: pulsar un `KeyMapping` o emitir un clic, una rueda o un
   movimiento del puntero por la ruta normal de Minecraft y Forge. Así, los 54 mods (y los futuros) reciben la
   entrada sin integraciones específicas (vía 1 de `COMPATIBILITY.md`). Solo el movimiento y la cámara son
   analógicos y usan su propia vía.
2. **GLFW solo en el hilo principal**, una lectura por fotograma, detrás de una interfaz (`ControllerBackend`).
3. **`core/` es Java puro**: sin `net.minecraft.*`, `net.minecraftforge.*` ni `org.lwjgl.*`. Todo lo que
   decide (zonas muertas, curvas, flancos de botones, asignaciones, validación, selección del mando,
   navegación por ranuras) vive ahí y se prueba con JUnit 5.
4. **Fallar en cerrado.** Cualquier excepción del backend o de un manejador se registra una vez, desactiva el
   mando, suelta todas las teclas que el mando tuviera pulsadas y deja el juego como si el mod no estuviera.
   Teclado y ratón no se tocan nunca.
5. **Sin Mixins.** Lo que no ofrece una API pública se resuelve con *Access Transformers* (AT), el mecanismo
   oficial de Forge que solo cambia la visibilidad de un miembro (ver más abajo; aprobados el 2026-12-15).
6. **Sin estado compartido entre hilos**, salvo la configuración: se publica como objeto inmutable en una
   referencia `volatile`, porque Forge recarga la configuración desde el hilo del vigilante de archivos.

### Paquetes y componentes

Paquete raíz provisional `com.arcanecontroller` (se fija en la etapa 2). Los nombres de clase son orientativos.

| Paquete | Componente (manifiesto, sección 6) | Clases previstas | Depende de |
| --- | --- | --- | --- |
| raíz | Arranque | `ArcaneController` (`@Mod`): registra la configuración y, solo en `Dist.CLIENT`, llama a `client.ClientBootstrap` | Forge |
| `core.model` | — | `GamepadButton` (15), `GamepadAxis` (6), `GamepadSnapshot` (inmutable), `ControllerInfo` (GUID, nombre, VID, PID) | nada |
| `core.device` | Detección, reconexión | `GuidParser` (GUID SDL → VID/PID), `ControllerSelector` (elige uno; prefiere DS4 `054C:05C4/09CC/0BA0`; informa duplicados), `ConnectionTracker` (estados *Ausente → Conectado → Perdido → Fallo*; intervalos de sondeo), `StallDetector` (mando presente pero congelado) | `core.model` |
| `core.processing` | Lectura | `Deadzone` (radial y por eje, zona exterior), `ResponseCurve` (lineal, exponencial), `StickProcessor`, `TriggerProcessor` (umbral con histéresis), `ButtonEdgeTracker` (pulsado/soltado entre fotogramas y ticks), `CameraMath` (grados/s → grados por fotograma, inversión) | `core.model` |
| `core.binding` | Asignación de botones | `GameAction` (movimiento, cámara, `KEY(nombre)`, `MOUSE_LEFT/RIGHT`, `SCROLL_UP/DOWN`, `PAUSE`, `BACK`), `Binding`, `BindingParser` (texto `CROSS=key.jump`), `Profile`, `ContextLayer` (juego / pantalla) | `core.model` |
| `core.config` | Configuración (lógica) | `ControllerSettings` (inmutable), `SettingsValidator` (rangos, duplicados, conflictos; corrige con aviso) | `core.*` |
| `core.navigation` | Inventario (lógica) | `GridNavigator`: dada una lista de rectángulos (ranuras) y una dirección, elige el siguiente | nada |
| `input` | Lectura | `ControllerBackend` (interfaz), `GlfwControllerBackend` (única clase que importa `org.lwjgl.glfw`), `ControllerService` (sondeo, selección, lectura por fotograma, captura de errores) | `core`, LWJGL |
| `client` | Integración | `ClientBootstrap` (registra los manejadores), `FrameHandler` (por fotograma), `TickHandler` (por tick) | Minecraft, Forge |
| `client.movement` | Movimiento | `MovementHandler` | |
| `client.camera` | Cámara | `CameraController` | |
| `client.action` | Combate, interacción, acciones | `KeyMappingDriver` (pulsar/soltar/clic de un `KeyMapping` concreto), `MouseEmulator` (clic, rueda, posición del puntero) | |
| `client.screen` | Inventario y menús | `ScreenNavigator` (puntero virtual, salto entre ranuras, rueda), `TextFieldGuard` (no actuar con un campo de texto enfocado) | |
| `client.hud` | Interfaz | `ControllerHud` (estado de conexión, ayudas de botones opcionales) | |
| `client.config` | Configuración (persistencia e interfaz) | `ClientConfig` (`ForgeConfigSpec` ↔ `ControllerSettings`), `ConfigScreen` (etapa 7) | |
| `client.diag` | Diagnóstico | `Diagnostics` (registro con límite de frecuencia, volcado del estado del mando a petición) | |
| `compat` | Compatibilidad | `ControllerModDetector` (Controllable, Controlify y lista ampliable), `CompatModule` (interfaz) y `CompatRegistry` (carga un módulo solo si su mod está cargado; vacío al principio) | Forge |

Regla de dependencias: `core` ← `input` ← `client`; `compat` solo usa `core` y Forge. Nada de `core` conoce a
los demás. Un módulo de `compat` nunca se carga si su mod no está presente y nunca es dependencia obligatoria.

### Flujo por fotograma y por tick (todo en el hilo principal)

```
Por fotograma: TickEvent.RenderTickEvent (Phase.START)            ← antes de GameRenderer#render
  ControllerService.poll()        glfwJoystickPresent (cada ~1 s si no hay mando) + glfwGetGamepadState
  → GamepadSnapshot → ButtonEdgeTracker acumula flancos hasta el próximo tick
  sin foco (Minecraft#isWindowActive() = false)  → ignorar y soltar todo
  sin pantalla y con jugador  → CameraController: Entity#turn(dx, dy)
  con pantalla                → ScreenNavigator: mover el puntero (glfwSetCursorPos)

Por tick (20/s): TickEvent.ClientTickEvent (Phase.START)          ← al principio de Minecraft#tick
  ConnectionTracker: avisos de conexión/desconexión/congelación → registro y HUD
  KeyMappingDriver: aplica los flancos acumulados (pulsar/soltar/clic) → los consume Minecraft en ese tick
  ScreenNavigator: clics, rueda, cerrar pantalla

En LocalPlayer#aiStep: MovementInputUpdateEvent                   ← tras Input#tick
  MovementHandler: forwardImpulse/leftImpulse analógicos, con el factor de agacharse
```

Leer por fotograma da una cámara fluida; aplicar las acciones por tick respeta cómo Minecraft consume las
teclas (`consumeClick` en cada tick) y no pierde pulsaciones cortas, porque los flancos se acumulan.

### APIs de Forge 47.4.28 que se usarán

Verificadas en `forge-1.20.1-47.4.28-sources.jar`, `fmlcore`, `fmlloader` y `javafmllanguage` 1.20.1-47.4.28
(maven oficial de Forge) y en los parches de `forge-1.20.1-47.4.28-userdev.jar`.

| API | Bus | Hilo | Uso | Estado |
| --- | --- | --- | --- | --- |
| `mods.toml`: `displayTest="IGNORE_ALL_VERSION"` en `[[mods]]` | — | — | El servidor no exige el mod. `ModContainer` acepta `MATCH_VERSION`, `IGNORE_SERVER_VERSION`, `IGNORE_ALL_VERSION` y `NONE`; existe también `clientSideOnly=true` a nivel de archivo, que equivale a `IGNORE_ALL_VERSION` | Verificado (fuente) |
| `FMLJavaModLoadingContext.get().getModEventBus()` | — | constructor del mod | Registrar los manejadores del bus del mod | Verificado (fuente) |
| `ModLoadingContext#registerConfig(ModConfig.Type, IConfigSpec)` y `ForgeConfigSpec.Builder` | — | constructor del mod | Configuración del cliente (`arcanecontroller-client.toml`) | Verificado (fuente y documentación 1.20.x) |
| `ModConfigEvent.Loading` / `Reloading` | mod | `Reloading`: hilo del vigilante de archivos de NightConfig (`ConfigFileTypeHandler.ConfigWatcher`) | Rehacer el `ControllerSettings` inmutable | Verificado (fuente) |
| `FMLClientSetupEvent` (`ParallelDispatchEvent#enqueueWork`) | mod | hilos de carga en paralelo; `enqueueWork` pasa al hilo principal | Inicializar el servicio sin tocar GLFW fuera del hilo principal | Verificado (fuente) |
| `RegisterGuiOverlaysEvent#registerAboveAll(String, IGuiOverlay)` | mod | principal | HUD (`IGuiOverlay#render(ForgeGui, GuiGraphics, float, int, int)`) | Verificado (fuente) |
| `TickEvent.RenderTickEvent` (`Phase.START`) | Forge | principal; lo lanza `Minecraft#runTick` justo antes de `GameRenderer#render` | Lectura del mando, cámara y puntero | Verificado (parche de `Minecraft`) |
| `TickEvent.ClientTickEvent` (`Phase.START`) | Forge | principal; primera línea de `Minecraft#tick` | Acciones, conexión, pantallas | Verificado (parche de `Minecraft`) |
| `MovementInputUpdateEvent#getInput()` | Forge | principal; `LocalPlayer#aiStep`, tras `Input#tick` y antes del frenado ×0,2 por usar un objeto | Movimiento analógico | Verificado (parche de `LocalPlayer`) |
| `ScreenEvent.Opening` / `Closing` | Forge | principal | Cambiar de capa (juego ↔ pantalla) y soltar teclas | Verificado (fuente) |
| `ScreenEvent.Render.Post` | Forge | principal | Ayudas de botones en pantallas (opcional, etapa 6) | Verificado (fuente) |
| `ConfigScreenHandler.ConfigScreenFactory` con `ModLoadingContext#registerExtensionPoint` | — | constructor | Botón «Config» en la lista de mods (etapa 7) | Verificado (fuente) |
| `ModList.get().isLoaded(String)` | — | cualquiera | Detectar otros mods de mando y activar módulos de `compat` | Verificado (fuente) |
| `ForgeHooksClient.onScreenMouseClickedPre/Post`, `onScreenMouseReleasedPre/Post` | — | principal | Alternativa a `MouseHandler#onPress` para clics en pantallas | Verificado (fuente; `public static`) |
| `AbstractContainerScreen#getSlotUnderMouse()`, `getGuiLeft()`, `getGuiTop()` | — | principal | Navegación por ranuras | Verificado (parche de Forge, públicos) |
| `KeyMapping#getKey()` (añadido por Forge) | — | principal | Comprobar si el teclado mantiene la misma tecla | Verificado (parche de `KeyMapping`) |

### Miembros de Minecraft 1.20.1 que se usarán

Nombres oficiales de Mojang comprobados en `client.txt` de 1.20.1 (SHA-1 `6c48521e…`, el que indica el
manifiesto de versión) y su nombre SRG en `mcp_config-1.20.1-20230612.114412` (el que usa este Forge). Los
mapeos no dicen si un miembro es público: en la etapa 2 (T-2-05) la visibilidad se leyó con `javap -p` en el
Minecraft remapeado por ForgeGradle 6.0.54 (`forge-1.20.1-47.4.28_mapped_parchment_2023.09.03-1.20.1.jar`, con el
AT del propio Forge, que también se aplica en el juego), antes y después de declarar los AT de este proyecto.

| Miembro | SRG | Uso | Estado |
| --- | --- | --- | --- |
| `Minecraft#getInstance()`, `#getWindow()`, `#isWindowActive()`, `#isPaused()`, `#setScreen(Screen)`, `#pauseGame(boolean)`, campos `screen`, `player`, `options`, `mouseHandler`, `gameMode`, `overlay` | `m_91087_`, `m_91268_`, `m_91302_`, `m_91104_`, `m_91152_`, `m_91358_`… | Estado del juego, foco, pantallas | Verificado (mapeos) |
| `Window#getWindow()` (identificador GLFW, `long`), `#getScreenWidth()`, `#getGuiScaledWidth()`, `#getGuiScale()` | `m_85439_`… | Puntero y HUD | Verificado (mapeos) |
| `Entity#turn(double, double)` (público) | `m_19884_` | Cámara (lo mismo que usa `MouseHandler#turnPlayer`) | Verificado (mapeos y bytecode, T-2-05): multiplica ambos ángulos por `0.15f` y limita la inclinación a [-90, 90] |
| `Input`: `forwardImpulse`, `leftImpulse`, `up`, `jumping`, `shiftKeyDown`; `LocalPlayer#input`, `#isMovingSlowly()` | `f_108567_`, `f_108566_`… `m_108635_` | Movimiento | Verificado (mapeos) |
| `KeyMapping#setDown(boolean)`, `#isDown()`, `#consumeClick()`, `click(Key)`, `set(Key, boolean)`, `releaseAll()` (públicos), `ALL` (privado), campo `clickCount` (**privado**; público con el AT, T-2-06) | `m_7249_`, `m_90857_`, `m_90859_`, `m_90835_`, `m_90837_`, `m_90847_`, `f_90809_`, `f_90818_` | Acciones. Forge cambia `isDown()` para que respete el contexto de conflicto | Verificado (mapeos y parche) |
| `ToggleKeyMapping#setDown(boolean)` | `m_7249_` | Agacharse/correr en modo alternar se comportan como con el teclado | Verificado (mapeos) |
| `Options`: `keyUp/Down/Left/Right`, `keyJump`, `keyShift`, `keySprint`, `keyAttack`, `keyUse`, `keyPickItem`, `keyInventory`, `keyDrop`, `keySwapOffhand`, `keyHotbarSlots`, `keyChat`, `keyPlayerList`, `keyTogglePerspective`, `keyMappings` | `f_92085_`… | Asignaciones por defecto | Verificado (mapeos) |
| `MouseHandler#onPress(long,int,int,int)` (**privado**), `#onScroll(long,double,double)` (**privado**), `#onMove(long,double,double)` (**privado**), `#xpos()`, `#ypos()`, `#isMouseGrabbed()` (públicos); con el AT, `onPress` y `onScroll` son públicos (T-2-06) | `m_91530_`, `m_91526_`, `m_91561_`… | Ratón emulado: Forge lanza aquí `InputEvent.MouseButton`, `ScreenEvent.MouseButtonPressed` y `InputEvent.MouseScrollingEvent`; la rueda en juego llama a `Inventory#swapPaint` | Verificado (mapeos y parche) |
| `InputConstants.isKeyDown(long, int)` | `m_84830_` | Saber si el teclado físico mantiene la tecla antes de soltarla | Verificado (mapeos) |
| `Screen#onClose()`, `#shouldCloseOnEsc()`, `#children()`; `ContainerEventHandler#getFocused()`; `EditBox#canConsumeInput()` | `m_7379_`, `m_6913_`… | Cerrar pantallas; no actuar con un campo de texto enfocado | Verificado (mapeos) |
| `Slot#x`, `Slot#y` (`public final int`), `Slot#isActive()` (público); `AbstractContainerMenu#slots` (`public final NonNullList<Slot>`) | `f_40220_`… | Navegación por ranuras | Verificado (mapeos y bytecode, T-2-05) |
| `AbstractContainerScreen#slotClicked(Slot,int,int,ClickType)` (**protegido**) | `m_6597_` | Solo como reserva para inventarios (ver más abajo); usarlo exigiría un AT nuevo o una subclase | Verificado (mapeos y bytecode, T-2-05) |
| `GuiGraphics#drawString(...)`, `#fill(...)` | `m_280488_`… | HUD | Verificado (mapeos) |

API de LWJGL 3.3.1 (`lwjgl-glfw-3.3.1.jar`, SHA-1 `cbac1b8d…`): `glfwJoystickPresent`, `glfwJoystickIsGamepad`,
`glfwGetGamepadState` con la clase `GLFWGamepadState` (`buttons(int)`, `axes(int)`), `glfwGetJoystickGUID`,
`glfwGetGamepadName`, `glfwSetCursorPos`, `GLFW_JOYSTICK_LAST`, `GLFW_GAMEPAD_BUTTON_LAST`,
`GLFW_GAMEPAD_AXIS_LEFT_TRIGGER`, `GLFW_GAMEPAD_BUTTON_CROSS`: **Verificado** (presentes en las clases).
`glfwSetJoystickCallback` existe pero **no se usará** (TD-002).

### Cómo actúa cada componente

- **Detección y reconexión.** Sin mando, `ControllerService` consulta `glfwJoystickPresent` de los 16 huecos
  cada ~1 s (no cada fotograma). Con mando, `glfwGetGamepadState` devuelve `false` al desconectarse y se pasa a
  *Perdido*: se sueltan todas las teclas y se vuelve a la consulta lenta. `ControllerSelector` (puro) recibe
  los GUID presentes, prefiere un DS4 reconocido como gamepad y avisa en el registro si hay más de uno (por
  ejemplo, DS4 + mando virtual de DS4Windows). `StallDetector` avisa si el mando sigue presente pero sus ejes no
  cambian nada durante un tiempo mientras se pulsan botones: el síntoma del modo extendido por Bluetooth.
- **Movimiento.** `MovementHandler` escribe `forwardImpulse` y `leftImpulse` desde el stick izquierdo (zona
  muerta radial y curva), y los booleanos `up/down/left/right` para que el sprint y otros mods vean la
  dirección. Como el evento llega después de `Input#tick`, hay que aplicar a mano el frenado al agacharse
  (`isMovingSlowly()` → ×0,3). La bonificación de Swift Sneak se replica con la misma fórmula que
  `LocalPlayer#aiStep` (**Verificado** en bytecode, TD-008). Si el teclado ya mueve al jugador, el mando no lo pisa (TD-005, punto 2).
- **Saltar, agacharse, correr y demás acciones.** `KeyMappingDriver` actúa sobre un `KeyMapping` concreto:
  `setDown(true/false)` en los flancos y `clickCount + 1` en cada pulsación. Así funcionan también las teclas de
  otros mods sin asignar en el teclado, y se respetan el modo alternar y los contextos de conflicto de Forge.
  Antes de soltar, comprueba con `InputConstants.isKeyDown` que el teclado físico no mantiene la misma tecla.
  La convivencia completa con el teclado y el ratón (propiedad, reafirmación, modo alternar, rearme) está en
  **TD-005**.
- **Cámara.** `CameraController` convierte el stick derecho (zona muerta, curva, inversión) en grados por
  segundo, multiplica por el tiempo real del fotograma (`System.nanoTime`, en `CameraMath`) y llama a
  `Entity#turn`. No toca el renderizado ni `ViewportEvent`.
- **Hotbar.** L1/R1 emiten la rueda del ratón por `MouseHandler#onScroll`: la misma ruta que el ratón, con su
  evento de Forge (Traveler's Backpack usa agacharse + rueda).
- **Pantallas e inventario.** Con una pantalla abierta, el stick izquierdo mueve el puntero real del sistema
  (`glfwSetCursorPos`): todo mod que lea la posición del ratón la ve. En `AbstractContainerScreen`, la cruceta
  salta entre ranuras con `GridNavigator`. Los clics y la rueda pasan por `MouseHandler#onPress/onScroll`, es
  decir, por la ruta completa del ratón con los eventos de Forge, así que JEI, Curios, las mochilas, Patchouli
  o los mapas de Xaero reciben clics normales. Con un campo de texto enfocado, el mando solo puede quitarle el
  foco o cerrar la pantalla; no escribe (no hay teclado virtual en esta versión).
  - Cambio respecto a la «vía 2» de `COMPATIBILITY.md` (clic de ranura sin ratón): llamar solo a `slotClicked`
    se saltaría los `mouseClicked` propios de las pantallas modificadas y los eventos de los que dependen JEI y
    las mochilas. Queda como **reserva** si Mouse Tweaks interfiere en las pruebas de la etapa 6.
- **HUD.** Una superposición registrada con `registerAboveAll`: aviso breve al conectar o desconectar y,
  opcionalmente, ayudas de botones. Nada se dibuja si está desactivado.
- **Configuración.** `ForgeConfigSpec` de tipo `CLIENT` guarda los valores y las asignaciones como texto
  (`CROSS=key.jump`); `BindingParser` y `SettingsValidator` (puros) los interpretan y corrigen. El resultado es
  un `ControllerSettings` inmutable publicado en una referencia `volatile`. Así no hace falta escribir código de
  archivos ni añadir dependencias. La pantalla propia llega en la etapa 7.
- **Compatibilidad.** Al iniciar el cliente, `ControllerModDetector` mira `ModList` (`controllable`,
  `controlify` y los modid que añada el usuario en la configuración). Si encuentra uno, Arcane Controller **no
  lee el mando** (deja el backend apagado) y lo avisa en el registro y en el HUD; una opción permite forzarlo.
  Los modid de Controllable y Controlify son **Probable** (no están instalados para comprobarlo).
- **Diagnóstico.** Mensajes en el registro del juego (`latest.log`) con límite de frecuencia: conexión, GUID, nombre,
  si GLFW lo reconoce como gamepad, mandos duplicados, congelación y errores. Una asignación de depuración
  vuelca el estado de ejes y botones (objetivo verificable de la etapa 3).

### Access Transformers (aprobados por el usuario el 2026-12-15)

Los AT son el mecanismo oficial de Forge (documentación 1.20.x, «Access Transformers»: archivo
`META-INF/accesstransformer.cfg` declarado en `build.gradle`). Solo amplían la visibilidad de un miembro; no
cambian código, no son Mixins y no pueden chocar con otros mods como lo haría una inyección. Formato comprobado
en el AT del propio Forge 47.4.28 (nombres SRG).

| Línea | Para qué | Alternativa sin AT |
| --- | --- | --- |
| `public net.minecraft.client.KeyMapping f_90818_ # clickCount` | Clic de un `KeyMapping` concreto, aunque no tenga tecla o comparta tecla con otros | `KeyMapping.click(key)`: dispara todas las asignaciones de esa tecla y no sirve para las que no tienen tecla |
| `public net.minecraft.client.MouseHandler m_91530_(JIII)V # onPress` | Clic emulado por la ruta normal del ratón | `ForgeHooksClient.onScreenMouseClickedPre` + `Screen#mouseClicked` + `...Post` (solo pantallas; se salta `InputEvent.MouseButton`) |
| `public net.minecraft.client.MouseHandler m_91526_(JDD)V # onScroll` | Rueda emulada (hotbar y pantallas) | `Inventory#swapPaint` y `Screen#mouseScrolled` a mano, sin los eventos de Forge |

El usuario aprobó los tres AT. Las alternativas de la tercera columna quedan como reserva si un AT diera
problemas en las pruebas. Que `glfwSetCursorPos` provoque la llamada de posición de GLFW en Windows (y por tanto actualice
`MouseHandler#xpos`) es **Probable**; si no ocurre, haría falta un cuarto AT (`m_91561_`, `onMove`, que es
**privado**: verificado en T-2-05).

### Esquema por defecto del DS4 (propuesta; se fija en las etapas 4 a 6)

| Control | En el juego | En pantallas |
| --- | --- | --- |
| Stick izquierdo / L3 | Moverse / correr | Mover el puntero |
| Stick derecho / R3 | Cámara / agacharse | Rueda (desplazamiento) |
| Cruz | Saltar | Clic izquierdo |
| Círculo | Soltar objeto | Atrás / cerrar |
| Cuadrado | Cambiar de mano | Clic derecho |
| Triángulo | Inventario | Mayúsculas + clic (mover pila) |
| R2 / L2 | Atacar / usar | — |
| R1 / L1 | Ranura siguiente / anterior (rueda) | Pestaña siguiente / anterior (Pendiente) |
| Cruceta | ↑ perspectiva, ↓ lista de jugadores, ← elegir bloque, → chat | Saltar entre ranuras |
| Options / Share | Pausa / sin asignar | Cerrar / sin asignar |

El panel táctil y la barra de luz no están disponibles (TD-002). El botón PS queda sin asignar.

### Alternativas descartadas

- **Mixins** en `MouseHandler` o `KeyboardInput`: más control, pero riesgo de choque con los 54 mods y TLauncher
  (que ya inyecta su conector de Mixins). Los eventos y los AT bastan.
- **Hilo propio de lectura**: GLFW solo admite el hilo principal (TD-002).
- **Registrar `KeyMapping` propios** para cada botón del mando en el menú de controles: duplicaría la
  configuración y contaminaría la lista de teclas. El mando apunta a las asignaciones existentes.
- **Archivo JSON propio** para la configuración: más código de E/S y validación de archivos. `ForgeConfigSpec`
  ya ofrece archivo, comentarios y recarga. Se reconsiderará si los perfiles de la etapa 7 no caben.
- **Solo `slotClicked` en inventarios**: ver «Pantallas e inventario».

- Evidencia y fuentes (consultadas el 2026-12-15):
  - Maven de Forge: `https://maven.minecraftforge.net/net/minecraftforge/forge/1.20.1-47.4.28/` (`-sources.jar`,
    `-userdev.jar` con `patches/` y `ats/accesstransformer.cfg`, `-changelog.txt`) y
    `.../net/minecraftforge/{fmlcore,fmlloader,javafmllanguage}/1.20.1-47.4.28/*-sources.jar`.
  - Mapeos de Mojang 1.20.1: `https://piston-data.mojang.com/v1/objects/6c48521eed01fe2e8ecdadbd5ae348415f3c47da/client.txt`
    (SHA-1 comprobado). SRG: `https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp_config/1.20.1-20230612.114412/`.
  - LWJGL: `https://libraries.minecraft.net/org/lwjgl/lwjgl-glfw/3.3.1/lwjgl-glfw-3.3.1.jar` (SHA-1 comprobado).
  - Documentación de Forge 1.20.x: `https://docs.minecraftforge.net/en/1.20.x/advanced/accesstransformers/`,
    `.../misc/keymappings/`, `.../misc/config/`.
  - Nada de esto se guarda en el repositorio; se leyó en una carpeta temporal.
- Consecuencias:
  - Ninguna dependencia ni biblioteca nativa nueva. Sin Mixins. Tres AT (aprobados).
  - Todo el mod corre en el hilo principal; el coste por fotograma es una lectura de GLFW y unas operaciones
    aritméticas (**Probable**; se medirá en la etapa 8).
  - La compatibilidad genérica depende de que los mods lean `KeyMapping` o el ratón de Forge (**Hipótesis**
    para cada mod hasta probarlo; ver `TEST_PLAN.md`).
  - Orden en `Minecraft#tick` (**Verificado** en bytecode, T-2-05): `ForgeEventFactory.onPreClientTick()` (que
    publica `TickEvent.ClientTickEvent` con `Phase.START`) es lo primero, y `handleKeybinds()` viene después en
    el mismo tick; lo que el mando pulse en `ClientTickEvent` START se consume en ese tick. Confirmarlo en juego
    sigue en las pruebas de la etapa 5.
  - Visibilidad de los miembros que eran Probable: **Verificada** en la etapa 2 (T-2-05; tablas de arriba).
  - Pendiente de prueba: el efecto de `glfwSetCursorPos` sobre `MouseHandler` (etapa 6).

## TD-005. Convivencia del teclado, el ratón y el mando

- Estado: **Aprobada** por el usuario el 2026-12-15 (subetapa 1d). Completa TD-004.
- Fecha: 2026-12-15
- Contexto: el usuario pide que usar a la vez el teclado, el ratón y el mando nunca cause un crash ni deje el
  juego en un estado incoherente («no vaya a ser que algo así cause crash»). Los riesgos concretos son una tecla
  pegada (`KeyMapping` que se queda pulsado), una fuente que anula a la otra, saltos de cámara, el puntero
  disputado entre el ratón y el stick y el acceso al estado de entrada desde otro hilo.

### Hechos verificados que condicionan el diseño

| Hecho | Fuente | Estado |
| --- | --- | --- |
| El teclado cambia un `KeyMapping` con `KeyMapping.set(key, pulsado)` desde `KeyboardHandler#keyPress`; Forge lo aplica a **todas** las asignaciones de esa tecla (`KeyMappingLookup#getAll`) | Parche de `KeyMapping` en Forge 47.4.28; mapeos (`keyPress` `m_90893_`) | Verificado |
| `ToggleKeyMapping#setDown(true)` **invierte** el estado cuando el modo alternar está activo; `setDown(false)` no hace nada en ese modo | Parche de `ToggleKeyMapping` | Verificado |
| `KeyMapping#isDown()` de Forge solo es cierto si el contexto de conflicto está activo (`IN_GAME` es falso con una pantalla abierta) | Parche de `KeyMapping` | Verificado |
| `MouseHandler` guarda su propio estado de botones (`activeButton`, `isLeftPressed`) y la rueda fraccionaria (`accumulatedScroll`) | Mapeos | Verificado |
| `glfwGetMouseButton` existe en LWJGL 3.3.1; `InputConstants.isKeyDown(long, int)` en Minecraft | Clase `GLFW`, mapeos | Verificado |
| `RenderSystem.isOnRenderThread()` existe | Mapeos | Verificado |
| `Minecraft#setScreen` llama a `KeyMapping.releaseAll()` (tras `MouseHandler#releaseMouse`) al **abrir** una pantalla; al cerrarla (`null`) no | Bytecode del Minecraft remapeado (T-2-05) | Verificado |
| Al perder el foco, `Minecraft#setWindowActive` solo guarda el estado; es `GameRenderer#render` quien llama a `pauseGame(false)` si `options.pauseOnLostFocus` está activo, y la pantalla de pausa pasa por `setScreen` → `releaseAll` | Bytecode (T-2-05) | Verificado |
| Con `pauseOnLostFocus` desactivado, Minecraft no suelta nada al perder el foco; GLFW envía la liberación de las teclas pulsadas al perder el foco | GLFW (`_glfwInputWindowFocus`), no comprobado en este commit de GLFW | Probable (M-10, etapa 5) |

### Decisión

**Política general: las fuentes se suman, cada una suelta solo lo suyo, y ante cualquier duda se suelta.**
Arcane Controller nunca cancela ni consume un evento del teclado o del ratón real, nunca llama a
`KeyMapping.releaseAll()` ni a `KeyMapping.set(key, …)` (que afectarían a lo que pulsa el teclado) y nunca emite
eventos de teclado: el mando no puede escribir en un campo de texto. (Matizado por TD-012: avisa a cinco mods con el
evento de Forge, solo en el juego sin pantalla.)

1. **Acciones digitales (`KeyMapping`): «O» lógico con propiedad.** Una acción está activa si la mantiene el
   teclado **o** el mando. Un registro puro en `core` (`PressLedger`) anota qué asignaciones pulsó el mando.
   - Al soltar el botón del mando: `setDown(false)` solo si el teclado o el ratón físicos no mantienen la tecla
     de esa asignación (`InputConstants.isKeyDown` o `glfwGetMouseButton`). Así, soltar R2 no suelta un clic
     izquierdo real, y soltar W no detiene un avance del mando (puntos 1 y 2 del requisito).
   - Si el teclado suelta una tecla que el mando mantiene, Minecraft la soltará; al principio del siguiente tick
     el mando la **reafirma** con `setDown(true)`, antes de que el juego la lea (**Probable**, prueba M-02).
   - **Excepción: las asignaciones en modo alternar** (agacharse y correr con «alternar») no se reafirman nunca,
     porque `setDown(true)` las invertiría en cada tick. Con ellas el mando solo actúa en el flanco de pulsar,
     como una tecla.
   - Los clics (`clickCount`) de ambas fuentes se suman: dos pulsaciones son dos acciones, igual que con dos
     teclas asignadas a lo mismo.
2. **Movimiento: el teclado tiene prioridad en cada tick.** Si tras `Input#tick` el teclado ya produce impulso
   (`forwardImpulse` o `leftImpulse` distintos de 0), el mando no toca el movimiento en ese tick. Si no, escribe
   el impulso analógico. Nada se suma ni se anula a medias, y cada tick se recalcula desde cero, así que no
   puede quedar un movimiento pegado.
3. **Cámara: se suman.** El ratón gira por `MouseHandler#turnPlayer` y el stick por `Entity#turn`; ambos son
   incrementos relativos, así que se suman sin saltos. `CameraMath` limita el tiempo de fotograma (tras una
   pausa o una carga) para que el stick nunca dé un giro brusco. Minecraft limita la inclinación vertical.
4. **Puntero en pantallas: dispositivo activo = el último que se movió.** `PointerArbiter` (puro) tiene dos
   estados, *Ratón* y *Mando*. Pasa a *Ratón* si la posición del ratón cambia sin que la haya puesto el mando;
   pasa a *Mando* cuando el stick supera la zona muerta o se pulsa la cruceta. En *Ratón*, el mando **no llama a
   `glfwSetCursorPos`**, así que nunca disputa el puntero. Los botones de clic del mando funcionan en ambos
   estados, en la posición actual del puntero.
   - Botones del ratón: el mando no emite pulsar ni soltar de un botón que el ratón físico mantiene, y todo
     botón que el mando pulse se suelta siempre (registro en `PressLedger`).
   - Rueda: la del ratón y la de L1/R1 son eventos discretos en el mismo hilo; no comparten estado. El mando
     emite pasos enteros (±1).
   - Campos de texto (JEI y otros): el mando no escribe nunca; con un campo enfocado, el mando solo puede
     quitarle el foco (Círculo) o cerrar la pantalla. El teclado escribe como siempre.
5. **Reinicio seguro («soltar todo y rearmar»).** Al perder el foco, abrir o cerrar una pantalla, desconectarse
   el mando, fallar el backend, recargar la configuración o salir del mundo, el mando suelta **solo lo suyo**
   (asignaciones y botones del ratón emitidos) y vacía `PressLedger`. Después, cada botón del mando necesita
   soltarse y pulsarse de nuevo para actuar (*rearme*): cerrar el inventario con R2 apretado no hace que se
   ponga a atacar solo. Además, en cada tick se comprueba que todo lo anotado en `PressLedger` corresponde a un
   botón que sigue apretado; si no, se suelta (red de seguridad contra teclas pegadas).
6. **Atajos de otros mods.** Las teclas de Blood Magic, Curios o las mochilas siguen su ruta normal: el mando no
   las intercepta. Si una de ellas abre una pantalla mientras el mando mantiene algo, se aplica el reinicio
   seguro del punto 5 (`ScreenEvent.Opening`).
7. **Un solo hilo.** Todo acceso a `KeyMapping`, `MouseHandler`, `Input`, GLFW y `PressLedger` ocurre en el hilo
   principal (eventos de tick, de render, de pantalla y de movimiento). Cada punto de entrada lo comprueba con
   `RenderSystem.isOnRenderThread()`: si no se cumple, registra un aviso y no hace nada (no lanza excepción). La
   recarga de configuración, que llega desde otro hilo, solo publica un objeto inmutable; el hilo principal lo
   aplica en el siguiente tick, junto con el reinicio seguro.
8. **Aislamiento de errores.** Cada manejador de evento envuelve su trabajo en un `try/catch`; un error
   desactiva el mando con reinicio seguro (TD-004, «fallar en cerrado»). Teclado y ratón no dependen de nada de
   esto.

### Componentes nuevos o ampliados

| Componente | Paquete | Qué hace | Pruebas |
| --- | --- | --- | --- |
| `PressLedger` | `core.binding` | Qué pulsó el mando; decide si soltar según el estado físico que se le pasa; lista de lo que hay que soltar en un reinicio | U-16 |
| `ButtonEdgeTracker` (ampliado) | `core.processing` | Rearme tras un reinicio | U-05, U-17 |
| `PointerArbiter` | `core.navigation` | Dispositivo activo del puntero | U-18 |
| `MovementMerger` | `core.processing` | Prioridad del teclado en el movimiento | U-19 |
| `InputSafety` | `client` | Reinicio seguro, comprobación por tick, guardia de hilo | M-01 a M-14 |

### Alternativas descartadas

- **Modo exclusivo** (al usar el mando se ignora el teclado, o al revés): más simple, pero obliga a cancelar
  eventos de entrada de Minecraft, rompería atajos de otros mods y deja al usuario sin teclado si algo falla.
- **Prioridad del mando en el movimiento** o suma de vectores: la suma hace que W y el stick hacia atrás se
  anulen de forma confusa; la prioridad del mando dejaría el teclado inutilizable con un stick con deriva.
- **Arbitrar la cámara** (solo una fuente a la vez): innecesario, porque las dos son incrementos y se suman sin
  saltos.

- Evidencia y fuentes: las de TD-004 (parches de `KeyMapping`, `ToggleKeyMapping` y `MouseHandler` de
  `forge-1.20.1-47.4.28-userdev.jar`; mapeos de Mojang 1.20.1; `lwjgl-glfw-3.3.1.jar`).
- Consecuencias: más estado en `core` (probado con JUnit) y una comprobación barata por tick. El `releaseAll`
  de Minecraft al abrir pantallas y el orden `ClientTickEvent` START → `handleKeybinds` están **Verificados** en
  el bytecode (T-2-05); la reafirmación en juego y la detección del movimiento real del ratón siguen **Pendiente
  de prueba** (M-01 a M-14). El reinicio seguro del punto 5 sigue siendo necesario: el `releaseAll` de Minecraft
  no vacía `PressLedger` ni cubre la pérdida de foco con `pauseOnLostFocus` desactivado.

## TD-006. Entorno de compilación

- Estado: **Aprobada** por el usuario el 2026-12-15 (plan de la etapa 2: dependencias de compilación y pruebas,
  licencia y lectura de `.minecraft` por ForgeGradle).
- Fecha: 2026-12-15
- Contexto: la etapa 2 necesita un proyecto Gradle que compile contra Forge 1.20.1-47.4.28 con Java 17, mapeos
  oficiales de Mojang con Parchment, los tres AT de TD-004 y JUnit 5 para `core/`, sin Gradle global.
- Alternativas: generar el proyecto a mano (más riesgo de errores en la configuración de ForgeGradle) o partir del
  MDK oficial; mapeos `official` solos (parámetros sin nombre) o con Parchment; JUnit 5 o 6 (el manifiesto pide 5).
- Decisión:

| Elemento | Valor | Comprobación |
| --- | --- | --- |
| Plantilla | MDK oficial `forge-1.20.1-47.4.28-mdk.zip` (114 861 B), sin los ejemplos `com.example` | SHA-1 `eee9145e892bb5ca5fe72323bd81c8522c53417f` = `.sha1` del maven de Forge |
| Gradle | Wrapper del MDK: `gradle-wrapper.jar` = wrapper oficial de Gradle 8.1.1 (SHA-256 `ed2c26eb…`); distribución **Gradle 8.8**, fijada con `distributionSha256Sum=a4b41586…` | Sumas publicadas en `services.gradle.org` |
| ForgeGradle | `[6.0,6.2)` del MDK; resuelve **6.0.54**, la última 6.x del maven de Forge el 2026-12-15 | `maven-metadata.xml` de ForgeGradle y registro de Gradle |
| Mapeos | `parchment` / **`2023.09.03-1.20.1`** (última release de Parchment para 1.20.1) sobre los oficiales de Mojang | `maven.parchmentmc.org/org/parchmentmc/data/parchment-1.20.1/maven-metadata.xml` |
| Plugin Parchment | `org.parchmentmc.librarian.forgegradle` **1.2.0** (fijado, sin `1.+`) | Maven de Parchment; requiere FG ≥ 5.1.20 y Gradle ≥ 7.1.1 (docs de Parchment) |
| Java | Toolchain 17 del MDK; `org.gradle.java.installations.auto-download=false`, así que foojay no descarga un JDK y se usa el de `JAVA_HOME` (Microsoft OpenJDK 17.0.21.1) | — |
| Pruebas | **JUnit 5.14.5** (BOM `org.junit:junit-bom`, `junit-jupiter`, `junit-platform-launcher` 1.14.5), solo en `testImplementation`/`testRuntimeOnly`: no van en el JAR del mod | Maven Central |
| Paquete | `com.arcanecontroller` (fija el provisional de TD-004); `mod_group_id` igual | — |
| Metadatos | `mod_version=0.1.0`, `mod_authors=juanaviles-byte`, `mod_license=Sin licencia (uso gratuito)` (decisión del usuario; el campo es obligatorio en `mods.toml`) | — |
| Ejecuciones | Solo `client` (se quitan `server`, `gameTestServer` y `data` del MDK, y `maven-publish`) | — |
| AT | `accessTransformer = file('src/main/resources/META-INF/accesstransformer.cfg')`; el archivo va en el JAR en `META-INF/` | Documentación de Forge 1.20.x y comentario del MDK |

- Lectura de `.minecraft` por ForgeGradle: **Verificado** en el código de ForgeGradle (rama `FG_6.0`):
  `DownloadAssets` copia los objetos de `%APPDATA%\.minecraft\assets\objects` y `DownloadFileFunction` el
  `versions\1.20.1\1.20.1.jar` si existen y su SHA-1 coincide, en lugar de descargarlos. Solo lee; no escribe en
  `.minecraft`. El usuario **lo permitió** el 2026-12-15. El resto de lo que se descarga va a `~/.gradle`.
- Consecuencias: dos dependencias de compilación y pruebas nuevas (Librarian y JUnit), aprobadas; ninguna en el
  JAR del mod. La caché de Gradle (`C:\Users\PC\.gradle`) ocupa varios GB tras la primera preparación. Un cambio de
  versión de cualquiera de estos elementos se registra aquí antes de hacerlo.

## TD-007. Detección del mando, diagnóstico y configuración mínima (etapa 3)

- Estado: **Aprobada** por el usuario el 2026-12-15 (plan de la etapa 3; etapa 3 aprobada el mismo día, solo Bluetooth).
- Fecha: 2026-12-15
- Contexto: la etapa 3 tiene que reconocer el DS4, gestionar conexiones y desconexiones y dejar en `latest.log` el
  estado de ejes y botones, sin bloquear el hilo principal y sin impedir el arranque si el mando falta o falla
  (TD-002, TD-004, TD-005). Las pruebas T-3-03, T-3-09 y U-15 necesitan activar un volcado, simular un fallo y
  forzar la lectura con otro mod de mando presente.
- Alternativas para activar el volcado y el fallo simulado: propiedades de la JVM (`-D…`, obligan a reiniciar el
  juego en cada prueba y en TLauncher son incómodas); una tecla de depuración registrada (aparece en la lista de
  controles y hay que asignarla); **una configuración de cliente mínima con `ForgeConfigSpec`** (el mecanismo ya
  elegido en TD-004 para la etapa 7; Forge la recarga al editar el archivo).
- Decisión:

| Elemento | Valor |
| --- | --- |
| Configuración | `arcanecontroller-client.toml` (tipo `CLIENT`), registrada en el constructor del mod con `ModLoadingContext#registerConfig`. Claves: `diagnostics.dumpState` (falso), `debug.simulateBackendFailure` (falso), `compat.forceEnable` (falso), `compat.extraControllerModIds` (vacía). Se crece en la etapa 7 |
| Hilos | La recarga (`ModConfigEvent.Reloading`, hilo del vigilante) solo publica un objeto inmutable en una referencia `volatile`; el hilo principal lo lee |
| Sondeo | Sin mando: `glfwJoystickPresent` de los 16 huecos cada **1 s**. Con mando: `glfwGetGamepadState` en cada fotograma (`RenderTickEvent` START); `false` = desconectado |
| Selección | Cualquier joystick que GLFW trate como gamepad; se prefiere un DS4 (VID `054C`, PID `05C4`/`09CC`/`0BA0`), después el hueco menor; el elegido se mantiene mientras siga presente; más de un gamepad → aviso de duplicado. Un joystick que no es gamepad se registra (GUID y nombre) y se ignora |
| GUID | Formatos de la `glfw.dll` de Minecraft (**Verificado**): `03000000VVvv0000PPpp000000000000` (DirectInput, VID/PID en little endian), `05000000…` (sin VID/PID), `78696e707574…` («xinput») |
| Congelación | Sin ningún cambio de ejes ni botones durante **60 s** con el mando conectado y la ventana con foco → un aviso por episodio; el primer cambio posterior lo anuncia |
| Fallo | Toda excepción o `LinkageError` del backend se registra una vez con su traza, el estado pasa a *Fallo* y no se vuelve a llamar a GLFW hasta reiniciar el juego |
| Sin foco | Se sigue sondeando la conexión, pero se ignoran ejes y botones y se vacían los flancos |
| Otro mod de mando | `controllable` o `controlify` (o un modid extra de la configuración) cargado → no se llama nunca a GLFW, aviso en el registro; `compat.forceEnable` lo anula |
| Registro | Límite de frecuencia por clave (`core.diag.LogThrottle`); con el volcado activo, una línea por tick como máximo y solo si cambia un botón o un eje se mueve al menos **0,05** desde la última línea (ejes mostrados con dos decimales). La recarga de la configuración solo se registra si cambia algún valor |
| Mando sin datos | Un gamepad recién detectado no cuenta como conectado hasta que envía datos reales: con los 6 ejes a menos de 0,01 y ningún botón (`core.device.SignalCheck`) se registra una vez «no recibe datos» y no se usa. Un DS4 real en reposo da los gatillos a −1 |

- Evidencia y fuentes: bytecode de `lwjgl-glfw-3.3.1.jar` (funciones de joystick y `GLFWGamepadState.create()`),
  cadenas de `glfw.dll` de `lwjgl-glfw-3.3.1-natives-windows.jar`, bytecode del Forge remapeado
  (`TickEvent`, `Minecraft#isWindowActive`, `RenderSystem#isOnRenderThread`, `ForgeConfigSpec.Builder`), `fmlcore`
  (`ModLoadingContext#registerConfig`, `ModList#isLoaded`) y la fuente `ModStateProvider.java` de Forge 47.4.28
  (la configuración `CLIENT` se carga en `CONFIG_LOAD`, antes de `FMLClientSetupEvent`).
- Consecuencias: el HUD de conexión queda para una etapa posterior (aviso solo en el registro). La primera llamada a
  GLFW inicializa los joysticks y puede tardar; se mide y se registra: **114 a 137 ms** en cuatro arranques, una
  sola vez por sesión (**Verificado**, `latest.log`).

### Hallazgos de las pruebas de la etapa 3 (2026-12-15) y ajustes

| Hallazgo | Estado | Ajuste |
| --- | --- | --- |
| Con el DS4 **emparejado por Bluetooth y apagado** al iniciar el juego, GLFW lo da como gamepad presente con todos los ejes a 0 y sin botones. Causa: `_glfwDetectJoystickConnectionWin32` enumera DirectInput con `DIEDFL_ALLDEVICES`, que incluye dispositivos emparejados no conectados (fuente `src/win32_joystick.c` del commit `97da62a0` de LWJGL-CI/glfw). Al encenderlo, o bien el mismo hueco empieza a enviar datos, o GLFW lo cierra y lo vuelve a abrir | Verificado (fuente de GLFW y dos arranques con el mando apagado) | `SignalCheck` y estado «sin datos» en `ControllerService` (U-24). Sin el ajuste, los gatillos a 0 equivaldrían a «medio apretados» y en la etapa 5 podrían disparar acciones solos |
| En reposo, los sticks del DS4 oscilan unas centésimas: el volcado con paso de 0,02 escribía varias líneas por segundo | Verificado (T-3-03) | Umbral de 0,05 respecto a la última línea escrita |
| Al crearse `arcanecontroller-client.toml` por primera vez, Forge lo corrige y lo recarga varias veces sin cambios | Verificado (`latest.log`) | La recarga solo se registra si cambia algún valor |
| `latest.log` se escribe en la codificación del sistema (cp1252): las tildes y «» se ven mal en una consola UTF-8, bien en el Bloc de notas | Verificado | Ninguno (lo decide la configuración de registro de Minecraft) |
| Mantener PS 20 s con el juego abierto no produjo ninguna desconexión: el mando siguió enviando datos (el usuario no confirmó si se apagó la luz) | Pendiente de prueba | La desconexión se probó apagando el Bluetooth del PC (T-3-04) |

## TD-008. Movimiento, cámara y saltar, agacharse y correr (etapa 4)

- Estado: **Aprobada** por el usuario el 2026-12-15 (plan de la etapa 4); etapa 4 aprobada el 2026-12-16.
- Fecha: 2026-12-15
- Contexto: la etapa 4 pide movimiento omnidireccional, cámara, sensibilidad configurable, zonas muertas, inversión
  de ejes, y saltar, agacharse y correr, respetando TD-004, TD-005 y TD-007 (actuar solo si
  `ControllerService#isLive()`).
- Alternativas para saltar, agacharse y correr: escribir `Input#jumping` y `Input#shiftKeyDown` directamente en
  `MovementInputUpdateEvent` (más simple, pero no respeta el modo alternar, no lo ven los mods que leen la
  `KeyMapping`, y correr no se puede hacer así porque `LocalPlayer` lee `keySprint.isDown()` directamente), o
  **pulsar las `KeyMapping` como el teclado** (TD-004).
- Decisión:
  - Saltar, agacharse y correr pasan por `KeyMapping` (`keyJump`, `keyShift`, `keySprint`). Para hacerlo con la
    seguridad de TD-005 se **adelantan a esta etapa**, reducidas a esos tres botones, dos piezas previstas para la
    etapa 5: `core.binding.PressLedger` (U-16, sin la parte de los botones del ratón) y el rearme de
    `ButtonEdgeTracker` (U-17).
  - Asignación fija en esta etapa: **Cruz = saltar, L3 = correr, R3 = agacharse** (la reasignación llega en la
    etapa 7).
  - Movimiento: `MovementInputUpdateEvent`; el teclado tiene prioridad (TD-005, punto 2); el frenado al agacharse
    se aplica a mano con la misma fórmula que `LocalPlayer#aiStep`, **Swift Sneak incluido**.
  - Cámara: `Entity#turn` en `RenderTickEvent` START, en grados por segundo multiplicados por el tiempo real del
    fotograma (limitado a 0,1 s) y divididos por el factor 0,15 de `Entity#turn`.
  - El mando solo actúa en el juego si `isLive()`, la ventana tiene el foco, no hay pantalla abierta y hay jugador.
    Al dejar de cumplirse, suelta lo suyo y rearma los botones.
  - Configuración nueva en `arcanecontroller-client.toml`, recargable con el juego abierto: `movement.deadzone`
    (0,15), `camera.deadzone` (0,12), `camera.horizontalSpeed` (240 °/s), `camera.verticalSpeed` (160 °/s),
    `camera.responseExponent` (2,0), `camera.invertX`/`invertY` (falso), `sticks.outerDeadzone` (0,95).

### Hechos verificados en el bytecode (Forge remapeado de `build/fg_cache`, `javap -p` y `-c`)

| Miembro | Hallazgo | Estado |
| --- | --- | --- |
| `MovementInputUpdateEvent#getInput()` | Público; lo lanza `ForgeHooksClient.onMovementInputUpdate` en `LocalPlayer#aiStep` justo después de `Input#tick(isMovingSlowly(), f)` y antes del ×0,2 por usar un objeto | Verificado |
| `Input`: `forwardImpulse`, `leftImpulse`, `up`, `down`, `left`, `right`, `jumping`, `shiftKeyDown` | Campos públicos | Verificado |
| Frenado al agacharse | `f = Mth.clamp(0.3f + EnchantmentHelper.getSneakingSpeedBonus(this), 0, 1)`; `getSneakingSpeedBonus(LivingEntity)` es público y estático: Swift Sneak se replica exactamente | Verificado |
| `LocalPlayer#isMovingSlowly()` | `isCrouching() \|\| isVisuallyCrawling()`; `isCrouching()` lee el campo `crouching`, calculado antes de `Input#tick` en el mismo `aiStep`: en el evento da el mismo valor que recibió `Input#tick` | Verificado |
| Correr | `LocalPlayer#aiStep` lee `options.keySprint.isDown()`; empezar a correr exige `forwardImpulse ≥ 0,8` (`hasEnoughImpulseToStartSprinting`) | Verificado |
| `KeyboardInput#tick` | `jumping = keyJump.isDown()`, `shiftKeyDown = keyShift.isDown()`; con `isMovingSlowly` multiplica los impulsos por `f` | Verificado |
| `Entity#turn(double, double)` | Público; multiplica ambos ángulos por `0.15f`, limita la inclinación a [-90, 90] y corrige `xRotO`/`yRotO` con el mismo incremento | Verificado |
| `ToggleKeyMapping#setDown(boolean)` | En modo alternar, `setDown(true)` invierte el estado y `setDown(false)` no hace nada. `keyShift` usa `Options#toggleCrouch()` y `keySprint` `Options#toggleSprint()` (públicos; `OptionInstance#get()`) | Verificado |
| `KeyMapping#setDown`, `#isDown`, `#getKey`; campo `clickCount` (público por el AT) | Públicos | Verificado |
| `InputConstants.isKeyDown(long, int)`, `InputConstants.Key#getType()`/`#getValue()`, `Type.KEYSYM/SCANCODE/MOUSE`; `MouseHandler#isLeftPressed()`/`isMiddlePressed()`/`isRightPressed()`; `Minecraft#getWindow()` y `Window#getWindow()`; campos `screen`, `player`, `options`, `mouseHandler` de `Minecraft` | Públicos | Verificado |

- Evidencia y fuentes: `javap -p` y `javap -c` sobre
  `build/fg_cache/.../forge-1.20.1-47.4.28_mapped_parchment_2023.09.03-1.20.1.jar` (`LocalPlayer`, `KeyboardInput`,
  `Input`, `Entity`, `ToggleKeyMapping`, `KeyMapping`, `Options`, `MouseHandler`, `InputConstants`,
  `EnchantmentHelper`, `MovementInputUpdateEvent`).
- Consecuencias: `PressLedger` y el rearme se completan en la etapa 5 (botones del ratón y resto de acciones). Los
  valores por defecto resultaron cómodos en las pruebas (T-4-01 a T-4-06; el usuario no pidió cambios). Que el giro
  no dependa de los FPS está **Verificado** (T-4-04, 30 y 60 FPS).
- Hallazgo (T-4-05): Forge solo recarga la configuración si el archivo se **modifica**. Una herramienta que lo
  sustituye por otro (`sed -i`, renombrar) no dispara la recarga; el Bloc de notas sí.

## TD-009. Acciones del juego: gatillos, rueda, asignaciones y capas (etapa 5)

- Estado: **Aprobada** por el usuario el 2026-12-16 (plan de la etapa 5); etapa 5 aprobada el 2026-12-16.
- Fecha: 2026-12-16
- Contexto: la etapa 5 pide atacar, usar, cambiar de objeto y las acciones habituales con el esquema de TD-004 y la
  convivencia de TD-005. Hay que elegir cómo emitir R2/L2 (atacar/usar) y R1/L1 (ranuras), y permitir asignar un
  botón a una tecla de otro mod (T-5-07, U-11) antes de la pantalla de configuración de la etapa 7.
- Alternativas para R2/L2:
  - **Ratón emulado** (`MouseHandler#onPress`, AT). Es la ruta del ratón con `InputEvent.MouseButton`, pero:
    - por dentro llama a `KeyMapping.set(botón, …)`, que TD-005 prohíbe porque afecta a lo que mantiene el
      dispositivo físico;
    - escribe `isLeftPressed`/`isRightPressed`, que es lo que usa `KeyMappingDriver` para saber si el ratón real
      mantiene la tecla: el ataque podría quedarse pegado;
    - no se puede reafirmar por tick, porque cada llamada es un clic (`KeyMapping.click`).
  - **`KeyMapping`** (`keyAttack`/`keyUse`): la misma vía que saltar, correr y agacharse (TD-008). Sigue la tecla que
    el jugador asigne a «atacar»/«usar» y admite la reafirmación por tick.
- Decisión:
  - **R2 = `key.attack`, L2 = `key.use` por `KeyMapping`.** Los gatillos pasan a botones con `TriggerProcessor`
    (histéresis 0,5/0,4) en `ControllerService`: bits 15 (L2) y 16 (R2) de `ButtonEdgeTracker`, con el mismo rearme
    que los botones (`core.model.DigitalInput`).
  - **R1/L1 = rueda** por `MouseHandler#onScroll` (AT). Una pulsación = una ranura con cualquier sensibilidad de la
    rueda (`core.binding.ScrollStep`). R1 = ranura siguiente = desplazamiento negativo.
  - **Asignaciones como texto** en `arcanecontroller-client.toml`: listas `bindings.game` y `bindings.screen` con
    líneas `BOTÓN=acción`, interpretadas por `BindingParser` (puro).
    - Acciones: el nombre de cualquier `KeyMapping` (`key.jump`, teclas de otros mods), `hotbar.next`,
      `hotbar.previous`, `pause` y `close`.
    - Con una pantalla abierta solo vale `close` (equivale a Esc); el resto de la capa de pantallas llega en la
      etapa 6. Perfiles y pantalla propia, en la etapa 7.
  - **`PressLedger` por modos:**
    - `HOLD`: se reafirma por tick.
    - `TOGGLE`: agacharse/correr en modo alternar.
    - `PULSE`: solo flancos, sin reafirmar; no emite lo que el dispositivo físico ya mantiene. Sirve para los botones
      del ratón (etapa 6) y para las `ToggleKeyMapping` de otros mods, cuyo modo no se puede leer.
  - **`InputSafety` con capas** (ninguna / juego / pantalla). Cada cambio suelta lo del mando y rearma; un cambio de
    asignaciones también.

### Hechos verificados en el bytecode (Forge remapeado de `build/fg_cache`, `javap -p` y `-c`)

| Miembro | Hallazgo | Estado |
| --- | --- | --- |
| `Minecraft#handleKeybinds` | `keyAttack.consumeClick()` → `startAttack()`; `continueAttack(screen == null && keyAttack.isDown() && mouseHandler.isMouseGrabbed())`; `keyUse.consumeClick()` → `startUseItem()` y repetición con `keyUse.isDown()` y `rightClickDelay == 0`; `releaseUsingItem` si `!keyUse.isDown()`; `keyPickItem`, `keyDrop`, `keySwapOffhand`, `keyInventory`, `keyChat`, `keyTogglePerspective` por `consumeClick()` | Verificado |
| `ForgeHooksClient.onClickInput` (`InputEvent.InteractionKeyMappingTriggered`) | Se llama dentro de `startAttack`, `startUseItem` y `pickBlock`: también con el mando | Verificado |
| `MouseHandler#onPress` en el juego | Escribe `isLeftPressed`/`isRightPressed`, llama a `KeyMapping.set(botón, …)` y `KeyMapping.click(botón)` | Verificado |
| `MouseHandler#onScroll(long, double, double)` (público por el AT) | Ignora otra ventana; `d = (discreteMouseScroll ? signum(y) : y) × mouseWheelSensitivity`; en el juego acumula en `accumulatedScroll` (**compartido con la rueda real**; corrige TD-005, punto 4), y con parte entera ≠ 0 lanza `ForgeHooksClient.onMouseScroll` y después `Inventory#swapPaint(n)` (positivo = ranura anterior) o, en espectador, el menú o la velocidad de vuelo | Verificado |
| `Options#mouseWheelSensitivity()`, `#discreteMouseScroll()`, campo `keyMappings` | Públicos | Verificado |
| `RegisterKeyMappingsEvent#register(KeyMapping)` | Añade la tecla a `Options#keyMappings` (`ArrayUtils.add`): las teclas de los mods se encuentran por `KeyMapping#getName()` | Verificado |
| `Minecraft#pauseGame(boolean)` | Público; Esc en el juego llama a `pauseGame(F3 pulsada)` (`KeyboardHandler`) | Verificado |
| `Screen#keyPressed` | Esc: `if (shouldCloseOnEsc()) onClose()`; ambos públicos | Verificado |
| `Gui` (lista de jugadores) | Se muestra con `keyPlayerList.isDown()` salvo en un servidor local con un solo jugador y sin marcador | Verificado |
| `ToggleKeyMapping` | Campo `needsToggle` privado: el modo de una tecla alternable de otro mod no se puede leer | Verificado |
| Nombres de las `KeyMapping` vanilla | `key.attack`, `key.use`, `key.drop`, `key.swapOffhand`, `key.inventory`, `key.pickItem`, `key.chat`, `key.playerlist`, `key.togglePerspective`, `key.jump`, `key.sprint`, `key.sneak`, `key.advancements`… (constantes de `Options`) | Verificado |

- Evidencia y fuentes: `javap -p` y `javap -c` sobre
  `build/fg_cache/.../forge-1.20.1-47.4.28_mapped_parchment_2023.09.03-1.20.1.jar` (`Minecraft`, `MouseHandler`,
  `KeyboardHandler`, `KeyMapping`, `ToggleKeyMapping`, `Options`, `Screen`, `Gui`, `Inventory`,
  `RegisterKeyMappingsEvent`).
- Consecuencias:
  - Un mod que solo escuche el evento crudo `InputEvent.MouseButton` en el juego no verá R2/L2 (**Hipótesis**,
    pruebas en E-AV, etapa 8). Los que leen `keyAttack`/`keyUse` o `InteractionKeyMappingTriggered`, sí.
  - Rueda (**Probable**): con paso discreto y una sensibilidad mayor que 1, una pulsación avanza lo que una muesca;
    con un resto fraccionario de la rueda real, una pulsación puede avanzar 2 ranuras. Con los valores por defecto
    (1,0, sin paso discreto) avanza exactamente una.
  - Una tecla de otro mod con modificador (p. ej. Mayús + X) solo cuenta como mantenida si el modificador físico
    está pulsado (`KeyMapping#isDown` de Forge); sus clics (`consumeClick`) no lo exigen (**Verificado** en el
    bytecode; el efecto en cada mod es **Hipótesis**).
  - La lista de jugadores no aparece en un mundo de un jugador, igual que con Tab.

### Esquema por defecto acordado con el usuario (2026-12-16) y teclas de los mods

El usuario pidió quitar del mando lo que se hace bien con el teclado (chat, lista de jugadores, elegir bloque) y usar
esos botones para sus mods. Nombres leídos (solo lectura, con permiso del usuario) de `options.txt` de la instancia
`versions\AV`. Cómo lee cada mod su tecla, comprobado con `javap -c` sobre los JAR de esa instancia:

| Botón | Acción | Cómo la lee el mod | Estado con el mando |
| --- | --- | --- | --- |
| Cruceta ↓ | `key.irons_spellbooks.spellbook_cast` | `ExtendedKeyMapping#consume()` (subclase de `KeyMapping` que sobrescribe `setDown` y `consumeClick`) en `ClientTickEvent` (`ClientInputEvents#handleKeybinds`) | Probable |
| Cruceta ← (mantener) + R1/L1 | `key.irons_spellbooks.spell_bar_modifier` | `isDown()` en `handleKeybinds`; `clientMouseScrolled` intercepta `InputEvent.MouseScrollingEvent` (la rueda del mando la lanza) | Probable |
| Share | `key.sophisticatedbackpacks.open_backpack` | `consumeClick()` en `ClientTickEvent` (`KeybindHandler#handleKeyInputEvent`) | Probable |
| Panel táctil | `gui.xaero_open_map` | `consumeClick()` en `ControlsHandler#onKeyInput` de Xaero's World Map (no se localizó quién lo llama) | Probable |
| Cruceta → | Libre, reservada para Ars Nouveau | `KeyHandler#keyEvent(InputEvent.Key)` compara el **código de la tecla física** con `NEXT_SLOT`/`PREVIOUS_SLOT` | **Incompatible confirmado** por la vía genérica (el mando no emite eventos de teclado, TD-005); requiere un módulo de `compat` (etapa 8, con aprobación) |
| L2 | `key.use` | Ars Nouveau lanza su hechizo al usar el libro | Probable |
| PS | Libre | — | — |

- Chat, lista de jugadores y elegir bloque salen del esquema por defecto; siguen en el teclado y se pueden asignar en
  `bindings.game`.
- **Panel táctil** (`DigitalInput.TOUCHPAD`, bit 17): GLFW no lo incluye en el estado de gamepad. Se lee del botón en
  bruto 13 (`glfwGetJoystickButtons`; orden de DirectInput del DS4) solo en huecos con un DS4 reconocido por VID/PID.
  **Probable**; prueba T-5-12.
- Sin esos mods (E-DEV), sus botones no hacen nada y el registro avisa una vez por tecla.
- Mochilas: Sophisticated Backpacks y Traveler's Backpack usan la misma tecla (B). El usuario decidió quedarse con
  Sophisticated y quitar Traveler's de su instancia (lo hace él). Ningún mod de la lista declara dependencia de
  `travelersbackpack` (`mods.toml` de los 54 JAR, Verificado); al quitarlo desaparecen del mundo sus mochilas **y su
  contenido**, así que antes hay que vaciarlas y hacer una copia del mundo.

### Hallazgo de las pruebas (M-11, 2026-12-16): el DS4 apagado por Bluetooth se queda «congelado»

- **Verificado** (M-11): al apagar el DS4 con PS, GLFW **no** informa de desconexión. Sigue presente y
  `glfwGetGamepadState` devuelve su último estado sin cambios: con el stick y R2 mantenidos, el jugador siguió
  avanzando y atacando. Ya figuraba como «Pendiente de aclarar» en TD-007 (mantener PS 20 s no desconectaba).
- Corrección (`c0b91db`): un segundo `StallDetector` con umbral de **1 s**. Si ningún eje ni botón cambia en ese
  tiempo, `ControllerService` sustituye la lectura por un estado en reposo (sticks centrados, gatillos sueltos, sin
  botones). Los flancos de soltar llegan a las acciones, y el movimiento y la cámara se detienen. Al primer cambio
  real, la lectura vuelve a ser la del mando y la pulsación que lo despierta no se pierde (no hay rearme). Registro:
  «Mando: sin ningún cambio en 1000 ms (¿apagado?)…» y «Mando: vuelve a enviar datos».
- Por qué no hay falsos positivos (**Verificado** en M-11): un DS4 encendido varía siempre unas milésimas en los
  sticks. Ni con el stick a fondo 15 s ni con el mando quieto sobre la mesa 5 s se disparó la detección. Si alguna
  vez se dispara con el mando encendido, el efecto es inocuo: soltar hasta el siguiente cambio.
- Pendiente: por qué pulsar S no detuvo al jugador mientras el mando estaba congelado. Con el teclado moviendo,
  `MovementMerger` cede al teclado; el usuario dijo que siguió avanzando. Con la corrección ya no se puede
  reproducir. Se revisará en la etapa 8 si reaparece.

## TD-010. Inventario e interfaz: puntero, clics, salto entre ranuras y cursor libre (etapa 6)

- Estado: **Aprobada** por el usuario el 2026-12-16 (plan de la etapa 6), con el cuarto AT (`slotClicked`); etapa 6
  aprobada el 2026-12-22.
- Fecha: 2026-12-16
- Contexto: la etapa 6 pide navegar por inventarios y menús con el mando. Hasta ahora, con una pantalla abierta, el
  mando solo cerraba (`close`). TD-004 fija la vía: puntero real por `glfwSetCursorPos`, clics y rueda por
  `MouseHandler#onPress/onScroll` y salto entre ranuras con `GridNavigator`. TD-005, punto 4, fija `PointerArbiter`.
  Además, la rueda de hechizos de Iron's Spells se maneja con el ratón sin pantalla abierta.
- Decisión:
  - **Capa de pantalla** (esquema por defecto en `DefaultBindings.SCREEN`):

    | Control | Acción |
    | --- | --- |
    | Stick izquierdo | Mover el puntero (`glfwSetCursorPos` por fotograma, solo en el estado *Mando* de `PointerArbiter`) |
    | Stick derecho (eje Y) | Desplazar (`onScroll`, frecuencia proporcional a la inclinación, `screen.scrollRate`) |
    | Cruz / Cuadrado | Clic izquierdo / derecho (`onPress`, `PressLedger` en modo PULSE; mantener + mover = arrastrar) |
    | Triángulo | Mover pila: `slotClicked(ranura bajo el puntero, índice, 0, QUICK_MOVE)` (AT 4) |
    | Cruceta | Saltar a la ranura vecina (`AbstractContainerScreen`) o al botón vecino (resto de pantallas) |
    | L1 / R1 | Rueda una muesca arriba / abajo |
    | Círculo / Options | Cerrar (como Esc) |

  - Acciones nuevas (solo en la capa de pantalla): `mouse.left`, `mouse.right`, `quick_move`, `scroll.up`,
    `scroll.down` y `navigate.up/down/left/right`. Los sticks son fijos hasta la etapa 7.
  - Si la cruceta movió el puntero en un tick, los clics de ese tick esperan al siguiente: el callback de posición de
    GLFW llega en el `glfwPollEvents` del final del fotograma.
  - Botones del ratón emitidos: estado físico con `glfwGetMouseButton`; el mando no pulsa un botón que el ratón real
    mantiene y suelta siempre lo que pulsó (reinicio seguro).
  - **Campos de texto**: el mando nunca emite eventos de teclado, así que no puede escribir. Círculo cierra como Esc
    (también con el chat o un buscador enfocados); un clic con Cruz fuera del campo le quita el foco. No hace falta
    `TextFieldGuard`.
  - **Cursor libre sin pantalla** (capa de juego, sin pantalla, con jugador y `!MouseHandler#isMouseGrabbed()`): es
    el caso de la rueda de Iron's Spells y de cualquier menú radial que suelte el ratón.
    - La cámara del mando no gira, igual que el ratón.
    - El stick derecho coloca el puntero en *centro + dirección × radio* (radio = 0,3 × min(ancho, alto) de la
      ventana; `RadialPointer`). Al soltar el stick, el puntero se queda donde estaba.
  - **Esquema del juego** (decisión del usuario): `TOUCHPAD=key.irons_spellbooks.spell_wheel` (mantener el clic del
    panel, elegir con el stick derecho, soltar) y `PS=gui.xaero_open_map`. La posición del dedo sobre el panel táctil no
    llega por GLFW; leerla exigiría una biblioteca nativa nueva, y no se hace.
  - GLFW sigue solo en `GlfwControllerBackend`, que implementa además `PointerBackend` (`setCursorPos`,
    `isMouseButtonDown`).
  - **AT 4** (aprobado por el usuario el 2026-12-16):
    `public net.minecraft.client.gui.screens.inventory.AbstractContainerScreen m_6597_(...)V # slotClicked`.
    - Por qué: `Screen.hasShiftDown()` lee la tecla física, y el mando no emite teclado.
    - Alternativa descartada: `MultiPlayerGameMode#handleInventoryMouseClick`, que es pública pero no sirve en el
      inventario creativo, que sobrescribe `slotClicked`.

### Hechos verificados en el bytecode (Forge remapeado de `build/fg_cache`, `javap -p` y `-c`)

| Miembro | Hallazgo | Estado |
| --- | --- | --- |
| `MouseHandler#onPress` con pantalla | `ForgeHooksClient.onMouseButtonPre/Post`; `Screen#mouseClicked`/`mouseReleased` (eventos de pantalla de Forge) en `xpos × guiScaledWidth / screenWidth`; anota `activeButton` y `mousePressedTime`; solo toca `KeyMapping` e `isLeftPressed` si, tras el clic, ya no hay pantalla y el clic no se consumió | Verificado |
| `MouseHandler#onMove` (privado) | Lo llama el callback de posición de GLFW; actualiza `xpos`/`ypos`, `mouseMoved` y, con un botón activo, `mouseDragged` | Verificado |
| `MouseHandler#releaseMouse` | `xpos = screenWidth/2` y `InputConstants.grabOrReleaseMouse` (posición del cursor en coordenadas de `Window#getScreenWidth/Height`) | Verificado |
| `MouseHandler#onScroll` con pantalla | `Screen#mouseScrolled` en la posición del puntero, con los eventos de Forge | Verificado |
| `Screen.hasShiftDown()` | `InputConstants.isKeyDown` (tecla física); `AbstractContainerScreen` decide `QUICK_MOVE` con ella | Verificado |
| `AbstractContainerScreen` | `getGuiLeft/Top`, `getMenu`, `getSlotUnderMouse` públicos; `slotClicked` protegido; `CreativeModeInventoryScreen` lo sobrescribe; `selectTab` del creativo es privado (pestañas con un clic) | Verificado |
| `AbstractWidget` | `getX/getY/getWidth/getHeight/isActive`, `visible` públicos; `Screen#children()` público | Verificado |
| `InputConstants` | `PRESS`, `RELEASE`, `MOUSE_BUTTON_LEFT/RIGHT/MIDDLE` públicos | Verificado |
| Iron's Spells 3.16.4, `SpellWheelOverlay` | `open()` → `releaseMouse()`; `close()` → `makeSelection` + `grabMouse()`; elige por el ángulo de `xpos/ypos` respecto a (`screenWidth/2`, `screenHeight/2`); a menos de 65 px conserva la selección; se cierra si hay pantalla o el ratón está capturado. La tecla `spell_wheel` (`ExtendedKeyMapping`, `IN_GAME`): `consume()` abre, `isDown()` falso cierra | Verificado (JAR del usuario, solo lectura) |
| Mouse Tweaks 2.25.1 | Escucha `ScreenEvent.MouseButtonPressed/Released/Dragged.Pre` y `MouseScrolled.Post`; sus funciones con Mayúsculas leen la tecla física | Verificado |
| JEI 15.75, Sophisticated Core/Backpacks | Clics por los eventos de pantalla; algunas funciones leen `hasShiftDown`/`hasControlDown` | Verificado |

- **Verificado** (T-6-01, 2026-12-16): `glfwSetCursorPos` actualiza `MouseHandler#xpos/ypos` en Windows (registro:
  «MouseHandler ve la posición puesta por el mando… funciona»). No hace falta el AT de `onMove`.
- Hallazgos de las pruebas (2026-12-22):
  - Las pestañas del creativo no son widgets. Se añaden como destinos de la cruceta con la fórmula de su
    `getTabX/Y` privado: 27 × columna, o `getXSize() − 27 × (7 − columna) + 1` si van a la derecha; arriba en −32 y
    abajo en `getYSize()`; rectángulo de 26 × 32. Usa la API pública de Forge (`getCurrentPage`, `getColumn`,
    `isTop`).
  - Las opciones de «Gráficos…» están dentro de una `ContainerObjectSelectionList`. Se recorren los
    `ContainerEventHandler` y, en una `AbstractSelectionList`, solo cuentan los widgets de su zona visible
    (`getLeft/Top/Right/Bottom`, públicos).
- Consecuencias:
  - Las funciones de los mods que exigen Mayúsculas o Ctrl físicas no están disponibles desde el mando
    (**Verificado** que las leen; el efecto es **Probable**). Ejemplos: transferir todo en las mochilas, algunas de
    Mouse Tweaks y de JEI.
  - Si se mezclan clics del ratón real y del mando en el mismo botón, puede llegar un «soltar» de más a la pantalla
    (M-14).

### Nota del 2026-12-22 (etapa 8): opción «Pantalla táctil» de Minecraft

- En la instancia AV, `options.txt` tiene `touchscreen:true` y los clics dejaron de responder en los menús, tanto con Cruz
  como con el panel táctil del portátil.
- Verificado en el bytecode de 1.20.1: con esa opción, `AbstractContainerScreen` no toma objetos con un clic, solo
  arrastrándolos a otra ranura; y `MouseHandler#onPress` cuenta pulsaciones y sueltas (`clickDepth`) e ignora los clics
  mientras la cuenta no vuelva a cero.
- Fallo del mod, reproducido con JUnit (U-28): si el ratón físico mantenía el botón cuando el mando soltaba el suyo, el
  mando no enviaba la suelta (TD-005) y los clics quedaban bloqueados hasta reiniciar. Que esta fuera la causa del bloqueo
  visto en AV es Probable, no Verificado.
- Corrección: `TouchscreenPolicy`: en ese modo, el mando siempre suelta lo que pulsó. Además se avisa en el registro.
- El mod no cambia la opción: la desactiva el usuario en Opciones > Controles > Ajustes del ratón.

## TD-011. Configuración: perfiles, validación y pantalla propia (etapa 7)

- Estado: **Aprobada** por el usuario el 2026-12-22 (plan de la etapa 7).
- Fecha: 2026-12-22
- Contexto: la etapa 7 pide asignación de botones, perfiles, sensibilidad, zonas muertas, configuración persistente e
  interfaz propia. Hasta ahora solo existía el `.toml`, editado a mano.
- Decisión:
  - **Tres perfiles** en el mismo `arcanecontroller-client.toml`. Las secciones que ya existían (`movement`, `camera`,
    `sticks`, `screen`, `bindings`) son el perfil 1; los otros van en `[profile2.*]` y `[profile3.*]` con las mismas
    claves. `profiles.active` (1 a 3) elige el activo. No hay migración.
  - **Acciones nuevas** en la capa de juego, sin botón de fábrica: `profile.next` y `config.open`.
  - **Pantalla propia** (`client.config.gui`) desde el botón «Config» de la lista de mods, solo con widgets de
    Minecraft, para que la cruceta los alcance. Se guarda al salir de cada pantalla.
  - **Guardado en una sola escritura**: se modifican las subsecciones de `ModConfig#getConfigData()` y se llama una vez
    a `ForgeConfigSpec#save()` y `#afterReload()`.
  - **Validación** en `core.config.SettingsValidator`, además de la de Forge.
- Descartado por el usuario: ver los sticks en vivo e intercambiar los sticks (siguen fijos).
- Alternativas descartadas:
  - Un archivo por perfil: exige lectura, escritura y vigilancia propias.
  - `ConfigValue#set` para cada valor: ver la tabla.

### Hechos verificados en el bytecode (`javap -p` y `-c`)

| Miembro | Hallazgo | Estado |
| --- | --- | --- |
| `ConfigFileTypeHandler#reader` | Abre el archivo con `sync()`, `autosave()` y `WritingMode.REPLACE`, y lo vigila | Verificado |
| `AutosaveCommentedFileConfig#set` (night-config 3.6.4) | Cada `set` guarda el archivo. El bloqueo de `WriteSyncFileConfig` cubre `save` y `load`, no el `set` en memoria: con varios `set` seguidos, una recarga intermedia del vigilante puede perder un cambio | Verificado (lectura); la pérdida, Probable |
| `ConfigWatcher#run` | Recarga, corrige (con copia de seguridad) y lanza `ModConfigEvent.Reloading` desde el hilo del vigilante | Verificado |
| `ForgeConfigSpec.Range#correct` | Un número fuera de rango pasa al límite; un valor de otro tipo, al de por defecto | Verificado |
| `ConfigFileTypeHandler#reader` con sintaxis TOML no válida | Lanza `ConfigLoadingException` al cargar: el mod no puede evitarlo | Verificado |
| `ConfigScreenHandler.ConfigScreenFactory` | Constructor con `BiFunction<Minecraft, Screen, Screen>`; `ModLoadingContext#registerExtensionPoint` | Verificado |
| `PauseScreen` | Botón «Mods» que abre `ModListScreen` | Verificado |

### Cambios tras las pruebas (2026-12-22)

- **`profile.next` y `config.open` son comunes a los tres perfiles** (`ProfileSet#withBinding`). Asignadas solo en un
  perfil, el usuario pasó al 2 y no pudo volver con el mando. Al quitarlas de un botón, los demás perfiles recuperan la
  acción de fábrica de ese botón; «Restablecer» las conserva (`ProfileSet#resetCurrent`). Un `.toml` editado a mano no
  se iguala solo.
- **Tras guardar se publica el objeto en memoria**, sin releer los `ConfigValue`: el vigilante puede estar vaciando y
  rellenando la configuración en su hilo (Probable, por lectura; no observado).

## TD-012. Aviso de teclado para los mods que solo miran `InputEvent.Key` (etapa 8)

- Estado: **Aprobada** por el usuario el 2026-12-22 (plan de la etapa 8). Matiza TD-005.
- Fecha: 2026-12-22
- Contexto: el mando pulsa las `KeyMapping` de los mods (TD-009). Eso basta para los que las consultan en cada tick, pero
  no para los que solo las miran al llegar `InputEvent.Key`, que el mando no lanzaba. Ars Nouveau era el caso conocido;
  al revisar 48 de los 54 JAR (los de `Desktop\mods`) aparecieron cuatro más. Sin revisar: Bountiful, Kambrik,
  L_Ender's Cataclysm, Kotlin for Forge, lionfishapi y YetAnotherConfigLib.
- Decisión:
  - `core.binding.KeyEventPolicy`: lista cerrada de prefijos de nombre (`key.ars_nouveau.`, `key.occultism.`,
    `key.runicskills.`, `key.jade.`, `bloodmagic.keybind.`).
  - `compat.KeyEventBridge`: tras pulsar o soltar una de esas teclas, lanza `InputEvent.Key` en el bus de Forge con el
    código de la tecla asignada, o «desconocido» (−1) si no tiene tecla de teclado.
  - Un aviso por pulsación; la tecla mantenida no lo repite. Si un aviso abre una pantalla, las demás acciones del tick se
    descartan y actúa el reinicio seguro.
  - Cruceta → = `key.ars_nouveau.selection_hud` (rueda de hechizos), elegido por el usuario. En la rueda, que es una
    pantalla, el stick izquierdo mueve el puntero, Cruz elige y Círculo cierra.
- Qué se mantiene de TD-005: el evento no pasa por `KeyboardHandler` y solo se lanza al pulsar en el juego sin pantalla,
  así que el mando sigue sin poder escribir en un campo de texto.
- Alternativas descartadas:
  - Llamar por reflexión a `KeyHandler#checkKeysPressed` de Ars Nouveau: solo arregla un mod y depende de su código.
  - Lanzar el evento para todas las teclas: los mods que comparan códigos actuarían también cuando el botón es de otro
    mod con la misma tecla.

### Hechos verificados en el bytecode (`javap` sobre los JAR del usuario, solo lectura)

| Mod | Cómo lee sus teclas | Estado |
| --- | --- | --- |
| Ars Nouveau 4.12.7 | `KeyHandler#keyEvent`: compara `getKey()` con el código de cada tecla, solo al pulsar | Verificado |
| Occultism 1.158.0 | `ClientPlayerEventHandler`: `consumeClick()` dentro del evento de teclado o de ratón | Verificado |
| Runic Skills 2.4.5 | `ClientForgeEvents#checkKeyboard(InputEvent.Key)`: `consumeClick()` | Verificado |
| Jade 11.13.3 | `ClientProxy#onKeyPressed(InputEvent.Key)` → `JadeClient#onKeyPressed`: `consumeClick()` | Verificado |
| Blood Magic 3.3.8 | `BloodMagicKeyHandler#keyTick(InputEvent.Key)`: `isDown()` | Verificado |
| Curios 5.14.1 | `consumeClick()` en `ClientTickEvent`: no necesita el aviso | Verificado |

- Consecuencias y límites:
  - Sin el aviso, los mods con `consumeClick()` actuarían tarde, con la siguiente tecla del teclado (Probable).
  - La rueda de Ars Nouveau exige `toggleSelectionHUD` activado en su configuración: en modo «mantener» mira la tecla
    física y se cierra sola (Verificado en `GuiRadialMenu#tick`). Sus teclas deben seguir asignadas a una tecla del teclado.
  - El anillo de salto de Ars Nouveau compara la barra espaciadora física: no actúa con el mando.

## TD-013. Puente con Code Cinis: papeles en su pantalla y botones retirados

- Estado: **Autorizada** por el usuario el 2026-12-25 como «cambio mínimo». Pendiente de prueba con el mando real.
- Fecha: 2026-12-25
- Contexto: Code Cinis reemplaza a Iron's Spells. Sus teclas ya se pueden asignar por nombre (TD-009), pero dentro de su
  libro el panel táctil no puede cerrarlo, porque las teclas son solo de la capa de juego, y el puntero estorba.
- Decisión:
  - Saludo por el buzón de Forge (IMC, mensaje `puente`) y, después, dos funciones con tipos de Java corrientes. Ninguno de
    los dos mods necesita al otro para compilar. El acuerdo está en `src/test/resources/contrato-puente.txt`, igual en los dos.
  - `ScreenBridge`: la pantalla que pide el contexto `libro` recibe trece papeles en vez de puntero y clics. Vale solo para
    esa pantalla. Options sigue cerrando.
  - Todo reinicio seguro avisa con `reinicio`. Un fallo del otro mod se atrapa; al tercero seguido el puente se apaga y el
    mando sigue como siempre.
  - `RetiredBindings`: cambia por acción, no por botón, y solo si falta Iron's Spells y está Code Cinis. Copia el archivo
    antes; si la copia falla, no cambia nada.
- Qué no cambia: movimiento, cámara, los valores de fábrica, las demás pantallas y el botón PS (mapa grande).
- Alternativa descartada: detener la cámara y mandar el stick derecho a la rueda de marcapáginas. Exige un contexto más y
  tocar `CameraController`; la rueda usa el stick izquierdo.
