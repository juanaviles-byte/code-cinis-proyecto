# Cómo se crea un artefacto de Bloques

Para quien construye. Lee también `documentos/reglas-de-diseno.md`. Se trabaja en `C:\dev\NexoArcano`; `C:\dev\CodeCinis` y el respaldo `C:\dev\NexoArcano-bloques` no se tocan nunca.

## Reglas que no se rompen
- Español simple. Nada en inglés en pantalla. Nombres internos en minúsculas, sin tildes, con guion bajo.
- Igual a Minecraft 1.20.1 en la versión cúbica: píxeles enteros, texturas de 16×16 pintadas por código. No se copian imágenes de nadie.
- **Nunca abras las láminas 8, 9 y 10 ni la sección «Clases ocultas», y no escribas nombres de clases que no estén en este documento.** Sin historia nueva: las frases describen el objeto, no inventan hechos ni personajes.
- El juego decide. Todo gesto se puede deshacer antes de pedir y 1,4 segundos después de quedar listo. Repetir no premia; acertar no da ventaja.
- `nexo.materia` no se cambia. Si te falta algo, anótalo en tu informe.
- El código va en líneas largas y pocas, sin bibliotecas. Sigue el estilo de lo que ya hay.

## Qué se entrega por artefacto
| Archivo | Modelo a imitar |
| --- | --- |
| `bloques/recursos/clases/<clase>.txt` (lugar, texturas, íconos; ver «Lugar») | `gran_alquimista.txt`, `juez_crepuscular.txt` |
| `comun/recursos/fichas/<clase>.txt`: nombre, frase y brasa, para las dos vistas | `gran_alquimista.txt` |
| `comun/recursos/materia/<clase>.txt`, para las dos vistas (con `barrido_vivo` y `barrido_resto`) | `heraldo_de_los_dioses.txt` |
| `bloques/recursos/dibujos-N.txt`, N es el grupo: ícono `i_<gesto>` y los que use | `dibujos.txt` |
| `bloques/src/nexo/bloques/<Nombre>Bloques.java`, extiende `Artefacto` | `VelaBloques`, `CinturonBloques`, `EscudoBloques` |
| `motor/src/nexo/motor/<Nombre>Base.java`, extiende `ArtefactoBase` | `VelaBase`, `CinturonBase`, `ForjaBase` |
| `motor/recursos/aspectos/<clase>.txt`, y su renglón en `lista.txt` | `heraldo_de_los_dioses.txt` |
| `comun/recursos/artefactos/<clase>-<objeto>.txt`, la ficha común | `heraldo_de_los_dioses-vela.txt` |
| registro en `GrupoN.java` (Bloques) y en `Escena.java` (libro) | en `Interfaz.java` están los del grupo 1 |
| `bloques/herramientas/grupos/N.sh`: `usa`, `niega`, `mira`, `de`, `largo`, `TODOS`, `TITULOS` | `herramientas/grupos/1.sh`; `mira <objeto>` devuelve los comandos de revisión, como `VO` en `revisar.sh` |

No edites `Interfaz.java`, `Artefacto.java`, `ArtefactoBase.java`, `dibujos.txt`, `INTEGRAR.md`, `ESTADO.md` ni archivos de otros grupos. Si de verdad lo necesitas, dilo en el informe.

## Estados, iguales en las dos versiones
quieto, tomado, listo, aceptado y tres «no» que se distinguen **por lo que le pasa al objeto**, sin leer: `materiales`, `lugar` (aquí no se puede) y `mala` (mala senda). El motivo se escribe en el panel, en una línea corta. La versión base recibe `poner(estado)`; su dedo va en la misma clase del libro. En la base, llegar directo a «aceptado» sin pasar por «tomado» también debe verse bien.

## Lo ya aprendido
- La ventana cúbica mide 208×140. El dibujo de la materia está en z = 0: lo que deba quedar **detrás** de los granos lleva z negativa (vela −24, plato −36, escudo −18).
- Que el objeto se reconozca por su **forma**, grande y al centro, en una miniatura de 300 píxeles. Fondo más oscuro y callado que el objeto.
- Un cuadro quieto no debe calcular nada caro: precalcula imágenes; menos de 1 ms por cuadro en promedio (`di=nombre` lo mide).
- Líquidos dentro de un cuerpo que se mueve: paredes de **dos** granos, giros de 13° como máximo, y nunca cruces dos cuerpos en el mismo sitio. Lo derramado se saca.
- Los restos desaparecen solos. Al salir no queda ningún grano. Sin destellos repetidos. Nada tapa el texto.
- Contraste de texto 7 a 1. Zonas de dedo de 16 píxeles o más. Un botón por acción.
- La base va en la página izquierda, sobre una mesa, a menos de 10.000 triángulos.
- Archivos con final de línea LF: en Python abre con `newline=''` o `newline='\n'`.
- Ningún archivo de Windows acepta rutas `/tmp`; usa rutas relativas.

## Piezas grandes de un lugar
`pieza MODELO x y z [luz=] [a=tela] [b=tela]…` en el archivo de la clase coloca un modelo que pasa de un bloque: se corta solo en las casillas que ocupa y nunca pisa lo que ya está. Los modelos van al final de `recursos/modelos.txt`, en píxeles (16 por bloque). Cada lugar necesita **una pieza grande que lo identifique**, visible entre el cartel y la mano: x de 5 a 11, y de 2 a 5, contra el fondo. Ejemplos: `candelabro`, `escudo_muro`, `campana`, `loma`.

## Probar
Una sola tarea pesada a la vez entre todos: **antepón siempre `bash bloques/herramientas/turno.sh`**. Si dice que no hay memoria, espera y repite; no cierres programas ajenos.
```
PANTALLA=1200x720 bash bloques/herramientas/turno.sh bloques/herramientas/vista.sh bloques/salida/fotos/x clase=<clase> abre=<gesto> espera=1 foto=a arrastra=x0,y0,x1,y1,segundos zona=casilla:0 zona=boton:0 responde=materiales foto=b di=tiempo
bash bloques/herramientas/turno.sh herramientas/vistas.sh "2000x1200 capturas/tmp/y clase=<clase> pliego=4"
bash bloques/herramientas/turno.sh bloques/herramientas/revisar.sh grupoN:<objeto>
```
`responde=si|materiales|lugar|mala` fija lo que contestará el juego. Mira **tú mismo** las fotos (junta varias en una hoja para gastar menos). También en vertical: `PANTALLA=720x1200` y `600x1000`. Los avisos «FALTA … mide» de la base salen solo en tamaño reducido.

## Los quince
Pilares de `code-cinis-barra.md`; «Naturaleza» se llama `oficio`. Todos los pedidos son **propuesta**. Los bytes de coordenadas van de 0 a 255 en una cuadrícula de 16×16 (y·16+x), como `sembrar`.

### Grupo 2, clases puras
> **Corregido por el director el 26-12, manda sobre lo de abajo:** los cuatro del Señor de los Elementos son fuego, hielo, rayo y piedra. El Arquitecto elige primero una de sus tres leyes y después marca la zona. El Monarca es rojo vino y negro y sus sombras no tienen ojos. El estandarte del Campeón dice contra qué especie se ordena. Brasas: Alquimia naranja, Vigilia celeste blanco, Sombras violeta, Corrupción rojo vino, Virtud dorado, Oficio y Naturaleza verde, Temple rojo óxido; dos pilares mezclan los suyos.

1. **`monarca_del_abismo`** · `corrupcion` · objeto `corte`, «Corte de sombras» · gesto `corte` · pedido `formacion`: cinco bytes, uno por sombra, 0 adelante, 1 detrás, 2 descansa.
   Tablero de piedra negra con tres filas y cinco figuras de sombra con corona de cristal morado, distintas de silueta (alta, ancha, encorvada, con cuernos, pequeña). Se arrastra cada una a su fila; un botón «Dar la orden». La sombra es materia que escurre por el tablero como humo pesado. Aceptado: la fila de adelante avanza un paso y sus cristales se encienden. Materiales: una figura se vacía en polvo gris. Lugar: el tablero las devuelve a descansar. Mala: llamas negras trepan por ellas. Torres moradas escalonadas y cadenas a los lados. Colores 2a1a3a 4a2a68 8a4ac0, llama vino.
2. **`arquitecto_del_sello`** · `vigilia` · objeto `plano`, «Plano del sello» · gesto `sello` · pedido `sello`: un byte de ley (0 el fuego no hiere, 1 los golpes pesan menos, 2 quien ataca queda marcado) y hasta 48 casillas.
   Mesa de piedra clara con cuatro columnas en las esquinas y un plano en ella. Se dibuja la zona con el dedo; al cerrarla, se llena de luz que corre como agua por las líneas grabadas. Las leyes son tres cuños. Aceptado: el trazado se levanta como muralla baja de luz. Materiales: la tinta se seca y se agrieta. Lugar: la línea se borra desde las puntas. Mala: la tinta se corre. Colores a8a0a0 d8d0cc, luz celeste blanca.
3. **`senor_de_los_elementos`** · `alquimia` · objeto `rueda`, «Rueda de los cuatro» · gesto `par` · pedido `par`: dos bytes, el menor primero (0 fuego, 1 hielo, 2 rayo, 3 piedra).
   Cuatro bloques en cruz (roca con brasa, agua azul, piedra gris, cobre con ráfaga celeste) y un cubo de oro al centro, como la tapa de su libro. Se arrastran dos al centro, y ahí sus materias se tocan de verdad: fuego y agua hacen vapor, tierra y agua barro, viento y fuego una llamarada larga, etc. (seis pares). Aceptado: el par gira junto. Materiales: uno se apaga y queda gris. Lugar: se rechazan y vuelven. Mala: se ensucian hasta parecer iguales.
4. **`campeon_del_codice`** · `temple` · objeto `guardias`, «Tres guardias» · gesto `guardias` · pedido `guardias`: tres bytes, las guardias en orden (0 Alta, 1 Media, 2 Baja).
   Atril con una espada grande que muestra la pose y tres marcas de espada como las de su página. Se arrastran a los tres espacios; la espada las repite en ese orden y deja una estela de chispas de acero que cae. Aceptado: la hoja guarda las tres marcas. Materiales: el filo se mella y suelta óxido. Lugar: la espada choca y se baja. Mala: la hoja se mancha desde la guarda. Tela roja 6a1f2a, acero, cuero.
5. **`vigia_del_horizonte`** · `vigilia` · objeto `carta`, «Carta de estrellas» · gesto `estrellas` · pedido `senal`: un byte de nota (0 Camino, 1 Peligro, 2 Refugio, 3 Mira esto) y de 2 a 7 estrellas, una casilla cada una.
   Un catalejo de cobre grande apunta a un cielo azul noche sobre montañas. El dedo une estrellas; la línea es polvo de luz que cae y queda. La nota es una de cuatro banderines. Aceptado: una luz sube desde el horizonte y se queda. Materiales: las estrellas unidas se apagan. Lugar: pasan nubes. Mala: las estrellas se corren y la línea se rompe.
6. **`invocador_de_materia`** · `oficio` · objeto `armazon`, «Armazón» · gesto `constructo` · pedido `constructo`: cinco bytes, qué bloque va en cada lugar (cabeza, torso, brazo, brazo, base; 0 hierro, 1 cobre, 2 piedra).
   Armazón de madera en forma de cuerpo, con cinco huecos marcados. Se toma un bloque de tres pilas y se encaja; al calzar suelta polvo y el bloque morado de su libro flota encima y baja a dar el golpe final. No debe parecer un gólem de Minecraft: cuerpo asimétrico, un brazo más largo. Aceptado: se endereza y sus juntas brillan verde claro. Materiales: un bloque se vuelve arena. Lugar: se desarma en orden. Mala: las juntas crecen torcidas.

### Grupo 3, clases híbridas
1. **`inquisidor_del_umbral`** · `vigilia sombras` · objeto `pruebas`, «Tres pruebas» · gesto `pruebas` · pedido `sentencia`: tres bytes, las pruebas en el orden en que se unen.
   Tablero oscuro y un farol con jaula. Su luz se arrastra y derrite la sombra (gesto «cubrir», al revés) hasta descubrir tres pruebas: una huella, una llave y un hilo roto. Después se unen con hilo celeste. Aceptado: el hilo se tensa y la jaula se cierra sobre el sello.
2. **`filo_tempestuoso`** · `temple alquimia` · objeto `hoja`, «Hoja de vetas» · gesto `pulso` · pedido `pulso`: de 3 a 6 bytes, la espera entre toques en veintavos de segundo.
   Hoja ancha de metal óxido con tres puntas y vetas naranjas. Se toca un ritmo; cada toque mete una chispa que corre por las vetas, y luego la hoja lo repite sola. Sin destellos fuertes. Aceptado: las vetas laten con ese ritmo.
3. **`cazador_de_sombras`** · `oficio sombras` · objeto `rastro`, «Rastro» · gesto `rastro` · pedido `rodeo`: un byte de lado (0 izquierda, 1 derecha) y hasta 16 casillas.
   Suelo de bosque de noche con pasto alto que se aparta bajo el dedo. Se siguen huellas que aparecen de a una y al final se señala por qué lado rodea la bestia. Una boleadora de tres pesos cuelga al costado. Aceptado: el pasto se abre en una curva por ese lado.
4. **`caballero_del_alba`** · `temple virtud` · objeto `pendon`, «Pendón» · gesto `pendon` · pedido `pendon`: 24 bytes de tela (cuatro colores, dos bits por casilla, 8×12) y un byte con a quién protege (0, 1 o 2).
   Lanza con una tela grande que ondea. Se pinta con el dedo y la pintura escurre y se seca. Se elige a quién proteger entre tres broches con forma distinta. Aceptado: detrás amanece y la tela se extiende.
5. **`guardia_del_sello_vivo`** · `temple vigilia` · objeto `frontera`, «Frontera viva» · gesto `frontera` · pedido `frontera`: ocho bytes, la distancia al centro en ocho direcciones, siempre con la misma superficie total.
   Marco de metal y luz alrededor de una figura pequeña. Se tira de sus lados; al alejar uno, los otros se acercan (la superficie no cambia). La luz circula como agua por el marco. Aceptado: camina con la figura.

### Grupo 4, clases híbridas
1. **`nigromante_de_escoria`** · `corrupcion oficio` · objeto `urna`, «Urna de escoria» · gesto `urna` · pedido `urna`: un byte, qué objeto gastado (0 pico, 1 casco, 2 escudo).
   Se tira con el dedo de las piezas de un objeto roto; cada una se deshace en escoria verdosa que cae a la urna. Aceptado: la urna se cierra y respira ceniza verde.
2. **`artillero_de_forja`** · `oficio alquimia` · objeto `tiro`, «Tiro armado» · gesto `tiro` · pedido `tiro`: tres bytes: cápsula, presión y retroceso, de 0 a 2 cada uno.
   Un cañón corto abierto a lo largo, de cobre verdoso, con ventanas al rojo y un medidor. La cápsula se encaja, la presión se sube girando una llave (el vapor llena el tubo) y el retroceso se fija corriendo un resorte. Aceptado: se cierra y sale vapor por los costados.
3. **`boticario_del_alba`** · `virtud alquimia` · objeto `incienso`, «Cajonera de hierbas» · gesto `incienso` · pedido `incienso`: un byte de mal (0 Veneno, 1 Herida, 2 Miedo) y dos bytes de hierbas, de 0 a 5.
   Mueble de seis cajones y un incensario colgado de una cadena. Se abren, las hierbas caen al incensario y se enciende sosteniendo el dedo. El humo rosado se enrosca con una forma distinta por cada mal. Aceptado: queda encendido y se mece.
4. **`destilador_sombrio`** · `sombras alquimia` · objeto `niebla`, «Campana de niebla» · gesto `niebla` · pedido `niebla`: 32 bytes, una casilla de 16×16 por bit, siempre con la misma cantidad de casillas llenas.
   Campana de vidrio con serpentín y pico. Dentro hay niebla violeta que el dedo empuja y moldea sin perder volumen. Aceptado: sale por el pico con esa forma.

Pedidos, nombres y frases son propuestas: si uno no funciona al probarlo, mejóralo y dilo en el informe.

## Lugar (inicio de la clase)
Un rincón de unos 13×8×10 bloques en `recursos/clases/<clase>.txt`, con su brasa, sus muebles, su marco y sus **propios íconos** (faro, misión, pluma, accesos, PC, apoyar y los de rango), como `gran_alquimista` y `juez_crepuscular`. Debe reconocerse sin leer: silueta grande propia, dos o tres colores mandan, luz con intención, y nada detrás del cuadro de texto que lo ensucie. Se mira en las dos posiciones.

### El cielo y los detalles vivos
- `abierto N`: cuánto sigue el lugar a la hora. Sin ese renglón es una sala cerrada; 1 es al aire libre. Desde 0,6, el cielo también se ve por encima de los bloques.
- La textura `afuera` no se pinta: muestra el cielo de verdad, con su hora y su clima. Una ventana con vidrio usa el modelo `ventanal` (`a=vidrio b=afuera`).
- `vitral` en un bloque: vidrio de color que se enciende con la luz de afuera.
- `suelta QUÉ x y z ancho alto fondo cada=N [si=noche|dia|sol|lluvia] colores…`, con QUÉ: `mota` (polvo en la luz), `bicho` (luciérnaga), `hoja`, `gota`, `lluvia`, `llama` (de noche baja), además de `chispa`, `humo`, `ceniza`, `polvo` y `burbuja`. Uno o dos detalles por lugar, chicos y lentos. Siempre quedan detrás de los textos y se aquietan solos a los 20 segundos sin toques.
- Una clase nueva necesita su renglón en `bloques/recursos/estante.txt` para tener su tapa en el estante.
- `tormenta siempre`: afuera hay tormenta a cualquier hora y en cualquier lugar. Solo el Filo Tempestuoso.
- En el Nether y en el End el cielo es otro y no hay hora ni clima: lo pinta `cielo.frag`, igual para todas las clases.
