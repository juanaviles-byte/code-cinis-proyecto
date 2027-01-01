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

# La 17, 31-12-2026

**Es una prueba: no se publicó ni se firmó.** Primero se jugó la 16.9 y después la 17.0 completa, que la reemplaza. Las dos solo en la copia `C:\dev\prueba-16`, en mundos nuevos con la misma semilla: «Prueba 16.9» y «Prueba 17». El juego del autor, sus mundos y su configuración no se tocaron.

## Lo que quedó
| Qué | Cómo |
| --- | --- |
| Rama | `la-17`. La 16.9 se jugó armada en `18623f8`. La 17.0, armada en `271de16`, y al final con el arreglo del aviso tapado |
| Compilar | `armar.sh` termina en LISTO |
| Pruebas sin juego | 17.0: pasan 279 de 294. Las 15 que fallan son las de los seis grupos de `conocidas.txt`. Antes de sumar las 5 pruebas nuevas, 274 de 289. En la 16.9, 265 de 280 |
| Pruebas del servidor | 17.0: pasan las 538, ninguna falló. Son las 537 de la rama y la del atril. En la 16.9, 532 de 533: la que fallaba estaba vieja y se puso al día |
| Instalada | Solo en la copia. Al terminar se repuso ahí la 16.0. La 16.9 y la 17.0 quedaron apartadas, sin borrar |
| Juego del autor | Sin cambios: sigue con el cargador y la 16.0 activa, la misma del segundo jugador; la 15.0 quedó guardada. Ni la 16.9 ni la 17.0 se pusieron ahí |
| Registro | Sin errores de `codecinis` ni de la luz en NVIDIA, en las dos. Lo único de `codecinis` es el aviso esperado de que sobra un JAR en `mods` |

## Lo revisado
Todo con teclado y ratón, manejando la ventana desde Code. **El mando físico no se pudo apretar, y no hubo segundo jugador.** Se llegó a los lugares con comandos, no a pie.

### En la 17.0
| Qué | Resultado |
| --- | --- |
| Atril del mundo de prueba | Bien: ya no ofrece la clase 0, que está en suspensión. La 45 sale por su nombre |
| La 45 | Bien. Lanza cartas; al unir 3, 4 y 5 salen «La Lanza», «La Casa» y «La Corona». L2 a un enemigo da una carta («Fuerza, al revés»), al aire hace la tirada y a un amigo le presta una («Le prestaste El Velo»). La cruceta izquierda dice lo de tu casa y la derecha muestra el cielo. Las tres cartas no tapan los corazones ni la barra |
| La 3: unir puntos | Bien. En recta, «Torre: por aquí no se pasa». En diagonal, «Alfil: entra por el costado». En L, «Caballo: saltas». Largo, de 8, «Dama: pega más. Que no te toquen». El segundo punto tiene que quedar a su alcance: de lejos no se marca |
| La 3: edicto | Cuatro puntos cerrados sobre un enemigo: «Ley: aquí nada arde» y «Mate: no tiene salida». **«Jaque» no se llegó a ver** |
| La 3: enroque | Bien. Agachado y con una vaca: «Enroque con Vaca», y cambian de lugar |
| La 3: tablero grande | En Tu clase, Acuerdos: salen los pares con sus casillas. Se puede Apartar o Acercar, una vez por día («Ya moviste hoy»). Al acercar un par varios días quedó con la marca roja de choque |
| Atrapar con carta, con la 3 | Bien: «Carta nueva: Vaca», y el puntero muestra las esquinas de carta sobre la vaca |
| Un asunto | A los 3 días: «Tarotista viene a pedirte algo». L2 y «Lo que vino a pedir» abren el globo, que dice qué pide: 2 lunaria o 4 velas. Ver abajo las salidas |
| Vidrio y vidrio de color | Bien. Una pared grande se ve como un solo paño, con marco alrededor. Al quitar un bloque del medio, el hueco queda con su marco |
| Paneles | Se unen, pero ver «Para mirar» |

**Las salidas del asunto.** Los días se adelantaron con comandos y lo que pedían se dio con comandos: no se jugó de corrido.
- **Oír al otro:** jugada. «Lo llama. Después, háblale», y llegó el otro portador. Al hablarle, el globo dice lo que pide cada uno.
- **Repartir entre los dos:** jugada. Sin oír al otro, «Primero hay que oír a los dos». Sin lo suficiente, «Te falta la mitad de lo de alguno». Con todo, «La mitad para cada uno. Quedan en paz»: se llevaron la mitad de cada cosa (de 4 velas quedaron 2, de 10 vidrios quedaron 5) y cada uno dejó un regalo.
- **Ahora no:** jugada. Cierra el globo y el asunto sigue abierto.
- **Darle la razón:** solo se vio ofrecida. Sin lo que pide, «Todavía no tienes lo que pide»; con ello, el globo dice «Le entregas lo que pide. El otro lo va a recordar». No se eligió.
- **Pelear a su lado:** no salió. Es de las crisis, y no hubo ninguna.

### Solo en la 16.9
No se repitieron en la 17.0.

| Qué | Resultado |
| --- | --- |
| Chispa | Bien de frente, en tercera persona y vista de frente. Vuela, prende al caer, echa raíces cortas de luz y deja una marca oscura en el suelo |
| Atrapar con carta | Bien sin clase y con la 42, la 3 y la 19: un animal y un enemigo débil con cada una. El animal se queda; el enemigo débil se va con el aspecto de la clase. Un aldeano no cabe en una carta, y lo dice |
| Puntero | Con clase: su signo quieto, rojo sobre un enemigo, verde sobre un cofre y esquinas de carta sobre lo que se puede atrapar. Sin clase se ve la cruz de Minecraft |
| Cambio de clase | En el atril del mundo de prueba. La barra cambia al tiro; los corazones, de a poco: las dos últimas piezas se ven gastadas y lo que se pierde vuelve con la forma nueva. No se esperó el día entero |
| Globo del aldeano | Agachado y con la mano libre: el globo sale chico, sobre la cabeza, y la cara queda a la vista |
| Mesa de viaje | Abre, fabricó tablones de un tronco y devolvió al inventario el tronco que quedó adentro al cerrar |
| Las seis vetas | Están las seis en terreno nuevo y se picaron una de cada una; todas sueltan lo suyo. Se buscaron leyendo el mundo guardado (3233 trozos) |
| Noche con el libro afuera | En el hongal: el libro no aclara la noche |
| El mar | Desde arriba se ve hasta el fondo; buceando, bien |
| Lluvia entera | Llega de a poco, en medio minuto, y se va de a poco, en un minuto |

Vetas contadas en esos 3233 trozos: glosita 31.058, cinisita 26.659, umbrío 16.794, ámbar de raíz 11.968, lunaria 4.537 y vigilita 1.267. La vigilita sale solo en montaña alta (entre 83 y 179): en la sabana donde se empieza no hay ninguna.

## Medidas
Las mismas condiciones de la 15: NVIDIA, ventana maximizada (1920x1009), vista 20, simulación 8, sin tope ni sincronía, 4 GB, `/codecinis_luz mide`, 5 segundos cada una. **Otro mundo y otros lugares que en la 15,** y con la app de Claude abierta. La copia carga 44 mods. Cada casilla: cuadros por segundo, y lo más lento (uno de cada cien cuadros).

Con la calidad en **Máxima**:

| Lugar | 16.9, en la mañana | 17.0, en la tarde | La 15 |
| --- | --- | --- | --- |
| Aldea de llanura, día, quieto | 188 · 10,28 ms (97) | 187 · 14,98 ms (67) | 246 · 9,24 ms (108) |
| Aldea, caminando | 160 · 15,71 ms (64) | 158 · 16,50 ms (61) | |
| Hongal, noche, quieto | 221 · 9,92 ms (101) | 174 · 15,06 ms (66) | 228 · 9,79 ms (102) |
| Hongal, caminando de lado | 237 · 8,68 ms (115) | 154 · 15,63 ms (64) | |
| Costa honda, día, quieto | 344 · 6,33 ms (158) | 247 · 10,54 ms (95) | sin medir |
| Costa, entrando al agua | 347 · 7,25 ms (138) | 214 · 12,48 ms (80) | sin medir |
| Captura de cerca, en la costa | 300 · 7,09 ms (141) | 191 · 12,81 ms (78) | sin medir |

En esa tabla la 17.0 parece más lenta en el hongal, la costa y la captura. **No es la 17.0: es la tarde.** Para saberlo se midieron las dos en la tarde, una tras otra, recién abiertas, en el mismo punto y sin nada compilando:

| Lugar, quieto, en Máxima | 16.9 | 17.0 |
| --- | --- | --- |
| Hongal, noche | 172 · 14,93 ms (67) | 174 · 15,06 ms (66) |
| Costa honda, día | 210 · 12,29 ms (81) | 192 · 12,50 ms (80), con una vaca al frente. Media hora antes, 247 |

- **La 17.0 cuesta lo mismo que la 16.9.** En el hongal dan igual. En la costa la diferencia es menor que lo que cambia la misma versión de una abierta a otra.
- **En la tarde el Lenovo dio menos con las dos,** y lo más lento quedó entre 60 y 95 por segundo, bajo los 100 de la 15. No se buscó la causa. El equipo estaba enchufado, con el plan de energía «Equilibrado», la app de Claude abierta y varias horas de trabajo encima.
- **No es la luz.** En Máxima costó entre 0,45 y 0,81 ms por cuadro, lo mismo en las dos y a toda hora.
- **La aldea** dio lo mismo en las dos (188 y 187), y menos que en la 15 (246). La aldea de este mundo es otra y la 17 le suma edificios. Para comparar de verdad hay que medir la 16.0 en esta misma aldea; no se hizo.
- Con la calidad más baja, en la tarde: aldea 171 en Normal y 190 en Alta; hongal 185 y 162; costa 213 y 190. De Normal a Máxima cambia poco.
- Caminando: en la aldea se cruzó una calle; en el hongal se caminó de lado sobre un hongo, y en la 17.0 el personaje se cayó y terminó frente a un muro; en la costa se entró al agua. La captura de la 17.0 cayó justo al empezar la medida en Máxima.

## Lo que falló y cómo se resolvió
1. **Una prueba del servidor estaba vieja:** `chispaVuelaDoceBloques` esperaba la Chispa de antes. En la 17 vuela más rápido y cruza su alcance en 8 ticks. Se puso al día la prueba; el juego no cambió.
2. **El atril del mundo de prueba ofrecía la clase 0, que está en suspensión.** En `mas/DesdeCero`, «ninguna clase nombrada» se guarda como 0, que también es el número de una clase, y por eso se saltaba el filtro de `activas.txt`. Corregido, con su prueba del servidor, `elAtrilOfreceSoloLasQueEstanEnJuego`: falla sin el arreglo («el atril ofrece la clase 0») y pasa con él. En la 17.0 se miró en el juego: ya no la ofrece.
3. **El aviso de lo que pasó con un portador no se alcanzaba a leer.** Al cerrar la conversación, la pista «Clic dcho.: hablarle» volvía a salir en menos de un segundo y tapaba «llegó. Háblale» o «quedaron en paz». La cuenta de «lo estás mirando» bajaba mientras la conversación estaba abierta, y al cerrarla empezaba de nuevo. Pasaba cuando la conversación duraba más que lo que se le miró antes, o sea, casi siempre. Corregido en `Portadores.mirada`, con sus pruebas, `MiradaTest`: dos fallan sin el arreglo y las cinco pasan con él. Se miró en el juego: la pista sale la primera vez que se le mira y, después de una conversación de 7 segundos, no vuelve. Si se deja de mirarlo y se vuelve, sale otra vez, como antes.
4. **A media rama (`c601865`) fallaban dos pruebas del servidor con la clase 45,** `sonidosdecadaclase` y `rev_todas_con_todas`, y `botanicorenuevoysitios` falló una vez por azar. Con la 17.0 completa pasan las tres. No se tocó nada.

## Para mirar: es de diseño y no se cambió
De la 17.0:
- **Los paneles de vidrio** se unen, pero una pared de paneles vista de frente casi no se ve: solo una línea arriba y otra abajo, sin marco a los costados. El hueco de un panel quitado sí queda con su marco.
- **Un segundo asunto no llegó** en unos 25 días adelantados con comandos, ni acercando piezas en el tablero. Por el código es azar, y después de un trato la tensión del par queda en un cuarto.
- **En la rueda del portador,** con Intro no se eligió el gesto marcado: se abrió el libro en «Portadores». Con el ratón, bien. No se repitió para estar seguro.
- **El segundo clic derecho con el sello** a un bloque lejano abre «el plano» («Un hueco al oeste…», «Todo calza: no hay huecos cerca»). Puede ser lo esperado.
- **Sobre un piso de piedra lisa recién puesto** aparecieron brotes de plantas. No se buscó la causa.

De la 16.9, sin mirar de nuevo:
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
- **Dos jugadores.**
- **Un asunto jugado de corrido,** sin adelantar los días. «Darle la razón» y «Pelear a su lado» hasta el final. Una crisis y los siete días que la siguen.
- «Jaque» en un edicto.
- En la 17.0: la Chispa, el globo del aldeano, la mesa de viaje, las vetas, la noche con el libro, el mar buceando y la lluvia. Se vieron solo en la 16.9.
- Atrapar con carta con la 42 y la 19 en la 17.0.
- Encontrar las vetas explorando a pie.
- El cambio de corazones durante el día de juego completo.
- Que el libro no ofrezca las clases en suspensión, que no aparezcan sus portadores y que sus instrumentos no salgan en JEI.
- Medir la 16.0 en los mismos lugares de estos mundos.

## Lo que quedó en el Lenovo, sin borrar
- `C:\dev\prueba-16`: la copia de prueba, de nuevo con la 16.0, y con los mundos «Prueba 16.9» y «Prueba 17». En esa copia «Agacharse» quedó en Alternar y el salto automático encendido.
- En `C:\dev\prueba-16\apartado`: la 16.9 que se jugó y la 16.9 con el arreglo del atril; la 17.0 de `271de16` y la 17.0 con el arreglo del aviso; y los registros de las dos medidas de la tarde.

## Segunda revisión: lo corregido en `d1080ab`, 31-12-2026, tarde
Sigue siendo la 17.0 y sigue sin publicarse ni firmarse. Se jugó solo en la copia, en «Prueba 17», con teclado y ratón. Al terminar se repuso la 16.0 en la copia.

| Qué | Cómo |
| --- | --- |
| Compilar | `armar.sh` termina en LISTO |
| Pruebas sin juego | Pasan 280 de 295. Las 15 que fallan son las mismas de `conocidas.txt` |
| Pruebas del servidor | Pasan las 538, ninguna falló |
| `rev_costo_maestro_del_crisol` | Pasó. Aquí esa clase pesa 6,9 microsegundos por tick, y en las dos corridas anteriores 8,4 y 10,0. El límite es 250 |
| Registro | Sin errores de `codecinis` ni de la luz |

La prueba del costo mide tiempo de reloj. En el Lenovo queda unas 25 veces bajo el límite; en una máquina lenta u ocupada puede fallar sin que el juego haya cambiado.

### Lo que se miró
| Qué | Resultado |
| --- | --- |
| Rueda de un portador, sin pedido | Bien. Trae cuatro gestos: Desafiar, Contra dos, Dos contra dos y Cómo pelea. Al abrirla de nuevo queda marcado el último que se eligió; se probó con tres distintos |
| Intro en la rueda | Bien. Elige el gesto marcado: sobre «Cómo pelea» abrió el libro en ese portador, y sobre «Desafiar» empezó el duelo. Sobre un gesto que todavía no se puede, como «Contra dos», solo cierra la rueda |
| Rueda con pedido | Bien. Trae seis gestos y quedó marcado «Desafiar», el último elegido, aunque ahora está en otro lugar. Intro sobre «Lo que vino a pedir» abrió el globo |
| Atril | Bien. La clase puesta dice «Tu clase»; se probó con la 42. Sigue sin ofrecer la clase 0 |
| La pista sale una vez | Bien. Con la 42, «Habla con el animal»; con la 19, «Elige el metal que vas a cargar» |
| La pista con una carta en la mano | Bien. Vaca: «Atrapar con la carta». Aldeano: «No cabe en una carta». Enemigo entero: «Está fuerte: debilítalo»; debilitado: «Atrapar con la carta» |
| Un retrato por animal | Bien. La primera vez, «Otra carta: Vaca», y se gasta una carta. Después la pista dice «Ya tienes su retrato» y, si se usa igual, «De este ya tienes el retrato»: la carta no se gasta |
| Un pedido que espera | A los 10 días adelantados se abrió uno y el portador llegó cuando el personaje salió a campo abierto. Dentro de la plaza cercada de la sala no llegó en un minuto |
| «Darle la razón» | Jugada por primera vez. Se llevó los 10 polvos de hueso y dijo «Botánico de Ceniza se va conforme. Caballero de la Deuda lo va a recordar». El aviso se lee: la pista de hablarle ya no lo tapa |
| Paneles | Bien. La pared suelta de paneles lleva marco en las puntas |

Lo anotado antes sobre Intro en la rueda no era un error de Intro: la rueda abría marcada en el lugar de la vez anterior, y en ese lugar había otro gesto.

### Para mirar: no se cambió
- **El globo del pedido habló de un asunto que no se vio:** «Le dieron la razón a Botánico de Ceniza, y no a Guardia del Sello Vivo. No se olvidó». Ese asunto se había abierto y cerrado en la revisión anterior, sin que nadie llegara a contarlo. Puede ser resto de antes de la corrección.
- **«Todavía está fuerte. Déjala en 7 de vida o menos»** sale en femenino para un Disecado.
- **«Alguien te anda buscando» no se alcanzó a ver.** Se miró la pantalla un segundo después de cada día adelantado. Que el pedido se abrió se supo leyendo el archivo del mundo.

### Sin probar
- El Intro del teclado numérico: desde Code no se pudo apretar.
- Las manchas verdes bajo tierra con visión nocturna.
- Que se acerque solo quien ya andaba cerca.
- El mando físico y dos jugadores, igual que antes.

En `C:\dev\prueba-16\apartado` quedaron también la 17.0 de `d1080ab` y su registro.

## Publicada: la 17.0, 31-12-2026, 18:14
El autor dijo «publica».

| Qué | Cómo |
| --- | --- |
| JAR | El mismo que se probó, de `d1080ab`: `codecinis-17.0.jar`, huella `a2afc87a…d82b91` |
| Firma | `publica.sh` con `pruebas.log` (295 pruebas, las 15 fallas conocidas) y las notas de `tools/publicar/notas.txt` |
| Datos | `datos=4`. La 16.0 llevaba 3. Subió porque la 17 guarda cosas nuevas en los mundos: los asuntos entre libros y los retratos. Con eso el juego copia lo nuestro antes de abrir cada mundo |
| Parche | Desde la 16.0: 2,5 MB en vez de 23 |
| Publicado | `versiones/` de `juanaviles-byte/code-cinis`, en dos envíos: primero el JAR y el parche (`3afdfa3`), después el índice (`c3a0ecd`). El JAR y el parche bajados de GitHub tienen la misma huella que los firmados |

`main` de este Git privado sigue en la 16: la 17 está en `la-17`.

## La 17.1: la mesa de mando, 31-12-2026, noche
Rama `mesa`, `9d6c2ba`. Se siguió `guia/PARA-CODE-17.1.md`. **No se publicó ni se firmó.** Probada solo en la copia (`C:\dev\prueba-16`, mundo «Prueba 17»), con la clase 3, teclado y ratón.

| Qué | Resultado |
| --- | --- |
| `bash armar.sh` | LISTO. `codecinis-17.1.jar`, huella `c8383b3a…b10a2a9` |
| Pruebas sin juego | 301. Fallan las 15 conocidas y ninguna más: igual que en la nube |
| Pruebas del servidor | Pasaron las 538 |
| Registro del juego | Ningún error de Code Cinis en las dos sesiones |

Al publicar, `datos` sube a 5: el mundo guarda `data/codecinis_guerra.dat`, que es nuevo. Se vio el archivo en el mundo de prueba.

### Lo que se miró
| Qué | Resultado |
| --- | --- |
| Maniobras | Bien. Libro, Tu clase, Acuerdos, «Maniobras»: abre el tablero con el terreno de donde uno está, con sus casas, árboles, agua y los tres puestos. Al volver ofrece «Seguir la que dejaste» o «Empezar otra» |
| Ordenar con teclado | Bien. Intro toma y suelta, F cambia la postura, Q pasa a otra, E da la voz. Todos se mueven a la vez y «Mira» muestra quién le pegó a quién |
| Con ratón | Bien. Clic, arrastrar, clic derecho para la postura y el botón rojo |
| Una banda de verdad | Bien. La primera llegó el primer día. Después vinieron dos más, cada una al tercer día de la anterior. Con los subtítulos puestos se leyó el cuerno («Bramido siniestro») junto con el aviso: «Viene una banda a la aldea, por el sur. Abre el libro en Acuerdos: la mesa de mando» |
| La gente en el terreno | Bien. Al abrir la mesa y cerrarla aparecieron los 13 grupos. Caminan a su casilla, se ponen de frente y se golpean: el golpeado se pone rojo. Se leyó dónde estaba cada uno dos veces, al empezar y en la jornada 4: todos a ras de suelo (entre 62 y 70 de altura), ninguno sobre un techo de escalones ni de losas |
| Ayudar a pie | Bien. A mano limpia no pasa nada: hace falta sumar 14 de daño y el grupo devuelve el golpe. Con una espada de hierro, a los pocos golpes: «Les quitaste fuerza. Lo demás lo decide el tablero». Los golpes siguientes en la misma jornada: «Ya ayudaste en esta jornada» |
| Al terminar, perdiendo | Bien. «Hubo que ceder. Tu gente ya no daba más» y en el mundo «Hubo que ceder. Nadie murió. Heridos: 2». La gente se va del terreno. En el libro: «Nadie viene», «Quiénes saldrían hoy 3» con dos figuras apagadas y «2 grupos se están curando y vuelven en unos días», «Ganadas y perdidas 0 / 1». A los tres días volvió a decir 5 |
| Si nadie manda | Bien, los dos finales. Una vez: «Nadie mandó, y la aldea lo pasó mal. Heridos: 0». Otra: «La aldea se defendió sola. Heridos: 0» |
| Guardar | Bien. Se salió en la jornada 2 y al volver la mesa seguía en «Jornada 2 de 16», con todo en su casilla y la gente otra vez en el terreno |

### Medidas
En la aldea, quieto en el mismo punto, mirando la calle. Ventana de 1920x1009, vista 20, sin tope de cuadros. Cada cifra es de `/codecinis_luz mide`: cuadros por segundo, y entre paréntesis lo que tarda el cuadro y el más lento de cada cien.

| Calidad | Sin batalla | Con batalla de 13 grupos | Lo que cuesta la batalla |
| --- | --- | --- | --- |
| Máxima | 279 (3,59 ms; 8,25 ms) | 215 (4,66 ms; 9,70 ms) | 1,1 ms por cuadro |
| Ligera | 327 (3,06 ms; 6,51 ms) | 286 (3,49 ms; 7,58 ms) | 0,4 ms por cuadro |

- Lo más lento es dibujar a la gente. En Máxima cada grupo son hasta tres personas, y cada persona lleva cuerpo, ropa y lo que tiene en la mano. En Ligera es una persona por grupo, y se nota: cuesta menos de la mitad.
- El servidor casi no lo siente: el mundo tardó 10,8 ms por tick con batalla y 10,3 sin ella, siempre a 20 por segundo.
- En Ligera, la luz se midió en su nivel más bajo que deja la orden de medir. Es la medida más cercana a Ligera que se puede tomar hoy.
- **Esto es el Lenovo, con RTX 4060.** No dice cuánto dará el equipo con Intel N150: ahí no se midió.

### Para mirar: no se cambió
- **Un renglón del libro sale cortado.** Con la batalla empezada, en Acuerdos dice «Hay una bata  jornada.». El nombre («Hay una batalla andando») y el valor («jornada 2») no caben juntos con el dibujo de la espada, y el libro recorta los dos. Se arregla acortando los textos en `tools/guerra/textos.py`; por ejemplo «Batalla» y «jornada 2». No se cambió porque es elegir palabras, y porque no vino otra banda para verlo en pantalla.
- **La calidad Normal dibuja tres personas por grupo, igual que Máxima.** Solo Ligera dibuja una. Normal es la que tiene quien no eligió nada: un equipo chico que no pase a Ligera paga la batalla completa.
- **Se puede perder yendo 6 a 1.** Pasó: con dos puestos y seis puntos, la batalla terminó por retirada («Tu gente ya no daba más»). La regla está bien, pero la mesa no muestra cuánta fuerza queda antes de tener que ceder.
- **«Nadie mandó, y la aldea lo pasó mal. Heridos: 0».** Perdió sin un solo herido. Se lee raro.
- **El aviso de la banda se encima con las ayudas de la derecha.** La segunda línea («libro en Acuerdos: la mesa de mando») queda sobre «Abre el plano: busca huecos ocultos».
- **El aviso no se ve si llega con el libro abierto.** La primera banda llegó así y solo se supo al entrar a Acuerdos.
- **El libro dice «Quiénes saldrían hoy 5» y en la mesa hay 6:** no cuenta a quien se cuida.
- **Salir de la mesa con Esc deja en el mundo**, no en el libro.
- **La página «Ahora» no nombra la banda** en «Lo siguiente».

### Sin probar
- **Ganar una batalla de verdad.** La única que se mandó se perdió. Después se adelantaron 19 días esperando otra y no vino. Quedan sin ver el aviso de victoria, lo que entrega la aldea y los heridos a dos días.
- El equipo chico (Intel N150, 8 GB), el mando físico y dos jugadores.
- El cuerno no se oyó: desde Code no hay sonido. Se leyó por los subtítulos.

### Lo que quedó en el Lenovo
- En `C:\dev\prueba-16\apartado`: los registros `registro-17.1-maxima.log` y `registro-17.1-ligera.log`, y la 17.1 probada en `mods-17.1-9d6c2ba`.
- En «Prueba 17», el personaje de prueba quedó con una espada de hierro y el mundo con unos 27 días más.
- El juego de verdad y sus mundos no se tocaron.
