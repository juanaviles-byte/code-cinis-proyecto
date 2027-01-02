# Manifiesto de Code Cinis

**Versión base, 02-01-2027.** Corresponde al juego 17.5 y fija las reglas de la 18, que todavía no está construida. Reemplaza por completo al manifiesto anterior: lo que no está aquí no rige.

Es un documento interno: no se publica ni va al segundo jugador.

Dice qué es el juego y con qué reglas se hace. Lo construido y lo que viene está en la bitácora. **Si se contradicen, manda lo último que decidió el autor.**

---

## 1. Qué es

Un mod propio de rol y acción para Minecraft 1.20.1, con Forge 47.4.28 y Java 17. Está hecho para jugarse con DualShock 4, en un televisor. Por ahora el autor juega con teclado y mouse, y todo funciona con los dos.

- **Nombre:** Code Cinis, siempre con C. Dentro del código, `codecinis` y `com.codecinis`.
- **Es para dos jugadores y nadie más.** Hoy cada uno juega solo, en su propia partida. Los dos usan siempre la misma versión y el mismo paquete.
- **Una sola versión para los dos:** mismo JAR, mismos mods, misma configuración.

### El corazón
**El centro es el dispositivo de transformación, la máscara y la nanotecnología.** Las cartas, la herrería y la alquimia los alimentan. El libro une todo.

### La regla neurálgica: la regla viva
**Cada celda mira a sus vecinas, y de ahí nace lo que pasa. Nadie ordena el resultado.** Viene del Juego de la Vida. **Vale para todo el juego y para todo píxel,** sin excepción por sistema: bloques, agua, fuego, plantas, animales, monstruos, gente, ropa, armas, objetos tirados, conjuros, clima, cartas, hologramas, el libro, y también lo de Minecraft y lo de otros mods. El micelio es un ejemplo más. Vale para todos los agentes.

**Un píxel es una celda.** Sabe de qué materia es, cómo está y qué tiene al lado, aunque lo de al lado sea de otra cosa: el fuego de un conjuro toca la capa, la capa toca el pasto y el pasto toca a la oveja. En reposo se ve igual que siempre; responde cuando algo lo alcanza.

1. **Local.** Una celda solo conoce a las que toca. No pregunta por misión, clase, dueño ni plano.
2. **A la vez.** Todas leen el mismo momento y cambian juntas.
3. **Con causa, tope y final.** Algo la enciende, no crece sin límite y se apaga sin alimento.
4. **Cada materia tiene su regla,** y las materias se cruzan: el agua apaga, la ceniza alimenta.
5. **Dos capas que no se mezclan.** La que decide (señales, daño, premios) es chica, exacta y del servidor: igual para todos. La que se ve es grande y de la tarjeta de cada uno: no decide nada.
6. **La geometría manda.** Lo que el jugador pone, quita o corta cambia el resultado. Una solución que nadie previó vale.
7. **Lo construido siente, pero no se daña:** se moja, se tizna o se escarcha a la vista, y vuelve. No cambia ningún bloque, no enciende la noche y no parpadea fuerte.
8. **Cerca, píxel a píxel; lejos, en celdas más grandes.** La regla es la misma. Las letras y los números siempre se leen.

**La estadística y la probabilidad** dicen cuándo y dónde algo empieza. La regla viva dice qué pasa después. El detalle está en `docs/code-cinis-18-orden.md`.

---

## 2. Seis preguntas antes de aprobar algo

1. **¿Nace de lo que el jugador vive,** o es un botón frío de menú?
2. **¿Con qué otras tres cosas se cruza?**
3. **¿Da algo con sentido que hacer** en el mundo, sin relleno?
4. **¿Qué hace esta clase que ninguna otra puede?** Si dos se describen igual, una se rediseña.
5. **¿Se siente vivo,** o está quieto esperando?
6. **¿Qué regla de vecinos lo mueve?** Si el resultado está escrito de antemano, se rehace. Quedan fuera los textos, los menús y la historia.

### Cuándo algo está terminado
Cuando pasa por ocho lugares: el juego, el libro, el grimorio digital, las ayudas, el sonido, se guarda, se cruza con otras tres cosas y tiene sus textos. **Lo que cambia en el juego cambia en los dos libros.**

---

## 3. El libro

El Code Cinis es el libro mismo, y es la guía del jugador.

- **Va en su propia ranura** y no ocupa las manos. No se pierde: si se guarda en un cofre, vuelve.
- **Ocho pestañas:** Ahora, Botones, Tu clase, Mundo, Oficios, Cartas, Conjuros y Ajustes.
- **Los logros** cuentan lo que cada uno hizo. Salen con el marco de su clase y su propia melodía. No dan fuerza ni objetos.
- **«Ahora» nunca queda vacía:** dice una cosa que hacer, otras que se pueden hacer y lleva a su página. El paso a paso acompaña el avance, sin obligar ni bloquear nada.
- **El libro explica todo lo que hay,** cada tema en su pestaña. Todo sistema nuevo tiene ahí su lugar; si no lo tiene, no entra.
- **Cada clase tiene su propio libro,** dentro del juego y en la tableta.
- **Tiene mente propia:** recuerda, opina y cambia según cómo se le trata. Parte desconfiado. Nunca castiga y siempre avisa de un peligro real. En pelea calla, salvo una advertencia.
- **Un conjuro frente a otro se influyen.** Los pares se cambian con L1 y R1.
- **El grimorio digital** es una extensión del libro. Nada del juego lo exige.

### Brasa y Deuda
- **La Brasa** es lo que gastan los poderes. Va de 0 a 100, sube sola y más rápido junto al fuego.
- **La Deuda** nace solo cuando se recibe algo que importa. Sin Brasa y fuera de una pelea, el conjuro sale débil y no suma. En una pelea, suma si alcanza a un enemigo: hasta 20 por pelea y 40 por día.
- **Cómo se paga:** con actos y con Brasa, y de ninguna otra manera. Los actos no tienen tope: cuidar un lugar baja 4; ayudar de verdad a alguien, 5; cumplir un encargo o un trato, 6; reparar una falta, 8. Con Brasa, agachado y quieto junto al fuego y con el libro guardado: 4 de Brasa por cada punto, hasta 20 al día, la mitad de lo que se puede contraer.
- Tener mucha Deuda nunca es un mérito. Importa cómo se contrajo y cómo se pagó.

---

## 4. Las clases

**Hay 45: 27 visibles y 18 escondidas.** El Paleomante entra con la 18. Las escondidas van siempre por número: 25 a 39, 41, 42 y 44. No aparecen en listas, ayudas, JEI ni en nada del otro jugador.

### Las siete magias
Alquimia, Vigilia, Sombras, Corrupción, Virtud, Oficio y Naturaleza, y Temple.

### Las visibles

| Clase | Esencia | Lo que solo ella hace |
| --- | --- | --- |
| Heraldo de los Dioses | La palabra dada | Decir un voto que cambia una regla |
| Monarca del Abismo | El dominio | Levantar a los que venció |
| Gran Alquimista | La curiosidad peligrosa | Descubrir fórmulas distintas en cada mundo |
| Canciller del Velo | El orden | Escribir una ley que también lo obliga, y comprometer a comunidades con tratos |
| Señor de los Elementos | El pacto con el lugar | Tomar su poder del entorno |
| Campeón del Códice | El estudio del rival | Aprender cómo pelea cada especie |
| Vigía del Horizonte | La distancia | Golpear más fuerte mientras más lejos esté |
| Invocador de Materia | El alma de las cosas | Dar vida a un bloque, que recuerda lo que era |
| Sombra del Umbral | La ausencia | Hacer que un enemigo olvide que existe |
| Baluarte del Temple | La permanencia | Fortalecerse al no retroceder |
| Juez Crepuscular | El límite entre luz y sombra | Ganar fuerza justo al cruzar de una a otra |
| Botánico de Ceniza | La vida tras el incendio | Quemar un terreno para que nazca un jardín |
| Inquisidor del Umbral | La verdad | Ver disfraces, vida y punto débil |
| Filo Tempestuoso | El instante | Pelear a ritmo: la carga muere si espera |
| Cazador de Sombras | El acecho | Seguir un rastro que nadie más ve |
| Caballero del Alba | Llegar a tiempo | Cambiar de lugar con un aliado herido |
| Caballero de la Deuda | Vivir a crédito | Pelear con aguante que no tiene |
| Alquimista Errante | El camino | Destilar algo distinto según dónde pisa |
| Guardia del Sello Vivo | El paso firme | Avanzar con una frontera que cubre al grupo |
| Maestro del Crisol | La transformación | Volver su arma, por un golpe, del metal que absorbió |
| Nigromante de Escoria | El valor de lo roto | Sacrificar un objeto gastado por su última fuerza |
| Artillero de Forja | La máquina propia | Diseñar cada disparo antes de hacerlo |
| Boticario del Alba | El cuidado | Curar deuda, miedo y maldición |
| Segador del Pacto | El plazo | Ponerle hora a una muerte |
| Destilador Sombrío | El aire envenenado | Respirar lo que ahoga a los demás |
| Ingeniero de lo Arcano | La máquina que lo viste | Una piel de metal que se arma sobre su cuerpo |
| Tarotista | El que lee el cielo | Apuesta con la suerte y paga lo que pide |
| Paleomante (18) | El que decide qué vuelve | Devuelve la vida a lo que quedó en la piedra |

### Cómo se llega y cómo se sube
- **Se parte sin clase,** con el libro básico y conjuros simples. Las partidas de estas primeras versiones traen la clase puesta, solo para probar y aprender las dinámicas. **En el mundo final se parte sin clase.**
- **El libro mira cómo se juega** y, al amanecer, ofrece tres caminos: el más parecido, uno cercano y uno que lleva la contra. No vencen.
- **Tres pasos:** vivirlo, un gesto en el Pedestal y un primer acto.
- **Las escondidas no se ofrecen: se encuentran.**
- **Cinco rangos:** Ascua, Llama, Fragua, Corona y Ceniza Eterna. Se sube haciendo lo de la clase, con variedad y en días distintos.
- **Repetir pesa menos.** No vale lo que uno mismo provoca, ni generadores ni granjas.
- **No todas están a la par.** El nivel dice qué tan difícil es el camino, no qué tan débil es la clase.
- **Cambiar de clase no borra la historia:** queda un gesto de la anterior.

---

## 5. Lo que cada clase lleva

| Qué | Regla |
| --- | --- |
| **Objeto de la mano** | Cada clase tiene el suyo, real. En reposo solo se ve el objeto |
| **Armadura** | Toda armadura responde a la clase. La clase dice qué hace; el material, cómo; la pieza, cuándo. No pega más |
| **Traje** | Por partes, sobre cualquier armadura. **El personaje se ve en el grimorio, no en el cuerpo,** hasta que se fabrica cada pieza |
| **Carga** | No es un objeto ni una mochila. No se pierde al morir ni al cambiar de clase. Se abre distinta en cada una |
| **Tumba** | Una por clase, con el nombre y sin la cabeza |
| **Libro y barras** | Con la forma y los colores de la clase |
| **Conjuros** | Al menos dos propios, además de los comunes |

### Las clases en juego

- **Se juega con unas pocas a la vez.** La lista está en `assets/codecinis/dos_libros/activas.txt`. Las demás esperan: no se borran, no se ofrecen y no aparecen, y quien ya lleve una la conserva.
- **Todo lo nuevo se trabaja solo para las clases en juego.** El autor decide cuál entra y cuándo.
- **Con la 18 son diez:** Botánico de Ceniza, Cazador de Sombras, Campeón del Códice, Paleomante, Invocador de Materia, Señor de los Elementos, Tarotista, Canciller del Velo, Boticario del Alba e Ingeniero de lo Arcano.
- **Cada una tiene dos subclases y una escondida que nace de ella.** La subclase se elige desde Fragua, cambia una decisión y conserva los dos conjuros.
- **La pantalla es de la clase:** barra, inventario, experiencia, corazones, comida y puntero. Solo cambia cómo se ve, nunca cuánta vida o hambre hay.
- **Atrapar es igual para todas y se ve distinto en cada una.** La regla de las cartas es una sola; el gesto es de la clase.
- **El Canciller del Velo se inspira en el ajedrez:** tablero, piezas, jugadas y jaque, en lo que se ve y en cómo piensa.

**La máscara va aparte** y convive con cualquier clase. Se encuentra, se pone y crece una relación con ella. No se saca: se abre como un libro para mostrar la cara. Al final se elige: a la par, o que mande.

**Corrompe desde adentro.** No se pone encima de nada: lo que es de la clase cambia su materia, su silueta y su andar, y pasa a ser una extensión de ella. El color es la mezcla de la clase y la máscara. Da poder con un costo. Si manda ella, queda la versión corrupta de la propia clase.

El ojo de la máscara y del libro nunca mira a un jugador.

---

## 6. El mundo

- **Los jefes y criaturas de otros mods no se cambian:** ni su dibujo, ni su fuerza, ni lo que sueltan. La regla viva los alcanza solo en lo que se ve.
- **Código propio primero.** Todo se puede completar con Minecraft, el mando y Code Cinis. Si falta otro mod, el juego abre y nada queda bloqueado.
- **Los mods aprobados se aprovechan,** en vez de repetir lo que ya hacen: Serene Seasons da las estaciones, Fossils los fósiles, y los de fauna los animales. La lista está en la bitácora. El segundo jugador usa los mismos.
- **Sin biomas ni dimensiones propias.** Los pueblos propios, sí.
- **Caseríos, pueblos, feudos y ciudades,** según el bioma. Un solo reparto decide cuál nace dónde. Los grandes son un hallazgo. Los que vienen de otros mods se quedan en su mod; una pieza ajena se adapta solo si su licencia lo permite, con crédito.
- **Aldeas con lógica.** Cada tipo nace de su lugar: de dónde sale el agua, qué comen, qué les da el entorno, qué les falta y qué les preocupa. Todo se alcanza caminando. Nada está ahí sin razón.
- **Cada persona es alguien,** en cualquier pueblo, también en los de otros mods. Entre doce y dieciocho por aldea, con rol, rutina, casa, familia, historia, penas y alegrías. Recuerda si la ayudaron, la golpearon o la rechazaron, y puede perdonar. Una persona decide por la aldea.
- **Los interiores se diseñan por cuarto, a mano.** Cada cuarto tiene un uso. Primero el paso, de dos bloques; después los muebles, en grupos y contra el muro. Nada tapa una puerta, una ventana ni una escalera. Se revisan con una foto de cada uno.
- **Cada casa es de quien vive ahí.** No hay dos iguales por dentro, y cambian con lo que le pasa a su dueño, cuando nadie mira.
- **El mundo contesta.** Todo bioma está vivo: respira, avisa, se cansa, se corrompe y sana. Lo que pasa viaja como señal por la raíz, la piedra, el agua, el aire o la gente, y cada uno responde a su manera. El micelio es un ejemplo, no la excepción.
- **Objetos con sentido, los que hagan falta.** Hay minerales, piezas y objetos propios. Cada uno sale de un lugar, sirve para algo y tiene más de un uso. Lo que no cumple eso no entra.
- **Ninguna receta depende de un solo material.** Las etiquetas dejan elegir: cuero, fieltro o paño; hierro, chapa o barra.
- **Los sucesos nacen de causas.** Las estaciones cambian el lugar, pero ningún conflicto pasa por calendario: alguien provocó una tensión, y de esa tensión sale la probabilidad (`docs/code-cinis-mundo-por-causas.md`).
- **El fuego no actúa** en aldeas ni junto a cofres y camas.
- **No se cortan partes** a gente, animales ni jefes. No se posee a aldeanos, animales ni jugadores.
- **Sin sangre,** salvo la que se ve al cortar con las tijeras, y nunca la de quien juega.
- **La savia se gasta.** El metal vivo no corta: lee tocando.
- **Nada quita lo del jugador:** ni construcciones, ni cofres, ni animales.
- **Un golpe de magia puede marcar el suelo del mundo,** nunca lo construido. Mientras más le hace al suelo, más lejos corre su onda. La red del micelio cierra la herida; donde no llega, la marca queda.
- **Lo que crece, crece solo en el aire** y lejos de lo construido. Lo que el jugador levanta es suyo.
- **El mundo recuerda** qué pasó y quién lo vio. El libro lo cuenta en su Crónica, y conserva lo que se creía antes de cada corrección.

---

## 7. Los bloques

**El mundo está hecho de arena viva.** Quieto se ve entero; al tocarlo se nota de qué está hecho.

### Los dibujos son nuestros
- **Todos los bloques, herramientas y armaduras de Minecraft llevan dibujo propio,** unido al lore: cada bloque tiene su veta, la costura del mundo.
- **Dos versiones del mismo dibujo,** en el mismo JAR: Normal, de 16 píxeles, y HD, de 32. La HD se elige en Opciones. Los dos jugadores ven el mismo bloque.
- **Las herramientas se gastan a la vista:** se astillan, se rajan y se les ve la veta.

### Cada bloque siente
- **Responde a su manera** al pisarlo, picarlo, romperlo y ponerlo. Son 33 familias, y alcanzan a los bloques de otros mods.
- **Agachado, el suelo no reacciona.**
- **La veta se enciende solo con magia,** con el color de la acción. Viene encendida y se apaga en Ajustes. Si todo la encendiera, dejaría de decir algo.

### Al picarlo, se desgasta
- **La mano y la herramienta se mueven, como siempre.** Sacar un bloque sigue costando lo mismo.
- **No se dibuja una grieta: la cara pierde sus píxeles de a uno.** Donde queda un hueco, ese mismo píxel cae con el color que tenía ahí.
- **Son diez etapas.** En la última casi no queda cara.

### Al romperse, se deshace
1. **Lo que queda se deshace desde arriba,** en píxeles con los colores de su propio dibujo. La arena se desgrana, las hojas caen meciéndose, la mena suelta sus gemas.
2. **El libro lo absorbe.** Los píxeles van hacia él y desaparecen. Todo dura cerca de medio segundo.
3. **Lo sacado ya está en el inventario.** No queda un cubo suelto en el suelo.

### Las reglas
- **Primero se guarda, después se dibuja.** Si el juego se cierra en medio, no se pierde nada.
- **Lo que no cabe cae al suelo,** como siempre. Lo que había dentro de un cofre también.
- **Agachado, cae al suelo.** También se puede apagar en Ajustes.
- **Mientras más rápido se pica, menos píxeles por bloque.** El tope a la vez depende de la calidad: en Normal, 300, o 900 con los dibujos HD; en Alto, 700 y 1.500; en Máximo, 1.200 y 2.400. Si el juego baja de 40 cuadros, salen menos solos.
- **Cerca de los ojos se achican,** para no tapar la vista. El sonido se repite como máximo cuatro veces por segundo.
- **Todo bloque u objeto nuevo** del mod trae su dibujo en las dos versiones, su familia y su manera de deshacerse.

---

## 8. Cómo se ve y cómo suena

- **Píxeles planos y cuadrados,** del tamaño de los de Minecraft.
- **Los hologramas de los duelos mezclan 3D y cubos:** se arman de cubos, pasan a un cuerpo continuo y se deshacen en cubos.
- **Lo quieto va en cajas.** Los píxeles sueltos aparecen solo cuando algo se arma, se rompe, ataca, se transforma o viaja. La excepción es el metal vivo, que es de píxeles también cuando está quieto.
- **Nada flota alrededor del jugador** ni tapa la pantalla.
- **Los colores dicen la acción:** rojo ataca, verde cura, dorado protege, celeste sujeta, blanco revela y ámbar forja. La forma también se distingue en gris.
- **El morado queda para lo necro** y la corrupción del mundo. La corrupción de la máscara lleva el color de cada clase.
- **Cada conjuro se ve, suena y se mueve distinto.** Cinco momentos: carga, salida, viaje, golpe y resto.
- **Diseños y nombres propios.** Las referencias a otras obras van disfrazadas. No se dibujan personajes conocidos.
- **Se respetan las religiones vivas y los pueblos originarios.**
- **Los textos** suenan a fantasía escrita por chilenos. El humor va en la taberna, los gremios, los animales y el libro. Las deidades, los juramentos y los jefes son serios. Los avisos de peligro, en español claro.
- **Largo:** lo que aparece jugando, hasta 140 letras; lo que se lee en el libro abierto, hasta 280.

### Cómo se mueven las partículas

**La física es en tres dimensiones: ancho, alto y fondo (x, y, z).** Cada píxel suelto tiene su lugar y su velocidad en los tres ejes.

- **Cada materia se mueve a su manera:** cae, pesa, rebota, resbala, sube, se mece, gotea o gira. El movimiento dice de qué está hecha.
- **Responden a lo que hay:** al suelo, a los bloques y a quien juega. La capa de la 42, además, tiene peso y viento.
- **La materia viva mira a sus seis vecinos:** arriba, abajo y los cuatro lados. Con eso cae, se derrama, sube, se pega y reacciona. Nadie ordena la cadena.
- **Los píxeles de adorno también reaccionan.** La tarjeta calcula una rejilla de celdas alrededor de quien juega, y los píxeles sueltos salen de las celdas que cambian. Cuántas, lo dice el nivel de calidad. Desde la 18.
- **Sin destellos:** ninguna zona grande cambia de claro a oscuro más de tres veces por segundo. Hay opción de calma.
- **Todo efecto nuevo sigue estas reglas.** Ninguno es un dibujo plano pegado a la pantalla.

---

### Los dos duelos

- **Por turnos los dos,** el de grimorios y el de cartas, cada uno con sus reglas. Contra personas o contra quien lleve un grimorio.
- **Se mira en primera persona, en tercera o desde el campo de batalla,** sin perder lo elegido.
- **El riesgo se ve antes de confirmar.** Cuentan la altura, la cobertura y el suelo.
- **Al cerrar la ronda, la regla viva avanza un paso** y cambia el terreno.

---

## 9. El mando

Todo se puede hacer con el DualShock 4. **Sin luz, sin vibración y sin gestos en el panel táctil.**

| Botón | Qué hace |
| --- | --- |
| R2 | Pegar, romper y el poder del objeto |
| L2 | Usar. Con el libro activo, lanzar el conjuro |
| Cruceta abajo | Activar o guardar el libro |
| Cruceta izquierda | La rueda |
| Cruceta derecha | Hablar con el animal, o las órdenes |
| L1 y R1 | Objeto de la barra. Con el libro activo, par de conjuros |
| Share | La carga |
| Panel táctil, apretado | Abrir el libro completo |

**La pantalla dice qué hace cada botón sobre lo que se mira,** con el mando o con teclado: tres renglones como mucho, que aparecen al mirar otra cosa y se van solos.

---

## 10. Límites técnicos

- **La ambición se mide contra el Lenovo, no contra el equipo anterior.** Una idea no se achica por costumbre: se mide, y se achica solo si el número lo pide. La dirección empuja la idea hasta donde el equipo aguante y dice cuál es el límite.
- **El equipo de referencia es el Lenovo LOQ 15IRH8:** i7 de 13ª generación, RTX 4060 y 16 GB. Se juega en Alto o Máximo, con 4 GB para el juego.
- **En ese equipo caben un Minecraft y una compilación a la vez.** Dos Minecraft, no. Mientras se mide, nada más abierto.
- **Ligero y Normal se conservan** para quien tenga una tarjeta más chica y para comparar.
- **Normal nunca cuesta más que la versión anterior.** Lo nuevo y caro se enciende desde Alto.
- **No nacen objetos en el suelo** al picar con el libro: son menos cosas que el juego tiene que mover.
- **Nada revisa el mundo a cada instante.** Todo se comprueba cuando algo pasa. Lo que depende del tiempo se calcula al consultarlo.
- **Libro y efectos:** máximo 0,25 milésimas de segundo por cuadro. **La rejilla viva** va aparte: hasta 1 milésima en Máximo, sin bajar de 144 cuadros. Es una meta, falta medirla.
- **Cada entrega se compara con la anterior** en cuadros, en el mismo lugar.
- **Lo que se guarda por jugador** es poco: máximo 4 KB en sus colecciones. **La memoria del mundo** va aparte: un archivo por mundo, de hasta 64 KB.
- **Un solo reloj de días** para todo el mod.
- **Una búsqueda larga se reparte:** nunca detiene el juego.
- **Las reglas y los textos van en datos,** no escritos en el código.
- **Se guarda siempre** al morir, al salir y al cambiar de mundo. Nunca se pierde ni se duplica un objeto.

---

## 11. Cómo se trabaja

| Quién | Qué hace |
| --- | --- |
| **El autor** | Decide. Solo lo que él aprueba pasa a Decidido |
| **La dirección** | Diseño, arte, bitácora, encargos, y el código probado en la nube |
| **El evaluador** | Revisa arte, mecánicas y coherencia, sin cambiar nada |
| **Code** | Une a la rama, compila, instala y prueba en el computador del autor |
| **El agente del mando** | Lo mismo con Arcane Controller |
| **Nexo** | Tableta y teléfono: un proyecto, dos versiones |

- **Un tema por vez,** y los agentes por turnos.
- **Se prueba en una copia y después se instala.** Antes de instalar, respaldo con forma de volver atrás.
- **Las piezas se preparan fuera** de los proyectos. Cada proyecto lo cambia solo su agente.
- **El que prueba dice lo que no probó.**
- **La dirección artística la lleva la dirección.** Las reglas, los números y la historia pasan por el autor.
- **No se inventan frases ni nombres:** los escribe el chat de historias.

### Lo que no se hace sin un sí del autor
Borrar algo suyo, tocar sus mundos, publicar o subir a internet, instalar programas, cambiar permisos, sacar un mod o enviar algo al segundo jugador.

### Lo que no se hace nunca
Mostrar, copiar o subir una llave. Publicar mods ajenos. Poner nombres de personas en los archivos. Nombrar una clase escondida, o la máscara, en algo general.
