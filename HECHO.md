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

## La 17.3, con la 17.1 y la 17.2 adentro: 01-01-2027

Rama `luz-4060`, desde `d7c9395`. Se siguió primero «el paso extra» de `guia/PARA-CODE-17.3.md`: implementar, prueba básica y optimizar para la NVIDIA. **No se publicó ni se firmó nada.** Todo se probó en las copias (`C:\dev\prueba-16` y `C:\dev\prueba-una`); el juego de verdad y sus mundos no se tocaron.

### Resumen
| Qué | Resultado |
| --- | --- |
| Sin subir al empezar | Dos arreglos míos de la 17.2 (atril y número de hoja). Van en este mismo commit, sobre `luz-4060`. No se pisó nada |
| `bash armar.sh` | LISTO. `codecinis-17.3.jar`, sha256 `e6348a6d36ad9fcdc82a0098b10fffc20027f0e65fb133caec94f54841c868ca` |
| Pruebas sin juego | 313, fallan 15: las mismas 15 conocidas de la 17.2 (`build/la173-fallan.txt`) |
| Pruebas en el servidor | 543 de 543, a la primera (`build/la173-servidor.txt`) |
| Tarjeta que dibuja | **NVIDIA GeForce RTX 4060 Laptop GPU** (OpenGL 4.6.0 NVIDIA 621.47). Lo dicen `/codecinis_luz mide` y F3. No es la del procesador |
| Prueba básica, en Máxima | Bien: entra al mundo, el registro **no** dice «la luz del mundo no anda en este equipo» en ninguna de las sesiones, un farol hace sombra de noche y cambiar de nivel y volver queda bien |
| Meta: 144 cuadros en la aldea | **Se cumple antes de tocar nada:** 266 quieto y 242 caminando. Después, 294 quieto y 286 caminando |
| Meta: la luz entera bajo 3 ms | **Se cumple:** lo más caro que se encontró fue 2,41 ms (una sala de lava hecha a propósito). Después, 2,13 ms |
| Optimización | Dos cambios quedan (B y C), uno se descartó (A) porque salió peor. Se ve igual: fotos en `guia/fotos-17.3` |

### 1. Implementar
La rama ya traía los tres arreglos de `code-arreglos-17.1`. Encima van dos arreglos de la 17.2 que estaban sin subir, los dos comprobados en el juego con este JAR:
- **El libro no salía del atril.** Agachado y con la mano vacía, la clase tomaba el clic (con la clase 3 respondía «Los puntos van en el suelo») y el atril nunca lo recibía. Ahora, si se mira un atril con libro, ese gesto es del atril (`client/viva/EntradaViva.java`). Comprobado: el libro sale y el rótulo queda en «Atril». Si la clase ya está a medio trazar algo, el gesto sigue siendo de la clase: eso no se cambió.
- **El número de hoja de tratados y tomos quedaba encima de la línea del marco.** Ahora va sobre ella (`client/libros/PantallaLibro.java`). Comprobado en «La Boda que No Arreglamos»: «1 / 2» queda dentro del marco.

### 2. Prueba básica
- Compila y entra al mundo «Prueba 17» con los 34 mods, en Máxima.
- El registro no trae el aviso de la luz apagada. Están guardados en `C:\dev\prueba-16\apartado`: `registro-17.3-medidas-antes.log`, `registro-17.3-optimizar.log` y `registro-17.3-final.log`.
- **Farol de noche:** un farol en una plataforma de pasto, con un pilar de dos bloques y una oveja al lado. Alumbra un charco de luz corto y deja una cuña más oscura detrás del pilar y detrás de la oveja. La sombra es suave: se nota mejor desde arriba. Fotos `farol-de-noche.jpg` y `farol-de-noche-desde-arriba.jpg`.
- **Cambiar de nivel y volver:** la orden de medir pasa por Normal, Alta y Máxima y vuelve. Se corrió unas veinte veces y la luz siempre volvió bien. No se hizo desde «Ajustes» del libro.
- **Foto de noche y foto de día:** `aldea-noche-despues.jpg` y `de-dia-despues.jpg`.

### 3. Medidas antes de tocar
La 17.3 tal como llegó. Máxima, pantalla completa de 1920x1080, vista 20, sin tope de cuadros, nada más abierto. Cada fila es una pasada de `/codecinis_luz mide`. Los puntos se fijan con `/tp`, así que se pueden repetir.

| Lugar | Cómo | Cuadros (ms; el más lento de cada cien) | Luz entera | `onda` | `farol` | `mundo` | Lo más lento |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Sabana abierta, de noche, sin faroles (−45,5 70 250,5) | quieto | 280 (3,57; 7,68) | 1,36 ms | 0,029 | 0,013 | 0,984 | `mundo` |
| Aldea del socavón, de noche, llena de faroles (`/tp @s -45.5 42 250.5 180 10`) | quieto | 266 (3,76; 7,35) | 1,75 ms | 0,026 | 0,096 | 1,414 | `mundo` |
| La misma | caminando, adelante y atrás | 242 (4,13; 8,10) | 1,82 ms | 0,024 | 0,105 | 1,479 | `mundo` |
| Cueva con lava (`/tp @s -55.5 -43 283.5 0 15`) | quieto | 276 (3,62; 7,92) | 2,41 ms | 0,025 | 0,018 | 2,146 | `mundo` |
| Nether (`/tp @s 6.5 97 -4.5 0 20`) | quieto | 628 (1,59; 3,06) | 0,32 ms | 0,016 | 0,013 | 0,160 | `mundo` |

- La cueva con lava es una sala de 31 por 10 por 31 con el piso entero de lava que hice yo bajo tierra, para tener el caso más pesado. No es una cueva natural.
- `onda` y `farol` casi no pesan. Todo el costo está en `mundo`, el paso final a pantalla completa.
- El procesador gasta 0,12 ms por cuadro y 0,20 ms por tick en Máxima (0,09 y 0,08 en Alta).
- Caminando en la cueva y en el Nether se midió al final, con el JAR definitivo: está en la tabla del punto 4.

### 4. Optimizar
Para probar cada cambio sin recompilar se puso el sombreador en un paquete de recursos de la copia: la orden de medir lo vuelve a cargar. Al final se quitó el paquete, se armó el JAR y se midió otra vez con el JAR.

Primero se midió dónde se va el tiempo de `mundo` en la sala de lava, apagando una parte a la vez (solo para saber; no se dejó nada apagado):

| Parte de `mundo` | Cuánto pesa en la sala de lava |
| --- | --- |
| El relieve que sale del dibujo (13 lecturas por píxel cercano) | 0,46 ms |
| La sombra de cada foco (lava, forja, altar): un rayo por foco y por píxel | 0,46 ms |
| El sol o la luna que entra por las ventanas: un rayo por píxel bajo techo | 0,33 ms |
| Todo lo demás | 0,7 ms |

Los cambios, de a uno, en la sala de lava y quieto (mismo punto, parado sobre una piedra):

| Cambio | Cuadros | Luz entera | `mundo` | Queda |
| --- | --- | --- | --- | --- |
| Como llegó | 292 | 2,34 ms | 2,022 | |
| A. Guardar en una lista los cuatro vecinos de media resolución y usarlos para la sombra y los faroles | 252 | 2,88 ms | 2,596 | **No: salió peor.** Creo que es porque la tarjeta maneja mal las listas que salen de una función; no lo comprobé |
| B. En los focos, no buscar sombra donde la luz no llega o la cara mira para otro lado; los cuerpos se miran solo si la luz pasó | 300 | 2,23 ms | 1,934 | Sí |
| B + C. Pesar esos cuatro vecinos una sola vez, en una sola vuelta, para la sombra y los faroles | 311 | 2,13 ms | 1,813 | Sí |

En la aldea de noche, mismo punto, mismo día, como espectador (no se cae y no se mueve):

| | Cuadros (ms; el más lento de cada cien) | Luz entera | `mundo` |
| --- | --- | --- | --- |
| Como llegó, quieto | 291 (3,43; 6,69) | 1,70 ms | 1,279 |
| Con B y C, quieto | 298 (3,35; 5,89) | 1,50 ms | 1,156 |
| Con B y C, caminando | 286 (3,50; 7,08) | 1,71 ms | 1,295 |
| **JAR final**, quieto | 294 (3,40; 7,02) | 1,54 ms | 1,167 |
| **JAR final**, Nether quieto | 635 (1,58; 3,44) | 0,35 ms | 0,174 |
| **JAR final**, sala de lava caminando | 317 (3,15; 7,52) | 2,06 ms | 1,762 |
| **JAR final**, Nether caminando | 629 (1,59; 3,28) | 0,33 ms | 0,174 |

**Contra la 17.0 publicada, en los mismos puntos.** Misma copia, Máxima, quieto, como espectador. La 17.0 se abrió sobre un duplicado del mundo de prueba, para no bajarle la versión al original.

| Lugar | 17.0: cuadros y luz | 17.3 final: cuadros y luz | Lo que suma la 17.3 |
| --- | --- | --- | --- |
| Aldea del socavón, de noche | 373 (2,68 ms; 5,37) y 0,64 ms | 294 (3,40 ms; 7,02) y 1,54 ms | 0,9 ms |
| Sala de lava | 512 (1,95 ms; 4,81) y 0,76 ms | 311 (3,22 ms; 6,72) y 2,13 ms | 1,4 ms |
| Nether | 674 (1,48 ms; 2,96) y 0,25 ms | 635 (1,58 ms; 3,44) y 0,35 ms | 0,1 ms |

La guía esperaba entre 1 y 2 ms en total: quedó entre 0,35 y 2,13 ms. Son entre 40 y 200 cuadros menos que la 17.0, y sigue muy por encima de 144.

- La luz baja cerca de un 10 % en la aldea y en la sala de lava. En el Nether no cambia: ahí casi no hay nada que calcular.
- **Se ve igual.** B y C no cambian ninguna cuenta: solo dejan de hacer trabajo que daba cero o que se hacía dos veces. Se comprobó con capturas del juego (F2) en el mismo punto y a la misma hora, comparadas punto por punto con un guion: en la aldea, antes contra después difiere en 0,34 de 255 en promedio, y dos capturas seguidas sin cambiar nada difieren en 0,31 (son las llamas y las partículas). En la sala de lava y de día la diferencia es mayor (1,6) porque se mueven la lava y las nubes; la misma secuencia repetida sin cambiar nada da 1,4 y 1,3. Las fotos van en `guia/fotos-17.3`; las doce capturas completas, en `C:\dev\prueba-16\apartado\fotos-17.3`.
- Sigue en OpenGL 3.2 (`#version 150`) y la salida segura no se tocó: si un sombreador no compila, la luz se apaga sola.
- No se instaló ni se cambió nada de controladores, de Windows ni del panel de NVIDIA.

**Lo que no se hizo, y por qué.** Las otras ideas cambian lo que se ve o el diseño, y las metas ya se cumplen con holgura:
- *El sol por las ventanas a media resolución* ahorraría hasta 0,3 ms bajo techo, pero necesita otro lienzo y el borde de la luz quedaría menos fino.
- *El relieve* es lo más parejo de todo (pesa en cualquier lugar, cerca de 0,4 ms): bajar sus 13 lecturas a 5 se notaría en el detalle.
- *Repartir `onda` entre cuadros* no vale la pena: `onda` cuesta 0,03 ms.
- *Subir solo los cubos que cambiaron:* el procesador ya gasta 0,2 ms por tick; no es lo que frena.
Si el autor quiere más, lo primero sería el sol por las ventanas.

### La 17.2 (libros), probada desde esta rama
Primero se compiló y probó sola (`6f432b4`): 313 pruebas sin juego con las mismas 15 conocidas, y 542 de 543 en el servidor (falló `tirarmasadelantamas`, de las que dependen del ritmo). Con la 17.3 final, 543 de 543.

| Qué | Resultado |
| --- | --- |
| Encontrar libros | Bien. Un cofre de iglú sin abrir dio un cuaderno. Con 18 botines de prueba (iglú, barco, mina, aldea), los cinco ejemplares del iglú salieron una vez cada uno antes de repetirse |
| Leer, con teclado | Bien. Pasa la hoja, muestra la nota al margen, vuelve atrás y cierra. El tomo muestra la parte que se tiene y, desde el libro, se leen en orden las partes reunidas |
| Leer, con el mando | **Sin probar** |
| Lo leído | Bien. Libro, Mundo, «Libros leídos»: cuadernos, tratados y tomos con autor, resumen, «No cuenta lo mismo que…», «Te falta una parte» y «Leerlo otra vez» |
| Atril | Bien con el arreglo: se deja, se lee y se saca agachado con la mano vacía |
| Estantería tallada | Bien. Guarda el libro y el rótulo dice cuál es |
| Zorro y abeja | A medias: parten y llegan a la veta, pero no se vio el escarbado ni el goteo de cerca |
| Agua con el sol de frente, en Máxima | Vista al atardecer. Anotada más abajo para que el autor la mire |
| Suelos, mucosa y miel, agua de noche, «Ajustes, los bloques» | **Sin probar** |
| Medir contra la 17.0 | Hecho con la 17.3, que trae la 17.2 adentro: está en el punto 4 |

### La 17.1 (mesa de mando y edición de una sola clase), segunda pasada
Compilada y probada sola (`755a62b`): 306 pruebas sin juego con las 15 conocidas; en el servidor 537, 537 y 538 de 538 en tres pasadas (fallaron por azar `botanicorenuevoysitios` y `campeontresguardiasyeltajo`).

| Qué | Resultado |
| --- | --- |
| Las siete correcciones | Vistas la 3, la 5 (el aviso de la banda en una línea), la 6 y la 7. La 4 solo cubre el caso perdido y no se vio en el juego. La 1 y la 2 **no se vieron**: no vino otra banda |
| Edición de una sola clase | Bien. Abre con 14 JAR, el claustro tiene seis puertas, un mundo nuevo parte con la clase 3 y su instrumento en la barra, y el libro solo trae lo de esa clase |
| Mis tres arreglos, con la 17.3 | Comprobados. «Lecciones» aparece en el libro dentro del mundo del curso. Con la edición puesta, buscar «costura» no da nada ni en el creativo ni en las recetas; antes salía la Mesa de costura |
| Quitar `config/codecinis-edicion.txt` | Bien: todo vuelve. La Mesa de costura aparece otra vez en el buscador. El archivo se devolvió a su lugar |
| Cuadros, con 3072 MB y vista 7 | En Ligera, F3 marca 620 por segundo. La orden de medir da 781 en su nivel más bajo (1,28 ms; 2,99 el más lento de cada cien), 643 en Alta y 423 en Máxima (luz 1,32 ms) |
| Memoria, con 3072 MB | El juego ocupa 2068 MB en uso y 3919 MB reservados; F3 dice 509 de 3072 MB. Con la 17.1 eran 2397 y 4579 |
| El curso con el mando | **Sin probar.** La primera puerta quedó a medias: los combates no se pueden jugar desde Code |

Al publicar, `datos` sube a 5, como dice el encargo.

### Para mirar: no se cambió
- **De noche, en una cueva grande, el rayo de la luna no encuentra techo.** `camina` da a lo más 28 pasos; si en 28 pasos no choca con nada, cuenta como que la luz llega. En una sala de más de 28 bloques el piso recibiría un poco de luna estando bajo tierra. No se vio a simple vista; sale de leer el código.
- **El farol alumbra poco sobre pasto.** El charco de luz es corto y la sombra del pilar es suave. Puede ser lo que el autor quiere («que no se encienda todo»); se anota con las dos fotos.
- **El agua con el sol de frente** (atardecer, Máxima): se ve el reflejo claro del cielo y, donde es hondo, manchas azul oscuro de borde recto. Se anota para que el autor la mire; no se sacó foto al Git.
- **El aviso «Sobra un archivo»** sale cada vez que se vuelve al menú en la copia, porque ahí el JAR va en `mods` a propósito. En el juego de verdad no debería salir.
- **De la 17.2, el zorro y la abeja:** los dos partieron hacia una veta (quedaron marcados con el día) y el zorro se paró justo en el centro de una columna unos 12 segundos, dos días seguidos. El escarbado y el goteo no se vieron de cerca: era de noche y estaban lejos.
- **De la 17.1:** al ganar sin mandar sigue diciendo «La aldea se defendió sola. Heridos: 0». Las ayudas de la derecha muestran botones de mando aunque el mando esté apagado. Al crear un mundo sale antes una pantalla de otro mod (la ropa de los aldeanos) con una línea en inglés.

### Sin probar
- **La tabla larga de la 17.3** («Qué mirar, en Máxima»): la guía la deja para después. De ella solo se vio el farol, el cambio de nivel y la aldea de noche y de día.
- **De la 17.2:** los suelos (borde deshecho, y recto en Ligera), la mucosa y la miel, el agua de noche, apagar los bloques en «Ajustes», la masa de 100 bloques de mucosa, y leer **con el mando** (desde Code no se puede apretar).
- **De la 17.1:** el renglón «Batalla / jornada N» y las dos personas por grupo en Normal: no vino otra banda. El curso con el mando.
- **La foto del autor** (260, 62, 97 de uno de sus mundos): hace falta su permiso y se haría sobre una copia de ese mundo. No se tocó.
- El equipo chico (Intel N150), dos jugadores y el paquete con los mods de otros autores.
- El inglés de los libros no se revisó: la guía dice que es provisorio.

### Lo que quedó en el Lenovo
- `C:\dev\prueba-16` volvió a la **17.0 publicada** y a Máxima, como estaba. En `apartado` quedan: la 17.3 final (`mods-17.3-final-e6348a6d`), la 17.3 como llegó (`mods-17.3-d7c9395-sin-optimizar`), la 17.2 y las 17.1, los registros de hoy, las doce capturas (`fotos-17.3`) y el paquete de recursos de prueba (`paquete-luz-prueba`), ya desactivado.
- En esa copia hay un mundo nuevo, «Prueba 17 - copia para la 17.0»: es el duplicado que se usó para medir la 17.0. Se puede borrar; no lo borré.
- En «Prueba 17» quedaron cosas mías: una sala de lava bajo tierra (−70 a −40, −46 a −36, 280 a 310), una plataforma de pasto en el aire con un farol, un pilar y una oveja (12, 100, 65), un cofre, un atril y una estantería (−48, 67, 3 a 7), un zorro y una abeja. El mundo quedó en pacífico y con varios días más.
- `C:\dev\prueba-una` quedó con la **17.3 final**, en Ligera, con su archivo de una sola clase y sus ajustes de antes (60 cuadros, sincronía vertical). La 17.2 y la 17.1 están en su `apartado`.
- En el Git local hay un guardado aparte (`git stash`) en la rama `libros` con lo mismo que ya va en este commit. No estorba y no lo borré. La rama `code-arreglos-17.1` sigue en el remoto: ya está toda adentro de `luz-4060`.
- El juego de verdad y sus mundos no se tocaron. No se instaló nada.

## La 17.4, cada criatura de su tierra: 01-01-2027
Rama `animales` (`a6425d6`), que ya trae la 17.3 optimizada. Encargo corto: sin suite, sin medir y sin revisar el código.

- **Compila:** `armar.sh` termina en LISTO. `codecinis-17.4.jar`, sha256 `ccd982a052651d27e282368c53ee70f1b1f5e19620762cb6f37b8b8cee6021d7`.
- **Abre:** en la copia `C:\dev\prueba-16`, con los 34 mods y en Máxima, entra al mundo «Prueba 17». El registro no trae errores de Code Cinis ni dice que la luz no anda.
- **La vaca:** una vaca puesta en la sabana se ve oscura y con pasto seco en el lomo, no como la de siempre. No se miró ninguna otra criatura.
- **Junta:** `animales` quedó en `main` del Git privado, sin borrar ramas. No se publicó ni se firmó nada.
- La copia `prueba-16` quedó con la 17.4; la 17.0 publicada está en su `apartado`. En «Prueba 17» quedó una vaca quieta en (−48, 70, 250).

## Publicada: la 17.4, 01-01-2027
El autor dijo «publica», para todos. Se siguió `guia/PUBLICAR-17.4.md` desde `main` (`9d54766`).

| Qué | Cómo |
| --- | --- |
| JAR | `codecinis-17.4.jar`, de `armar.sh`: 23,5 MB, huella `63ac8ba05f70b1045e829c3104bc737d4d741e68914b756fd7173176f4c9ae59` |
| Pruebas | `runGameTestServer`, una pasada: «All 551 required tests passed» |
| Firma | `publica.sh` con ese `pruebas.log`, `tools/publicar/notas.txt` y `DATOS=5`. La 17.0 llevaba 4. Las tres notas se acortaron con el sí del autor: el publicador no deja pasar de 60 letras |
| Parche | Desde la 17.0: 2,1 MB (`codecinis-17.0-a-17.4.parche`, huella `eac295701bdb0f2f8f05dbdf8e7c047629e712ec7900803bf9c0e91f77419200`) |
| Publicado | `versiones/` de `juanaviles-byte/code-cinis`, en dos envíos: primero el JAR y el parche (`d3f38b2`), después el índice (`fecbd99`). Solo eso: ni el ZIP de instalar, ni mods de otros, ni la llave |
| Comprobado | El JAR, el parche y el índice bajados de GitHub tienen la misma huella que los firmados |

No se borró ninguna versión. Los mundos no se tocaron.

## La 17.5, casas donde caben dos: 01-01-2027
Rama `casas` (`c783f3d`). Encargo corto: sin suite, sin revisar el código y sin agentes. Se abrió una vez en la copia `C:\dev\prueba-16`, con los 34 mods y en Máxima, sobre un duplicado del mundo de prueba («Prueba 17 - copia para la 17.5»).

- **Compila:** `armar.sh` termina en LISTO. `codecinis-17.5.jar`, sha256 `0bce86618187d46c5a15d8a6fdefb3dc3bb33553bc7ffea28ecc2fc89ecd5c9b`. El registro no trae errores de Code Cinis ni dice que la luz no anda.
- **Puertas dobles:** bien. En la aldea del socavón, ya visitada, conté los bloques de puerta de dos casas (`casa_a` y `casa_c`) antes de alejarme: 4, o sea dos puertas simples. Me fui a unos 125 bloques, esperé un minuto y volví: 8, dos puertas dobles. Se ve en `screenshots/2027-01-01_15.40.18.png` de la copia: abajo las de antes, arriba las de después. En otra casa (`casa_b`) el número no cambió, 8 antes y 8 después; no miré si ya eran dobles. Los muebles no los miré.
- **Pan:** bien. Tres trigos en la fila del medio de la mesa de trabajo dan pan.
- **Neblina y agua:** al atardecer, mirando al sol desde (27, 78, −24), el cerro del frente se ve entre la neblina. El agua lejana refleja el cielo sin manchas. **Para mirar:** cerca de la cámara el agua se ve azul oscuro con un borde escalonado, y abajo a la derecha hay dos formas oscuras de borde recto; no sé si son el fondo, un reflejo o lo que quedaba de las manchas de la 17.3 (`screenshots/2027-01-01_15.38.58.png`). No es un río entre cerros: es la laguna donde anoté las manchas.
- **Medida ahí, una vez:** en Máxima, 324 cuadros por segundo (3,09 ms; 6,75 el más lento de cada cien). La luz cuesta 0,92 ms (`mundo` 0,70). No baja de 144.
- **Junta:** `casas` quedó en `main` del Git privado, sin borrar ramas.
- La captura de pantalla de Code llegó congelada en esta sesión; se trabajó con las capturas del juego (F2) y con el registro.
- En la copia quedó la 17.5; la 17.4 publicada está en `apartado/mods-17.4-publicada`. El duplicado del mundo se puede borrar; no lo borré. Ahí quedaron una mesa de trabajo en el aire (−46, 90, 352) y puertas copiadas al aire sobre la aldea (y 150 y 170).

## Publicada: la 17.5, 01-01-2027
El autor pidió en el chat publicarla sola, para actualizar desde el juego. Se hizo igual que la 17.4, desde `main` con `casas` adentro.

| Qué | Cómo |
| --- | --- |
| JAR | `codecinis-17.5.jar`, el mismo que se revisó en la copia: 23,5 MB, huella `0bce86618187d46c5a15d8a6fdefb3dc3bb33553bc7ffea28ecc2fc89ecd5c9b` |
| Pruebas | `runGameTestServer`, una pasada: «All 555 required tests passed» |
| Firma | `publica.sh` con ese `pruebas.log`, `tools/publicar/notas.txt` y `DATOS=6`. La 17.4 llevaba 5: las casas guardan una marca nueva |
| Parche | Desde la 17.4: 1,9 MB (`codecinis-17.4-a-17.5.parche`, huella `76217a7d0f1081e2fde0799cb89a374e2f66208133e70370521e1bbc12ae8d68`) |
| Publicado | `versiones/` de `juanaviles-byte/code-cinis`, en dos envíos: primero el JAR y el parche (`7248834`), después el índice (`3e9bc74`). Solo eso: ni el ZIP de instalar, ni mods de otros, ni la llave |
| Comprobado | El JAR, el parche y el índice bajados de GitHub tienen la misma huella que los firmados |

No se borró ninguna versión. Los mundos no se tocaron.
