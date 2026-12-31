# Plan de pruebas

Completado en la subetapa 1d (2026-12-15) a partir de la arquitectura propuesta en TD-004 y de la convivencia
del teclado, el ratón y el mando de TD-005. Se amplía al
planificar cada etapa. Los resultados van a `TEST_RESULTS.md`, nunca aquí.

## Tipos de prueba

- **Unitarias (JUnit 5):** lógica pura de `core/`, sin Minecraft ni GLFW. Se ejecutan con `gradlew test`.
- **Manuales en el juego:** en una instancia de pruebas independiente, nunca en la instalación principal.
- **Compatibilidad:** con los mods de `COMPATIBILITY.md`, por grupos de riesgo.
- **Entrada mixta:** teclado, ratón y mando usados a la vez (TD-005); ninguna combinación puede causar un crash
  ni dejar una tecla pegada.
- **Regresión:** el conjunto R de este documento, tras cada cambio importante y al cerrar cada etapa.

## Entornos

| ID | Entorno | Uso |
| --- | --- | --- |
| E-DEV | `gradlew runClient` del proyecto, sin otros mods | Etapas 3 a 7 |
| E-AV | Instancia de pruebas con los 54 mods de `mods.txt`, Forge 47.4.28, Java 17, 3 GB de RAM; copia de la instalación o Prism Launcher. Si es posible, también lanzada con TLauncher (inyecta su conector de Mixins) | Etapas 5 a 8 |
| BT | DS4 CUH-ZCT2U por **Bluetooth**, sin Steam, sin DS4Windows (comprobado en `joy.cpl`) | Siempre, primero |
| USB | El mismo DS4 por cable de datos | **Descartado**: el usuario decidió el 2026-12-15 usar solo Bluetooth (TD-002) |

Cada resultado anota el entorno, la conexión (BT/USB) y la versión del mod.

## Formato de cada prueba

```
### T-<etapa>-NN. Título
- Tipo: Unitaria | Manual | Compatibilidad | Regresión
- Condiciones previas:
- Pasos:
- Resultado esperado:
```

Las tablas siguientes son la forma corta de ese formato: el ID, lo que se hace y lo que debe ocurrir.

## Pruebas de aceptación (criterios de calidad del manifiesto)

| ID | Criterio | Pruebas que lo cubren |
| --- | --- | --- |
| A-01 | Minecraft inicia sin el mando conectado. | T-3-01, T-3-09, R-01 |
| A-02 | El DualShock 4 se reconoce correctamente. | T-3-02 a T-3-05 |
| A-03 | Los controles principales funcionan dentro del juego. | T-4-*, T-5-* |
| A-04 | La cámara y el movimiento son cómodos. | T-4-01 a T-4-06 |
| A-05 | El inventario puede usarse con el mando. | T-6-* |
| A-06 | La configuración puede personalizarse. | T-7-* |
| A-07 | El teclado y el ratón siguen funcionando, también a la vez que el mando. | T-4-08, T-5-08, T-6-08, M-01 a M-16, R-03, R-07 |
| A-08 | El mod no provoca conflictos conocidos con la instalación evaluada. | C-* |
| A-09 | El rendimiento se mantiene estable. | T-8-02, T-8-03 |
| A-10 | Existe un JAR funcional con documentación de instalación. | T-9-* |

## Pruebas unitarias de `core/` (JUnit 5)

Se escriben en la etapa en la que nace cada clase. Ninguna importa `net.minecraft.*`, `net.minecraftforge.*`
ni `org.lwjgl.*`.

| ID | Clase | Casos | Etapa |
| --- | --- | --- | --- |
| U-01 | `GuidParser` | GUID del DS4 v2 `030000004c050000cc09…` → VID `054C`, PID `09CC`; v1 `05C4`; adaptador `0BA0`; GUID de Xbox → no DS4; GUID vacío, corto, con caracteres no hexadecimales o `null` → error controlado, sin excepción | 3 |
| U-02 | `ControllerSelector` | Ningún mando → ninguno; un DS4 → ese; DS4 + mando virtual XInput → el DS4 y aviso de duplicado; dos DS4 → el de hueco menor y aviso; mando no gamepad → ignorado; el mando elegido se mantiene mientras siga presente (no salta entre mandos) | 3 |
| U-03 | `ConnectionTracker` | Ausente → Conectado → Perdido → Conectado; intervalo de sondeo lento sin mando y por fotograma con él; un fallo pasa a *Fallo* y no reintenta en bucle | 3 |
| U-04 | `StallDetector` | Ejes idénticos durante N s con mando presente → aviso una sola vez; cualquier cambio reinicia; con el juego sin foco no avisa | 3 |
| U-05 | `ButtonEdgeTracker` | Pulsar y soltar dentro de un mismo tick → un clic, no se pierde; mantener → un flanco de bajada y otro de subida; varios fotogramas por tick; ningún fotograma entre ticks | 3 |
| U-06 | `Deadzone` | Radial: dentro → (0, 0); en el borde → continuidad (sin salto); fuera → reescalado a [0, 1]; zona exterior → satura en 1; por eje; valores fuera de [-1, 1] o `NaN` → saneados | 4 |
| U-07 | `ResponseCurve` | Lineal = identidad; exponencial monótona, conserva el signo, f(0)=0 y f(1)=1 | 4 |
| U-08 | `StickProcessor` | Combinación de zona muerta + curva + inversión de X/Y; diagonal limitada a magnitud 1 | 4 |
| U-09 | `TriggerProcessor` | Umbral con histéresis: no parpadea cerca del umbral; L2/R2 de GLFW en [-1, 1] → [0, 1] | 4 |
| U-10 | `CameraMath` | Grados/s × tiempo de fotograma; fotograma de 0 s o enorme (pausa, carga) → limitado; inversión; sensibilidad 0 → sin giro | 4 |
| U-11 | `BindingParser` | `CROSS=key.jump` válido; botón o acción desconocidos → error con mensaje; espacios y mayúsculas; línea vacía o comentada; dos acciones para un botón según la capa (juego/pantalla) | 5 |
| U-12 | `GridNavigator` | Rejilla de 9×4 (inventario): cada dirección va a la vecina correcta; bordes sin destino; ranuras dispersas (Curios, mochilas); ranuras inactivas excluidas; lista vacía | 6 |
| U-13 | `SettingsValidator` | Valores en rango aceptados; fuera de rango → corregidos al límite con aviso; asignaciones duplicadas o en conflicto → aviso; configuración vacía → valores por defecto | 7 |
| U-14 | `Profile` | Cambiar de perfil cambia asignaciones y sensibilidad; perfil inexistente → por defecto con aviso | 7 |
| U-15 | `ControllerModDetector` (parte pura) | Lista de modid conocidos + extra del usuario; detecta Controllable o Controlify; opción «forzar» | 3 |
| U-16 | `PressLedger` | Pulsar/soltar del mando anota y borra; soltar con la tecla física mantenida → no suelta; soltar con la física libre → suelta; asignación en modo alternar → nunca se reafirma; reinicio → devuelve exactamente lo que pulsó el mando, ni más ni menos; doble pulsación o soltar sin pulsar → sin error; botones del ratón emitidos incluidos | 4 (sin el ratón; TD-008), 5 |
| U-17 | `ButtonEdgeTracker` (rearme) | Tras un reinicio, un botón mantenido no produce flanco ni estado «pulsado» hasta soltarse y volver a pulsarse; los demás botones no se ven afectados; al recuperar el foco o al conectarse, un botón ya mantenido no cuenta como pulsación | 4 (TD-008) |
| U-18 | `PointerArbiter` | Movimiento del ratón no causado por el mando → *Ratón*; stick fuera de la zona muerta o cruceta → *Mando*; en *Ratón* no se pide mover el puntero; la posición que puso el propio mando no cuenta como movimiento del ratón; deriva del stick dentro de la zona muerta → sigue en *Ratón* | 6 |
| U-25 | `RadialPointer` | Stick fuera de la zona muerta → centro + dirección × radio; dentro → mantener; radio mayor que 65 px en 925×530; valores no finitos → mantener | 6 |
| U-26 | `ScrollRepeater` | Inclinación nula → 0 pasos; a fondo → la frecuencia máxima por segundo; resto acumulado entre ticks; cambio de signo reinicia el resto; nunca más pasos de los admitidos | 6 |
| U-19 | `MovementMerger` | Impulso del teclado ≠ 0 → se conserva el del teclado; teclado en 0 → impulso del mando; ambos en 0 → 0; nunca devuelve valores fuera de [-1, 1] ni `NaN` | 4 |
| U-20 | `GamepadButton`, `GamepadAxis` | 15 botones y 6 ejes con índices de GLFW únicos y contiguos (el orden sigue a `GLFW_GAMEPAD_*`); índices conocidos del DS4 (cruz 0, triángulo 3, PS 8, ← 14, L2 4, R2 5); ida y vuelta con `fromGlfwIndex`; índices negativos o fuera de rango → vacío | 2 |
| U-21 | Pureza de `core` | Ningún archivo de `src/main/java/com/arcanecontroller/core` usa `net.minecraft`, `net.minecraftforge`, `org.lwjgl` ni `com.mojang` (ni `import` ni nombre cualificado; los comentarios no cuentan) | 2 |
| U-22 | `LogThrottle` (`core.diag`) | Primer mensaje de una clave → se registra; repetido antes del intervalo → se omite y se cuenta; tras el intervalo → se registra con el número de omitidos; claves independientes | 3 |
| U-23 | `ControllerService` (`input`, con un backend falso, sin Minecraft ni GLFW) | Sin mando → «sin mando» una vez y sondeo cada 1 s; conectar → evento con la información del mando; desconectar → «perdido» y vuelta al sondeo; excepción del backend → *Fallo*, un único aviso y ninguna llamada más al backend; servicio apagado por otro mod de mando → nunca llama al backend; sin foco → sin flancos | 3 |
| U-24 | `SignalCheck` (`core.device`) | Todo a cero o casi (0,5/32767,5) y sin botones → «sin datos»; DS4 real en reposo (gatillos a −1) → con datos; un botón o un eje fuera de cero bastan | 3 |
| U-27 | `KeyEventPolicy` | Teclas de Ars Nouveau, Occultism, Runic Skills, Jade y Blood Magic → necesitan el aviso; vanilla, Iron's Spells, Curios, Sophisticated Backpacks, Xaero, nombre vacío o nulo → no | 8 |
| U-28 | `TouchscreenPolicy` | Con «Pantalla táctil», mando y ratón físico a la vez → el contador de clics de Minecraft vuelve a cero; si el físico ya mantenía el botón, el mando no pulsa ni suelta; sin esa opción, manda el botón físico | 8 |

Criterio: `gradlew test` sin fallos antes de cada commit que toque `core/`.

## Pruebas manuales por etapa

Solo por Bluetooth (decisión del usuario, 2026-12-15). Las pruebas con sufijo **-USB** quedan **descartadas**; antes quedaban pendientes hasta tener un
cable de datos; no bloquean el cierre de una etapa si la versión Bluetooth pasa.

### Etapa 2. Estructura del proyecto

| ID | Pasos | Resultado esperado |
| --- | --- | --- |
| T-2-01 | `gradlew compileJava` | Compila sin errores con Java 17, Forge 47.4.28 y Parchment |
| T-2-02 | `gradlew test` | Se ejecuta JUnit 5 con U-20 y U-21 en verde |
| T-2-03 | `gradlew runClient` | El cliente llega al menú principal con el mod cargado y sin errores del mod en el registro |
| T-2-04 | Revisar `mods.toml` y el JAR | `displayTest="IGNORE_ALL_VERSION"`; el modid es `arcanecontroller` |
| T-2-05 | Comprobar en las fuentes descompiladas la visibilidad de los miembros marcados como Probable en TD-004 y TD-005 | Tablas de TD-004 y TD-005 actualizadas |
| T-2-06 | Preparar con el AT declarado en `build.gradle` y buscar los tres miembros en las fuentes remapeadas; revisar el JAR | `clickCount`, `onPress` y `onScroll` salen `public`; `META-INF/accesstransformer.cfg` está en el JAR |

### Etapa 3. Detección del mando

| ID | Pasos | Resultado esperado |
| --- | --- | --- |
| T-3-01 | Iniciar sin el mando encendido | El juego inicia normal; el registro dice «sin mando» una sola vez o, si el mando está emparejado por Bluetooth, «no recibe datos» una sola vez (TD-007); nunca «conectado» |
| T-3-02 | Con el juego abierto, encender el DS4 (BT) | Se detecta en ≤ 2 s; el registro muestra GUID `030000004c050000cc09…`, nombre, «gamepad: sí» |
| T-3-03 | Activar el volcado (`diagnostics.dumpState = true` en `arcanecontroller-client.toml`) y mover cada stick, gatillo y botón | Los 6 ejes y los 15 botones cambian como se espera (cruz = A, círculo = B, cuadrado = X, triángulo = Y) |
| T-3-04 | Apagar el mando (mantener PS) o el Bluetooth del PC con el juego abierto | «Mando desconectado» en ≤ 2 s; ninguna tecla queda pulsada; el juego sigue |
| T-3-05 | Volver a encenderlo | Se reconecta sin reiniciar el juego |
| T-3-06 | Cambiar a otra ventana (Alt+Tab) y pulsar botones | Arcane Controller los ignora |
| T-3-07 | Con el mando conectado, abrir y cerrar `joy.cpl` u otra app que use el mando | El mando sigue leyéndose; si se congela, aparece el aviso de congelación |
| T-3-08 | Revisar que sigue habiendo un solo mando en la lista de GLFW | Sin aviso de duplicados (si aparece: DS4Windows u otro emulador) |
| T-3-09 | Simular un fallo del backend (`debug.simulateBackendFailure = true`) | Aviso en el registro, mando desactivado, el juego sigue con teclado y ratón |
| T-3-10 | Medir 60 s con el volcado apagado | Sin mensajes repetidos en el registro |
| T-3-11 | Con `compat.extraControllerModIds = ["forge"]` (simula otro mod de mando presente) | Aviso en el registro, Arcane Controller no lee el mando, el juego sigue; con `compat.forceEnable = true` y reinicio, vuelve a leerlo |
| T-3-02-USB … T-3-05-USB | (Descartadas: solo Bluetooth) Igual que T-3-02 a T-3-05 por cable de datos | Mismo GUID que por BT (TD-002, Probable) |

### Etapa 4. Movimiento y cámara

| ID | Pasos | Resultado esperado |
| --- | --- | --- |
| T-4-01 | Mover el stick izquierdo poco y mucho, en 8 direcciones | Movimiento analógico y omnidireccional; sin deriva en reposo |
| T-4-02 | Stick izquierdo + L3 | Corre; deja de correr al soltar o al chocar, como con el teclado |
| T-4-03 | R3 (normal y con «Agacharse: alternar») | Se agacha, con la velocidad reducida; respeta el modo alternar |
| T-4-04 | Stick derecho lento y rápido, a 30 y a 60 FPS | Giro suave, misma velocidad con distinto FPS; sin giro en reposo |
| T-4-05 | Invertir Y y cambiar sensibilidad y zonas muertas | Se aplican sin reiniciar |
| T-4-06 | Cruz | Salta; mantener = saltos repetidos como con la barra espaciadora |
| T-4-07 | Abrir el menú de pausa o un inventario con el stick movido | La cámara y el movimiento se detienen; nada queda pulsado |
| T-4-08 | Moverse con WASD y ratón mientras el mando está conectado y en reposo | Teclado y ratón funcionan igual que sin el mod |
| T-4-09 | Nadar, volar en creativo, montar a caballo, barca | Movimiento coherente con el teclado |
| T-4-10 | (Opcional) Botas con Swift Sneak III: agacharse y mover el stick a fondo | Misma velocidad agachado que con el teclado |
| T-4-11 | Con el DS4 emparejado y apagado, iniciar un mundo | El jugador no se mueve ni gira solo |

### Etapa 5. Acciones del juego

| ID | Pasos | Resultado esperado |
| --- | --- | --- |
| T-5-01 | R2 sobre un bloque y sobre una criatura; mantener | Rompe el bloque de forma continua; ataca |
| T-5-02 | L2 con comida, arco, escudo, bloque | Come, tensa, bloquea, coloca; mantener funciona |
| T-5-03 | R1/L1 | Cambia de ranura en la hotbar (una por pulsación), sincronizada con el servidor integrado; sin sonido, como con la rueda |
| T-5-04 | Círculo, Cuadrado, Triángulo, cruceta ↑ | Suelta, cambia de mano, abre el inventario, cambia la perspectiva (el resto de la cruceta lleva teclas de mods: T-5-13) |
| T-5-05 | Options | Abre el menú de pausa; Options o Círculo lo cierran |
| T-5-06 | Pulsación muy corta de un botón | La acción ocurre una vez (sin perderse ni duplicarse) |
| T-5-07 | Asignar un botón a una tecla de otro mod **sin tecla en el teclado** | La acción del mod ocurre |
| T-5-08 | Mantener una tecla del teclado y soltar el mismo botón en el mando | La acción sigue activa mientras el teclado la mantenga |
| T-5-09 | (Ya no aplica: la lista de jugadores salió del esquema por defecto, TD-009) | — |
| T-5-10 | Abrir el inventario con Triángulo y el chat con la cruceta derecha; cerrarlos con Círculo | Se abren y se cierran; al volver al juego no se suelta ningún objeto sin pulsar Círculo otra vez (rearme) |
| T-5-11 | Escribir una línea no válida en `bindings.game` (p. ej. `FOO=key.jump`) y guardar | Aviso en el registro; el resto de asignaciones sigue funcionando |
| T-5-12 | Pulsar el panel táctil con el volcado activo (`diagnostics.dumpState`) | Aparece `TOUCHPAD` en el volcado (botón en bruto 13 del DS4 por Bluetooth) |
| T-5-13 | En E-AV (el usuario copia el JAR a su instancia): Share, panel táctil, cruceta ↓ y cruceta ← mantenida + R1/L1 | Abre la mochila (Sophisticated), abre el mapa (Xaero), lanza el hechizo de Iron's Spells y cambia de hechizo en su barra; L2 con el libro de Ars Nouveau en la mano lanza su hechizo |

Notas de la etapa 5 (TD-009):
- T-5-07 en E-DEV: en Controles se deja «Logros» sin tecla y se añade `DPAD_RIGHT=key.advancements` a
  `bindings.game` (la cruceta → está libre en el esquema por defecto); la cruceta → debe abrir los logros. Con teclas de mods reales se repite en E-AV (etapa 8).
- T-5-03: con la sensibilidad de la rueda a 1,0 y sin paso discreto (valores por defecto), cada pulsación = una
  ranura.

### Etapa 6. Inventario e interfaz

| ID | Pasos | Resultado esperado |
| --- | --- | --- |
| T-6-01 | Inventario: mover el puntero con el stick; saltar entre ranuras con la cruceta | Movimiento fluido; el salto recorre todas las ranuras, armadura y mano secundaria incluidas |
| T-6-02 | Cruz / Cuadrado / Triángulo sobre una ranura | Tomar/soltar, tomar la mitad o dejar uno, mover la pila (mayúsculas + clic) |
| T-6-03 | Cofre, horno, mesa de trabajo, yunque, encantamientos, aldeano | Todas las acciones posibles con el mando |
| T-6-04 | Inventario creativo: pestañas, búsqueda, desplazamiento | Pestañas con un clic (Cruz; `selectTab` es privado, TD-010); desplazamiento con el stick derecho y L1/R1; el campo de búsqueda no recibe pulsaciones del mando |
| T-6-05 | Menús: principal, pausa, opciones, lista de mundos, controles | Navegables con el puntero; Círculo vuelve |
| T-6-06 | Chat (campo de texto enfocado) | El mando no escribe; Círculo cierra |
| T-6-07 | Cambiar la escala de la interfaz y la ventana a 925 × 530 | El puntero y el salto entre ranuras siguen alineados |
| T-6-08 | Usar el ratón en una pantalla mientras el mando está conectado | El ratón manda; el puntero no salta de vuelta |
| T-6-09 | (E-AV) Mantener el clic del panel táctil con un libro de Iron's Spells, elegir con el stick derecho y soltar | Se abre la rueda, la cámara no gira, se elige el hechizo apuntado |
| T-6-10 | (E-DEV) Cursor libre sin pantalla: con el volcado activo, comprobar en el registro que la cámara no gira con el cursor suelto | Sin giro; al capturar el ratón de nuevo, la cámara vuelve a responder |

Notas de la etapa 6 (TD-010): T-6-01 confirma primero que `glfwSetCursorPos` actualiza `MouseHandler#xpos` (si no,
el puntero se mueve pero los clics caen en la posición anterior). Triángulo = mover pila por `slotClicked` (AT 4).

### Etapa 7. Configuración

| ID | Pasos | Resultado esperado |
| --- | --- | --- |
| T-7-01 | Editar `arcanecontroller-client.toml` con el juego cerrado | Los cambios se aplican al iniciar |
| T-7-02 | Editarlo con el juego abierto | Se recargan sin reiniciar y sin errores de hilos |
| T-7-03 | Poner valores no válidos (texto, fuera de rango, botón inexistente) | Se corrigen con aviso en el registro; el juego no falla |
| T-7-04 | Pantalla de configuración desde la lista de mods | Abre, guarda y se puede manejar con el mando |
| T-7-05 | Reasignar botones y cambiar de perfil | Efecto inmediato y persistente tras reiniciar |
| T-7-06 | Borrar el archivo de configuración | Se regenera con los valores por defecto |
| T-7-07 | Con «Siguiente perfil» en un botón: pulsarlo con el stick y R2 mantenidos | Sale «Perfil N»; se aplica el perfil nuevo; se suelta lo del mando y nada queda pegado |
| T-7-08 | Con «Abrir configuración del mando» en un botón: pulsarlo en el juego | Se abre la pantalla; Círculo vuelve al juego |
| T-7-09 | Restablecer un perfil modificado | Pide confirmación; solo cambia ese perfil |

Notas de la etapa 7 (TD-011): tres perfiles; el perfil 1 son las secciones de siempre del `.toml`. T-7-03 usa un
archivo legible con valores no válidos: con sintaxis TOML rota, Forge detiene el arranque antes que el mod.

### Etapa 8. Compatibilidad y estabilidad

| ID | Pasos | Resultado esperado |
| --- | --- | --- |
| T-8-01 | Todas las pruebas C-* en E-AV | Resultado por mod en `TEST_RESULTS.md` y `COMPATIBILITY.md` |
| T-8-02 | 30 min de juego en E-AV con el mando, comparando con 30 min sin el mod | FPS medio y avisos «Can't keep up» sin diferencia apreciable (umbral a fijar al planificar la etapa) |
| T-8-03 | Desconectar y reconectar el mando 20 veces seguidas | Sin errores, sin teclas pegadas, sin aumento de memoria apreciable |
| T-8-04 | Instancia con Controllable o Controlify añadido (instancia aparte) | Arcane Controller avisa y no lee el mando; el juego no crashea por su culpa |
| T-8-05 | Lanzar E-AV con TLauncher | Mismo comportamiento que con la copia o Prism |
| T-8-06 | Añadir un mod nuevo según `COMPATIBILITY.md` | El procedimiento funciona sin rehacer el análisis |

Notas de la etapa 8 (2026-12-22): se planificaron versiones reducidas de T-8-02 (10 + 10 min; no más de un 5 % menos de
FPS) y T-8-03 (5 desconexiones), y el usuario decidió saltarlas. Para T-8-03 hay que dejar PS «Sin asignar»: si no, abre
el mapa al apagar el mando. T-8-04 no se hace con los mods reales.

### Etapa 9. Entrega

| ID | Pasos | Resultado esperado |
| --- | --- | --- |
| T-9-01 | `gradlew build` | Un JAR en `build/libs` sin dependencias empaquetadas inesperadas |
| T-9-02 | Copia del JAR por el usuario en una instancia limpia de pruebas, siguiendo el README | Funciona con las instrucciones escritas |
| T-9-03 | Conjunto R completo | Todo superado o con limitación documentada |

## Pruebas de compatibilidad (grupos de riesgo de `COMPATIBILITY.md`)

Todas en E-AV, por Bluetooth, en la etapa indicada. Cada mod probado pasa de «Pendiente de prueba» a
«Verificado» o «Incompatible confirmado» en `COMPATIBILITY.md`.

| ID | Grupo (riesgo) | Mods | Prueba | Resultado esperado | Etapa |
| --- | --- | --- | --- | --- | --- |
| C-01 | Menús radiales manejados con el ratón (Alto) | Iron's Spells, Ars Nouveau, Relics | Abrir la rueda con el botón asignado, elegir con el stick, lanzar | Se puede elegir; la cámara no gira con la rueda abierta. Si falla: módulo de `compat` | 8 |
| C-02 | Interceptan clics y rueda en inventarios (Alto) | Mouse Tweaks, JEI, Sophisticated Core/Backpacks | Tomar, soltar, repartir y mover pilas con el mando; clic en la lista de JEI; botones de las mochilas | Sin acciones duplicadas ni perdidas. Si Mouse Tweaks interfiere: reserva `slotClicked` (TD-004) | 6, 8 |
| C-03 | Cantidades no estándar (Medio) | Runic Skills, Sophisticated Backpacks | Tomar la mitad y mover pilas grandes | Cantidades correctas | 6, 8 |
| C-04 | Campos de texto (Alto) | JEI (buscador), Occultism (almacén), Sophisticated Backpacks (filtros), Xaero (puntos de ruta) | Enfocar el campo y pulsar botones | El mando no escribe ni bloquea el teclado; Círculo quita el foco o cierra | 6, 8 |
| C-05 | Teclas propias (Alto) | Curios, Iron's Spells, Ars Nouveau, Relics, Occultism, Blood Magic, Sophisticated Backpacks, Traveler's Backpack, Jade, JEI, Xaero | Asignar una tecla de cada mod a un botón y usarla | La acción ocurre igual que con el teclado | 5, 8 |
| C-06 | Rueda + agacharse (Medio) | Traveler's Backpack, Blood Magic, Iron's Spells | R3 + L1/R1 | Cambia la herramienta o el modo como con agacharse + rueda | 8 |
| C-07 | Pantallas que piden cursor (Medio) | Patchouli, Modonomicon, Xaero's World Map, Cloth Config, YACL, MezzConfig GUI, Embeddium, Aether (Cumulus), Apothic Attributes, Twilight Forest, cfm, Refurbished Furniture, Gravestone, Villagers Reborn, Bountiful | Abrir, navegar, pulsar botones; en el mapa, arrastrar y acercar | Todo alcanzable con el puntero; arrastre y zoom posibles (Pendiente para el mapa) | 6, 8 |
| C-08 | Cámara (Medio) | Botania (crafting halo), Mowzie's Mobs, L_Ender's Cataclysm | Usar el halo; recibir sacudidas e inmovilizaciones | La cámara del mando no anula los efectos ni rompe el halo | 8 |
| C-09 | Movimiento y eventos del jugador (Medio) | Artifacts (doble salto), Mowzie's Mobs, Iron's Spells (canalizar con «usar») | Doble salto con Cruz; canalizar manteniendo L2 | Igual que con el teclado | 5, 8 |
| C-10 | HUD y renderizado (Bajo) | Jade, Xaero's Minimap, Embeddium, ImmediatelyFast, Botania, Iron's Spells / Ars 'n Spells | Ver el HUD de Arcane Controller con todos activos | Sin solapes ni fallos de dibujo | 7, 8 |
| C-11 | Otros mods de mando | Controllable, Controlify (no instalados) | T-8-04 | Aviso y backend apagado | 8 |
| C-12 | Mods de riesgo Bajo o Ninguno | El resto de la tabla | Jugar una sesión normal en E-AV | Sin errores de Arcane Controller en el registro | 8 |

## Entrada mixta: teclado, ratón y mando a la vez (TD-005)

En E-DEV y repetidas en E-AV, por Bluetooth. En todas: **ningún error ni excepción de Arcane Controller en el
registro** y, al soltar todo, el jugador queda quieto, sin atacar, usar ni agacharse (salvo un modo alternar
activado a propósito).

| ID | Pasos | Resultado esperado | Etapa |
| --- | --- | --- | --- |
| M-01 | Mantener W y empujar el stick hacia delante; soltar primero uno y luego el otro, en ambos órdenes. Repetir con W + stick hacia atrás | Mientras el teclado mueve, manda el teclado (TD-005, punto 2); al soltar todo, se detiene. Nunca se queda andando | 4 |
| M-02 | Mantener la barra espaciadora y pulsar y soltar Cruz; luego al revés (Cruz mantenida, espacio pulsado y soltado) | El salto sigue mientras alguna fuente lo mantenga; soltar en una fuente no suelta lo de la otra; al soltar ambas, deja de saltar | 5 |
| M-03 | Romper un bloque con el clic izquierdo mantenido y pulsar y soltar R2 | Sigue rompiendo hasta soltar el ratón | 5 |
| M-04 | Romper con R2 mantenido y hacer clic y soltar con el ratón | Sigue rompiendo hasta soltar R2 | 5 |
| M-05 | Con «Agacharse: alternar» y «Correr: alternar» activados: alternar con Mayús/Ctrl, después con R3/L3, mezclando | El estado cambia una vez por pulsación, de cualquier fuente; nunca parpadea en cada tick | 5 |
| M-06 | Girar con el ratón y el stick derecho a la vez; abrir y cerrar el menú de pausa y provocar un tirón (cargar chunks) con el stick movido | Los giros se suman sin saltos; tras la pausa o el tirón no hay giro brusco | 4 |
| M-07 | En el inventario: mover el puntero con el stick, luego con el ratón, luego otra vez con el stick | El dispositivo activo cambia sin pelea; el puntero no vuelve solo a la posición anterior | 6 |
| M-08 | Enfocar el buscador de JEI con el ratón y pulsar todos los botones del mando; escribir con el teclado; pulsar Círculo | El mando no escribe ni borra; el teclado escribe con normalidad; Círculo quita el foco o cierra | 6 |
| M-09 | En la hotbar y en una lista con desplazamiento (creativo, JEI), alternar rápido la rueda del ratón y L1/R1 | Cada paso mueve una posición; la ranura elegida coincide con la que se ve | 5, 6 |
| M-10 | Con R2, L2, el stick y Cruz mantenidos, Alt+Tab a otra ventana y volver | Al perder el foco se suelta todo lo del mando; al volver no actúa nada hasta pulsar de nuevo (rearme) | 5 |
| M-11 | Con R2 y el stick mantenidos, apagar el mando (botón PS) | Se suelta todo lo del mando; el teclado y el ratón siguen funcionando | 5 |
| M-12 | Con el stick y R2 mantenidos, pulsar en el teclado las teclas de Curios, Sophisticated Backpacks, Traveler's Backpack y Blood Magic | La pantalla o acción del mod funciona; lo del mando se suelta; al cerrar, nada actúa hasta volver a pulsar | 5, 8 |
| M-13 | Con W mantenida en el teclado, abrir y cerrar el inventario con Triángulo | Ninguna tecla queda pegada; al volver a pulsar W, el jugador anda | 6 |
| M-14 | Pulsar y soltar un botón del ratón en una pantalla mientras el mando mantiene Cruz (clic) en otra ranura | Ningún clic doble ni arrastre involuntario; ningún botón queda pulsado | 6 |
| M-15 | Editar y guardar `arcanecontroller-client.toml` con botones del mando mantenidos | Se aplica la configuración, se suelta lo del mando y no hay avisos de hilo | 7 |
| M-16 | 2 minutos pulsando al azar teclado, ratón y mando, abriendo y cerrando inventarios, chat y menús | Sin crash, sin excepciones, sin teclas pegadas al final | 6, 8 |

Comprobación de hilo (TD-005, punto 7): en todas las pruebas M, el registro no debe contener avisos de la guardia
de hilo. La revisión de código de cada etapa confirma que no hay accesos a `KeyMapping`, `MouseHandler` o GLFW
fuera de los manejadores del hilo principal.

## Regresión

| ID | Prueba | Cuándo |
| --- | --- | --- |
| R-01 | Iniciar sin mando (T-3-01) | Cada etapa desde la 3 |
| R-02 | Conectar, desconectar y reconectar (T-3-02, T-3-04, T-3-05) | Cada etapa desde la 3 |
| R-03 | Teclado y ratón sin cambios (T-4-08, T-6-08) | Cada etapa desde la 4 |
| R-04 | Moverse, girar, saltar, atacar, usar, cambiar de ranura | Cada etapa desde la 5 |
| R-05 | Abrir el inventario, mover una pila, cerrar | Cada etapa desde la 6 |
| R-06 | `gradlew test` completo | Cada commit que toque `core/` |
| R-07 | Entrada mixta: M-01, M-02, M-03, M-10 y M-16 | Cada etapa desde la 5 |
