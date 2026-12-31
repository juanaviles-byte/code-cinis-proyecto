# Bloques: cómo conectarlo

Todo está escrito y ensayado, pero **no está conectado**. Lo conecta quien dirija la app, cuando el usuario lo apruebe.

El ensayo se hizo el 26-12-2026 en una copia desechable de `etapa-0` en `024ff32` (0.4.5), dentro de un emulador del PC. Se probó: abrir el libro, pasar a Bloques, cambiar de clase, volver al libro con esa clase, cerrar la app y reabrirla en Bloques. No se probó con un PC vinculado, con Bluetooth ni en la tablet.

El mismo día se repitió sobre `5060da9` (0.4.6): el parche entra, la app unida se arma en un solo archivo de código, abre en Bloques y pasa al libro.

**Versión de hoy del parche:** rehecho sobre `9dab668`, que ya trae el estante del libro y las portadas aprobadas. Entra limpio y la app unida compila. Esta versión no se abrió en un emulador ni en la tablet.

## Paso a paso

Desde la carpeta de la app, con todo guardado en git:

1. **Trae la carpeta.** Copia `bloques/` completa a la app, o une la rama `interfaz-bloques`: agrega archivos dentro de `bloques/` y cambia dos líneas de `referencias/code-cinis-libro-visual.md`, las que pidió el director.
2. **Aplica el parche.** `git apply --3way bloques/conexion.patch`. Cambia tres archivos:
   - `herramientas/apk.sh`: compila Bloques y copia sus dibujos a una carpeta propia, `assets/bloques/`, para no pisar los del libro.
   - `app/src/nexo/app/tres/HiloLibro.java`: el libro se arma la primera vez que se muestra. Si la persona usa Bloques, no gasta memoria.
   - `app/src/nexo/app/Principal.java`: todo lo demás. Está en la tabla de abajo.
3. **Borra la copia repetida de la materia.** `git rm -r bloques/src/nexo/materia`. La de la app, en `comun/src/nexo/materia`, es la que vale: es igual, con un método más que agregó el libro (`Materia.cambio()`). Mientras exista, `apk.sh` la salta.
4. **Compila** con `herramientas/apk.sh`, como siempre.
5. **Comprueba en la tablet**: Ajustes > Vista > Bloques; un dibujo hecho en el libro aparece en Bloques; un artefacto recibe el sí y los tres «no» del simulador; vincular; panel táctil; girar; prueba corta y prueba larga.

Si el parche no entra porque la app cambió: `bloques/herramientas/probar-conexion.sh etapa-0` lo ensaya en una copia y dice dónde falla. Se corrige en `bloques/salida/ensayo/` y `rehacer-parche.sh` lo vuelve a escribir.

**Para deshacer:** `git apply -R bloques/conexion.patch`. El libro queda como estaba; lo guardado no cambia.

## Qué hace cada cambio en `Principal.java`

| Dónde | Qué hace |
| --- | --- |
| `interfaz(bloques)`, nuevo | Cambia de vista y lo recuerda. Solo una está despierta: la otra suelta la pantalla. |
| `casa`, nuevo | Contesta todo lo que Bloques pide: pedidos al juego, dibujos, ajustes, PC, Bluetooth y resultados. |
| `onCreate`, `onResume`, `onPause`, `onDestroy` | Abren, despiertan, duermen y cierran la vista elegida. |
| `onBackPressed` y `salir` | En Bloques, atrás cierra lo abierto. Si no hay nada abierto, se sale tocando dos veces. |
| `panelFluidez` | Agrega «Vista: Libro en 3D / Bloques». |
| `vestir` | Viste también a Bloques. Acepta clases que el libro aún no tiene. |
| `contestar` | La respuesta del juego va a la vista que preguntó. |
| `conectado`, `cortado`, `aviso`, `pedirCodigo` | Muestran el estado del PC y abren el teclado de números dentro de Bloques. |
| `llego` | Pasa brasa y mala senda. |
| `onSensorChanged` | Pasa la inclinación. |

Lo nuevo de este lado está en `bloques/app/src/nexo/app/`: `Cubos.java` (dedo, dibujos y ajustes), `tres/HiloBloques.java` (un hilo, 60 cuadros, descanso a 30 y pruebas) y `tres/PantallaBloques.java` (gráfica; usa la misma `GlAndroid` del libro). `bloques/app/src/nexo/prueba/` es solo de la app de prueba y no entra.

## Nombres

La app ya usa los nombres internos completos de Code Cinis, igual que Bloques: no hay nada que traducir. Lo guardado con nombres cortos lo convierte `Aspecto.completo`.

El séptimo pilar es `oficio` por dentro y «Oficio y Naturaleza» en pantalla. Los conjuros `chispa` y `candil` se llaman igual en los dos lados.

## Las dos versiones y la materia

Cada artefacto tiene una ficha común en `recursos/artefactos/` y dos formas: la base (libro) y la cúbica (Bloques).

- **Una sola simulación:** `nexo.materia`. No conoce la pantalla ni el juego.
- **Datos:** `recursos/materia/`, uno por clase, más `comun.txt`. Todo archivo de clase necesita `barrido_vivo` y `barrido_resto`. Bloques lleva los suyos en `assets/bloques/materia/`, porque el libro agregó reglas propias a `jardin.txt` y `linea.txt`: ahí los granos caídos se deshacen. Conviene unirlos cuando se decida cuál vale para los dos.
- **Versiones base:** en `13f5839` el libro ya las tomó todas y las adaptó. Las de `base/nexo/motor/` quedan de modelo.
- **Lo que no es materia viva:** las chispas, el humo y la ceniza que flotan en el lugar 3D (`Ambiente.java`). Tienen profundidad y la materia es plana.

## Lo que Bloques le pide a la app

Los pedidos al juego son los mismos del libro y van por `Interfaz.avisos`: `verter`, `trazo:chispa`, `trazo:candil`, `marca`, `proyectar`, `recoger-ritual`, `sembrar`, `juicio`, `eslabones` y `juramento`. Son nuevos `plazo` y los de los artefactos de los grupos 1 a 4, todos **propuesta** (ver «Lo que falta en el código actual»).

Lo demás pasa por `Interfaz.app`. Si no se conecta, los botones responden pero no hacen nada fuera de la pantalla.

| Llamada | Nombre | Qué espera |
| --- | --- | --- |
| `ajuste` | `detalle` | 0 Ligero, 1 Medio |
| `ajuste` | `luz` | brillo de noche: 0 Automático, 1 Encendido, 2 Apagado |
| `ajuste` | `cuadros` | contador de cuadros: 0 No, 1 Sí |
| `ajuste` | `hora`, `clima` | lo elegido en Hoy para probar: hora 0 a 4, clima 0 a 2. Solo cuentan mientras el juego no mande los suyos |
| `ajuste` | `apoyada` | 1 al apoyar la tablet, 0 al despertar |
| `enlace` | `clase` | guardar el libro elegido, con el nombre completo |
| `enlace` | `interfaz` | `libro`: volver al libro en 3D |
| `enlace` | `version` | buscar una versión nueva |
| `enlace` | `prueba` | `corta` (los 26 libros, unos cinco minutos) o `larga` (diez minutos) |
| `enlace` | `compartir` | compartir los resultados |
| `enlace` | `vincular`, `codigo` | empezar a vincular; después, los seis números |
| `enlace` | `frase` | abrir el teclado de Android y enviar la frase |
| `enlace` | `bluetooth`, `visible` | encender Bluetooth; hacer visible la tablet |
| `enlace` | `teclado` | `latino` o `españa` |
| `enlace` | `mueve`, `toca` | mover el puntero (`x,y`) y hacer clic |

Los valores guardados se devuelven al abrir con `Interfaz.ajustar(nombre, valor)`.

## La hora y el clima (propuesta, sin conectar)

El cielo de las ventanas y de los lugares abiertos sigue la hora y el clima. Hoy usa datos de ejemplo, que se cambian con dos botones en la cinta Hoy.

**Lo mínimo que tendría que mandar el juego:** dos números.

| Dato | Valores |
| --- | --- |
| hora | 0 a 23999, la del mundo donde está el jugador: 0 amanece, 6000 mediodía, 12000 atardece, 18000 medianoche |
| clima | 0 despejado, 1 lluvia, 2 tormenta |

**Cada cuánto:**
- Al conectarse y al cambiar de mundo.
- Cuando cambia el clima, o cuando la hora salta (dormir, un comando).
- Una vez por minuto, para corregir. Entre un aviso y otro, la app adelanta sola la hora.

Son unos pocos bytes por minuto. No hace falta mirar el mundo a cada rato: el clima y los saltos se avisan cuando ocurren.

**Dónde entra:** `Interfaz.cielo(hora, clima)`, en el hilo de dibujo (`HiloBloques.avisa("cielo", …)`, que espera si hay una prueba en marcha). Desde la primera llamada, los botones de prueba de Hoy desaparecen y manda el juego. El paso de un estado a otro es gradual.

**Por decidir al conectarlo:** qué mostrar en el Nether y en el End, que no tienen cielo, y qué hacer si el mundo tiene la hora detenida. En ese último caso la app seguiría sola hasta el aviso siguiente; se arregla con un tercer dato, «el tiempo corre: sí o no».

## Aviso que falta: el libro te aceptó

Quien todavía no tiene clase ve su frase de portada hasta que el libro lo acepta. Desde ahí queda solo el nombre. **El juego todavía no manda ese aviso.** Cuando exista, la app llama `Interfaz.acepta(true)`; mientras tanto, se ve la frase.

## Textos de ejemplo

Hoy, Misiones, Crónica, Árbol y Accesos muestran contenido de ejemplo, como el libro actual. Están en `Dia.java`, `Mapa.java`, `Escrito.java`, `Progresos.java` y `Cofre.java`.

## Lo que falta en el código actual

- **El juego no conoce los pedidos nuevos.** Son **propuestas**. El simulador del libro ya acepta, como propuesta, `plazo` y todos los de la tabla, con los mismos nombres y datos . Desde `13f5839` acepta también `rodeo`, `pendon`, `frontera` y `niebla`. Sin PC, la app practica y dice que sí. `plazo`, del Segador del Pacto, lleva 1 byte: 1 corto, 2 medio o 3 largo. Los demás:

| Pedido | Clase | Qué lleva |
| --- | --- | --- |
| `voto` | `heraldo_de_los_dioses` | de 1 a 3 bytes: palabras en orden (0 Cuidar, 1 Decir, 2 Volver) |
| `escudo` | `baluarte_del_temple` | 1 byte: 0 Onda, 1 Guarda |
| `camino` | `sombra_del_umbral` | hasta 64 bytes: casillas de 16×16 en orden |
| `cinturon` | `alquimista_errante` | 4 bytes: qué frasco va en cada lugar |
| `aleacion` | `maestro_del_crisol` | 2 bytes: los dos metales, el menor primero |
| `formacion` | `monarca_del_abismo` | 5 bytes, uno por sombra: 0 adelante, 1 detrás, 2 descansa |
| `sello` | `arquitecto_del_sello` | 1 byte de ley (0 el fuego no hiere, 1 los golpes pesan menos, 2 quien ataca queda marcado) y hasta 48 casillas de 16×16 |
| `par` | `senor_de_los_elementos` | 2 bytes, el menor primero: 0 fuego, 1 hielo, 2 rayo, 3 piedra |
| `guardias` | `campeon_del_codice` | 3 bytes distintos, las guardias en orden: 0 Alta, 1 Media, 2 Baja |
| `senal` | `vigia_del_horizonte` | 1 byte de nota (0 Camino, 1 Peligro, 2 Refugio, 3 Mira esto) y de 2 a 7 estrellas, una casilla de 16×16 cada una |
| `constructo` | `invocador_de_materia` | 5 bytes, el bloque de cada lugar (cabeza, torso, brazo corto, brazo largo, base): 0 hierro, 1 cobre, 2 piedra |
| `sentencia` | `inquisidor_del_umbral` | 3 bytes, las pruebas en el orden en que se unen: 0 huella, 1 llave, 2 hilo |
| `pulso` | `filo_tempestuoso` | de 3 a 6 bytes: la espera entre un toque y el siguiente, en veintavos de segundo, de 2 a 26 |
| `rodeo` | `cazador_de_sombras` | 1 byte de lado (0 izquierda, 1 derecha) y 16 casillas de 16×16: 8 de las huellas y 8 del rodeo |
| `pendon` | `caballero_del_alba` | 24 bytes de tela (12×8, dos bits por casilla: 0 blanco, 1 oro, 2 rosa, 3 azul) y 1 byte: 0 a ti, 1 a tu lado, 2 a todos |
| `frontera` | `guardia_del_sello_vivo` | 8 bytes: la distancia al centro en ocho direcciones, de 22 a 60, desde arriba y siguiendo el reloj |
| `urna` | `nigromante_de_escoria` | 1 byte: 0 pico, 1 casco, 2 escudo |
| `tiro` | `artillero_de_forja` | 3 bytes: cápsula (0 maciza, 1 punta, 2 racimo), presión (0 baja a 2 alta) y golpe (0 suave a 2 firme) |
| `incienso` | `boticario_del_alba` | 3 bytes: mal (0 veneno, 1 herida, 2 miedo) y dos hierbas distintas (0 romero, 1 lavanda, 2 manzanilla, 3 salvia, 4 caléndula, 5 rosa) |
| `niebla` | `destilador_sombrio` | 32 bytes: una casilla de 16×16 por bit, por renglones; siempre 90 llenas |

- **Inclinación y dos dedos:** conectados, pero solo se pueden probar en la tablet.
- **Los paneles de la app** («Buscar versión nueva» y el permiso para instalar) conservan el estilo del libro cuando se abren desde Bloques.
- **Memoria con las dos vistas:** si la persona pasa del libro a Bloques, el libro queda dormido y no suelta su memoria hasta cerrar la app. Falta medir cuánto es en la tablet.
