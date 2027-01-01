# Para Code: la 17.5, casas donde caben dos, gente que habla y neblina que deja ver

Rama `casas`. Sale de `main` con la 17.4 publicada. Ya se probó en la nube: no repitas esas pruebas.

## Qué hacer

1. Baja la rama y compila con `armar.sh`.
2. Abre el juego una vez, **en la copia y sobre un duplicado del mundo**. Ve a una aldea ya visitada, aléjate unos 80 bloques, espera un minuto y vuelve: las casas tienen puertas dobles y sus muebles.
3. En una mesa de trabajo, tres trigos en fila dan pan.
4. En Máxima, al amanecer o al atardecer, párate junto a un río entre cerros y mira hacia el sol: se tiene que ver el cerro, y el agua sin manchas azules de borde recto. Corre `/codecinis_luz mide` **una vez** ahí. Si baja de 144 cuadros, dilo.
5. Junta `casas` en `main` del Git privado y súbelo. No borres ramas.

Gasta lo mínimo: sin suite, sin revisar el código y sin agentes. No publiques ni firmes.

## Qué es, por si algo sale raro

- **Plantillas:** `tools/aldeas/ensancha.py` ensanchó 285 casas y anotó cada cambio en `data/codecinis/aldeas/ensanches.json`. Correrlo de nuevo no cambia nada.
- **Mundos ya empezados:** `aldeas/hogar/Ensancha.java` hace lo mismo con las casas que ya estaban, de a una, cuando nadie mira ni duerme ahí. Si un bloque no es el que nació, ese arreglo se salta. La casa queda marcada (`h` en `codecinis_hogares.dat`) y no se vuelve a mirar.
- **Muebles:** el amoblador deja un pasillo de dos desde la puerta hasta cada cuarto.
- **Voces:** `core/memoria/Voz.java` elige las frases; los textos están en `codecinis.voz.*`. La Crónica sigue narrando.
- **Neblina:** se apoyaba en la altura media del terreno, y en un cañón el río quedaba sumergido en ella. Ahora se apoya en lo más bajo (`Relieve.valle`). El sol solo la enciende donde llega (`soleado`, en `mundo.fsh`), y no tapa lo de cerca.
- **Agua:** lo que refleja lleva la misma neblina que se ve de frente (`aireC`, `aireK`), y un cerro que no sale en la pantalla también cuenta (`tapado`). Arregla las manchas que anotaste en la 17.3.
- **Cordel de fibra:** ahora va en columna. En fila tapaba el pan y el papel.

Al publicar, `datos` sube a 6: las casas guardan una marca nueva y el mundo cambia.
