# Estado de Bloques

> **Historia hasta la unión, el 26-12-2026.** Desde entonces Bloques vive dentro de la app: el estado al día está en `ESTADO.md` de la raíz y el mapa en `bloques/RELEVO.md`. Las rutas de aquí abajo son las de antes.

26-12-2026. **Los 20 artefactos nuevos están hechos en sus dos versiones: grupos 1, 2, 3 y 4.** **Los cuatro están aprobados.** Los resúmenes están en `INFORME-NOCHE.md` y en `INFORME-DIA.md`.

## Hecho
- Seis inicios: el libro sin clase, Gran Alquimista, Botánico de Ceniza, Juez Crepuscular, Caballero de la Deuda y Segador del Pacto.
- Todas las pantallas: Hoy, Páginas, Árbol, Misiones, Crónica, Ajustes, Guía, Accesos, PC y Apoyar.
- Las ocho dinámicas: Mezcla, Mi trazo, Mi marca, Altar de brasa, Jardín de ceniza, La línea, Lo primero y Juramento. Cada «no» se ve distinto en el objeto.
- Reloj de arena del Segador del Pacto: versión cúbica completa y diseño base para el libro.
- Materia viva aparte (`nexo.materia`), barrido al cambiar de pantalla o de clase y polvo al tocar.
- Las seis correcciones pedidas: dos puntos, polvo detrás de las teclas, árbol sin líneas perdidas, pilares y plazo del Segador, y «Oficio y Naturaleza».
- **Grupo 1**, cada uno con ficha común, versión cúbica y versión base:
  - Vela del voto, del Heraldo de los Dioses.
  - Escudo de vetas, del Baluarte del Temple.
  - Página a oscuras, de la Sombra del Umbral.
  - Cinturón de frascos, del Alquimista Errante.
  - Forja, del Maestro del Crisol.
- **Grupo 2**: Corte de sombras (Monarca del Abismo), Plano del sello (Arquitecto del Sello), Rueda de los cuatro (Señor de los Elementos), Tres guardias (Campeón del Códice), Carta de estrellas (Vigía del Horizonte) y Armazón (Invocador de Materia).
- **Grupo 3**: Tres pruebas (Inquisidor del Umbral), Hoja de vetas (Filo Tempestuoso), Rastro (Cazador de Sombras), Pendón (Caballero del Alba) y Frontera viva (Guardia del Sello Vivo).
- **Grupo 4**: Urna de escoria (Nigromante de Escoria), Tiro armado (Artillero de Forja), Cajonera de hierbas (Boticario del Alba) y Campana de niebla (Destilador Sombrío).
- Las 15 clases de esos grupos tienen lugar completo, una pieza grande propia e íconos propios.
- **App de prueba para la tablet** (`entregas/bloques-prueba.apk`, pasos en `entregas/LEEME-TABLET.md`): `app.nexoarcano.bloques`, con firma de prueba propia, sin permisos y sin conexión. Un juego de mentira contesta; bajar volumen elige qué contesta. Trae una prueba que recorre los 26 libros y una larga de diez minutos, las dos con temperatura y batería. Abierta en un emulador del PC: dedo, giro, salir y volver, y prueba corta detenida a mitad. Eso no mide la tablet.
- **Conexión escrita y ensayada, sin conectar.** `conexion.patch` se aplicó a una copia desechable de `etapa-0` (024ff32) y corrió en un emulador: libro, Bloques, cambio de clase, vuelta al libro y reapertura. Falta probarla con PC, Bluetooth y tablet.
- Las cinco clases del grupo 1 ya tienen lugar completo e íconos propios: ventanal y candelabro, gran escudo y armaduras, puerta violeta que se deshace, campamento abierto y fragua con campana y fuelle.

## Comprobado en el PC
- Materia: 27 pruebas de 27. Un paso con 2.400 granos tarda 0,13 ms en promedio.
- Pantallas revisadas en las dos posiciones: el texto más débil tiene contraste 7,0 a 1. Ninguna zona mide menos de 1 cm ni se pisa con otra, y no quedan granos sueltos.
- Grupo 1: entre 0,2 y 0,9 ms de cálculo por cuadro en promedio. El escudo base es el que más dibuja: unos 9.600 triángulos.
- Dinámicas: entre 0,1 y 1,8 ms de cálculo por cuadro en promedio. Al abrir una hay un pico de 20 a 65 ms, con la pantalla tapada por el barrido.

## Pendiente de medir en la tablet
- Fluidez a 60 cuadros, en especial durante el barrido y en Lo primero, que es la que más dibuja.
- Calor y batería.
- Dos dedos e inclinación.

## Falta
1. El dedo de las versiones base lo hace el chat del libro.
2. Que el juego mande la hora, el clima y el aviso de que el libro aceptó a alguien: propuesta en `INTEGRAR.md`.
3. Conectarlo, cuando el usuario lo apruebe: `INTEGRAR.md` tiene los pasos y `conexion.patch` los cambios.

## Herramientas
`herramientas/`: `vista.sh` dibuja Bloques, `base.sh` dibuja el diseño base, `revisar.sh` mide lectura y zonas (todo o por partes), `probar-materia.sh` prueba la materia y `entregas.sh` rehace las entregas.

## Fichas que cambiaron por la revisión del director (03:30)
**Aviso al chat del libro, que copia de ellas.**
- `recursos/artefactos/`: `senor_de_los_elementos-rueda` (fuego, hielo, rayo y piedra, y sus seis mezclas), `arquitecto_del_sello-plano` (las tres leyes; la ley va antes que la línea), `monarca_del_abismo-corte` (rojo vino y negro, sin ojos), `campeon_del_codice-guardias` (la especie en el estandarte).
- `recursos/materia/`: `senor_de_los_elementos`, `monarca_del_abismo`.
- `recursos/clases/`, color de la brasa: `alquimista_errante`, `maestro_del_crisol`, `botanico_de_ceniza`, `vigia_del_horizonte`, `baluarte_del_temple`, `campeon_del_codice`, `caballero_de_la_deuda`, `invocador_de_materia`, `segador_del_pacto`, `senor_de_los_elementos`, `monarca_del_abismo` y las nueve de los grupos 3 y 4.
- `recursos/base/aspectos/`: las mismas, salvo Botánico y Caballero de la Deuda, que no tienen. También cambió una frase en `arquitecto_del_sello` y otra en `vigia_del_horizonte`.
- Pedidos que cambiaron de significado: `par` (0 fuego, 1 hielo, 2 rayo, 3 piedra) y `sello` (0 el fuego no hiere, 1 los golpes pesan menos, 2 quien ataca queda marcado).

- Cambiaron por el segundo revisor, en gesto o en estados: `cazador_de_sombras-rastro` (la que rodea es tu bestia; la boleadora queda en su estaca), `inquisidor_del_umbral-pruebas` (cartel con el acusado, de ejemplo), `guardia_del_sello_vivo-frontera` (se manda con «Caminar», no al soltar), `filo_tempestuoso-hoja` (esperas de 2 a 26; el ritmo se guarda tras un «no»), `artillero_de_forja-tiro`, `boticario_del_alba-incienso` y `destilador_sombrio-niebla` (tras un «no» queda todo como estaba).
- `base/nexo/motor/`: `RastroBase` y `PruebasBase` cambiaron con ellas.

## Noche del 26-12, terminada
- Juntos: Monarca del Abismo, Arquitecto del Sello y Señor de los Elementos, con lugar e íconos.
- La luz del lugar sigue a la brasa, y al cerrar un artefacto la brasa responde a lo que contestó el juego.
- Los doce videos anteriores están regrabados y mirados con `herramientas/cuadros.ps1`.
- El parche de conexión entra y compila sobre `etapa-0` en d08b082.
- Corregido lo que pidió el director a las 03:30 y los 14 hallazgos del primer revisor.
- Juntos los grupos 2, 3 y 4. Al juntarlos se dañó la lista de piezas de los lugares; se rehízo y se comparó pieza por pieza con las tres ramas.
- Corregidos los hallazgos del segundo revisor. `herramientas/probar-toques.sh` repite sin pantalla los toques que rompían algo.
- Un gesto cortado (segundo dedo, palma, otra app) ya no confirma nada: `Interfaz.cancelar`.
- El parche de conexión se rehízo y compila sobre `etapa-0` en 5060da9.
- Aprobados los grupos 2, 3 y 4.

## Día del 26-12, terminado
**Aviso al chat del libro:** cambiaron en `recursos/clases/` las frases de las 26 portadas (son las aprobadas) y la brasa de `boticario_del_alba` (dorada, humo rosado) y `juez_crepuscular` (más celeste). El sello de las tres pruebas lleva una **llave**, no un ojo, en las dos versiones.
- Hecho: sello del Inquisidor, brasas, frases aprobadas y las dos líneas de `referencias/code-cinis-libro-visual.md` que pidió el director.
- Hecho: estante de libros para elegir la clase (`Estante.java`, `recursos/estante.txt`).
- Hecho: el cielo sigue la hora y el clima de ejemplo (`Cielo.java`, `cielo.frag`). Se prueba en Hoy.
- Hecho: uno o dos detalles vivos en cada lugar, en los renglones `suelta` de cada clase.
- Hecho: se redibuja solo lo que cambia (`Interfaz.hayNuevo`, `MotorBloques.ahorra`).
- Hecho: app 0.3, parche de conexión sobre `9dab668`, revisión independiente, `INFORME-DIA.md` y `RELEVO.md`.
- Sigue: nada en este chat. Continúa el chat del libro; falta medir en la tablet.
