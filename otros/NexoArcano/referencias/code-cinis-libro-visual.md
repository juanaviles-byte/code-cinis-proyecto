# Code Cinis: diseño visual del libro

Es la única fuente del aspecto y los movimientos del libro. Va junto con las 14 láminas de `libros.zip`. Si una lámina contradice este texto, manda el texto.

El libro es lo central del mod. Debe ser lo más vistoso y lo más trabajado, y parecer vivo sin tener cara.

## 1. Aspecto

- **Estilo:** modelo de cajas de Minecraft con píxeles visibles, como en la **versión 2 de la lámina 0**.
- **Medidas:** tapa de 16 por 20 píxeles y grosor normal de 5. Se puede ajustar la escala al dibujarlo en el juego, sin cambiar las proporciones.
- **Rasgos que siempre están:** lomo con costillas, cierre a un costado, seis cintas y páginas disparejas.
- **Cajas:** la meta es 24 por libro. Los más complejos pueden llegar a 40. Cadenas, hierbas, humo y rejas se resuelven con planos de textura transparente.
- **Abierto:** en V, con las dos páginas bien visibles para el jugador.

## 2. Capas

El libro se arma por capas, en este orden. Cada una se puede cambiar sin rehacer las demás.

1. **Cuerpo:** el inicial o el de una de las 40 clases. Láminas 1 y 3 a 10.
2. **Grosor:** cinco niveles, con 5, 12, 25, 40 y 60 páginas. Lámina 1, fila de arriba.
3. **Rango:** cinco niveles de brillo. Lámina 1, fila de abajo.
4. **Mineral:** cambia cantoneras, cierre y puntadas. Lámina 12, fila de arriba.
5. **Huellas:** cambian el borde de las páginas. Lámina 12, fila de abajo.
6. **Deidad:** un relieve en la tapa. Lámina 13.
7. **Índole y ánimo:** postura, luz interior, páginas y cintas. Lámina 11.
8. **Estado:** lo que está haciendo en ese momento. Lámina 2.

Al cambiar de clase, el cuerpo cambia y conserva una pieza pequeña del anterior. Las capas se adaptan al cuerpo: en un libro de piedra, el rango enciende sus grietas o sus bordes, no unas puntadas que no tiene.

## 3. Cómo se mueve

**Regla principal:** la pieza grande de cada libro se aparta sola para que quede cómodamente abierto. Nunca atraviesa las tapas, tapa las páginas ni cubre el centro de la pantalla.

**Abrir, cerca de 0,6 segundos**

1. Se suelta el cierre.
2. La pieza grande se aparta.
3. Se abren las tapas y se acomodan las cintas.
4. La pieza queda en su lugar, con un pequeño asentamiento.

**Cerrar:** lo mismo al revés, en unos 0,4 segundos. Si el jugador cambia de idea a la mitad, el movimiento sigue desde donde va, sin saltos.

**En reposo:** respira despacio y hace un solo movimiento pequeño, el de su tabla. No es un ciclo exacto, para que no parezca una máquina.

**Al lanzar:** reacciona en menos de 0,3 segundos, sin retrasar el hechizo.

**Peso:** el hierro se mueve lento y asienta fuerte. La tela y las hojas se atrasan un poco. La sombra y el vapor no pesan.

**Sonido:** abrir y cerrar suenan al material de cada libro, con sonidos de Minecraft combinados.

**Liviano:**

- Máximo cuatro piezas en movimiento a la vez, sin contar las tapas y las cintas.
- Sin física, sombreadores ni partículas permanentes. Los cubitos que flotan son parte del modelo.
- Se carga solo el libro que el jugador tiene. Fuera de la vista, no se anima.

## 4. Movimiento de cada libro

**Libro inicial:** la correa sale de la hebilla y cuelga a un lado. En reposo, una puntada se entibia. Al lanzar, las puntadas se encienden desde el lomo hacia afuera.

### Lámina 3. Clases puras

| N.º | Clase | Al abrirse | En reposo | Al lanzar |
| --- | --- | --- | --- | --- |
| 1 | Heraldo de los Dioses | Las cinco velas se inclinan hacia afuera junto con el lomo | Las llamas parpadean | Las llamas crecen y se inclinan hacia adelante |
| 2 | Monarca del Abismo | Las dos torres se separan, una con cada tapa, como un portón | La sombra de abajo ondula lento | La sombra sube un instante por los bordes |
| 3 | Gran Alquimista | Los tubos giran hacia atrás y llevan el frasco sobre el lomo, fuera de las páginas | Suben dos burbujas | El líquido hierve y el frasco salta |
| 4 | Arquitecto del Sello | El cierre gira como una llave y las columnas se corren a las esquinas | Una luz recorre las líneas del plano | El plano se enciende completo |
| 5 | Señor de los Elementos | Los cuatro bloques se reparten, dos por tapa, y el centro sube | Los bloques suben y bajan a destiempo | Salta el bloque del elemento usado |

### Lámina 4. Clases puras

| N.º | Clase | Al abrirse | En reposo | Al lanzar |
| --- | --- | --- | --- | --- |
| 1 | Campeón del Códice | La espada gira y se guarda detrás del libro | Un brillo cruza la hoja | La espada da un tajo corto y vuelve |
| 2 | Vigía del Horizonte | El catalejo se endereza junto al lomo y se alarga un tramo | Gira apenas hacia lo que miras | Se acorta y se extiende de golpe |
| 3 | Invocador de Materia | El bloque suelto sube y los otros tres se reparten entre las tapas | El bloque gira lento | El bloque baja, golpea y vuelve |
| 4 | Sombra del Umbral | Los cubitos se juntan, arman el borde y se sueltan al abrir | Los cubitos se alejan y vuelven | Salen hacia adelante y regresan |
| 5 | Baluarte del Temple | El escudo se desliza detrás y queda como respaldo | Una luz dorada recorre las grietas | El escudo avanza y vuelve |

### Lámina 5. Clases híbridas

| N.º | Clase | Al abrirse | En reposo | Al lanzar |
| --- | --- | --- | --- | --- |
| 1 | Juez Crepuscular | El mazo se levanta, gira y queda de pie detrás del lomo | Se mece apenas | Da un golpe corto hacia adelante |
| 2 | Botánico de Ceniza | La raíz del lomo se estira y los brotes se apartan hacia arriba | Las hojas se mecen | Los brotes crecen un paso y sueltan dos esporas |
| 3 | Inquisidor del Umbral | La jaula se abre en dos y el farol sube detrás | La llama respira | Un destello corto sale del farol |
| 4 | Filo Tempestuoso | La tapa torcida gira hasta calzar y las puntas suben | Un rayo salta entre dos puntas de vez en cuando | El rayo recorre las tres puntas |
| 5 | Cazador de Sombras | La boleadora se desenrolla y cae al costado | Los tres pesos se balancean | Los pesos dan una vuelta |

### Lámina 6. Clases híbridas

| N.º | Clase | Al abrirse | En reposo | Al lanzar |
| --- | --- | --- | --- | --- |
| 1 | Caballero del Alba | El asta gira hacia el lomo y deja libre la tapa | La tela ondula | La tela se extiende de golpe |
| 2 | Caballero de la Deuda | El candado se abre y la cadena se corre a los lados | Los tres eslabones sueltos se balancean | La cadena se tensa |
| 3 | Alquimista Errante | Las correas se sueltan, la manta rueda hacia arriba y los frascos giran al costado | El líquido se mueve | Un frasco salta y burbujea |
| 4 | Guardia del Sello Vivo | El marco crece y se levanta alrededor del libro abierto | El marco sube y baja lento | El marco se aprieta y se enciende |
| 5 | Maestro del Crisol | La pinza suelta la tapa y se aparta a la esquina | La veta al rojo late | La pinza se cierra de golpe |

### Lámina 7. Clases híbridas

| N.º | Clase | Al abrirse | En reposo | Al lanzar |
| --- | --- | --- | --- | --- |
| 1 | Nigromante de Escoria | Las placas se separan y la urna se endereza junto al lomo | Caen cubitos y se desvanecen | La urna suelta un golpe de ceniza |
| 2 | Artillero de Forja | Los tubos giran hacia afuera y el medidor se corre a la tapa | La aguja tiembla | Los tubos retroceden en orden, con vapor |
| 3 | Boticario del Alba | El cajón se cierra y el ramo se aparta hacia arriba | El incensario se balancea | Un cajón se abre y se cierra, y crece el humo |
| 4 | Segador del Pacto | La daga sale hacia un lado, el libro se abre y ella queda cruzada detrás | Un brillo recorre el filo | La daga avanza y vuelve |
| 5 | Destilador Sombrío | El serpentín se dobla hacia atrás | La niebla del vidrio se mueve y cae una gota | El pico suelta una bocanada |

### Lámina 8. Clases ocultas

| N.º | Clase | Al abrirse | En reposo | Al lanzar |
| --- | --- | --- | --- | --- |
| 1 | Redentor de Ceniza | Se abre solo, sin esfuerzo, y las cadenas se apartan | Las grietas blancas respiran | Los eslabones se iluminan |
| 2 | Heraldo Caído | Las velas colgantes giran hacia afuera | Las llamas violetas arden hacia abajo | Se apagan y vuelven a encenderse |
| 3 | Mártir del Voto | Los tres escalones del frente se aplanan y el nudo se corre | El hilo rojo late | El hilo se tensa |
| 4 | Usurero de Almas | La balanza sube detrás y queda nivelada | Las monedas giran en fila | La balanza cae hacia un lado |
| 5 | Cronista del Primer Trazo | Los trazos terminan de dibujar el marco y recién entonces se abre | La pluma se mece | La pluma traza una línea en el aire |

### Lámina 9. Clases ocultas

| N.º | Clase | Al abrirse | En reposo | Al lanzar |
| --- | --- | --- | --- | --- |
| 1 | Asesino del Vapor | La aguja sale hacia la derecha y los cubos blancos se separan | Los cubos suben y vuelven | La mitad inferior se deshace y se recompone |
| 2 | Templario Elemental | Las placas se corren una bajo otra y la hombrera gira al costado | Las cuatro franjas se encienden por turnos | La hombrera se adelanta |
| 3 | Amo de la Cacería Salvaje | Las puntadas se sueltan y el cuerno gira hacia arriba | El cuerno sube y baja, como si respirara | El cuerno se alza |
| 4 | Monje de la Ceniza Calma | Se abre despacio y nada más se mueve | La ceniza sigue quieta; solo respira el libro | La ceniza se acerca un paso y vuelve |
| 5 | Ballestero Exorcista | Los brazos se abren y la campana sube al centro | La campana se mece sin sonar | La cuerda se tensa y se suelta |

### Lámina 10. Clases ocultas

| N.º | Clase | Al abrirse | En reposo | Al lanzar |
| --- | --- | --- | --- | --- |
| 1 | Custodio de Reliquias | La llave gira en el aire, como si abriera una cerradura | La llave flota | Una de las miniaturas salta |
| 2 | Escultor de Serafines | Las placas de cuarzo se despliegan a un lado y el cincel se aparta | Caen dos motas de piedra | El cincel da un golpe |
| 3 | Tejedor de Quimeras | Las puntadas se sueltan en orden y el cuerno y la aleta se apartan | La aleta se mueve | Las dos mitades se hinchan por turnos |
| 4 | Arquitecto del Gólem Hueco | Los bloques se separan y se reparten alrededor de las tapas | Flotan a destiempo | Se juntan un instante y se separan |
| 5 | Fundidor de Juramentos | Las cintas fundidas se cortan en gotas que se corren a los lados | Las gotas caen y se enfrían | El centro blanco crece y cae una gota |

## 5. Gestos con el jugador

Son visuales. No dan poderes ni tapan la vista.

- Se inclina hacia lo que miras y hojea solo cuando estás quieto.
- Con poca vida, se acerca y se entibia. Con truenos, busca tu hombro.
- Sin Brasa, baja y se apaga. Al recuperarla, sacude la ceniza.
- Si eres cruel o rompes una promesa, flota un poco más lejos. Se construye cuando exista la mente del libro.
- Al coser una página nueva, se abre entero y la muestra.

## 6. Correcciones a las láminas

- **Lámina 2, libro 3:** las brasas salen hacia donde mira el jugador, no hacia atrás.
- **Lámina 2, libro 5:** falta una hoja y queda su borde quemado junto al lomo. No es una grieta que cruza la página.
- **Lámina 3, libro 3, y lámina 4, libros 1 y 5:** al abrirse casi desaparecen el frasco, la espada y el escudo. Deben seguir a la vista, detrás o al costado.
- **Lámina 7, libro 4:** la daga es una sola pieza, cruzada detrás del libro abierto.
- **Lámina 13, libro 9:** la señal de Zaurem debe leerse como una hoja de árbol rasgada en una esquina, con dos más que suben. En la lámina parecen placas.

## 7. Orden de construcción

- **Lote 1:** el sistema de capas y movimiento, el libro inicial completo y cuatro clases que ponen a prueba lo más difícil: Gran Alquimista, Botánico de Ceniza, Juez Crepuscular y Caballero de la Deuda.
- **Lote 2:** las otras 36 clases, cuando el usuario apruebe el lote 1 en el juego.
- **Más adelante:** índoles con la parte 2, y minerales, huellas y deidades cuando existan en el juego. El sistema debe dejarles su lugar.

El juego nunca muestra ni nombra las clases ocultas antes de que el jugador las despierte.
