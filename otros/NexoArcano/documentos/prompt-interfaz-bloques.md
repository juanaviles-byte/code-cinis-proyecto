# Encargo: Nexo Arcano, interfaz alternativa «Bloques»

Háblame en español simple. No soy programador.

Nexo Arcano es una app Android que acompaña a mi Minecraft 1.20.1 en la tablet mientras juego desde el sillón. Hoy es un libro mágico en 3D hecho con cuadritos. Quiero una **segunda interfaz para la misma app, idéntica en estilo a Minecraft**: que al mirar la tablet parezca que el juego siguió ahí. El libro no se reemplaza; más adelante podré elegir entre los dos.

También quiero que **diseñes los artefactos que todavía no existen**, listos para conectarlos después sin rehacerlos.

## Regla principal: no modificas nada de lo que existe

Otro chat está trabajando ahora mismo en `C:\dev\NexoArcano`. Esa carpeta es **solo de lectura** para ti: no edites, no compiles, no cambies de rama y no hagas commits ahí.

1. Crea tu propia copia de trabajo, con su propia rama:
   `git -C C:/dev/NexoArcano worktree add C:/dev/NexoArcano-bloques -b interfaz-bloques etapa-0`
2. Trabaja solo en `C:\dev\NexoArcano-bloques` y pon todo lo tuyo en una carpeta nueva, `bloques/`.
3. No cambies ningún archivo que ya exista, ni siquiera en tu copia. Si necesitas algo distinto, haz tu versión dentro de `bloques/`. Al terminar, `git diff --stat etapa-0...interfaz-bloques` debe mostrar solo archivos nuevos en `bloques/`.
4. Si te falta algo del código actual, anótalo en `bloques/INTEGRAR.md`. No lo arregles tú.

## Lee primero

- `ESTADO.md`: decisiones y límites.
- `referencias/nexo-arcano-dinamicas.md`: qué hace cada clase. Es la fuente de los artefactos.
- `referencias/nexo-arcano-correcciones.md`: manda sobre las imágenes.
- `documentos/datos-que-necesito-de-code-cinis.md`: datos y pedidos entre la app y el juego.
- `entregas/capturas-0.4` y `entregas/videos-0.4`: cómo se ve hoy.

No abras las láminas 8, 9 y 10 ni uses la sección «Clases ocultas»: esas clases no se muestran ni se nombran, tampoco en ejemplos, archivos ni nombres internos.

## Aprovecha lo construido

- `motor/src/nexo/motor/`: motor propio en Java y OpenGL ES 3. `Malla.java` arma cajas y formas, `MotorPropio.java` dibuja, `Texturas.java` pinta materiales por código, `Fuente.java` escribe con letra pixelada y `Dinamica.java` es la base de los gestos.
- `motor/recursos/aspectos/*.txt`: cada clase es un archivo de datos. Sigue esa idea: agregar una clase es agregar un archivo.
- `comun/src/nexo/red/`: mensajes entre la app y el PC. Usa los mismos pedidos: `verter`, `juicio`, `eslabones`, `juramento`, `marca`, sembrar, trazo y proyectar.
- `vista/` y `herramientas/vista.sh`: dibujan la app en el PC, sin tablet.
- Java nativo, sin Gradle y sin bibliotecas nuevas.

## Cómo debe verse

**Igual a Minecraft 1.20.1, no «inspirada en».**

- Todo calza en una sola cuadrícula de píxeles, ampliada siempre por un número entero. Nada borroso, curvo ni con degradados suaves.
- Usa el lenguaje del juego: casillas hundidas de inventario, paneles grises con borde claro arriba y oscuro abajo, botones de piedra, barra rápida, etiqueta oscura con borde morado, barras de corazones y experiencia, árbol de progresos con marcos, libro y atril, mesa de trabajo, avisos en la esquina.
- Los objetos y bloques se ven como en el inventario: bloques en 3D inclinados y objetos planos de 16×16 con relieve al tomarlos.
- El fondo es un lugar construido con bloques, vivo y tranquilo: antorchas que parpadean, partículas cuadradas, agua o lava que se mueve. Cambia con la clase.
- **Pinta tus propias texturas de 16×16 por código.** No copies al proyecto imágenes, letras ni sonidos de Minecraft ni de otros mods.
- **La identidad de cada clase se nota de inmediato:** bloques, luz, marco de la pantalla y todos los objetos cambian con ella. No basta con cambiar el color.

## Pantallas

Las mismas funciones de hoy, pensadas de nuevo como Minecraft:

- **Inicio:** el rincón de la clase, con la brasa como un bloque vivo.
- **Accesos fijos:** Guía, Misión, Dibujar, Accesos, PC y Apoyar.
- **Secciones:** Hoy, Páginas, Árbol, Misiones, Crónica y Ajustes.
- **Las ocho dinámicas que ya existen:** Mi trazo, Proyectar, Jardín de ceniza, Mezcla, La línea, Lo primero, Juramento y Mi marca. Hazlas con bloques e inventario: por ejemplo, la mezcla en un caldero y el altar bloque por bloque.

Funciona en horizontal y en vertical, y los controles no cambian de lugar entre clases.

## Artefactos por diseñar

Constrúyelos como objetos de bloques en 3D, animados, con datos de ejemplo:

1. **El artefacto de cada una de las 21 clases visibles que faltan**, según su gesto en el documento de dinámicas. Ejemplos: la vela del Heraldo de los Dioses, el escudo con vetas de oro del Baluarte del Temple, el cinturón de frascos del Alquimista Errante, la forja del Maestro del Crisol y el reloj de arena del Segador del Pacto.
2. **Los siete gestos comunes** como piezas que se reutilizan: verter, trazar, cubrir, pactar, encender, cuidar y marcar el pulso.
3. **Los de la app:** teclado, panel del PC, pantalla de pelea (solo brasa y conjuros) y ritual en curso. Aquí solo su aspecto y movimiento. No los conectes ni controles el PC.

Cada artefacto lleva **una ficha de datos** con: identificador, clase, piezas y colores, cómo se toca, sus estados (quieto, tomado, listo, aceptado, «faltan materiales», «aquí no se puede» y mala senda), qué pediría al juego y cuánto pesa dibujarlo. Los pedidos que aún no existen van marcados como **propuesta**.

## Reglas de uso

- Todo gesto se puede deshacer antes de confirmar, y repetirlo no da premios. El juego decide si vale.
- Un «no» se muestra con un gesto del objeto, distinto para cada razón.
- Todo se lee: contraste de 7 a 1, y ningún adorno toca un texto.
- Toda zona para tocar mide 1 cm o más.
- La tablet es una Lenovo TB350FU: 11,5 pulgadas, 2000×1200, Helio G99. La meta es 60 cuadros parejos, con un solo artefacto animado a la vez.

## Límites

- No toques `C:\dev\CodeCinis`, AV, CodeCinisPrueba, mis mundos ni mis otros mods.
- No construyas el mod de Minecraft ni agregues sonidos.
- Compila solo con más de 900 MB de memoria libre y haz una tarea pesada a la vez: hay otro chat usando este PC.
- No uses mi firma ni leas `C:\Users\PC\.nexoarcano`. Si armas una app de prueba, llámala `app.nexoarcano.bloques` y fírmala con una clave de prueba tuya, para que no pise la actual.
- No instales nada en la tablet, no subas nada a internet y pregúntame antes de descargar. Los commits son locales y solo en tu rama.
- Blood Magic no forma parte del juego: no lo uses en ningún ejemplo.

## Orden de trabajo

1. **Una muestra completa y detente:** la pantalla de inicio de dos clases muy distintas (Gran Alquimista y Caballero de la Deuda), en horizontal y vertical, con una dinámica existente y un artefacto nuevo. Compárala con el juego real, corrige lo que se vea ajeno y muéstramela. Espera mi aprobación.
2. Con mi aprobación: las demás pantallas y las ocho dinámicas.
3. Los artefactos nuevos, por grupos de cinco o seis, con una imagen de cada grupo.
4. `bloques/INTEGRAR.md`: cómo elegir entre el libro y Bloques, qué archivos se agregan, qué se conecta con qué y qué habría que cambiar en el código actual, línea por línea.

La fluidez, el calor y los dos dedos no se miden en el PC: anótalos como pendientes.

## Entrega

Todo en `C:\dev\NexoArcano-bloques\bloques\entregas`: capturas en las dos posiciones, un video corto por dinámica o artefacto, y un `LEEME` corto que diga qué quedó listo, qué no y qué falta probar en la tablet. Mantén `bloques/ESTADO.md` al día por si el chat se corta. Máximo dos preguntas.
