# La 18: orden de trabajo
Aprobada por el autor el 02-01-2027. **No se construye todavía:** se retoma cuando él lo diga. Parte de la 17.5, ya publicada.

## Qué entra y en qué orden
Se construye en este orden y se publica junto, solo con su «publica». Texto completo: `code-cinis-18-manifiesto.md`.
1. Memoria por región y estaciones propias, sin otro mod. 2. El río perdido, con tres finales. 3. Paleomante. 4. Duelos y cartas. 5. Ramas, máscara por clase y unión de cada oculta. 6. Lucidez, cacería y luz de las cuevas.
Después: Resonante. En reserva: las nueve clases de «Reserva de diseño».
Nada de esto exige mods nuevos. Si hay otros instalados, se aprovechan.

## Diez clases (orden para probar) · ramas · oculta
1. Botánico de Ceniza (11): Sembrador / Guardafuego · 41 (vínculo ya en código)
2. Cazador de Sombras (14): Rastreador / Lúcido · 32 (ya)
3. Campeón del Códice (5): Naturalista / Duelista · 33 (vínculo nuevo)
4. Paleomante (nueva, fósiles propios; con Fossils usa también los suyos): Restauración / Necromancia fósil · 37 (nuevo)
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
