# Para Code: la 17.3, la luz para la tarjeta

Rama `luz-4060`. **Trae adentro la 17.1 y la 17.2:** se prueban las tres de una vez, desde esta rama. Sus encargos siguen valiendo: `PARA-CODE-17.1.md` y `PARA-CODE-17.2.md`. **No se publica hasta que el autor diga «publica».**

## El paso extra, primero

Pedido del autor el 01-01-2027: **implementarla, una prueba básica y optimizarla para la NVIDIA.** La tabla larga de más abajo queda para después.

1. **Implementar.** Esta rama ya trae tus arreglos de `code-arreglos-17.1`. Si tienes cambios sin subir, guárdalos en tu rama y júntalos con esta. No pises nada.
2. **Prueba básica,** en la copia y en Máxima: compila, entra a un mundo, el registro no dice «la luz del mundo no anda en este equipo», un farol hace sombra de noche, y al cambiar a Alta y volver sigue bien. Una foto de noche y una de día.
3. **Ver qué tarjeta dibuja.** `/codecinis_luz mide` dice el nombre. Tiene que ser la RTX 4060. Si sale la del procesador, para y avísale al autor: eso se cambia en Windows y lo hace él.
4. **Medir antes de tocar:** aldea de noche, cueva con lava y Nether, quieto y caminando. Anota cada paso (`onda`, `farol`, `mundo`), los cuadros y lo más lento.
5. **Optimizar lo que más pese,** de a un cambio, midiendo después de cada uno. Ideas, sin orden fijo: saltarse pronto lo lejano y lo que no recibe luz; bajar las vueltas de `camina` donde no hacen falta; calcular a media resolución el sol por las ventanas; repartir `onda` entre cuadros; subir solo los cubos que cambiaron, sin frenar a la tarjeta.

**Meta:** no bajar de 144 cuadros en la aldea, también caminando, y que la luz entera no pase de 3 ms.

**Límites:** tiene que verse igual, con fotos de antes y después en el mismo punto. Sigue en OpenGL 3.2 o con una salida segura para otros equipos: hay otros jugadores sin NVIDIA. No instales ni cambies controladores, ni ajustes de Windows o del panel de NVIDIA. Si para llegar a la meta hay que perder algo que se ve, anótalo y pregunta.

## Qué es

Solo en **Máxima**. La tarjeta recibe un cubo de 64 x 64 x 64 bloques alrededor del jugador, con el color, el brillo y la materia de cada uno (`luces/Materia.java`). Con eso:

- **La luz rebota** y se tiñe con lo que toca (`onda.fsh`).
- **Los ocho faroles que más pesan hacen sombra,** también con la gente y los animales (`farol.fsh`).
- **El sol entra por las ventanas.** Si pasa por un vitral, pinta el piso.
- **El relieve sale del dibujo que esté puesto,** sin texturas nuevas. Metal, pulido, vidrio, madera y piedra brillan distinto (`mundo.fsh`).
- **El grimorio alumbra con el color de su clase,** con la misma fuerza y el mismo alcance de antes.

Usa OpenGL 3.2, igual que antes: nada propio de NVIDIA. Si un sombreador no compila, la luz se apaga sola y el juego sigue.

## Qué mirar, en Máxima

| Qué | Cómo | Qué debe pasar |
| --- | --- | --- |
| Compila en NVIDIA | Entra a un mundo y mira el registro | Sin «la luz del mundo no anda en este equipo». **Si sale, copia el error entero.** En la nube solo se probó sin tarjeta |
| Pieza cerrada de noche | Un farol y paredes de lana de colores | Sombra detrás de cada bloque, y la pared tiñe lo de al lado |
| Sombras que se mueven | Camina entre un farol y un muro | Tu sombra y la de los animales se mueven. Con la calma puesta, la llama no respira |
| Poner y sacar | Antorcha, antorcha de alma, farol | Se nota en menos de un segundo. Al sacarla, se apaga en un par |
| Vitral | De mañana, ventana al este con vidrios de colores | El piso se pinta por franjas |
| Lava en una cueva | Cerca y a 20 bloques | Tiñe de naranjo y se pierde de a poco, sin corte |
| Metal | Hierro, oro y cobre, con farol y con sol | Refleja lo de alrededor con su propio color |
| Lluvia | Un minuto de lluvia y otro sin | Se moja en lo hundido y se seca |
| Aldea de día | Muros bajo un alero, con faroles | El farol casi no se nota. **Si un muro se ve quemado, foto** |
| Aldea de noche | Afuera y adentro | Alumbra donde hay farol. Lo demás sigue oscuro. El autor no quiere que se encienda todo |
| Caminar rápido y volar | 200 bloques seguidos | La luz no salta ni parpadea al avanzar |
| Alta, Normal y Ligera | Cambia en Ajustes | Igual que en la 17.2 |
| El libro abierto | Con la clase 42 y con la 3, en lo oscuro | Color distinto, mismo alcance corto. **No se vio en la nube** |

## Qué medir

`/codecinis_luz mide` ahora separa `onda` y `farol`. Hazlo en la aldea de noche, en una cueva con lava y en el Nether, **quieto y caminando**, y compáralo con la 17.0 en el mismo punto.

En la nube, sin tarjeta, la luz entera pesa cerca del doble que antes. En el Lenovo costaba entre 0,45 y 0,81 ms por cuadro, así que se esperan entre 1 y 2 ms. **Es una estimación.** La meta es no bajar de 144 cuadros en la aldea. Lo que se puede bajar y lo que no está en «El paso extra».

Si aparece un error claro, arréglalo. Lo de diseño, anótalo.
