# La 18: orden de trabajo
Aprobada por el autor el 02-01-2027. **No se construye todavía:** se retoma cuando él lo diga. Parte de la 17.5, ya publicada.

## Qué entra y en qué orden
Se construye en este orden y se publica junto, solo con su «publica». Texto completo: `code-cinis-18-manifiesto.md`.
1. La veta, con la mesa, la compuerta y el reloj, y el ensayo donde todo se toca. 2. Memoria por región, refugios que se ayudan y estaciones, con Serene Seasons. 3. Pueblos, feudos y ciudades, con interiores rehechos. 4. El río perdido, con tres finales. 5. Paleomante. 6. Duelos y cartas. 7. Subclases, máscara por clase y unión de cada escondida. 8. Lucidez, cacería y luz de las cuevas.
Después: Resonante. En reserva: las nueve clases de «Reserva de diseño».

## Los mods aprobados y para qué se usan
Aprobados por el autor el 02-01-2027. Mandan sobre lo que el manifiesto integrado dejaba por confirmar.

| Mod | Papel en la 18 |
| --- | --- |
| Serene Seasons | El calendario. Da la estación; nosotros, lo que cambia con ella |
| Fossils and Archeology: Revival, MoreHitboxes | Fósiles, criaturas y etapas del Paleomante |
| Alex's Mobs, Naturalist, Ecologics | Fauna por hábitat: depredadores, presas y rutas |
| Ichthyology, Unusual Fish Mod, Upgrade Aquatic, Aquaculture | Peces y hallazgos que llevan al cauce |
| Create, Botania | Rueda, compuerta y reserva del desvío |
| Relics | Reliquias con portador y marca visible |
| Presence Footsteps, Sound Physics Remastered | Oír dónde y sobre qué se pisa. El sigilo lo calcula el servidor |
| Macaw's Bridges | Puentes. Cuentan como paso construido |
| Blueprint, Lodestone | Bibliotecas de otros mods |

Todo lo suyo entra en la tabla de materias por etiquetas y sonido. No se copian ni se cambian sus dibujos ni sus criaturas. Si falta uno, el juego abre y la misión se termina por otra vía.

**Primero de todo, antes de construir:** abrir el juego con los 34 y estos, y revisar lo que se puede pisar:
- Serene Seasons con los cultivos de nuestras aldeas, la nieve, la lluvia y los colores del pasto.
- Presence Footsteps con nuestros sonidos y huellas.
- Tres mods de peces y dos de fauna a la vez: cuántos nacen y si repiten especies. Naturalist saca animales de granja de sabanas y pantanos.
- Fossils cerca de aldeas. Create con nuestra luz. Teclas repetidas. Cuadros antes y después.
Ya abrieron juntos en la nube nueve: Botania, Create, Fossils, Lodestone, Macaw's Bridges, MoreHitboxes, Naturalist, Relics y Sound Physics. Los otros nueve no se han probado ahí.


## La regla viva, regla neurálgica
Aprobado por el autor el 02-01-2027: la simulación de vecinos (Juego de la Vida) vale para todo el juego y para las partículas. Fuente: `code-cinis-18-vida-emergente.md`, páginas 2 a 14.

**Orden aprobado dentro de la 18.** La veta con la mesa, la compuerta y el reloj va primero. Luego el río, donde la compuerta es una vía más. Los refugios que se ayudan se funden con la memoria por región. En los duelos la red avanza un paso al cerrar la ronda. Cada una de las diez clases tiene su uso; se escriben los del Paleomante y el Tarotista, y el del Arquitecto pasa al Canciller. Después: redstone, Create y el goteo en cuevas.
**La mesa parte con la regla del terreno** (seis caras). El Juego de la Vida es la segunda lámina. Se dice «señal», nunca «pulso». En las huellas se dice «el vacío».

**Dos capas que nunca se mezclan**
1. **La que decide:** en el servidor, chica y exacta, igual para todos. Red de la veta, refugios, duelos, daño y premios.
2. **La que se ve:** en la tarjeta de cada jugador, grande. Jamás decide, no se guarda y no viaja por la red. Recibe de la primera dónde nace, con qué fuerza y dónde muere.

**Alcance: todo el juego, todo píxel.** Pedido del autor el 02-01-2027. Ningún sistema queda fuera ni tiene su simulación aparte.
- **Una sola tabla de materias,** en datos: piedra, tierra, arena, madera, hoja, hongo, agua, hielo, fuego, ceniza, metal, vidrio, tela, piel, pelo, hueso, papel, luz, vacío y corrupción. Cada una dice qué recibe, qué entrega y cómo vuelve al reposo.
- **Todo lo que se dibuja tiene materia.** Bloques y objetos, por sus etiquetas y su sonido; seres, por partes; conjuros y cartas, por lo que son. Lo de otros mods entra igual; lo desconocido usa la materia más parecida.
- **Los cruces son entre materias, no entre cosas.** No se escribe «fuego contra oveja», sino fuego contra pelo. Así lo nuevo ya sabe responder.
- **Superficies cercanas:** una celda por píxel del dibujo (16 por 16 en cada cara). Un millón de celdas alcanza para unas 4.096 caras, cerca de 64 por 64 bloques de suelo. Más lejos, una celda por cada cuarto de bloque y después una por bloque.
- **Seres, objetos y el libro:** su propia lámina de celdas, que toca a la del suelo donde pisan o caen.
- **En reposo no cuesta:** solo se calculan las zonas donde algo está pasando.

**La capa que se ve (propuesta técnica, sin medir)**
- Rejilla de celdas alrededor del jugador, en texturas que se leen y escriben por turnos, con sombreador de fragmentos (OpenGL 3.2 no trae cómputo). Partir de `client/vivo` y `client/luces/Pasos`.
- Primer ensayo: 1024 por 1024 celdas en Máximo, 512 en Alto, 256 en Normal, nada en Ligero. Entre 4 y 10 pasos por segundo, con mezcla suave entre uno y otro.
- Cada materia, su regla: fuego que corre y se gasta, hifas que se ramifican y quedan, escarcha que crece en puntas, agua en ondas, ceniza que cae y se junta, corrupción que invade y deja hueco. Se cruzan: el agua apaga, la ceniza alimenta al brote.
- La usan los conjuros, los suelos, la corrupción de cada clase (crece por el cuerpo con esta regla) y el armado de los hologramas.
- Las partículas sueltas siguen siendo cúbicas y salen de las celdas que cambian. **Cambia lo anterior:** antes las de adorno no reaccionaban entre sí.
- Toda vida tiene causa, tope y final: sin alimento se apaga. Nada de manchas eternas.
- No cambia bloques. Lo construido se moja, se tizna o se escarcha a la vista y vuelve; nada echa raíces ahí. Nada encendido de noche sin causa; el violeta sigue siendo de la corrupción del mundo.
- Sin destellos: ninguna zona grande cambia de claro a oscuro más de tres veces por segundo. Opción de calma en Ajustes.
- Presupuesto inicial en la tarjeta del autor: hasta 1 ms por cuadro en Máximo, sin bajar de 144. Si baja, se reduce sola.

**Ensayo que abre la puerta:** una escena donde todo se toca: suelo, agua, fuego de un conjuro, un árbol, un animal, el jugador con su ropa, un objeto tirado y una pared construida. Se prueba que lo que parte en uno llegue a los demás, y se mide en los dos equipos. Si no cumple, se reduce la distancia, nunca lo que participa.

## Pueblos, feudos y ciudades
Pedido por el autor el 02-01-2027: mejorar los pueblos de manera sustancial, tomando de la web los que calcen con el juego. Mucha variedad, hasta ciudades y feudos, según el bioma. Lo de afuera de los nuestros gusta y se conserva. **Los interiores están mal distribuidos y se rehacen.**

- **Cuatro tamaños:** caserío, pueblo, feudo y ciudad. Uno grande es un hallazgo. Un solo reparto dice cuál nace dónde, para que no se amontonen ni se pisen.
- **De dónde salen:** mods instalados, o piezas cuyo permiso deje adaptarlas, con crédito y con su misma licencia. Sin permiso claro, no se copia. Nada de pago ni de «uso personal».
- **Aprobados el 02-01-2027, falta probarlos:** Towns and Towers (CC BY-NC-SA 4.0), ChoiceTheorem's Overhauled Village con Lithostitched, Integrated Villages con Supplementaries e Integrated API, y Castle Shift para los feudos. **BigCities queda fuera,** por decisión del autor.
- **Las ciudades las armamos nosotros:** pocas, medianas, con barrios hechos de piezas nuestras y de las permitidas.
- **Su gente es nuestra gente:** roles, memoria, voz, encargos y tratos funcionan en cualquiera de ellos, leyendo camas, puestos y puertas, no una lista de piezas.
- **En ciudades, pocos con vida entera** y el resto con rutina simple, hasta que se les habla.

**Interiores.** Se diseñan por cuarto, a mano. Repartir muebles sueltos por espacio libre es lo que los deja mal.
1. Cada cuarto tiene un uso: entrar, cocinar y comer, dormir, guardar, trabajar. Una casa chica une dos.
2. Primero el paso, de dos bloques; después los muebles, contra el muro y por grupos: fogón con despensa, mesa con sillas, cama con arcón.
3. Nada tapa una puerta, una ventana, una escalera ni el puesto de trabajo. Nada suelto al medio.
4. Se entiende quién vive ahí: oficio, familia y lugar.
5. Se revisa caminando y con una foto de cada cuarto, no solo con una prueba de paso.

Los mundos ya empezados reciben los interiores donde nadie tocó. Los pueblos nuevos nacen solo en terreno nuevo.

## Diez clases (orden para probar) · ramas · oculta
1. Botánico de Ceniza (11): Sembrador / Guardafuego · 41 (vínculo ya en código)
2. Cazador de Sombras (14): Rastreador / Lúcido · 32 (ya)
3. Campeón del Códice (5): Naturalista / Duelista · 33 (vínculo nuevo)
4. Paleomante (nueva, con los fósiles de Fossils; una huella propia de reserva si falta): Restauración / Necromancia fósil · 37 (nuevo)
5. Invocador de Materia (7): Cantero / Portador · 38 (ya)
6. Señor de los Elementos (4): Custodio / Convergente · 31 (nuevo). Acortar su inicio: hoy pide 6 biomas extremos.
7. Tarotista (45): Astrólogo / Tahúr · 30 (nuevo)
8. Canciller del Velo (3): Gambito / Fortaleza · 28 (nuevo)
9. Boticario del Alba (22): Preventivo / Clínico · 25 (nuevo)
10. Ingeniero de lo Arcano (43): Armazón / Impulsor · 44 (ya)
Salen de la primera tanda y se conservan para quien ya las lleve: 16, 18, 19. Resonante: segunda tanda.
Las ocultas van por número en todo archivo y nunca se ven antes de hallarlas.

## Corrupción por la máscara
**La máscara no se pone encima de nada. Lo que es de la clase se corrompe desde adentro y pasa a ser una extensión de ella.** Un honguito corrupto sigue siendo él, con el cuerpo cambiado: no lleva una careta. Ningún modelo lleva la máscara como pieza agregada.
- **Cómo se ve:** cambia la materia, la silueta, el color y la forma de moverse. De la máscara se toma su lenguaje: el negro, las grietas, el borde que se parte y se deshace. Nunca su cara entera.
- **Crece en los cinco pasos que ya existen:** 1, apenas una grieta; 2, la grieta tiene color; 3, cambia una parte del cuerpo; 4, cambia la silueta y el andar; 5, es otra cosa y aún se reconoce.
- **El color es la mezcla** de la clase y la máscara. La máscara del jugador toma ese mismo color. El violeta queda para la corrupción del mundo.

| Clase | Qué se corrompe | Cómo, desde adentro | Color |
| --- | --- | --- | --- |
| 41 | Los honguitos | El sombrero se agrieta y se abre, las láminas quedan negras y las hifas salen como venas | Turquesa |
| 11 | Los brotes | Crecen torcidos desde un carbón que no se apaga | Verde ceniza |
| 14 | La manada | El pelaje se vuelve sombra que se deshace en el lomo | Plata |
| 5 | El eco del último rival estudiado | La postura copiada se queda en el cuerpo | Rojo |
| Paleomante | Los fósiles | La piedra no suelta al hueso y crece con él | Ocre |
| 7 | Los gólems | El bloque se parte y se arma mal, con el centro a la vista | Cobre |
| 4 | El elemento en uso | El fuego cae, el agua sube, la tierra flota en granos, el aire se ve | El del elemento |
| 45 | Las cartas | La figura sale del borde y la tinta corre | Azul noche |
| 3 | Las piezas | El marfil se astilla y crece en puntas | Marfil y oro |
| 22 | Los frascos y vendas | El remedio se mueve solo y la venda se aprieta | Amarillo pálido |
| 43 | Las placas | El metal crece fuera del molde | Blanco eléctrico |

Da una ventaja con costo, avisa antes y el rival puede responder. Nada daña lo construido ni vuelve lo suyo contra el jugador. Sin sangre.
**Al final:** «Que mande ella» da la versión corrupta de la propia clase. «A la par» conserva la clase, y desde ahí queda el camino a la 42, que ya existe. Hoy «Que mande ella» lleva a la 42: hay que cambiarlo en `mascara/Mascara.java` (`elige`) sin tocar a quien ya la lleve.
La edición de una sola clase sigue sin máscara.

## Duelo de grimorios por turnos
Reemplaza al actual, en tiempo real (`grimorios/Combate`). Contra persona o portador. Reusa arena, cámara, invitación y servidor juez del duelo de cartas; reglas separadas.
Turno: iniciativa; moverse en metros, sin casillas; acción; acción menor; una reacción. Brasa paga; pasarse deja Deuda. Altura, cobertura y superficies. Riesgo visible antes de confirmar. Por turnos también entre personas: se descartan las órdenes simultáneas del manifiesto.
Cámaras: primera, tercera y campo de batalla, sin perder la selección.
Holograma: arena de 40 a 60 bloques; invocaciones de 6 a 10 bloques de alto. Se arman de cubos, pasan a modelo 3D continuo y se deshacen en cubos. Misma regla para las cartas. Cuatro niveles: el modelo completo para gráfica dedicada y versión liviana para integrada; mismas colisiones y daño.
