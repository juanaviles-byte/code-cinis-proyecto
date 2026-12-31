# La 16, para Code

Está en la rama `tutoriales`. **Ya trae unida tu 15.1** (`9589f03`): si `main` sigue ahí, no hay nada que resolver. Compila en un clon limpio y se probó en la nube con los 34 mods, con el JAR que sale de `armar.sh`.

## Qué trae
- **Dos mundos para aprender.** Paquetes `aprende` y `client/aprende`, textos `codecinis.aprende.*`, plantillas en `assets/codecinis/mundos`. El cliente los copia a `saves` la primera vez que se abre el menú y deja la marca en `config/codecinis-mundos.properties`. No pisa ni repone nada. El terreno lo levanta el servidor la primera vez que alguien entra.
- **Un aspecto por jugador.** Paquetes `aspecto` y `client/aspecto`, texturas en `textures/entity/aspecto`. Lo elige `~/.nexoarcano/edicion-del-autor`, igual que la clase.
- **La Deuda se paga** (`magic/Pago`): con actos, sin tope, y con Brasa junto al fuego, hasta 20 al día.
- **Duelo de cartas:** reglas nuevas en `Contienda` (la vida manda, varias criaturas por turno, unir se confirma). La copia de la tableta queda para después.
- **Duelo de grimorios entre dos personas:** encendido (`Encuentros.PERSONAS`). La pareja de dos personas contra portadores sigue apagada.
- **Los honguitos reciben comida** y el caldero se revuelve con el instrumento de la clase.

## Qué hacer
1. Trae `tutoriales` y trabaja ahí. Si tienes algo nuevo después de la 15.1, únelo; si choca, conserva los dos cambios o pregunta.
2. `bash armar.sh` y `bash tools/pruebas.sh`. En la nube pasan 246 de 261, con las 15 conocidas.
3. Con respaldo del JAR anterior, instala y revisa:
   - el menú dice «Code Cinis 16.0»;
   - en «Un jugador» aparecen «Aprende: tu clase» y «Aprende: mecánicas», y los otros mundos siguen iguales;
   - en «Tu clase» sale la clase del autor y su aspecto, y las tres primeras lecciones se pueden terminar;
   - en «Mecánicas» se entra a cuatro puertas cualquiera;
   - al salir y volver a entrar, lo hecho sigue hecho;
   - con el mando conectado, los textos muestran los botones del mando;
   - los cuadros por segundo en los dos mundos.
4. Lo que solo se puede ver con dos personas (los dos duelos y los dos aspectos) lo prueba el autor con el segundo jugador. **Los dos tienen que tener la misma versión.**
5. Si todo está bien, une a `main` y espera el sí del autor para firmar y publicar: `tools/publicar/publica.sh`.

## Lo que no se toca
Los mundos del autor, su configuración, AV, las llaves y el historial. El Git del proyecto sigue privado. Lo reservado no se cuenta en el informe.
