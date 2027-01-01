# Para Code: la 17.1, la mesa de mando

Rama `mesa`, que ya trae la 17.0 publicada. **No se publica hasta que el autor diga «publica».** El diseño está en `CodeCinis/docs/code-cinis-mesa-de-mando.md`.

## Lo que ya corregí de tu revisión de `9d6c2ba`

- El renglón cortado: ahora dice «Batalla» y «jornada 2».
- En Normal van dos personas por grupo, no tres. Ligera sigue con una.
- La mesa muestra el **Aguante** de los tuyos: si se vacía, se retiran. También lo explica «Cómo se manda».
- Si nadie mandó y no hubo heridos, el aviso ya no dice «Heridos: 0».
- El aviso de la banda es más corto y cabe en una línea. Además, «Ahora» pone la banda en «Lo siguiente», por si llegó con el libro abierto.
- «Quiénes saldrían hoy» aclara que a quien se cuida va aparte.
- Salir de la mesa vuelve al libro, si se entró desde ahí.

**Repite solo** esas siete cosas y la edición de una sola clase, que es nueva. Lo demás que ya miraste no cambió.

## Qué hacer

1. Compila con `armar.sh` y corre todas las pruebas. En la nube: 306 sin juego, con las 15 conocidas.
2. **`datos` sube a 5** al publicar: se guarda `data/codecinis_guerra.dat`, que es nuevo.
3. Prueba solo en la copia, con la clase 3.

## Qué mirar

| Qué | Cómo | Qué debe pasar |
| --- | --- | --- |
| Maniobras | Libro, Tu clase, Acuerdos, «Maniobras» | Se abre el tablero con el terreno donde estás |
| Ordenar | Intro toma y suelta; F cambia la postura; Q pasa a otra; E da la voz | Todos se mueven a la vez y se ve quién le pega a quién |
| Con ratón | Clic, arrastrar una pieza, clic derecho para la postura, el botón rojo | Lo mismo |
| Una banda de verdad | Cerca de una aldea, entre el amanecer y media tarde. La primera casi siempre llega el primer o segundo día | Suena un cuerno y avisa por dónde vienen |
| La gente en el terreno | Abre la mesa, da órdenes y ciérrala | Caminan a su casilla y se golpean. Nadie queda sobre un techo ni atascado |
| Ayudar a pie | Golpea a uno de rojo | Baja una fuerza, una sola vez por jornada |
| Al terminar | Gana y pierde | Los que cayeron salen como heridos en «Quiénes saldrían hoy» y vuelven a los días |
| Si nadie manda | Deja pasar el día | La aldea se las arregla sola y avisa |
| Guardar | Sal y entra a mitad de una batalla | Sigue en la misma jornada |

## Qué medir

En la misma aldea, quieto: sin batalla y con una batalla de 13 grupos o más, en Máxima y en Ligera. Anota los cuadros y lo más lento. **Interesa sobre todo Ligera:** la clase la va a usar también un equipo con Intel N150, gráfica integrada y 8 GB.

## La edición de una sola clase

Está explicada en `CodeCinis/docs/code-cinis-una-clase.md`. Se prueba en **otra copia del juego**, no en la del autor.

1. En esa copia, deja en `mods` solo los de `guia/una-clase/mods.txt` más el mod, y copia encima `guia/una-clase/juego`.
2. Abre «Code Cinis - Tu clase» y pasa las seis puertas **con el mando**. En la nube las hizo un jugador automático con teclado.
3. Crea un mundo nuevo: se empieza con la clase 3 y el Sello en la barra. Busca en el libro, en el creativo y en las recetas algo que no debería estar. Dime si aparece.
4. Mide cuadros y memoria con 3072 MB.
5. Quita `config/codecinis-edicion.txt`: todo vuelve a estar.

**El paquete se arma después de publicar:** `bash tools/publicar/paquete-una.sh CARPETA-DE-MODS SALIDA.zip`. Pruébalo en una carpeta vacía con `INSTALAR.cmd`: en la nube no hay Windows y ese instalador no se ha corrido. **El zip lleva mods de otros autores: no se sube a ninguna parte.** Se lo dejas al autor en su carpeta.

El enlace de la tableta pasa a 0.3.4: no busca en la red si está ese archivo.

Si aparece un error claro, arréglalo. Lo de diseño, anótalo.
