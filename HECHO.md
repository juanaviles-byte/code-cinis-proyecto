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

# La 16.9, de prueba, 31-12-2026

**Es una prueba: no se publicó ni se firmó.** Se jugó solo en la copia `C:\dev\prueba-16`, en un mundo nuevo, «Prueba 16.9». El juego del autor, sus mundos y su configuración no se tocaron.

## Lo que quedó
| Qué | Cómo |
| --- | --- |
| Rama | `la-17`. Se jugó el JAR armado en `18623f8`, antes de que llegaran la clase 45 y lo demás de la dirección |
| Compilar | `armar.sh` termina en LISTO |
| Pruebas sin juego | Con lo último de la rama pasan 270 de 285 (en `18623f8`, 265 de 280). Las 15 que fallan son las de los seis grupos de `conocidas.txt` |
| Pruebas del servidor | En `18623f8`, 532 de 533; la que fallaba estaba vieja y se puso al día. Con lo último de la rama, 535 de 538: dos fallan por la clase 45 y una falló por azar (repetida sola, pasa). Ver abajo |
| Instalada | Solo en la copia: la 16.0 de la copia se apartó en `apartado/mods-16.0` y se puso `codecinis-16.9.jar`. Al terminar se repuso la 16.0 y la 16.9 quedó apartada, sin borrar |
| Juego del autor | Sin cambios: sigue con el cargador y la 16.0 activa, la misma del segundo jugador; la 15.0 quedó guardada. La 16.9 nunca se puso ahí |
| Registro | Sin errores de `codecinis` ni de la luz en NVIDIA. Lo único de `codecinis` es el aviso esperado de que sobra un JAR en `mods` |

## Lo revisado
Todo con teclado y ratón, manejando la ventana desde Code. **El mando físico no se pudo apretar.**

| Qué | Resultado |
| --- | --- |
| Chispa | Bien de frente, en tercera persona y vista de frente. Vuela, prende al caer, echa raíces cortas de luz y deja una marca oscura en el suelo |
| Atrapar con carta | Bien sin clase y con la 42, la 3 y la 19: un animal y un enemigo débil con cada una. El animal se queda; el enemigo débil se va con el aspecto de la clase. Un aldeano no cabe en una carta, y lo dice |
| Puntero | Con clase: su signo quieto, rojo sobre un enemigo, verde sobre un cofre y esquinas de carta sobre lo que se puede atrapar. Sin clase se ve la cruz de Minecraft |
| Cambio de clase | En el atril del mundo de prueba. La barra cambia al tiro; los corazones, de a poco: las dos últimas piezas se ven gastadas y lo que se pierde vuelve con la forma nueva. No se esperó el día entero |
| Globo del aldeano | Agachado y con la mano libre: el globo sale chico, sobre la cabeza, y la cara queda a la vista |
| Mesa de viaje | Abre, fabricó tablones de un tronco y devolvió al inventario el tronco que quedó adentro al cerrar |
| Las seis vetas | Están las seis en terreno nuevo y se picaron una de cada una; todas sueltan lo suyo. Se buscaron leyendo el mundo guardado (3233 trozos) y se llegó con comandos, no a pie |
| Noche con el libro afuera | En el hongal: el libro no aclara la noche |
| El mar | Desde arriba se ve hasta el fondo; buceando, bien |
| Lluvia entera | Llega de a poco, en medio minuto, y se va de a poco, en un minuto |

Vetas contadas en esos 3233 trozos: glosita 31.058, cinisita 26.659, umbrío 16.794, ámbar de raíz 11.968, lunaria 4.537 y vigilita 1.267. La vigilita sale solo en montaña alta (entre 83 y 179): en la sabana donde se empieza no hay ninguna.

## Medidas
Las mismas condiciones de la 15: NVIDIA, ventana maximizada (1920x1009), vista 20, simulación 8, sin tope ni sincronía, 4 GB, `/codecinis_luz mide`, 5 segundos cada una. **Otro mundo y otros lugares que en la 15,** y con la app de Claude abierta. La copia carga 44 mods.

Con la calidad en **Máxima**:

| Lugar | Quieto | Lo más lento | Caminando | Lo más lento | La 15, quieto |
| --- | --- | --- | --- | --- | --- |
| Aldea de llanura, día | 188 | 10,28 ms (97) | 160 | 15,71 ms (64) | 246, 9,24 ms (108) |
| Hongal, noche | 221 | 9,92 ms (101) | 237 | 8,68 ms (115) | 228, 9,79 ms (102) |
| Costa honda, día | 344 | 6,33 ms (158) | 347 | 7,25 ms (138) | sin medir |
| Captura de cerca, en la costa | 300 | 7,09 ms (141) | | | sin medir |

- **El hongal quedó igual que en la 15.** La costa y la captura van sobradas.
- **La aldea bajó,** y lo más lento quedó bajo 100. No es la luz: en la misma vista, Normal dio 205 y Alta 190, y la luz en Máxima cuesta lo mismo que antes, 0,62 ms. La aldea de este mundo es otra y la 16.9 le suma 6 edificios. Para comparar de verdad hay que medir la 16.0 en esta misma aldea; no se hizo.
- Caminando en la aldea se cruzó una calle y se terminó frente a una puerta; en el hongal se caminó de lado sobre un hongo; en la costa se entró al agua.
- La luz en Máxima costó entre 0,46 y 0,81 ms por cuadro.

## Lo que falló y cómo se resolvió
1. **Una prueba del servidor estaba vieja:** `chispaVuelaDoceBloques` esperaba la Chispa de antes. En la 17 vuela más rápido y cruza su alcance en 8 ticks. Se puso al día la prueba; el juego no cambió.
2. **El atril del mundo de prueba ofrecía la clase 0, que está en suspensión.** En `mas/DesdeCero`, «ninguna clase nombrada» se guarda como 0, que también es el número de una clase, y por eso se saltaba el filtro de `activas.txt`. Corregido, con su prueba del servidor, `elAtrilOfreceSoloLasQueEstanEnJuego`: falla sin el arreglo («el atril ofrece la clase 0») y pasa con él. **No se alcanzó a mirar en el juego después de corregir:** la pantalla del computador se bloqueó.
3. **Dos pruebas del servidor fallan con la clase 45.** Es de lo que sube la dirección: se anota y no se tocó.
   - `sonidosdecadaclase`: «tarotista: L2 a un enemigo contestó 0 y negó 0».
   - `rev_todas_con_todas`: «de 0 a 45 la base se confundió», y lo mismo desde cada una de las demás clases.
4. **`botanicorenuevoysitios` falló una vez** («renuevo dejó 4», pide 5). Repetida sola pasó: es azar de la prueba.

## Para mirar: es de diseño y no se cambió
- **La pista sale dos veces,** abajo a la izquierda y a la derecha: «Habla con el animal», «Elige el metal que vas a cargar».
- **Con una carta en la mano,** frente a un aldeano la pista dice «Saludar», pero actúa la carta; frente a un animal dice «Habla con el animal».
- **El mismo animal se puede atrapar varias veces seguidas.**
- **En el atril,** la clase que ya se lleva sigue saliendo como «Página cerrada».
- **El ámbar de raíz** pide pala; con pico se rompe igual, más lento.
- **Bajo tierra con visión nocturna** aparecen manchas grandes amarillo verdosas en la pantalla. Pueden ser partículas vistas de muy cerca; no se buscó la causa.
- **Desde muy alto sobre el mar** el horizonte se ve curvo.
- **Al abrir el juego** sale la página «Sobra un archivo», por el JAR suelto de la prueba. Es lo esperado.
- **Registro:** un aviso de `rendertype_entity_translucent_emissive` («Sampler2») sin origen claro, y un cuadro colgado en mala posición al generar terreno, como en la 15.

## Sin probar
- **El mando físico.** Nada de la lista se revisó con el mando.
- Encontrar las vetas explorando a pie.
- El cambio de corazones durante el día de juego completo.
- Que el libro no ofrezca las clases en suspensión, que no aparezcan sus portadores y que sus instrumentos no salgan en JEI.
- Lo que la dirección subió después a la rama: se compiló y se corrieron las pruebas, pero no se jugó.
- El atril, en el juego, después del arreglo.
- Medir la 16.0 en los mismos lugares de este mundo.

## Lo que quedó en el Lenovo, sin borrar
- `C:\dev\prueba-16`: la copia de prueba, con el mundo «Prueba 16.9». En esa copia «Agacharse» quedó en Alternar y el salto automático encendido. En `apartado` están la 16.9 que se jugó y la 16.9 con el arreglo.
