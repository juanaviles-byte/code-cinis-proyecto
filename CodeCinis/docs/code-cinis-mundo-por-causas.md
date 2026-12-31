# El mundo por causas

**Aprobado, 31-12-2026.** Cómo se mueve el mundo entre las clases en juego. **Construido** en la rama `la-17`. Falta probarlo en el Lenovo.

## La idea

Nada pasa por calendario. Cada clase en juego cuida algo, y lo que hacen los jugadores le ayuda o le molesta. De ahí nace una tensión entre dos fuerzas, y de la tensión sale la probabilidad de que algo ocurra.

1. **Un acto** mueve cinco cosas del mundo: la tierra, la gente, la ley, el secreto y la fragua.
2. **Cada fuerza siente** ese cambio según lo que cuida. Lo recuerda y lo olvida de a poco.
3. **Dos fuerzas chocan** cuando una está contenta y la otra molesta por lo mismo.
4. **La tensión sube o se enfría.** Mientras más alta, más probable es un suceso.
5. **El suceso deja huella:** los amigos de quien pierde se tensan con quien gana. De ahí sale el siguiente.

## Qué cuida cada una

| Fuerza | Le importa | Le molesta |
| --- | --- | --- |
| Canciller del Velo | La ley, la gente | El secreto |
| Guardia del Sello Vivo | La ley, la gente | El secreto |
| Botánico de Ceniza | La tierra | La fragua sin medida |
| Boticario del Alba | La gente, la tierra | Que se le cierre el paso a un herido |
| Maestro del Crisol | La fragua | Que le cierren la mina |
| Caballero de la Deuda | Que se cumpla lo dicho | La gente que olvida |
| Cazador de Sombras | El secreto, el monte | La ley que cerca |
| Tarotista | El secreto, el azar | La ley que lo decide todo |

La 41 y la 42 no son una fuerza más: son los jugadores. Cada acto suyo entra por el paso 1.

## Tres tamaños, siempre en orden

- **Pedido:** alguien viene y pide algo. Dura unos dos días.
- **Disputa:** dos fuerzas quieren lo mismo. Unos cuatro días.
- **Crisis:** cambia el lugar. Una semana.

**Nada escala sin haber pasado antes por algo menor.** Una crisis siempre viene de una disputa que nadie arregló. Pactar baja la tensión y devuelve la relación al principio.

## Los números

Simulado: 200 mundos de 90 días por cada manera de jugar.

| Manera de jugar | Un suceso cada | Pedido, disputa, crisis | Nacen de otro |
| --- | --- | --- | --- |
| Minero | 5,9 días | 81, 15 y 2 % | 33 % |
| Sanador | 5,9 días | 79, 16 y 4 % | 19 % |
| Con la ley | 5,9 días | 62, 25 y 12 % | 39 % |
| En la sombra | 6,0 días | 55, 28 y 16 % | 48 % |
| De todo un poco | 6,4 días | 99, 0 y 0 % | 29 % |
| Sin meterse | 6,5 días | 100, 0 y 0 % | 30 % |
| Dos jugadores, sanador y sombra | 5,7 días | 67, 25 y 6 % | 34 % |

- **Las crisis se ganan.** Quien no se mete no las ve.
- **Los comienzos casi no se repiten:** entre 136 y 195 distintos de cada 200, según cómo se juegue.
- Un suceso cada seis días de Minecraft son unas dos horas de juego. Un asunto a la vez, y dos días de aire después.

## Las dos clases que juegan con esto

- **El Tarotista lee la probabilidad.** Mira el cielo y saca tres cartas: qué tensión viene de antes, cuál manda ahora y cuál es la más probable. Nunca lo sabe del todo.
- **El Canciller la cambia.** Ve las fuerzas como piezas y prepara la jugada. Su tablero no adivina: ordena.
- **Se necesitan y se llevan mal.** Uno cree en el azar y el otro en el plan.

### Las jugadas del Canciller

| Pieza | Cómo se mueve en el mundo |
| --- | --- |
| Peón | Avanza de a uno y sostiene la línea. Si llega al otro lado, se vuelve otra pieza |
| Torre | Una línea recta: cierra un paso |
| Alfil | En diagonal: llega por el flanco |
| Caballo | Salta por encima: saca a alguien de un cerco |
| Dama | Todas las direcciones, y si se pierde duele |
| Rey | Lo que hay que proteger. Puede ser una persona, un lugar o uno mismo |

**Jaque** es dejar a un rival con una sola salida. **Mate,** con ninguna. **Enroque** cambia de lugar con quien se protege.

## Qué falta decidir

- Los textos de cada suceso, que van por el chat de historias.
- Medir cuánto pesa. Se calcula una vez al día, así que debería ser casi nada.

## Cómo quedó construido

- **El motor** es `core/mundo/Causas`, sin nada del juego y con sus pruebas. Lo que cuida y pide cada clase está en `dos_libros/fuerzas.txt`.
- **Lo que lo mueve:** plantar, talar, criar, picar vetas, fundir, fabricar armas, comerciar, ayudar o dañar aldeanos, abrir cofres que nadie abrió, los duelos, los pactos y los conjuros. Cada día cuenta hasta un tope.
- **Quien viene** llega caminando, una vez al día mientras dure el asunto. Se le habla con L2.
- **Los siete días de quien tuvo la razón** solo suman: ninguna regla quita algo al jugador. Cada mañana deja una pieza de su material.

| Clase | Sus siete días |
| --- | --- |
| Canciller | A veces un trato devuelve una esmeralda |
| Botánico | Los cultivos crecen más rápido |
| Cazador | Los enemigos te ven desde menos lejos |
| Caballero | Tus golpes pesan un poco más |
| Guardia | De noche, afuera, aparecen menos enemigos |
| Crisol | A veces una veta da una pieza de más |
| Boticario | Te curas mejor |
| Tarotista | Ganas un poco más de experiencia |

## Las jugadas del Canciller

Cada bloque es una casilla. El cordel entre dos puntos hace la jugada de la pieza que dibuja.

| Pieza | Cómo se dibuja | Qué hace |
| --- | --- | --- |
| Peón | Un paso | Sostiene la línea. Seis seguidos, sin que lo hieran, y se corona |
| Torre | En línea recta | Nadie cruza el cordel |
| Alfil | En diagonal | Hiere más, y quiebra a quien no lo mira |
| Caballo | En L | Salta hasta el punto y sale de un cerco |
| Dama | Siete casillas o más | Pega más. Si lo hieren enseguida, la pierde |

- **Jaque y mate:** al cerrar el edicto se cuentan las ocho casillas vecinas de quien quedó adentro. Con una o dos libres es jaque. Con ninguna, mate.
- **Su rey** es a quien cuida con L2. Si alguien va por él, lo sabe antes. Agachado, enroca: cambian de lugar.
- **El tablero grande,** en Acuerdos, muestra las tensiones entre portadores. Una vez al día puede apartar o acercar una.
