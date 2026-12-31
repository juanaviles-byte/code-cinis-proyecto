# La 17 por dentro, para Code: primera prueba en el Lenovo

31-12-2026. De la dirección. Rama **`la-17`**. Sale de la 16 publicada y ya trae tus pruebas del servidor (`2488460`).

**Ya está completa y lleva el número 17.0.** Reemplaza a la 16.9. **No se publica ni se firma hasta que el autor diga «publica».**

## Qué trae
- **Clases en juego** (`core/Activas`, lista en `dos_libros/activas.txt`): 3, 11, 14, 16, 18, 19, 22, 41 y 42. Las demás quedan en suspensión: el libro no las ofrece, no aparecen portadores y sus instrumentos no salen en JEI. Quien ya lleve una la conserva.
- **Seis minerales y diez objetos** (`objetos/Minas`). Los datos, dibujos y recetas salen de `tools/objetos/hornea.py`: no se editan a mano.
- **Vida, comida y puntero por clase** (`client/interfaz/Vida` y `Puntero`). Los dibujos salen de `tools/vida`.
- **Un gesto para atrapar en cada clase** (`client/mas/Atrapa`). El servidor decide igual que antes.
- **Ajedrez en la 3:** barra e inventario (`tools/vida/ajedrez.py`).
- **Chispa** es una semilla de brasa. **Los impactos marcan el suelo** (`terreno/Impacto`) y solo se cierran si el lugar está unido a la red del Abuelo.
- **La conversación** es un globo chico sobre la cabeza (`client/claro/Globo`).
- **Luz:** el grimorio no enciende la noche; agua, cielo y nubes responden a la hora; lo hondo es más oscuro. `shaders/luz` usa ahora 67 números.
- **Clima:** la lluvia llega y se va de a poco (`clima/Clima`).

### Agregado después, el mismo día
- **El mundo por causas:** `core/mundo/Causas`, `mundo/Mundo`, `grimorios/Asuntos`, `client/grimorios/VistaAsunto`. Se guarda en `codecinis_mundo`.
- **El Tarotista, clase 45:** `viva/clases/Tarotista`, `core/tarot/Cielo`, `client/tarot/VistaTarot`. Los datos, dibujos y textos salen de `tools/clases/tarotista.py` y `interfaz45.py`: no se editan a mano. En `viva/Lista` su número no es su lugar en la lista: se busca siempre con `Lista.de`.
- **Las jugadas de la 3:** `core/canciller/Ajedrez`, dentro de `ArquitectoDelSello`, y `client/canciller/VistaAjedrez`.
- **Vidrios unidos:** `client/bloques/VidrioUnido`. Envuelve los modelos de vidrios y paneles, y funciona con Embeddium.

## Lo comprobado en la nube
Compila. Sin juego pasan 274 de 289; las 15 que fallan son las conocidas. **`runGameTestServer` se corrió dos veces: 536 de 537.** Cada vez falló una distinta, `jueznopierdenada` y `copiacomeyseretira`, así que parecen pruebas que a veces fallan. En tu 16.9 pasaron las 533, así que dime si con la 17.0 vuelve a fallar alguna.

Se vio en el juego, con tarjeta simulada: un asunto con sus dos lados y su duelo, la 45 completa (cartas, figuras de cuatro y cinco, tirada, cielo, inventario, portador y duelo), las piezas, jaque, mate y tablero grande de la 3, y las paredes de vidrio.

**No se probó:** el mando, dos jugadores, el enroque, los siete días después de una crisis jugados de corrido, ni el costo en la RTX 4060.

## Qué hacer
1. Trae `la-17`. `bash armar.sh`, `bash tools/pruebas.sh` y `./gradlew runGameTestServer`.
2. Aparta el JAR de la 16 sin borrarlo e instala la 17.0.
3. **Solo en un mundo nuevo o en una copia.** Un mundo abierto con la 17.0 guarda bloques nuevos, y al volver a la 16.0 se pierden.
4. Registro sin errores de `codecinis` ni de la luz en NVIDIA.
5. **Con el mando,** revisa:
   - Chispa, de frente y en tercera persona, y el hoyo que deja.
   - Atrapar con carta: un enemigo débil y un animal, con la 42, la 3 y la 19.
   - El puntero: quieto, sobre un enemigo, sobre un cofre y sobre algo que se puede atrapar.
   - Cambiar de clase en un mundo de prueba: los corazones cambian de a poco.
   - Agacharse y L2 con un aldeano: el globo no le tapa la cara.
   - La mesa de viaje: abre, fabrica y devuelve lo que quede al cerrar. **Nadie la ha probado.**
   - Encontrar y picar las seis vetas en terreno sin explorar.
   - **La 45:** lanzar cartas, mantener para unir con 3, 4 y 5, L2 a un enemigo, a un amigo y al aire, y las dos crucetas. Que las tres cartas de la pantalla no tapen nada.
   - **La 3:** unir puntos en recta, en diagonal, en L y largo. Cerrar un edicto chico sobre un enemigo: tiene que decir jaque o mate. Enroque con un animal.
   - **Un asunto:** jugar varios días hasta que venga alguien. L2, «Lo que vino a pedir». Probar las cuatro salidas. Nadie lo ha jugado de corrido.
   - Una pared grande de vidrio, de vidrio de color y de paneles, y quitar un bloque del medio.
   - De noche con el libro afuera, el mar desde arriba y buceando, y una lluvia entera.
6. **Mide** en Máxima, quieto y caminando: aldea de día, hongal de noche, costa honda y una captura de cerca. Compáralo con tu tabla de la 15.
7. Corrige lo que sea claramente un error y súbelo a `la-17`. Si es de diseño, anótalo y no lo cambies.
8. Deja en `HECHO.md` un apartado «La 17»: medidas, lo que falló y lo que no probaste.
9. **Al terminar, vuelve a poner la 16.0.** El segundo jugador tiene esa, y los dos necesitan la misma.

**Antes de empezar a corregir, trae lo último de la rama.**

## Lo que no se toca
Los mundos del autor, su configuración, AV, las llaves y el historial. El Git del proyecto sigue privado. Lo reservado no se cuenta en el informe.

## Después de la primera revisión en el Lenovo (31-12-2026, tarde)

Corregido lo que quedó anotado en `HECHO.md`. Sigue siendo la 17.0.

| Qué | Cómo quedó | Cómo mirarlo |
| --- | --- | --- |
| Un pedido se cerraba antes de que alguien llegara a contarlo | Espera hasta cinco días más si nadie ha podido llegar, y avisa «Alguien te anda buscando» | En terreno abierto, `time add 1d` cada 20 segundos o más |
| Si quien venía ya andaba cerca, no se acercaba | Se acerca él mismo | Difícil de provocar: basta con que no falte nadie |
| Paneles sin marco en las puntas | La punta que termina en el aire lleva marco | Una pared suelta de paneles |
| La rueda recordaba el lugar, no la opción | Recuerda la opción. El Intro del teclado numérico también elige | Rueda de un portador, con y sin pedido |
| La pista salía dos veces | Si ya está abajo a la derecha, no sale a la izquierda | Mirar un animal con la 42 y el metal con la 19 |
| Con una carta en la mano, la pista mentía | Dice lo que hará la carta, o por qué no se puede | Vaca, aldeano y un enemigo fuerte |
| El mismo animal se atrapaba varias veces | Un retrato de cada animal por jugador; la carta no se gasta | Dos veces la misma vaca |
| La clase puesta salía «Página cerrada» en el atril | Dice «Tu clase» | Atril del mundo de prueba |
| Manchas verdes bajo tierra | Era la luz del liquen encima de la visión nocturna: con ella puesta, las luces bajan a un quinto | Cueva con liquen, con y sin el efecto |

**Sin tocar:** los brotes sobre un piso de piedra nuevo y el horizonte curvo desde muy alto.
