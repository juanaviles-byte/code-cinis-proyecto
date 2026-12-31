# Para Code: empezar en el Lenovo, con la 15

**30-12-2026.** De la dirección. **Se parte de cero, por decisión del autor.** No hay otro equipo, ni historial anterior, ni llaves viejas: no los busques ni los esperes. Todo está en este Git.

| Carpeta | Qué es |
| --- | --- |
| `CodeCinis` | El mod entero, en la 15.0. Se compila solo con esto |
| `guia` | La guía del autor, la auditoría, el medidor y este encargo |
| `otros` | Nexo Arcano (tablet y teléfono) y el mando. **No se tocan todavía.** Al mando le faltan partes del código: se usa su JAR, en `CodeCinis/libs/nuestros` |

**Comprobado en la nube:** se compila con Gradle desde cero y da el mismo contenido que el JAR probado; el juego abre desde una carpeta vacía y da la clase del autor; el estreno de la llave funciona con una de prueba. **Sin probar:** Windows, el Lenovo y su tarjeta.

## Parte 1. El proyecto
1. Lee `AUDITORIA-LENOVO.txt`, en el Escritorio.
2. Herramientas: Java 17 para programar (Microsoft Build of OpenJDK, 64 bits), Git para Windows y Python 3. Enciende las rutas largas de Windows. **Pide permiso al autor antes de instalar cada una.**
3. El proyecto va en `C:\dev\code-cinis-proyecto`: clonado desde GitHub (`juanaviles-byte/code-cinis-proyecto`, **privado**), o descomprimido del ZIP, que ya trae su `.git`. Si el espacio de GitHub todavía no existe, lo crea el autor en su cuenta, **privado y vacío**, y tú subes.
4. En `CodeCinis`: `bash tools/libs.sh`, que copia del juego instalado los cuatro mods que hacen falta para compilar.
5. `bash armar.sh`. La primera vez Gradle baja varios GB. Termina en `LISTO`. La huella no coincide con la del JAR probado, porque cambia al compilar.
6. **No reemplaces todavía el JAR del juego.** El que está instalado es el probado.

## Parte 2. Revisar el juego
El autor ya lo instaló con `INSTALAR.cmd`. Con el juego abierto y con su permiso:
1. Menú: «Code Cinis 15.0». F3: NVIDIA GeForce RTX 4060. `logs/latest.log` sin errores de `codecinis`, de la luz ni de «Mundo vivo». Si algo no compila en NVIDIA, copia el error entero.
2. En un mundo nuevo de prueba, `/locate structure codecinis:aldea_hongal` y `minecraft:village_plains`: camina, habla con alguien agachado, entra a tres casas y quédate hasta que duerman.
3. Lanza un conjuro: aviso del logro con su melodía. Recorre el capítulo Logros con el mando.
4. Con la 3: un edicto, el sello mirando a un vecino, y El Hilo.

## Parte 3. Medir
`guia/5-mide.ps1`, en Normal, Alta y Máxima (guía, parte 6). Repite la aldea y el hongal de noche con «Mundo vivo» apagado, y anota `/codecinis_luz mide`. **Esta es la primera medida:** no se compara con cuadros de antes.

## Parte 4. La llave nueva y la primera versión firmada
**Solo si las partes 2 y 3 salieron bien.** El autor ya aprobó hacer una llave nueva.
1. En `CodeCinis`: `bash tools/pruebas.sh`, que deja `pruebas.log`. Termina en error mientras haya fallas, aunque sean conocidas. Hoy pasan 242 de 257; las otras son de seis grupos conocidos, en `tools/publicar/conocidas.txt`.
2. `bash tools/publicar/estrena.sh RUTA/mods/codecinis-15.0.jar pruebas.log`, con el JAR **que está en el juego**. Crea la llave en `~/.codecinis`, un cargador que la reconoce y `build/publicado`. **Nunca abras, muestres ni copies la llave privada.**
3. **Pídele al autor que copie `.codecinis` a un pendrive.** No sigas hasta que diga que lo hizo.
4. Sube `build/publicado` a `versiones/` del espacio público `juanaviles-byte/code-cinis`, en dos envíos: primero el JAR y `.gitattributes`; después, solo `indice-pruebas.txt`. `instalar-codecinis.zip` no se sube. La carpeta `pruebas/` de antes se deja como está.
5. Con el juego cerrado, saca `codecinis-15.0.jar` de `mods` a otra carpeta y descomprime `instalar-codecinis.zip` en la del juego. El menú tiene que decir «Code Cinis 15.0» y, a los pocos minutos, que está al día.
6. Confirma en Git `llave-publica.txt` y `codecinis-cargador.jar`: esos sí se guardan.

**Desde la próxima:** `armar.sh`, las pruebas y `publica.sh`. Así vuelve a llegar sola al menú.

**Al terminar:** `HECHO.md` en la raíz, con lo medido y lo que falló. Confírmalo y súbelo al espacio privado.

## Cuidado
- **`code-cinis-proyecto` es privado y no se hace público nunca:** trae clases ocultas y logros reservados. Al espacio público solo va lo de `build/publicado`.
- **No nombres los logros reservados** en informes ni al autor: quiere descubrirlos.
- **La tablet va al final.** Su app se firma de nuevo y se instala desde cero.

## Qué trae de nuevo la 15
- **Aldeas:** catorce tipos. Plantillas en `structures/aldea/<tipo>`, su lista en `data/codecinis/aldeas/piezas.json`, colocación en `aldeas/obra`. En los cinco biomas de siempre van dentro de `villages.json` y las `village_*.json` de Minecraft; si el terreno no da, nace la aldea original.
- **Personas:** `aldeas/` y `core/aldeas`. Una aldea «despierta» con alguien cerca que no esté en modo espectador. Se guarda en el mundo (`Aldeas`). Con Villagers Reborn, lo que llevan en la mano solo se dibuja.
- **Casas:** `core/hogar` (reglas) y `aldeas/hogar`. Amobla de a poco, pensando en otro hilo.
- **Mundo vivo:** `core/vivo`, `client/vivo`, `shaders/vivo`, y las reglas en `assets/codecinis/vivo.json`. Fila nueva en Ajustes, «Mundo vivo». En Ligero no corre nada. `shaders/luz/comun.glsl` usa 65 números.
- **Señales:** `senales/Senal`, `Senales`, `Emisores`, `Fuentes`.
- **La 3:** tres variantes (`core/canciller/Manera`) y tratos con la aldea (`canciller/Aldea`).
- **`mas/Cargado`: úsalo siempre en el servidor en vez de `isLoaded`, `hasChunk` y `hasChunksAt`.** Esos dicen que sí apenas se pide un pedazo de mundo, y leerlo antes de tiempo detenía el juego varios segundos. También lo hacía `camino/Sucesos` en la 13.1.
- **Los encargos se guardan por su número:** los nuevos van al final de `encargos.txt`. No lo reordenes.

## Qué trae de la 14
- **Dibujos nuevos en HD.** Solo cambia el paquete HD; el Normal queda igual. Fila nueva en Ajustes, «Los dibujos». Está en `client/calidad/Dibujos`.
- **La luz del mundo.** `client/luces` y `assets/codecinis/shaders/luz`. Ligero y Normal: nada, ni un programa cargado. Alto y Máximo la encienden. Si un programa no compila, se apaga sola y lo dice el registro. Se frena sola si bajan los cuadros.
- **La calidad ya manda.** `client/calidad/Topes`: granos, huellas, seres vestidos y distancias según el nivel. Sugiere un nivel una sola vez y no cambia nada por su cuenta. Avisa una vez si el juego quedó en la tarjeta Intel habiendo una NVIDIA.
- **La clase 3 se rehizo: Canciller del Velo.** Conserva número, identificador, páginas 806 y 807, recetas y lo guardado. Reglas en `core/canciller`, servidor en `canciller`, pantalla en `client/canciller`, términos en `data/codecinis/canciller/acuerdos.json`.
- **El puente y la posta, para cualquier clase** y para quien no tiene. El estado es del mundo; lo que cada uno prometió es suyo.
- **Logros.** `logros/Logros` (servidor), `client/logros` (el aviso y el capítulo) y `client/interfaz/Tablilla` (el marco). La lista está en `data/codecinis/logros.json`.
  - Casi todos miran lo que ya se guarda, de a un doceavo cada cinco ticks. Lo que nadie guardaba se cuenta ahí.
  - Cada uno trae su melodía escrita en la lista; hay un sonido por pilar (`logro.*`).
  - Los que no se anuncian van en el capítulo `otros` y nunca viajan a quien no los tiene. **No los nombres en las notas, en `HECHO.md` ni al autor:** quiere descubrirlos.
  - `client/logros/PaginaLogros` también cambia los avisos de progreso de Minecraft por los nuestros.
- **Arreglos de lo que encontraste en la 13.1:**
  - El gesto de la cara con la mano vacía ahora se mira antes que `EntradaSoberano` y `EntradaViva`. Anda también bajo un techo macizo; no se mete con trampillas, cofres ni con alguien arriba.
  - Con una parte en la mano y mirando al aire, el primer botón es guardarla en el libro.

**La máscara y el pulso siguen siendo secretos:** no los nombres en las notas ni donde lea el segundo jugador.

## El equipo
Lenovo LOQ 15IRH8: i7 de 13ª, RTX 4060 y 16 GB. Cabe un Minecraft y una compilación a la vez; dos Minecraft, no. Mientras se mide, nada más abierto. Los ajustes ya vienen puestos en el juego; `perfil-LEEME.md` explica cada uno.
