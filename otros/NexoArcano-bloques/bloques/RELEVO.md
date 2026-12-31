# Relevo de Bloques

26-12-2026. Este chat termina aquí. Todo está en git, en la rama `interfaz-bloques`. Nada está conectado ni instalado.

## Dónde está cada cosa
Todo cuelga de `bloques/`. Lo único fuera son dos líneas de `referencias/code-cinis-libro-visual.md`.

| Carpeta | Qué hay |
| --- | --- |
| `src/nexo/bloques/` | la interfaz: `Interfaz` (reglas y toques), `Clase` (lee cada clase), `Rincon` (el lugar), `MotorBloques` (dibuja), `Cielo`, `Ambiente` (partículas), `Estante`, y un archivo por artefacto |
| `src/nexo/materia/` | la materia viva. No se cambió hoy. El libro ya la tiene en `comun/` |
| `recursos/clases/` | un archivo por clase: colores, lugar, íconos, frase y detalles vivos |
| `recursos/artefactos/`, `recursos/materia/` | la ficha común de cada artefacto y su materia |
| `recursos/estante.txt` | el lomo de cada libro |
| `base/` | las versiones para el libro. Sirven de modelo; el libro ya tomó las suyas |
| `app/` | `Cubos` y `HiloBloques` van en la app unida; `Prueba` es solo la app de prueba |
| `conexion.patch`, `INTEGRAR.md` | cómo se une y qué falta pedirle al juego |

## Cómo se dibuja y se prueba
Desde `C:\dev\NexoArcano-bloques`, siempre con `herramientas/turno.sh` delante para no hacer dos tareas pesadas a la vez.
- **Dibujar:** `herramientas/vista.sh carpeta clase=gran_alquimista abre=mezcla espera=2 foto=nombre`. Se mandan toques, hora, clima y tamaño; las órdenes están en `VistaBloques.java`.
- **Lectura y botones:** `herramientas/revisar.sh parte`. Sin parte, revisa todo.
- **Toques y materia:** `probar-toques.sh` y `probar-materia.sh`.
- **Gasto:** en `vista.sh`, `ahorra=0 mide=4 ahorra=1 mide=4` compara dibujar todo con dibujar solo lo que cambia.
- **Unión:** `probar-conexion.sh etapa-0` la ensaya en una copia. Si el parche no entra, se corrige en `salida/ensayo` y `rehacer-parche.sh` lo escribe de nuevo.
- **App de prueba:** `apk.sh 0.3 3`.

## Qué quedó a medias
- Nada se midió en la tablet. La prueba de los 26 libros está lista en Ajustes.
- La hora, el clima y el aviso «el libro te aceptó» esperan que el juego los mande. Las entradas ya existen: `Interfaz.cielo` e `Interfaz.acepta`.
- Los pedidos de los artefactos siguen siendo propuestas.
- Hoy, Misiones, Crónica, Árbol y Accesos muestran ejemplos.

## Qué se rompe con facilidad
- **Redibujar solo lo que cambia:** si algo nuevo cambia la imagen, tiene que llamar a `cambio()` o entrar en `huellas()`. Si no, la pantalla se queda pegada. Prueba con `ahorra=0`: si ahí se ve bien, es eso.
- **Los nombres de modelos y texturas se comparten.** Dos con el mismo nombre dañan otro lugar sin avisar.
- **El orden al abrir:** `Principal` agrega Bloques justo encima del libro. Si cambia el orden de las capas, tapa los paneles.
- **Los archivos mezclan finales de línea** de Windows y de Linux. Un reemplazo automático puede no encontrar el texto.

## Lo que está dos veces, para la unión
Nombres, frases de portada, color de la brasa, fichas, orden de los libros y prueba de los 26 libros. **El orden del estante no es el mismo:** el del libro está en `motor/recursos/aspectos/lista.txt` y el mío en `recursos/estante.txt`.

## Qué haría después
1. Medir en la tablet antes de sumar nada.
2. Dejar una sola lista de clases, con su orden, nombre, frase y color de brasa, y que las dos vistas la lean.
3. Mandar la hora y el clima: es poco trabajo y se nota mucho.
4. Al pasar al libro, soltar también las texturas de Bloques. Hoy la vista dormida suelta la pantalla, pero no toda la memoria.
