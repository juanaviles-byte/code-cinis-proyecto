1. **Los 20 artefactos nuevos están hechos**, cada uno para Bloques y para el libro. Hoy se sumaron 15, de los grupos 2, 3 y 4.
2. **Míralo así:** abre `entregas/grupo-2.png`, `grupo-3.png` y `grupo-4.png`. Los videos para el teléfono son del 18 al 32.
3. Las 26 clases visibles tienen su lugar, su brasa y sus íconos propios.
4. **Las correcciones del director de las 03:30 están aplicadas:** elementos, leyes del sello, Monarca, estandarte y brasas.
5. Dos revisores buscaron fallas y arreglé todo lo que hallaron. Lo más grave: la urna se trababa y la frontera se mandaba sola.
6. La app de prueba 0.2 es `entregas/bloques-prueba.apk`. Va aparte y no toca Nexo Arcano. Abre y responde al dedo en un emulador.
7. Ensayé unir Bloques al libro 0.4.6 en una copia: abre, muestra Bloques y vuelve al libro. No está conectado.
8. **Sin comprobar:** todo lo de la tablet (fluidez, calor, batería, dos dedos, inclinación), y la conexión real con el PC.
9. No instalé nada en la tablet, no subí nada y no conecté nada. Los pedidos al juego siguen siendo propuestas.
10. **Te toca a ti:** aprobar o corregir los grupos 2, 3 y 4, y responder las dos preguntas del final.

# Informe de la noche · Bloques

## Qué quedó listo

| Grupo | Artefactos | Videos |
| --- | --- | --- |
| 2 | Corte de sombras, Plano del sello, Rueda de los cuatro, Tres guardias, Carta de estrellas, Armazón | 18 a 23 |
| 3 | Tres pruebas, Hoja de vetas, Rastro, Pendón, Frontera viva | 24 a 28 |
| 4 | Urna de escoria, Tiro armado, Cajonera de hierbas, Campana de niebla | 29 a 32 |

- Cada artefacto se deshace antes de confirmar y tiene tres «no» que se ven distintos en el objeto.
- Al cerrar un artefacto, la brasa del lugar responde a lo que contestó el juego. Si la respuesta llega con la ventana cerrada, sale un aviso.
- `ESTADO.md` dice qué fichas cambiaron, para el chat del libro.

## Qué comprobé
- **Lectura y botones:** los 15 artefactos nuevos, acostados y parados. Lo que menos se lee tiene contraste de 7,9 a 1; la meta es 7. Ningún botón mide menos de 1 cm.
- **Toques:** una prueba repite los toques que rompían algo y suma toques al azar en los 15. Da 117 de 117. Con el código de antes fallaba.
- **Después de un «no»:** lo que hiciste sigue ahí y no se manda solo. Lo probé con las tres razones en Tres pruebas, Hoja, Rastro, Frontera, Tiro, Incienso y Niebla.
- **Gesto cortado:** si entra un segundo dedo o Android quita el dedo, no se confirma nada. Lo probé con Tres pruebas.
- **App de prueba en el emulador:** elegí Guardia del Sello Vivo, tiré de un nudo y toqué «Caminar». Al soltar el dedo no se mandó nada.
- **Unión con el libro:** el parche entra en `etapa-0` 5060da9. La app unida se arma, abre en Bloques y pasa al libro. No probé sus dibujos ni sus pedidos esta vez.
- **Las 26 clases:** repasé sus pantallas, lugares y ajustes. En Tres guardias, «Contra» se leía mal y lo corregí.
- **A la vista:** miré las láminas y cuadros de los videos nuevos.

## Qué no comprobé
- Nada se midió en la tablet. La app trae una prueba corta y una larga: los pasos están en `entregas/LEEME-TABLET.md`.
- La conexión con el PC por wifi o Bluetooth no se probó con un PC real.
- Mis versiones para el libro muestran ejemplos y no responden al dedo: eso lo hace el chat del libro. Ya tomó 17; le faltan Rastro, Pendón, Frontera viva y Campana de niebla.
- El encargo terminaba a las 7:00. Se cortó cerca de las 4:10 por el límite de uso y lo terminé después de las 7:42.

## Decidido sin ti
Todo se puede deshacer.
1. **Plano del sello:** la ley se elige antes que la línea, como dice la bitácora. El sello se manda solo al cerrar la línea y tienes 1,4 segundos para quitarlo.
2. **Tres guardias:** el estandarte dice «Contra zombis». Es un ejemplo: no encontré una lista de especies.
3. **Rueda de los cuatro:** salvo el vapor, las otras cinco mezclas son ejemplos: llamarada, roca fundida, granizo, grava helada y vidrio.
4. **Después de un «no»** queda lo que ya habías hecho, para no repetir el gesto. La excepción es la Urna de escoria: el objeto vuelve a juntarse entero.
5. **Tres guardias** no repite guardia. **Carta de estrellas** pide al menos dos estrellas y una bandera.
6. **Rastro:** tú señalas el lado y quien rodea es tu bestia. **Frontera viva** se manda con el botón «Caminar», no al soltar el dedo. **Campana de niebla** trae tres moldes: nube, luna y polilla.
7. **Tres pruebas** muestra al acusado en un cartel; el zombi es un ejemplo. Usa un ojo como sello, y el escudo del Guardia no lleva cruz.
8. Cada lugar tiene una pieza grande: trono, compás, rueda, espada, urna, cañón y otras.
9. La luz de la senda corrupta parpadea más lento.
10. Los nombres internos de los objetos y de los pedidos los elegí yo. Están en `INTEGRAR.md`.

## Te propongo
No hice nada de esto.
1. **Que el cielo del lugar siga la hora y el clima del juego.** Haría sentir que es el mismo mundo. Costo: medio; hay que pedirle ese dato al juego.
2. **Que el estandarte del Campeón use la especie que estudiaste de verdad.** Costo: bajo aquí; el juego debe mandar la lista.
3. **Elegir la clase desde un estante de libros con sus íconos**, en vez de una lista. Costo: bajo.
4. **Redibujar solo la parte de la pantalla que cambia.** Daría margen contra el calor. Costo: medio. Conviene medir antes en la tablet.
5. **Que el simulador del PC acepte los cuatro pedidos que faltan:** `rodeo`, `pendon`, `frontera` y `niebla`. Costo: bajo, en el chat del libro.
6. **Poner tus datos reales en Accesos y en el Árbol.** Hoy son ejemplos. Costo: medio.

## Frases de portada sin aprobar
Son ejemplos míos. No escribiré más hasta que digas cuáles quedan.

- **Alquimista Errante:** Todo lo que sé cabe en un cinturón. / El primero en la mano debe ser el que salva.
- **Arquitecto del Sello:** Una línea bien puesta detiene más que un muro. / Primero la ley. Después la línea. Entonces protege.
- **Artillero de Forja:** La fuerza no se suelta: se mide. / Cápsula, presión y golpe. Después, cierra.
- **Baluarte del Temple:** Lo que se quebró y sigue en pie vale por dos. / Una grieta es un lugar donde cabe el oro.
- **Boticario del Alba:** Cada mal tiene su humo. / Dos hierbas, un poco de fuego y paciencia.
- **Caballero del Alba:** Alguien duerme tranquilo porque tú madrugas. / Pinta tu pendón. Luego di por quién lo alzas.
- **Campeón del Códice:** Una guardia se elige antes del golpe. / Alta, media o baja: el orden también pelea.
- **Cazador de Sombras:** La bestia no se esconde. Espera. / Aparta el pasto despacio. Algo pasó por aquí.
- **Destilador Sombrío:** La niebla no se borra: cambia de lugar. / Dale forma y ábrele la llave.
- **Filo Tempestuoso:** La tormenta también lleva compás. / Tócalo una vez. La hoja lo guarda.
- **Guardia del Sello Vivo:** Un muro espera. El tuyo camina contigo. / Aleja un lado y los otros se acercan. Elige.
- **Heraldo de los Dioses:** Una palabra encendida pesa más que una espada. / La vela no pregunta si puedes. Pregunta si quieres.
- **Inquisidor del Umbral:** Una prueba sola no dice nada. Tres, unidas, sí. / Acerca la luz y espera. La sombra cede.
- **Invocador de Materia:** Lo que se arma con cuidado sabe sostenerse. / Cada junta recuerda la mano que la unió.
- **Maestro del Crisol:** Dos metales discuten hasta que el fuego los convence. / El golpe no manda. Escucha y responde.
- **Monarca del Abismo:** Quien manda a la sombra camina delante de ella. / No la obligues a quedarse. Dale un lugar.
- **Nigromante de Escoria:** Nada gastado está terminado. / Lo que ya no sirve todavía pesa. Dale una urna.
- **Señor de los Elementos:** Ninguno de los cuatro obedece. Todos responden. / Junta dos y mira qué hacen. Después decide.
- **Sombra del Umbral:** La luz enseña lo que hay. La sombra, por dónde salir. / Nadie ve la puerta que solo tú dibujaste.
- **Vigía del Horizonte:** Quien mira lejos avisa a tiempo. / Une las estrellas. Dales un mensaje.

## Dos preguntas
1. ¿Apruebas los grupos 2, 3 y 4, o qué cambiarías?
2. ¿Qué frases de portada se quedan?
