# Arcane Controller

Mod de Minecraft Forge, solo cliente, para jugar con un mando Sony DualShock 4.
Es una alternativa propia a Controllable y Controlify, pensada para la instalación Aventura Arcana.

| Campo | Valor |
| --- | --- |
| Minecraft | Java Edition 1.20.1 |
| Forge | 47.4.28 |
| Java | 17 (64 bits) |
| Mando | Sony DualShock 4 |
| Lado | Solo cliente |

## Estado

**Versión 0.1.0, entregada. Etapas 1 a 9 cerradas y aprobadas.** Con el DualShock 4 ya se puede moverse, girar, saltar, correr, agacharse, atacar (R2),
usar (L2), cambiar de ranura (R1/L1), soltar, cambiar de mano, abrir el inventario y pausar. En inventarios y menús:
el stick izquierdo mueve el puntero, la cruceta salta entre casillas y botones, Cruz/Cuadrado hacen clic,
Triángulo mueve la pila, el stick derecho y L1/R1 desplazan y Círculo cierra. Resúmenes:
[etapa 1](docs/reports/etapa-1-informe.md), [etapa 2](docs/reports/etapa-2-informe.md),
[etapa 3](docs/reports/etapa-3-informe.md), [etapa 4](docs/reports/etapa-4-informe.md),
[etapa 5](docs/reports/etapa-5-informe.md), [etapa 6](docs/reports/etapa-6-informe.md),
[etapa 7](docs/reports/etapa-7-informe.md), [etapa 8](docs/reports/etapa-8-informe.md),
[etapa 9](docs/reports/etapa-9-informe.md).

- Lectura del mando: GLFW del LWJGL que ya trae Minecraft, sin bibliotecas nativas nuevas (TD-002, aprobada).
- Arquitectura: `core/`, `input/`, `client/` y `compat/`, sin Mixins (TD-004, aprobada).
- Teclado, ratón y mando pueden usarse a la vez (TD-005, aprobada).
- Mando probado: DS4 CUH-ZCT2U por **Bluetooth** (detección, botones, ejes, desconexión y reconexión, movimiento y
  cámara). El mod se usa **solo por Bluetooth**.

## Desarrollo

Requisitos: JDK 17 de 64 bits en `JAVA_HOME`. Siempre con el wrapper del proyecto (nunca un Gradle global):

```
gradlew compileJava    # compilar
gradlew test           # pruebas JUnit 5 de core/
gradlew runClient      # cliente de desarrollo (carpeta run/)
gradlew build          # JAR en build/libs
```

La primera ejecución descarga Gradle 8.8, Forge y Minecraft a `%USERPROFILE%\.gradle` (varios GB) y tarda unos
minutos. ForgeGradle copia los recursos de `%APPDATA%\.minecraft` si existen (solo lectura; TD-006).

## Instalación

Hace falta: Minecraft 1.20.1 con Forge 47.4.28 y un DualShock 4 con Bluetooth. No hay que instalar ningún otro mod ni
programa para el mando. En los pasos, la instancia se llama `AV`; si la tuya tiene otro nombre, cámbialo en la ruta.

### Emparejar el mando (solo la primera vez)

1. En Windows: Configuración → Bluetooth y dispositivos → Agregar dispositivo → Bluetooth.
2. En el mando apagado, mantén **Share** y **PS** a la vez hasta que la luz parpadee rápido.
3. Elige «Wireless Controller» en la lista.

### Instalar

1. Cierra Minecraft.
2. En el Explorador de archivos, abre `C:\dev\ArcaneController\build\libs` y copia `arcanecontroller-0.1.0.jar`
   (clic en el archivo y Ctrl + C).
3. Haz clic en la barra de direcciones del Explorador, escribe `%APPDATA%\.minecraft\versions\AV\mods` y pulsa Entrar.
4. Pega el archivo (Ctrl + V).
5. Abre el juego y apaga la pantalla táctil: Opciones → Controles → Ajustes del ratón → **Pantalla táctil: No**.
6. Enciende el mando con el botón **PS**, haz clic en la ventana del juego y mueve el stick izquierdo: el puntero se
   mueve en los menús.

Si el mando no responde: comprueba que la luz está encendida, haz clic en la ventana del juego y mira que «Arcane
Controller» salga en la lista de Mods.

### Actualizar

1. Cierra Minecraft.
2. En la carpeta `mods`, borra el archivo `arcanecontroller-….jar` antiguo.
3. Copia el nuevo. Debe quedar **un solo** archivo de Arcane Controller. La configuración se conserva.

### Quitar

1. Cierra Minecraft.
2. Borra `arcanecontroller-….jar` de la carpeta `mods`. Tus mundos no cambian.
3. Opcional: borra también `config\arcanecontroller-client.toml`, dentro de la carpeta `AV`.

## Controles de fábrica

| Botón | En el juego | En inventarios y menús |
| --- | --- | --- |
| Stick izquierdo | Moverse | Mover el puntero |
| Stick derecho | Mirar | Desplazar listas |
| Cruz | Saltar | Clic izquierdo |
| Círculo | Soltar objeto | Cerrar |
| Cuadrado | Cambiar de mano | Clic derecho |
| Triángulo | Inventario | Mover la pila entera |
| R2 / L2 | Atacar / Usar | — |
| R1 / L1 | Ranura siguiente / anterior | Desplazar abajo / arriba |
| L3 / R3 (pulsar el stick) | Correr / Agacharse | — |
| Cruceta ↑ | Cambiar de vista | Saltar entre casillas y botones |
| Cruceta ↓ | Lanzar hechizo (Iron's Spells) o, con Code Cinis en su lugar, activar y guardar el libro | Saltar entre casillas y botones |
| Cruceta ← | Modificador de la barra de hechizos (Iron's Spells) o rueda de marcapáginas (Code Cinis) | Saltar entre casillas y botones |
| Cruceta → | Rueda de Ars Nouveau | Saltar entre casillas y botones |
| Share | Abrir la mochila (Sophisticated Backpacks) | — |
| Panel táctil | Rueda de hechizos (Iron's Spells, mantener) o abrir y cerrar el libro (Code Cinis) | — |
| PS | Mapa de Xaero | — |
| Options | Pausa | Cerrar |

## Configuración

En el juego: Pausa → Mods → Arcane Controller → **Config**. Se puede usar entera con el mando y se guarda sola al salir.

- **Perfil:** hay tres, cada uno con sus botones y su sensibilidad.
- **Botones en el juego / en los menús:** qué hace cada botón. En amarillo, los que repiten una acción.
- **Sensibilidad y zonas muertas:** cámara, sticks, puntero y desplazamiento.
- **Restablecer este perfil:** vuelve a los valores de fábrica solo en ese perfil.
- «Siguiente perfil» y «Abrir configuración del mando» se pueden poner en un botón («Acciones del mando…»). Quedan en
  el mismo botón de los tres perfiles.

Todo se guarda en `config/arcanecontroller-client.toml`, que también se puede editar con el Bloc de notas, incluso con
el juego abierto:

- `movement`, `camera`, `sticks`, `screen` y `bindings` son el perfil 1; `[profile2.*]` y `[profile3.*]`, los otros;
  `profiles.active` elige el activo.
- `bindings.game` y `bindings.screen`: una línea `BOTÓN=acción` por botón. En el juego vale el nombre de cualquier tecla
  del juego o de un mod (`key.jump`…), `hotbar.next`, `hotbar.previous`, `pause`, `profile.next`, `config.open` o `none`.
  En pantalla: `mouse.left`, `mouse.right`, `quick_move`, `scroll.up`, `scroll.down`, `navigate.up/down/left/right`,
  `close` o `none`. A mano, `profile.next` y `config.open` deben ponerse en los tres perfiles.
- Diagnóstico: `diagnostics.dumpState`, `compat.forceEnable`, `compat.extraControllerModIds` y
  `debug.simulateBackendFailure`.

**Si el juego no arranca tras editar el archivo** y el error menciona `arcanecontroller-client.toml`, hay un error de
escritura (por ejemplo, una comilla sin cerrar). Borra ese archivo: se crea de nuevo con los valores de fábrica.

## Documentación

- [PROJECT_SPEC.md](PROJECT_SPEC.md): manifiesto y requisitos.
- [TECHNICAL_DECISIONS.md](TECHNICAL_DECISIONS.md): decisiones técnicas.
- [COMPATIBILITY.md](COMPATIBILITY.md): compatibilidad con otros mods.
- [TEST_PLAN.md](TEST_PLAN.md) y [TEST_RESULTS.md](TEST_RESULTS.md): pruebas.
- [CHANGELOG.md](CHANGELOG.md): historial de cambios.

## Limitaciones conocidas

- Solo Bluetooth: la conexión por cable USB no se prueba ni se garantiza (decisión del 2026-12-15).
- Con el mando emparejado y apagado, el registro dice «no recibe datos» hasta encenderlo (es normal).
- Si hay otro mod de mando (Controllable, Controlify), Arcane Controller no lee el mando salvo que se fuerce.
- En la lista de mods, la fila de Arcane Controller se elige con el puntero: la cruceta no llega a ella.
- **«Pantalla táctil» de Minecraft debe estar apagada** (Opciones → Controles → Ajustes del ratón). Con ella, un clic no
  toma objetos en los inventarios.
- Ars Nouveau: la cruceta → abre su rueda de hechizos si `toggleSelectionHUD` está activado en su configuración. Su
  anillo de salto solo responde a la barra espaciadora.
- El mando no escribe texto: el chat se abre con el teclado, y el texto se escribe con él.
- Las funciones de los mods que exigen Mayúsculas o Ctrl físicas (transferir todo en las mochilas, algunas de Mouse
  Tweaks y de JEI) no están disponibles desde el mando; mover una pila sí (Triángulo).
- No se ha medido si el mod afecta a los FPS, ni se han probado todos los mods de la instancia (`COMPATIBILITY.md`).
- Si se mueve el personaje con el teclado, el stick izquierdo no actúa en ese momento (manda el teclado).
