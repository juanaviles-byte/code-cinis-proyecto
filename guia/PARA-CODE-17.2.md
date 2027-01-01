# Para Code: la 17.2, los libros del mundo y los suelos que se mezclan

Rama `libros`. Trae la 17.1 corregida (`755a62b`) adentro: **se prueban las dos de una vez** y la 17.1 no se publica aparte. Lo de la mesa está en `guia/PARA-CODE-17.1.md`. **No se publica hasta que el autor diga «publica».**

## Qué hacer

1. Compila con `armar.sh` y corre todas las pruebas. En la nube: 313 sin juego, con las 15 conocidas.
2. Del servidor, en la nube falló una distinta en cada pasada completa: `tirarMasAdelantaMas` y `campeonTresGuardiasYElTajo`. Solas pasan siempre. Dependen del ritmo de la máquina. Si te falla otra, repítela sola antes de darla por mala.
3. Prueba solo en la copia. Los libros aparecen también en mundos ya creados, en cofres que nadie ha abierto.

## Qué mirar

| Qué | Cómo | Qué debe pasar |
| --- | --- | --- |
| Encontrar libros | Abre cofres sin abrir de una aldea, un barco y una mina | Salen libros de ese lugar. No se repite uno hasta agotarlos |
| Leer | Úsalo en la mano, con teclado y **con el mando** | Se lee completo y se pasan las hojas. Los que tienen tomos siguen en orden |
| Lo leído | Libro, Mundo, «Libros leídos» | Queda anotado, con su clase y con cuáles se junta |
| Atril y estantería | Ponlo en un atril y en una estantería tallada | En el atril se lee. Agachado y con la mano vacía, se saca |
| El zorro | Un zorro cerca de umbrío. Míralo de lejos o agachado | Escarba justo encima. Si alguien camina cerca, huye. **En la nube pasó la prueba, pero nadie lo vio en pantalla** |
| La abeja | Una abeja cerca de ámbar de raíz | Pasa de largo y da vueltas ahí. Una vez al día. Lo mismo: sin ver en pantalla |
| Suelos | La orilla de arena con pasto, grava, nieve y piedra | El borde se ve deshecho, no en línea recta. En Ligera queda recto |
| Mucosa y miel | Junta varios bloques. Písalos, cáete encima, golpéalos | Se ven como una sola masa. Se hunden y tiemblan. Los bordes son claros y el centro es espeso |
| Agua | Con el sol de frente, en Alta y en Máxima. También de noche | Brillo fino, que aparece y se va de a poco. Ya no hay cuadros blancos. **La noche no se vio en la nube** |
| Apagarlo | Ajustes, los bloques | Suelos y jalea vuelven a lo de siempre, sin reiniciar |

## Qué medir

- En la misma aldea, 17.0 y 17.2, en Normal y en Máxima: cuadros, lo más lento, y cuánto tarda en completarse la vista al entrar. En la nube los bordes suman unas 4 décimas de milisegundo por trozo, solo al armarlo.
- Con una masa de 100 bloques de mucosa a la vista. En la nube, sin tarjeta, cuesta cerca de 1,3 ms por cuadro.
- Los 34 mods juntos, por si alguno cambia el dibujo de la mucosa, la miel o los suelos.

## Una foto del autor

En 260, 62, 97 de uno de sus mundos se veían paredes y techos de piedra en el aire, con cielo donde debía haber tierra. En la nube pasa algo parecido mientras el juego termina de dibujar los trozos, y se completa solo. **Falta saber si en su equipo se completa.** Cuando puedas, con permiso del autor y **sobre una copia de ese mundo**:

1. Anda a ese punto y espera un minuto. Saca una foto.
2. Aprieta F3+A y saca otra.
3. Si sigue igual, prueba sin Embeddium. Dime en cuál paso se arregló y guarda el registro.

No toques el mundo original.

## Lo que falta

El inglés de 46 libros es provisorio: lo revisa quien escribe las historias. No es un error.

Si aparece un error claro, arréglalo. Lo de diseño, anótalo.
