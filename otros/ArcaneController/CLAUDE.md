# Arcane Controller — guía rápida para Claude

Mod de Forge, solo cliente, para jugar Minecraft con un DualShock 4.
Detalle completo y reglas: `PROJECT_SPEC.md`. Si hay dudas, manda ese documento.

## Versiones fijas

- Minecraft Java 1.20.1 · Forge 47.4.28 · ForgeGradle 6 (wrapper del MDK; nunca Gradle global)
- Java 17, JDK de 64 bits
- Mapeos oficiales de Mojang + Parchment 1.20.1
- Windows 11 · mod solo cliente (`displayTest` en `mods.toml`) · modid previsto: `arcanecontroller`
- Ruta del proyecto: `C:\dev\ArcaneController` (sin tildes, eñes ni espacios)

## Comandos (disponibles desde la etapa 2)

```
gradlew compileJava    # compilar
gradlew test           # pruebas JUnit 5 de la lógica pura
gradlew runClient      # cliente de desarrollo
gradlew build          # JAR en build/libs
```

## Reglas esenciales

- Trabajar solo dentro de esta carpeta. No leer sin permiso ni modificar `.minecraft`, Aventura Arcana,
  mundos, configuraciones ni archivos de Forge u otros mods.
- JAR en la instancia AV: el usuario autorizó el 2026-12-22 que lo copie Claude a su carpeta `mods`, con el juego
  cerrado. Ningún otro archivo de `.minecraft` sin preguntar. **En CodeCinisPrueba no se instala:** lo instala Code
  (encargo `para-mando`, 2026-12-26); se avisa en `C:\dev\CodeCinis-adjuntos-nexo\dialogo\mando.md`.
- PC compartido con otros agentes: compilar o abrir Minecraft solo con turno
  (`QUIEN=mando bash /c/dev/CodeCinis-adjuntos-nexo/dialogo/turno.sh comando`; Code va primero; código 4 = repetir).
  No tocar Code Cinis.
- **Luz y vibración del DS4: no van** (decisión del usuario del 2026-12-26, TD-015). El mando se sigue leyendo solo con GLFW;
  `animo` y `siente` quedan reservados y sin uso en el puente. El encargo `para-mando` terminó en la 0.3.0.
- No añadir dependencias ni bibliotecas nativas sin aprobación.
- No usar APIs de NeoForge, Fabric ni de otras versiones de Minecraft.
- Sin Mixins salvo justificación registrada en `TECHNICAL_DECISIONS.md`.
- No bloquear el hilo principal. Si falta el mando o falla, el juego debe iniciar igual.
- Teclado y ratón siempre disponibles.
- Lógica pura (zonas muertas, curvas, mapeo, perfiles, validación) sin `net.minecraft.*`, probada con JUnit.
- No depender de Controllable ni de Controlify. Si se detecta otro mod de mando, no leer la misma entrada
  a la vez y avisar en el registro.
- No inventar métodos de Forge ni de Minecraft: comprobarlos en las fuentes descompiladas o en la
  documentación oficial de Forge 1.20.x.
- Clasificar siempre: Verificado / Probable / Hipótesis / Pendiente de prueba / Incompatible confirmado.
- Una compilación correcta no es una prueba de funcionamiento.

## Flujo de trabajo

- Una etapa o subetapa por sesión. En modo plan: investigar y proponer; ejecutar tras la aprobación.
- Correcciones pequeñas: sin plan previo.
- Antes de cerrar una tarea: `gradlew compileJava` y `gradlew test`; mostrar solo los errores relevantes.
- Git: un commit por tarea terminada; etiqueta `stage-N` al cerrar cada etapa. Nunca hacer push sin permiso.
- Registros y fuentes de Minecraft: búsquedas acotadas, no lecturas completas.
- Sin subagentes, salvo para registros muy grandes.

## Documentos

| Documento | Cuándo se actualiza |
| --- | --- |
| `TECHNICAL_DECISIONS.md` | Con cada decisión importante |
| `CHANGELOG.md`, `TEST_RESULTS.md`, `COMPATIBILITY.md` | Al cerrar cada etapa |
| `TEST_PLAN.md` | Al planificar cada etapa |
| `README.md` | Al cambiar el estado o la instalación |
| `docs/inputs/` | Material entregado por el usuario (mods.txt, capturas, registros) |
| `docs/reports/` | Informes de etapa |

## Arquitectura (TD-004 y TD-005, aprobadas; detalle en `TECHNICAL_DECISIONS.md`)

- `core/`: Java puro, sin `net.minecraft.*`, Forge ni LWJGL (GUID, selección del mando, conexión, zonas muertas,
  curvas, flancos, asignaciones, perfiles, validación, navegación entre ranuras). JUnit 5.
- `input/`: `ControllerBackend` (interfaz) y `GlfwControllerBackend`, la única clase con `org.lwjgl.glfw`.
- `client/`: movimiento (`MovementInputUpdateEvent`), cámara (`Entity#turn`), acciones (`KeyMapping`), ratón
  emulado, pantallas, HUD, configuración (`ForgeConfigSpec`), diagnóstico.
- `compat/`: detección de otros mods de mando (backend apagado y aviso) y módulos opcionales.
- Todo en el hilo principal: lectura en `RenderTickEvent` START, acciones en `ClientTickEvent` START.
- Sin Mixins; tres Access Transformers aprobados (`KeyMapping.clickCount`, `MouseHandler.onPress/onScroll`).
- Teclado, ratón y mando a la vez (TD-005): se suman, cada fuente suelta solo lo suyo, el mando nunca escribe ni
  cancela eventos reales; ante foco perdido, desconexión, pantalla o error, soltar lo del mando y rearmar.

## Estado

- Etapa 1 cerrada y aprobada el 2026-12-15 (etiqueta `stage-1`); TD-002, TD-004, TD-005 y los AT aprobados.
- Etapa 2 cerrada y aprobada el 2026-12-15 (etiqueta `stage-2`): MDK con Gradle 8.8,
  ForgeGradle 6.0.54, Parchment 2023.09.03-1.20.1 (Librarian 1.2.0), JUnit 5.14.5 y AT activos (TD-006);
  paquete `com.arcanecontroller`; T-2-01 a T-2-06 superadas.
- Etapa 3 cerrada y aprobada el 2026-12-15 (etiqueta `stage-3`): detección y lectura del DS4
  por Bluetooth Verificadas (T-3-01 a T-3-11); TD-007; 69 pruebas JUnit. Configuración mínima en
  `arcanecontroller-client.toml`. Un DS4 emparejado y apagado aparece en GLFW con todo a 0 (`DIEDFL_ALLDEVICES`):
  no cuenta como conectado hasta enviar datos (`SignalCheck`).
- Etapa 4 cerrada y aprobada el 2026-12-16 (etiqueta `stage-4`): movimiento
  (`MovementInputUpdateEvent`, prioridad del teclado, ×0,3 + Swift Sneak), cámara (`Entity#turn` ÷ 0,15, en °/s),
  Cruz/L3/R3 = saltar/correr/agacharse vía `KeyMapping`; `PressLedger` y rearme adelantados (TD-008); 111 pruebas
  JUnit. El mando solo actúa con `isLive()`, foco, sin pantalla y con jugador (`InputSafety`).
- Etapa 5 cerrada y aprobada el 2026-12-16 (etiqueta `stage-5`; TD-009): R2/L2 por `KeyMapping` (`key.attack`/`key.use`),
  R1/L1 por `MouseHandler#onScroll`, asignaciones `bindings.game`/`bindings.screen` en el `.toml` (`BindingParser`),
  capas juego/pantalla, panel táctil (botón en bruto 13), esquema con teclas de los mods del usuario. Un DS4 apagado
  por BT queda «congelado» en GLFW: sin cambios durante 1 s cuenta como en reposo. 142 pruebas JUnit. Pendiente:
  T-5-13 (teclas de los mods en la instancia del usuario).
- Etapa 6 cerrada y aprobada el 2026-12-22 (etiqueta `stage-6`; TD-010; 4.º AT `slotClicked` aprobado): capa de pantalla
  (puntero por `glfwSetCursorPos`, Verificado que `MouseHandler` lo ve; clics por `onPress`; Triángulo = `QUICK_MOVE`;
  cruceta = `GridNavigator` sobre ranuras, pestañas del creativo y widgets, también dentro de listas), cursor libre
  para la rueda de Iron's (eliminado en la 0.3.0; mapa de Xaero en PS). 166 pruebas JUnit. Pendiente en E-AV
  (etapa 8): T-6-09/T-6-10, C-02, C-04 y T-5-13.
- Etapa 7 cerrada y aprobada el 2026-12-22 (etiqueta `stage-7`; TD-011): `ConfigScreen` y
  tres perfiles (`profiles.active`; raíz = perfil 1; `[profile2.*]`, `[profile3.*]`). `ClientConfig.save(ProfileSet)`
  escribe una sola vez por `getConfigData()` y publica en memoria, sin releer (el vigilante recarga en otro hilo).
  `profile.next` y `config.open` son comunes a los tres perfiles (`ProfileSet#withBinding`). 188 pruebas JUnit.
- Etapa 8 cerrada y aprobada el 2026-12-22 (etiqueta `stage-8`; TD-012): aviso
  `InputEvent.Key` (`KeyEventBridge`), cruceta → = rueda de Ars Nouveau, y corrección de clics bloqueados con
  `touchscreen:true` (`TouchscreenPolicy`). 209 pruebas JUnit. Probado en AV con 54 mods. No ejecutadas: T-8-02 (FPS),
  T-8-03, T-8-04, C-03, C-06, C-08 a C-10 y Relics.
- Etapa 9 (entrega) cerrada y aprobada el 2026-12-22 (etiqueta `stage-9`): README con instalación y controles, JAR
  0.1.0 revisado e instalado en AV (mismo código que `cd65e18`). Sin probar: pasos de copia del README a mano, M-10 en AV
  y lo no ejecutado de la etapa 8.
- 0.3.0 (2026-12-26, TD-014): fábrica con Code Cinis (cruceta ↓←→ y panel táctil), `RetiredBindings` por mod (Iron's y
  Ars), respaldo `.antes-de-0.3.0`, `KeyEventPolicy` solo Jade, **cursor libre eliminado** (ningún mod suelta el ratón),
  puente `boton`/`apunta` (`animo`/`siente` reservados, sin uso), gatillo con aviso (`AimHint`), freno de la cámara
  (`CameraBrake`) y sección `assist` por perfil. `COMPATIBILITY.md` rehecho con CodeCinisPrueba (37 mods). 231 pruebas.
- Forge solo recarga el `.toml` si se modifica el mismo archivo: nada de `sed -i`; escribirlo en su sitio.
- Pruebas manuales: el volcado se activa editando `run/config/arcanecontroller-client.toml` con el juego abierto;
  el mando solo se lee con la ventana enfocada.
- ForgeGradle lee (sin escribir) `%APPDATA%\.minecraft\assets` y `versions\1.20.1` al preparar: permitido por el
  usuario (TD-006). La visibilidad de los miembros de TD-004/TD-005 está verificada en bytecode (T-2-05).
- Mando: DS4 CUH-ZCT2U (v2), **solo Bluetooth** (decisión del usuario del 2026-12-15: USB descartado, no pendiente); sin Steam; `joy.cpl` lo
  muestra como «Wireless Controller», sin mando virtual.
- Minecraft 1.20.1 trae LWJGL 3.3.1 build 7 y GLFW 3.4.0 previa (commit `97da62a0` de LWJGL-CI/glfw), con los
  mapeos del DS4 v1/v2 embebidos. Detalle y fuentes en TD-002.
- 1b: cerrada con 54 mods (`mods.txt` y `latest.log` coinciden); JEI viene de CurseForge.
- JDK 17: Microsoft Build of OpenJDK 17.0.21.1 (64 bits) instalado el 2026-12-15 con winget;
  `JAVA_HOME` de sistema = `C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot\`.
- Instancia: Forge 47.4.28 y Java 17.0.15 (Microsoft) confirmados por `latest.log`; GPU Intel Iris Plus.
- Instalación del usuario: TLauncher, 3 GB de RAM asignados (8 GB en total). Ver `docs/inputs/install-info.md`.
