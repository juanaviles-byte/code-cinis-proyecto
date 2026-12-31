# Qué necesita Nexo Arcano de Code Cinis

**Para:** el chat que trabaja Code Cinis. **Estado:** propuesta, sin construir. Versión 4: es el único documento de lo que falta pedir al juego. Reúne lo del libro y lo de Bloques; suma la hora, el clima y el lugar.

Nexo Arcano solo lee estos datos y pide acciones. Code Cinis decide si cada acción es válida.
Si Nexo Arcano no está instalado, Code Cinis no debe notar nada.

## Cómo entregarlo

- Una clase de solo lectura del lado del cliente, por ejemplo `CodeCinisNexo`, con `version()`, `estado()` y `cambio()`.
- `cambio()` es un número que sube cuando algo cambia. Nexo lo mira y solo entonces lee el resto. Así no afecta los FPS.
- Identificadores cortos y estables, sin tildes. Los nombres visibles van aparte.
- Un dato que no exista todavía se entrega vacío. Nexo funciona igual.

## Datos del juego hacia la tablet

| Dato | Forma | Cuándo cambia | Para qué |
| --- | --- | --- | --- |
| Libro actual | identificador | al cambiar de clase | elegir forma, color y objetos |
| Pilares de la clase | uno o dos | al cambiar de clase | color de la brasa |
| Rango | número entero | al subir | detalle del gesto |
| Brasa | 0 a 1, en pasos de 0,05 | cuando cruza un paso | veta del lomo |
| Mala senda | nada, o el pilar que se estropea | al romper un juramento o repararlo | aspecto del libro |
| Deuda | lista de eslabones: identificador, texto y estado | al contraer o pagar | página de deudas |
| Conjuros conocidos | identificador, nombre, texto y pilar | al aprender | páginas |
| Pares de conjuros | lista ordenada | al ordenar | arrastrar y soltar |
| Conjuro elegido | identificador | al elegir | página en pelea |
| Árbol | nudos visibles y nudos despiertos | al despertar | cinta Árbol |
| Misión que sigue | texto, pasos y paso actual | al avanzar | brújula |
| Juramentos | texto y estado | al jurar o romper | cinta Crónica |
| Ritual para proyectar | tamaño y bloques: posición, color o textura, y cuáles faltan | al elegirlo o cambiar el inventario | maqueta y silueta de lo que falta |
| Juramento ofrecido | identificador y a qué me compromete, en una o dos frases | al ofrecerlo | leerlo antes de firmar |
| Mi marca y mis trazos | imágenes de 32×32 | al guardarlos | tapa y conjuros |
| Ritual en curso | piezas con posición, bloque y si está puesta | al poner una pieza | maqueta 3D |
| En pelea | sí o no | al entrar y salir | mostrar solo brasa y conjuros |
| Al lanzar | identificador del conjuro | en el momento | animación del libro |
| Hora | 0 a 23999: 0 amanece, 6000 mediodía, 12000 atardece, 18000 medianoche | al conectarse, al cambiar de mundo, cuando salta (dormir, un comando) y una vez por minuto | cielo de Bloques |
| Clima | 0 despejado, 1 lluvia, 2 tormenta | cuando cambia | cielo de Bloques |
| Lugar | 0 superficie, 1 Nether, 2 End | al cambiar de mundo | cielo de Bloques |
| El tiempo corre | sí o no | si el mundo tiene la hora detenida | que la app no adelante sola la hora |

La hora, el clima y el lugar ya tienen su entrada en la app: `Interfaz.cielo(hora, clima, lugar)`. **Nada los manda todavía:** hoy son datos de ejemplo que se eligen en Hoy. Entre un aviso y otro la app adelanta la hora sola; son unos pocos bytes por minuto. El Filo Tempestuoso conserva su tormenta con cualquier dato.

## Pedidos de la tablet hacia el juego

Cada pedido lleva un número. Code Cinis responde **aceptado** o **rechazado**, con una razón corta que se pueda mostrar.

| Pedido | Contenido |
| --- | --- |
| Mi trazo | conjuro (`chispa` o `candil`) e imagen de 32×32 en tonos de gris, 1024 bytes |
| Proyectar un ritual | identificador del ritual y giro en cuartos de vuelta, 0 a 3. Code Cinis elige el suelo frente al personaje y muestra la silueta |
| Recoger la proyección | identificador del ritual |
| Firmar un juramento (`juramento`) | imagen de la firma, 32×32, 1024 bytes. Con datos reales irá antes el identificador del juramento |
| Guardar mi marca (`marca`) | imagen de 32×32 para la tapa del libro, 1024 bytes |
| Ordenar pares | lista completa en su nuevo orden |
| Elegir conjuro | identificador |
| Verter y remover (`verter`, Gran Alquimista) | dos sustancias distintas, un byte cada una. Hoy van de 0 a 3 y son de ejemplo; falta la lista de sustancias que el personaje lleva, con su color y el color de cada mezcla |
| Sembrar (Botánico de Ceniza) | hasta 48 casillas de un cuadro de 16×16, en el orden en que deben arder; un byte por casilla (fila × 16 + columna) |
| Correr la línea (`juicio`, Juez Crepuscular) | un byte de 0 a 100: cuánto del libro queda en luz |
| Ordenar eslabones (`eslabones`, Caballero de la Deuda) | un byte por eslabón, en orden de pago; el primero es el que se cierra. Hoy son cinco de ejemplo |

El rechazo trae una de estas razones, porque el libro responde con un gesto distinto: `materiales` (falta algo), `lugar` (aquí no se puede; el libro deja intentarlo de nuevo) o `mala` (el personaje va por la mala senda). Si no hay respuesta en 2,5 segundos, el libro lo toma como `lugar`: Code Cinis no debe gastar nada si contesta más tarde.

Soltar un gesto a medias no envía nada. Repetirlo no da premios.

Tienen el mismo costo y las mismas reglas que con el DualShock 4.

### Pedidos propuestos para los libros nuevos

Son una propuesta del libro (26-12-2026): el juego no los tiene y nadie los aprobó. El simulador los acepta para poder probar. Cada número es un byte. Los nombres y las cantidades son de ejemplo.

| Libro | Pedido | Qué lleva |
| --- | --- | --- |
| Segador del Pacto | `plazo` | 1 a 3: corto, medio o largo |
| Heraldo de los Dioses | `voto` | de 1 a 3 palabras distintas, 0 a 2, en el orden elegido |
| Baluarte del Temple | `escudo` | 0 o 1: cómo se suelta la fuerza |
| Sombra del Umbral | `camino` | hasta 64 casillas de un cuadro de 16×16 |
| Alquimista Errante | `cinturon` | los cuatro frascos en su orden |
| Maestro del Crisol | `aleacion` | dos metales distintos, 0 a 3, el menor primero |
| Monarca del Abismo | `formacion` | cinco sombras: 0 adelante, 1 detrás, 2 descansa |
| Arquitecto del Sello | `sello` | la ley, 0 a 2 (el fuego no hiere, los golpes pesan menos, quien ataca queda marcado), y el borde cerrado: 8 a 48 casillas seguidas |
| Señor de los Elementos | `par` | dos elementos distintos, el menor primero: 0 fuego, 1 hielo, 2 rayo, 3 piedra |
| Campeón del Códice | `guardias` | las tres marcas en su orden |
| Nigromante de Escoria | `urna` | cuál de los tres objetos gastados |
| Vigía del Horizonte | `senal` | el banderín, 0 a 3, y de 2 a 7 estrellas |
| Invocador de Materia | `constructo` | el material de cada una de las cinco partes, 0 a 2 |
| Inquisidor del Umbral | `sentencia` | las tres pruebas en su orden |
| Filo Tempestuoso | `pulso` | de 3 a 6 pausas entre golpes, en veinteavos de segundo |
| Artillero de Forja | `tiro` | cápsula, presión y golpe, 0 a 2 cada uno |
| Boticario del Alba | `incienso` | el mal, 0 a 2, y dos hierbas distintas, 0 a 5 |
| Cazador de Sombras | `rodeo` | el lado, 0 izquierda o 1 derecha; 8 casillas de las huellas y 8 del rodeo, en un cuadro de 16×16 |
| Caballero del Alba | `pendon` | la tela de 12×8 en 24 datos (0 blanco, 1 oro, 2 rosa, 3 azul; al menos una casilla pintada) y el broche: 0 a ti, 1 a tu lado, 2 a todos |
| Guardia del Sello Vivo | `frontera` | ocho distancias de 22 a 60, desde arriba y en el sentido del reloj; siempre encierran la misma superficie |
| Destilador Sombrío | `niebla` | un cuadro de 16×16 en 32 datos, con 90 casillas llenas siempre |

## Reglas que Code Cinis debe cuidar

1. **Clases ocultas:** mientras el jugador no las despierte, no entregar su nombre, su libro ni cuántas son.
2. **Secretos:** entregar solo lo que el personaje ya sabe. Un nudo oculto del árbol no se envía, ni siquiera como «desconocido».
3. **Textos:** ya traducidos al español, en UTF-8.
4. **Nada de listas grandes por segundo:** solo lo que cambió.

## Lo que falta definir con el otro chat

- Si se aprueban los pedidos propuestos de los libros nuevos, uno por uno.
- De dónde salen los datos de Hoy, Misiones, Crónica, Árbol y Accesos: hoy muestran ejemplos.
- Los identificadores definitivos de libros, pilares y conjuros.
- Dónde quedan los modelos de los libros, para que se reconozca el mismo libro en los dos lugares.
- Qué evento avisa que el juego está pidiendo un texto en las pantallas de Code Cinis.

## Avisos que el juego todavía no manda

- **El libro aceptó al jugador.** La portada de quien no tiene clase muestra su frase hasta que llegue este aviso; desde ahí debe quedar solo el nombre. Por ahora la frase se ve siempre, en las dos vistas; en Bloques la entrada ya existe (`Interfaz.acepta`). Propuesta para unirlo: que el juego mande `aceptado=si` junto con `libro=` (corrección del director, 26-12-2026).
