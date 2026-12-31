# Hecho en el Lenovo, 30 y 31-12-2026

**La 15.0 está instalada, medida, firmada y publicada.** El menú dice «Code Cinis 15.0» y «Estás al día».

## Lo que quedó
| Qué | Cómo |
| --- | --- |
| Computador | LOQ 15IRH8, i7-13620H, RTX 4060 de 8 GB (controlador 621.47), 16 GB en dos módulos, 1920x1080 a 144 Hz. Sin problemas en la auditoría |
| Herramientas | OpenJDK 17.0.21.1 de Microsoft, Git 2.56.1.2, GitHub CLI 2.108.0, Python 3.13.17. Las rutas largas ya estaban encendidas |
| Git privado | `juanaviles-byte/code-cinis-proyecto`. Se comprobó que fuera privado antes de subir; sin sesión da 404 |
| Compilar | `armar.sh` termina en LISTO |
| Pruebas | Pasan 242 de 257. Las 15 que fallan son de los seis grupos de `conocidas.txt` |
| Juego | Paquete `CodeCinisPrueba`, Forge 47.4.28, 34 mods, 4096 MB |
| Llave | Nueva, en `~/.codecinis`. El autor dijo que ya la copió a un pendrive. La pública es `CodeCinis/tools/publicar/llave-publica.txt` |
| Publicado | `versiones/` de `juanaviles-byte/code-cinis`, en dos envíos: JAR y `.gitattributes`, después el índice. El JAR bajado de GitHub tiene la misma huella que el probado. `pruebas/` no se tocó |
| Cargador | En `mods`. El JAR suelto quedó en `mods-apartados-20261230-235831`, en la carpeta del juego |
| Clase del autor | Un mundo sin estrenar la da bien con el cargador nuevo. Se probó en una copia de «Para comenzar», que ya se quitó |

## Medidas
NVIDIA, ventana maximizada (1920x1009), vista 20, simulación 8, sin tope ni sincronía, 4 GB. Cada una dura 5 segundos, con el jugador **quieto**. «Lo más lento» es uno de cada cien cuadros, con `/codecinis_luz mide`.

Con la calidad en **Máxima**:

| Lugar | Cuadros, promedio | Lo más lento | En cuadros |
| --- | --- | --- | --- |
| Aldea de llanura, día | 246 | 9,24 ms | 108 |
| Hongal, noche | 228 | 9,79 ms | 102 |
| Hongal, noche, sin «Mundo vivo» | 250 | 8,86 ms | 113 |
| Cueva | 446 | 6,41 ms | 156 |
| Nether | 371 | 5,54 ms | 181 |

Con la calidad en **Alta**, cambiando solo la luz con el medidor:

| Lugar | Luz Normal | Luz Alta | Luz Máxima |
| --- | --- | --- | --- |
| Aldea, día | 235 | 229 | 234 |
| Aldea, noche | 246 | 250 | 250 |

- La luz en Máxima le cuesta a la tarjeta unos 0,6 ms por cuadro. «Mundo vivo», unos 20 cuadros en el hongal.
- Con `5-mide.ps1`: tarjeta entre 58 y 72 %, hasta 70 grados, 42 a 49 W; procesador, unos 2 hilos de 16; hasta 5,2 GB en total para Java. En F3 la memoria del juego llegó a 67 %.

**Queda en Máxima:** lo más lento pasó de 100 en todos los lugares, aunque en el hongal por muy poco. **Vista en 20, por decisión del autor** (el perfil traía 16). Tope de 140 y sincronía, repuestos. Si aparecen tirones, primero se baja la vista a 16.

## Lo que falló y cómo se resolvió
Los tres quedaron corregidos en los scripts el 31-12-2026. Se comprobó compilando, corriendo las pruebas y firmando en seco con una llave desechable. No cambia el juego ni lo publicado.
1. **Gradle no partía desde la app de Claude:** «Unable to establish loopback connection». Java no puede usar ahí la carpeta temporal de `AppData`. `tools/entorno.sh` la cambia a `~/.gradle`, solo para esa orden. Lo cargan `armar.sh` y `tools/pruebas.sh`; `./gradlew` a solas, no.
2. **`estrena.sh` se cayó leyendo `pruebas.log`** (`MalformedInputException`): en Windows el registro sale en CP1252 y el publicador lee UTF-8. Ahora `publica.sh` convierte una copia cuando hace falta. La llave no se rehízo.
3. **`python3` en Windows es un acceso directo a la tienda,** y `armar.sh` lo prefiere. Ahora se prueba cada Python y se usa el primero que de verdad funciona.

## Para mirar
- **El mundo «Prueba» tiene hoy otra clase, no la del autor.** El mundo trae la suya y ya la entregó una vez; el cambio es de antes de poner el cargador. Lo más probable es que se haya cambiado en la sala, pero no hay registro que lo pruebe. No se tocó.
- **«Prueba» se creó con el mod Bountiful,** que no viene en el paquete. Forge avisa y quita sus cuatro registros (un bloque y tres objetos).
- **Registro del juego:** sin caídas ni errores de `codecinis` o de la luz. Hay avisos de cuadros colgados en mala posición al generar terreno; no se buscó de qué mod son.
- **Ajustes del libro:** en «La veta del mundo», la opción «La enciende la magia» se sale del borde de la página cuando está elegida.
- **Al medir en «Prueba»** se usaron comandos. El jugador volvió a su lugar, en supervivencia y a la misma hora; la lluvia quedó apagada.

## Sin probar
- Medir caminando, y Normal y Alta completas en todos los lugares.
- Conversar con aldeanos, entrar a las casas y verlos dormir.
- Lanzar un conjuro y ver el aviso del logro; el capítulo Logros con el mando.
- La clase 3: el edicto, el sello y El Hilo.
- El segundo jugador: tiene que instalar una vez a mano `instalar-codecinis.zip`.
- La tablet: no se tocó.
