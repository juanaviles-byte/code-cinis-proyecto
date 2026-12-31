# Nexo Arcano — estado

**En la tablet está la 0.6.6, código 44 (28-12-2026),** instalada por USB. La próxima necesita código 45 o más; el 26 queda para la general y la oferta del PC sigue en la 25. Para volver: `entregas/punto-de-retorno-0.6.6` (la 0.6.5) y la marca de Git `antes-de-0.6.6`. Tras una caída, el modo simple se quita desde Ajustes. Lo que dice abajo de la 0.6.3 es anterior.
**Etapa en curso:** la 0.6: Mesa de forja en lugar de la de arena, y el brillo que dice qué hace la acción. Armada y probada en el PC, **sin instalar**: el usuario pidió no tocar la tablet hasta que avise. **En la tablet está la 0.5.1 (26-12-2026).** La 0.6 incluye la 0.5.2.
**Sigue:** la 0.6.3 (código 23) está instalada en la tablet. El vínculo pasó con el juego y la tablet de verdad, `forjar` incluido (`documentos/mediciones/mod-0.1.0-tablet.txt`). El mod chico (`entregas/mod-0.1.0`) está en CodeCinisPrueba con la actualización 6 y los 39 mods; pasó 18 de 18 con ese JAR en la carpeta de pruebas. Falta vincular la tablet con el juego del usuario.
**Edición general para teléfono (27-12-2026):** 0.6.4, código 24, sin la clase del autor; está en `entregas/general` y en `para-director/nexo-general`. Como no dice su edición, el PC no le ofrece nada: la próxima general se instala una vez a mano. Probada solo en un teléfono simulado.
**Cada edición tiene su propia descarga (28-12-2026, app 0.6.7 y enlace 0.3.4):** 1 es la general y 2 la de la tablet del autor. Los números de una no cuentan para la otra.
1. `herramientas/apk.sh general|tablet VERSIÓN NÚMERO "Qué trae."` arma y publica solo en su archivo: `entregas/actualizacion-1.properties` o `-2`. Sin edición no arma. `OFERTA=no` arma sin publicar. El APK de la tablet se llama `…-tablet.apk`.
2. La app lleva su número en el manifiesto y lo dice en `BUSCA_VERSION` y en `PIDE_PARTE`. El PC contesta solo con ese archivo; si la app no lo dice, contesta que no hay. Ya no ofrece nada al conectarse: la app pregunta sola al unirse.
3. Segunda barrera: la app descarta una oferta de otra edición y no instala un APK que no diga la suya.
4. La general viaja en Code Cinis, en `nexo_entrega/`: el APK y **`actualizacion-1.properties`** (`edicion=1`, `codigo`, `nombre`, `archivo`, `huella`, `novedades`). El `actualizacion.properties` de antes ya no se lee. El enlace la copia a `.nexoarcano/entrega`; una anterior no pisa a una más nueva.
5. La de la tablet no viaja a ningún lado: `apk.sh` la deja también en `.nexoarcano/entrega` de este PC, y el juego la entrega desde ahí. `edicion-del-autor` ya no apaga las descargas; sigue eligiendo qué datos manda el juego. Es privado: fuera de Git.
6. El enlace y el mando viajan dentro de Code Cinis. **Si hay uno suelto en `mods`, manda el suelto.**

Pruebas del enlace 0.2.0, sin Minecraft: `PruebaEntrega` 15 de 15 y `PruebaMensajero` 34 de 34. **Sin probar:** dentro del juego y con un teléfono de verdad. El JAR está en `entregas/mod-0.2.0`; es igual al que lleva la 7.1.
**Dos APK posibles:** `apk.sh tablet` lleva la clase del autor y es solo para su tablet; con `general`, `herramientas/sin-autor.sh` la quita entera y falla si queda rastro. El simulador nunca la nombra.
**Medido en la tablet (`documentos/mediciones/0.5-*.txt`):** el libro, acostado y parado, 60 cuadros en los 28 libros; Bloques, 58,2 con tirones al cambiar de clase; 28,9 °C.
**Sin medir:** la inclinación, dos dedos mirando el resultado, y la app con el juego de verdad.
**Para volver atrás:** `entregas/punto-de-retorno-*`. Android no instala una versión con número menor: hay que rearmarla con un código más alto.
**Limpieza (27-12-2026):** los informes viejos, `bloques/entregas`, las capturas de la 0.4 y los videos de la 0.4.7 ya no están en la carpeta. Para recuperar uno: `git checkout 629cc57 -- ruta`. Los guiones de las copias retiradas están en `capturas/guiones-guardados`.
**Antes de compilar:** pedir turno con `QUIEN=tablet bash /c/dev/CodeCinis-adjuntos-nexo/dialogo/turno.sh ...`; el PC es compartido.
**Mejoras anotadas, sin hacer:**
- `tantear` por USB, cortado a medias, deja el libro incompleto hasta cerrar la app.
Bloques se trabaja aquí, en `bloques/` (`bloques/RELEVO.md`). `C:\dev\NexoArcano-bloques` es respaldo: no tocar.

## Decisiones
- La app 0.2 es la base: al usuario le gustó más que los videos. Se conserva cómo se mueve.
- **La pantalla es el libro.** Sin mesa. Acostada, dos páginas; parada, una. Controles y cintas nunca cambian de lugar.
- **Nada importante al centro del libro (usuario, 25-12-2026).** El árbol y la isla de la misión viven en su página, del tamaño de la llama, con movimiento propio y una versión por clase.
- **Una clase es un archivo de texto** en `motor/recursos/aspectos/`: papel, tinta, brasa en tres estados, cuero, metal, pieza grande, ambiente, dibujo vivo, árbol, isla y gesto. Agregarla no toca el motor.
- **Cada libro tiene su tapa abierta y sus seis objetos (usuario, 25-12-2026).** Cambia la forma, nunca el lugar, el nombre ni la función. Se describen en el archivo de la clase (`cubierta`, `marco`, `objeto`, `ficha`, `eje`) y los escribe `herramientas/vestir.py`. Lo que una clase no describe queda como en el libro inicial.
- **Reglas del usuario (25-12-2026), en `documentos/reglas-de-diseno.md`:** la app se actualiza desde la app; todo diseño nuevo se hace a la par en base y en cúbico; la materia viva («arena que cae») va en ataques, partículas y toda interacción.
- El juego decide. Contesta sí, `materiales` o `lugar`, y el libro lo muestra con un gesto. Sin PC, el libro practica y acepta todo.
- Motor propio (OpenGL ES 3). Filament retirado. Nivel 2 por defecto; el 3 (39 cuadros) no se ofrece.
- Meta: 60 cuadros parejos. Una sola dinámica animada a la vez.
- Java nativo sin Gradle. Paquete `app.nexoarcano`, Android 11 o posterior. Aparato principal: Lenovo TB350FU.
- El PC busca la tablet. Vínculo con código de seis números; todo cifrado y solo en la red local.

## Día del 26-12-2026 (encargo-libro.md): cerrado
- **Informe:** `documentos/INFORME-DIA.md` (solo en Git). Los 26 libros están en `lista.txt`; `pendientes.txt` quedó vacío.
- **El sello del Inquisidor es la llave.** Bloques debe usar la misma.
- **Pruebas:** `herramientas/pruebas.sh reglas`, `gestos` y `paginas <desde> <cuántos>` (de a nueve libros). Ninguna pasa de cinco minutos: regla del usuario.
- **Estante:** `Estante` (motor), `EstanteVista` (app), `VerEstante` (PC). Las tapas chicas salen de `herramientas/vistas.sh "1200x2000 capturas/tmp/x chica=<id>"`; rehacerlas si cambia una tapa.
- **Prueba de los 26 libros:** `Recorrido` (motor). En la app, «Ajustes», «Pruebas»; por USB, `--es prueba libros`. Queda en `resultados.txt`.
- **Un gesto cortado no confirma aunque la pieza caiga después** (`cortado` en `ArtefactoBase`). Si un artefacto deja piezas cayendo, que diga con `agarra()` si el dedo tiene algo.
- **Sigue:** instalar la 0.4.7, correr la prueba de los 26 libros acostada y parada, y probar el estante con el dedo.

## Noche del 26-12-2026 (encargo-libro.md): cerrada
- **Informe completo:** `documentos/INFORME-NOCHE.md` (solo en Git).
- **19 libros completos** en `lista.txt`, los únicos que la app deja elegir. `pendientes.txt`: Filo Tempestuoso, Artillero de Forja y Boticario del Alba; tienen artefacto, no tapa, y no van en el paquete. `python herramientas/sumar.py <id>` pasa un libro a la lista y la iguala en el simulador.
- **Filo Tempestuoso:** a medio vestir y sin revisar, en la rama `vestir-filo`.
- Cada artefacto se arma solo cuando su libro se viste. Los granos se redibujan solo si cambiaron.
- Un gesto cortado (segundo dedo, giro, gesto de Android) nunca confirma. Prueba: `CORTA=1 herramientas/vistas.sh "… guion=…"`.
- **Correcciones del director de las 3:30: hechas.** Bloques tiene que igualar brasas, elementos, leyes y Monarca.
- `vistas.sh` se corta sola a los dos o tres minutos: no más de nueve `dedos=` ni cinco videos por corrida.
- **Sigue:** medir la 0.4.6 en la tablet, aprobar las frases de portada y terminar los tres libros.

## Avance
- **0.2 cerrada.** Diez minutos en la tablet, nivel 2: 59,2 a 59,5 cuadros, 30,6 a 30,8 °C, sin aviso de calor (`documentos/mediciones/0.2-larga.txt`). Ocho giros, el más lento 71 ms.
- **0.3 y 0.4 escritas, faltan en la tablet.** Cinco libros: inicial, Botánico de Ceniza, Gran Alquimista, Juez Crepuscular y Caballero de la Deuda. Ocho dinámicas: Mi trazo, Proyectar, Jardín de ceniza, Mezcla, La línea, Lo primero, Juramento y Mi marca.
- Los dos arreglos del director: la tapa cerrada se ve entera y la app la muestra antes de abrir; ningún adorno roza un texto. `todo=<clase>` lo comprueba en los diez pliegos y las dos posiciones.
- En el PC, cinco clases × diez pliegos × dos posiciones: contraste 7,1 a 1 o más (peor tramo de cada renglón), de noche 7,0 en la portada; sin roces, sin textos cortados, zonas de 1 cm o más. Dos «no» probados en las cinco dinámicas nuevas. Mensajes: 16 de 16. Datos del simulador: bien.
- La revisión también cuida los nombres de objetos y cintas: ningún objeto ni adorno los toca.
- Otro chat puede hacer una interfaz «Bloques» en su propia copia, `C:\dev\NexoArcano-bloques` (`documentos/prompt-interfaz-bloques.md`, solo en Git). No mezclarla sin que el usuario lo pida.
- **0.4.2: la app se actualiza sola desde el PC** (`Reparto` en el PC, `Descarga` e `Instalador` en la tablet). Desde la 0.6.7, cada edición con su archivo. Prueba: `PruebaActualizacion`, 18 de 18. **Probada en la tablet el 26-12-2026: de la 0.4.3 a la 0.4.4**, con el vínculo conservado y sin repetir el código. Play Protect pregunta porque la app no está en la tienda: el usuario eligió «Instalar sin analizar» (está en «Más detalles»); «Analizar app» enviaría una copia a Google.
- **Fluidez medida en la tablet (nivel 2, parada):** los ocho gestos a 59,9 o 60 cuadros y pasar hojas a 60; 33 °C, sin aviso de calor (`documentos/mediciones/0.4.3-gestos.txt`). La 0.4.2 daba 48,7 a 56. Lo pesado eran las ocho lecturas de la sombra y los brillos del papel; no volver a ponerlos en el nivel 2.
- **0.4.5, por lo que notó el usuario al usarla:** la hoja que pasa lleva el mismo tono tibio de la página (`papelViejo`) y nunca la atraviesa (`encima`). Parada, un deslizamiento de lado pasa una hoja completa, desde casi cualquier parte; donde un juego usa el arrastre de lado, se hace cerca de los bordes (`deLado`, `suyo`). La página izquierda ya no se visita sola: las torres de la Crónica van debajo del texto. Prueba: `vistas.sh "1200x2000 carpeta dedos=inicial"`, 66 gestos por libro. Al usuario lo demás le pareció «espectacular».
- **0.4.5 medida en la tablet, parada:** pasar hojas a 59,9 o 60 cuadros y La línea a 60; 33,5 °C, sin aviso de calor (`documentos/mediciones/0.4.5-hojas.txt`).
- **Sin medir:** dos dedos, inclinación, los gestos con la tablet acostada y el calor en una sesión larga con la 0.4.4.
- Firma: `C:\Users\PC\.nexoarcano\firma`, con copia en Documentos. La contraseña no va en git.

## Cómo seguir
1. `herramientas/vistas.sh "2000x1200 capturas/tmp/a clase=botanico_de_ceniza guion=sembrar:12:23" "1200x2000 capturas/tmp/b pliego=5"` compila y dibuja. `NO=lugar` o `NO=materiales` prueban los rechazos.
2. `herramientas/apk.sh tablet 0.6.8 47 "Qué trae, en una frase."` arma, firma y publica la oferta para la tablet. Antes, cambiar `VERSION` en `Principal.java`. El número debe subir siempre.
3. Por USB, con la app abierta: `adb shell am start -n app.nexoarcano/nexo.app.Principal --es prueba X`, donde X es `corta`, `larga`, `girar`, `apoyar`, `bluetooth`, `demo-trazo`, `demo-proyectar`, `demo-sembrar`, `demo-verter`, `demo-linea`, `demo-eslabones`, `demo-juramento`, `demo-marca`, `libro-botanico` o `pliego-5`. Las demostraciones miden su fluidez y no guardan nada. `herramientas/medir.sh corta:deuda trazo linea` las corre y junta los números; `tanteo-0-64` compara ajustes del motor; `herramientas/toca.sh "Ajustes"` da el lugar de un botón, y sin texto lista lo que se ve.
4. Videos: `CINE=1 herramientas/vistas.sh "1280x768 capturas/tmp/c1 guion=linea"` graba un AVI y `herramientas/mp4.ps1 entrada.avi salida.mp4` lo convierte.
5. Resultados en `Android/data/app.nexoarcano/files/resultados.txt`.

## Límites
- No construir todavía el mod, los sonidos, el teclado ni el panel del PC. Van después de estas tres versiones.
- Compilar con más de 900 MB libres. No tocar AV, CodeCinisPrueba, mundos ni otros mods. Sin subir nada a internet.
- Clases ocultas: no mostrarlas ni nombrarlas. El usuario enviará sus imágenes.
- En la tablet no cambiar nada aparte de la depuración USB y la app.

## Pendiente
- Con la tablet enchufada: la sesión de 20 minutos del LEEME. Si una dinámica baja de 60 cuadros, corregirla antes de seguir.
- La línea del Juez puede cruzar un texto mientras se corre: las letras cambian de color a cada lado y el filo pasa por detrás.
- Con el usuario, una cosa por vez: Bluetooth y después Wi-Fi (`documentos/probar-bluetooth-y-wifi.md`).
- Al aprobarse la muestra de Bloques: pasar `nexo.materia` a la parte común y llevarla al libro.
- Modelo y Android del teléfono. En teléfono parado muy alargado la página ocupa 57 %.
- Al terminar la etapa USB, recordar cómo desactivar la depuración.

## Medido en la tablet con la 0.6.1 (27-12-2026)
- **Ajustes, corregido.** Solo fallaba en Bloques: `Cubos` buscaba `aspectos/lista-autor.txt` dentro de `bloques/`, así que esa vista no conocía la clase del autor y escribía su nombre interno, con «_», un signo que la letra no tenía. Repetido en la 0.5.1 y comprobado en la 0.6.1, en las dos vistas. `PruebaVistas` lo cubre.
- **Un error al atender el dedo ya no cierra la app:** los hilos y la pantalla lo atrapan (`cuida`, `tropezar`, `anotar`) y queda en «Compartir resultados». Provocado en la tablet con la 0.6.2 (`--es prueba tropiezo` y `tropiezo-pantalla`): cuatro errores, el mismo proceso siguió abierto.
- Misiones, 59 cuadros; Mesa de forja, 60 en las dos vistas. `documentos/mediciones/0.6.1-tablet.txt`.
- **Pendiente:** el tirón al cambiar de libro en Bloques, de 93 a 267 ms. No es un cambio chico.
