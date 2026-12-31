# La 17 por dentro, para Code: primera prueba en el Lenovo

31-12-2026. De la dirección. Rama **`la-17`**. Sale de la 16 publicada y ya trae tus pruebas del servidor (`2488460`).

**Es una prueba, no una entrega: no se publica ni se firma.** Por eso lleva el número **16.9**. La 17.0 sale cuando estén las partes que faltan.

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

## Lo comprobado en la nube
Compila. Pasan 260 de 275; las 15 que fallan son las conocidas. Se vio en el juego, con tarjeta simulada: capturas de nueve clases, corazones, puntero, vetas en terreno nuevo, agua y clima.

**No se corrió `runGameTestServer`.** Puede que fallen pruebas que esperen clases hoy en suspensión. Eso se corrige en la prueba, no en `activas.txt`.

## Qué hacer
1. Trae `la-17`. `bash armar.sh`, `bash tools/pruebas.sh` y `./gradlew runGameTestServer`.
2. Aparta el JAR de la 16 sin borrarlo e instala la 16.9.
3. **Solo en un mundo nuevo o en una copia.** Un mundo abierto con la 16.9 guarda bloques nuevos, y al volver a la 16.0 se pierden.
4. Registro sin errores de `codecinis` ni de la luz en NVIDIA.
5. **Con el mando,** revisa:
   - Chispa, de frente y en tercera persona, y el hoyo que deja.
   - Atrapar con carta: un enemigo débil y un animal, con la 42, la 3 y la 19.
   - El puntero: quieto, sobre un enemigo, sobre un cofre y sobre algo que se puede atrapar.
   - Cambiar de clase en un mundo de prueba: los corazones cambian de a poco.
   - Agacharse y L2 con un aldeano: el globo no le tapa la cara.
   - La mesa de viaje: abre, fabrica y devuelve lo que quede al cerrar. **Nadie la ha probado.**
   - Encontrar y picar las seis vetas en terreno sin explorar.
   - De noche con el libro afuera, el mar desde arriba y buceando, y una lluvia entera.
6. **Mide** en Máxima, quieto y caminando: aldea de día, hongal de noche, costa honda y una captura de cerca. Compáralo con tu tabla de la 15.
7. Corrige lo que sea claramente un error y súbelo a `la-17`. Si es de diseño, anótalo y no lo cambies.
8. Deja en `HECHO.md` un apartado «La 16.9»: medidas, lo que falló y lo que no probaste.
9. **Al terminar, vuelve a poner la 16.0.** El segundo jugador tiene esa, y los dos necesitan la misma.

## Lo que viene, y no se construye allá
La dirección lo sube a esta misma rama: la clase 45, el mundo por causas, las jugadas de la 3 y los espejos y vidrios unidos. Están en `docs/code-cinis-tarotista.md` y `docs/code-cinis-mundo-por-causas.md`. **Antes de empezar a corregir, trae lo último de la rama.**

## Lo que no se toca
Los mundos del autor, su configuración, AV, las llaves y el historial. El Git del proyecto sigue privado. Lo reservado no se cuenta en el informe.
