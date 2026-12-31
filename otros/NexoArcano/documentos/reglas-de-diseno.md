# Reglas para todo lo que se diseñe desde ahora

Pedidas por el usuario el 25-12-2026. Valen para el libro, para la interfaz Bloques y para el juego.

## 1. La app se actualiza desde la app

- La versión nueva llega desde el PC por el mismo vínculo cifrado. Sin cable y sin internet.
- El PC avisa al conectarse. La persona decide cuándo descargar y Android siempre pregunta antes de instalar.
- Se comprueba el archivo completo y que la firma sea la nuestra. Dibujos, marca y vínculo se conservan.
- Hoy la entrega el simulador. El mod debe hacer lo mismo con la clase `nexo.red.Reparto`.
- Toda versión futura se publica con `herramientas/apk.sh`, que deja lista la oferta para la tablet.

## 2. Dos diseños a la par: base y cúbico

Cada clase, objeto, gesto o pantalla nueva nace con sus dos versiones: la **base** (el libro) y la **cúbica** (Bloques, igual a Minecraft). No se da por terminada si falta una.

**Es igual en las dos:** nombre interno, función, gesto, estados, lo que se pide al juego y las razones de un «no».
**Cambia:** la forma, la materia dibujada y el lugar en pantalla.

Lo que las dos vistas comparten existe una sola vez, en `comun/`: nombre, frase, brasa, ficha del artefacto y materia. Elegir la clase se hace con el mismo gesto y el mismo orden, y cambiar de vista no pierde la clase, la página ni los dibujos.

Orden: primero la ficha común, después los dos diseños y al final una imagen de ambos juntos para aprobar. Ficha:

| Dato | Contenido |
| --- | --- |
| Identificador y clase | nombres internos de Code Cinis |
| Gesto y estados | quieto, tomado, listo, aceptado, «faltan materiales», «aquí no se puede», mala senda |
| Pedido al juego | el que existe, o marcado como **propuesta** |
| Materia viva | qué materiales suelta, cuáles reaccionan y qué deja |
| Diseño base | piezas, colores y luz en el libro |
| Diseño cúbico | bloques, casillas y luz en Bloques |
| En el juego | cómo se ve al ocurrir en el mundo |

## 3. Materia viva en todo

Líquidos, polvos, gases y fuego se mueven solos, como «arena que cae»: caen, se apilan, se reparten, suben, arden y reaccionan al tocarse. No siguen un camino dibujado de antemano. Debe estar en los ataques, las partículas y **toda interacción**.

### Un solo sistema
La simulación (`nexo.materia`, en `comun/`) no conoce la pantalla ni el juego. La usan el libro y Bloques, y la usará el juego. No se escriben otras. Los materiales y sus reacciones van en un archivo de datos por clase, en `comun/recursos/materia/`, el mismo para las dos vistas.

### El barrido
Es la firma visual de Nexo Arcano y ya se ve al cambiar de libro: un borde irregular de granos encendidos recorre la página, consume lo viejo y deja lo nuevo. Ese mismo borde se usa para todo lo que aparece, desaparece o se transforma: un ataque que recorre el suelo, un escudo que se deshace, un objeto que se fabrica o una pantalla que cambia. El color y los granos son los de la clase.

### Todo ataque tiene cinco momentos
1. **Carga:** la materia de la clase se junta en la mano o el arma. Avisa el ataque antes de que ocurra.
2. **Salida:** se suelta con la fuerza del gesto.
3. **Viaje:** pierde materia por el camino; esa materia cae.
4. **Golpe:** choca, salpica y reacciona con lo que toca: el agua apaga, el fuego consume.
5. **Resto:** queda ceniza, charco, humo o esquirlas; se apila y se deshace.

### Dónde aparece

| Interacción | Qué hace la materia |
| --- | --- |
| Ataque, conjuro o proyectil | los cinco momentos |
| Bloquear o esquivar | la materia rival se parte contra el escudo o pasa de largo |
| Recibir daño o morir | se desprende materia y cae; al morir, el cuerpo se deshace |
| Romper, poner o usar un bloque | cae polvo de ese mismo bloque |
| Verter, mezclar y rituales | líquidos que llenan, flotan y se mezclan |
| Caminar, saltar y caer | se levanta el polvo que hay debajo |
| Tomar, soltar y fabricar | el objeto llega o se va como polvo |
| Hojear, cambiar de libro, botones | la materia sigue al dedo y se asienta |
| Un «no» del juego | la materia se devuelve; distinta para cada razón |

### Materia de los libros que ya existen

| Libro | Suelta | Reacción propia | Deja |
| --- | --- | --- | --- |
| Inicial | brasa y chispas | el papel arde | ceniza |
| Gran Alquimista | dos líquidos y vapor | al tocarse nace un tercero | charco que se evapora |
| Botánico de Ceniza | semillas, savia y ceniza | la ceniza hace brotar | brotes |
| Juez Crepuscular | polvo de luz y de sombra | al tocarse se anulan | una línea entre los dos |
| Caballero de la Deuda | hierro al rojo y escoria | al enfriarse se endurece | esquirlas |

Las demás clases definen la suya en su ficha.

### Límites
- **Es aspecto.** El daño, el alcance y el resultado los decide el juego. Dos personas pueden ver granos distintos y el golpe es el mismo.
- No rompe, quema ni moja bloques del mundo. Los restos desaparecen solos.
- No tapa al enemigo, la mira, un aviso ni un texto. Sin destellos repetidos.
- Se simula solo lo que está cerca, a la vista y cambiando. En la tablet, un recuadro activo a la vez.
- En el juego hay un tope total de materia. Al llegar al tope, o si bajan los cuadros, primero se simplifica lo lejano. Los topes se fijan midiendo, no antes.

### Qué falta
- **Tablet:** medir la fluidez con la materia encendida.
- **Libro:** hoy sus chispas y su ceniza siguen caminos calculados. Pasan a materia viva cuando el sistema sea común, dinámica por dinámica.
- **Juego:** es trabajo del mod, que sigue sin empezar. Primero un solo ataque de prueba, midiendo cuadros, y después el resto.
