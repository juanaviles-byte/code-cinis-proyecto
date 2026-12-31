# Nexo Arcano — estado

**Etapa en curso:** ninguna. La 0.4.8 (código 16) une libro y Bloques; está revisada, **instalada por USB en la tablet el 26-12-2026** (venía de la 0.4.5) y ofrecida desde el PC. Informe: `documentos/INFORME-UNION.md`.
**Sigue:** que el usuario la recorra con `entregas/LEEME-0.4.8.md`, desde el paso 2. Nada nuevo hasta que el juego sea jugable; el Ingeniero, su Mesa de arena y los pedidos nuevos llegan con otro encargo.
**Medido en la tablet, parada (`documentos/mediciones/0.4.8-dos-vistas.txt`):** el libro, 60 cuadros en los 26 libros; Bloques, 58,4 de promedio, con tirones de 0,12 a 0,22 segundos al cambiar de clase o abrir algo; 31,5 °C sin aviso de calor. Pasar a Bloques toma 0,8 segundos y volver 0,9, sin negro. La app usa unos 0,25 GB de los 6 GB. Sin cierres en cuatro cambios seguidos, ocho giros, salir y «atrás» a mitad del cambio.
**Sin medir:** acostada, dos dedos, inclinación, con el PC conectado y la actualización desde la app a esta versión.
**Antes de compilar:** mirar si hay un Minecraft abierto (java de más de 1,5 GB) y tener más de 900 MB libres. El chat de Code Cinis usa el mismo PC: ponerse de acuerdo con él.
**Mejoras anotadas, sin hacer:**
- Brillo de noche y contador de cuadros guardados en Bloques no se aplican al reabrir hasta tocarlos.
- Si el juego cambia la clase con Bloques apoyada, la despierta.
- Con Ajustes abierto sobre Bloques, girar no reacomoda el panel.
- `tantear` por USB, cortado a medias, deja el libro incompleto hasta cerrar la app.
- En el libro, desde antes de la unión: si se pasa la hoja antes de la respuesta, el dibujo aceptado no se guarda; si Android quita la gráfica, el libro no se rearma solo; salir y volver muy rápido puede dejar la red apagada hasta la próxima pausa.
Bloques se trabaja aquí, en `bloques/` (`bloques/RELEVO.md`). `C:\dev\NexoArcano-bloques` es respaldo: no tocar. La 0.5 parte solo cuando el usuario apruebe la 0.4.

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
- **Informe:** `documentos/INFORME-DIA.md`. Los 26 libros están en `lista.txt`; `pendientes.txt` quedó vacío.
- **El sello del Inquisidor es la llave.** Bloques debe usar la misma.
- **Pruebas:** `herramientas/pruebas.sh reglas`, `gestos` y `paginas <desde> <cuántos>` (de a nueve libros). Ninguna pasa de cinco minutos: regla del usuario.
- **Estante:** `Estante` (motor), `EstanteVista` (app), `VerEstante` (PC). Las tapas chicas salen de `herramientas/vistas.sh "1200x2000 capturas/tmp/x chica=<id>"`; rehacerlas si cambia una tapa.
- **Prueba de los 26 libros:** `Recorrido` (motor). En la app, «Ajustes», «Pruebas»; por USB, `--es prueba libros`. Queda en `resultados.txt`.
- **Un gesto cortado no confirma aunque la pieza caiga después** (`cortado` en `ArtefactoBase`). Si un artefacto deja piezas cayendo, que diga con `agarra()` si el dedo tiene algo.
- **Sigue:** instalar la 0.4.7, correr la prueba de los 26 libros acostada y parada, y probar el estante con el dedo.

## Noche del 26-12-2026 (encargo-libro.md): cerrada
- **Informe completo:** `documentos/INFORME-NOCHE.md`.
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
- Otro chat puede hacer una interfaz «Bloques» en su propia copia, `C:\dev\NexoArcano-bloques` (`documentos/prompt-interfaz-bloques.md`). No mezclarla sin que el usuario lo pida.
- **0.4.2: la app se actualiza sola desde el PC** (`Reparto` en el PC, `Descarga` e `Instalador` en la tablet). El simulador ofrece lo que diga `entregas/actualizacion.properties`. Prueba: `PruebaActualizacion`, 18 de 18. **Probada en la tablet el 26-12-2026: de la 0.4.3 a la 0.4.4**, con el vínculo conservado y sin repetir el código. Play Protect pregunta porque la app no está en la tienda: el usuario eligió «Instalar sin analizar» (está en «Más detalles»); «Analizar app» enviaría una copia a Google.
- **Fluidez medida en la tablet (nivel 2, parada):** los ocho gestos a 59,9 o 60 cuadros y pasar hojas a 60; 33 °C, sin aviso de calor (`documentos/mediciones/0.4.3-gestos.txt`). La 0.4.2 daba 48,7 a 56. Lo pesado eran las ocho lecturas de la sombra y los brillos del papel; no volver a ponerlos en el nivel 2.
- **0.4.5, por lo que notó el usuario al usarla:** la hoja que pasa lleva el mismo tono tibio de la página (`papelViejo`) y nunca la atraviesa (`encima`). Parada, un deslizamiento de lado pasa una hoja completa, desde casi cualquier parte; donde un juego usa el arrastre de lado, se hace cerca de los bordes (`deLado`, `suyo`). La página izquierda ya no se visita sola: las torres de la Crónica van debajo del texto. Prueba: `vistas.sh "1200x2000 carpeta dedos=inicial"`, 66 gestos por libro. Al usuario lo demás le pareció «espectacular».
- **0.4.5 medida en la tablet, parada:** pasar hojas a 59,9 o 60 cuadros y La línea a 60; 33,5 °C, sin aviso de calor (`documentos/mediciones/0.4.5-hojas.txt`).
- **Sin medir:** dos dedos, inclinación, los gestos con la tablet acostada y el calor en una sesión larga con la 0.4.4.
- Firma: `C:\Users\PC\.nexoarcano\firma`, con copia en Documentos. La contraseña no va en git.

## Cómo seguir
1. `herramientas/vistas.sh "2000x1200 capturas/tmp/a clase=botanico_de_ceniza guion=sembrar:12:23" "1200x2000 capturas/tmp/b pliego=5"` compila y dibuja. `NO=lugar` o `NO=materiales` prueban los rechazos.
2. `herramientas/apk.sh 0.5 15 "Qué trae, en una frase."` arma, firma y publica la oferta para la tablet. Antes, cambiar `VERSION` en `Principal.java`. El número debe subir siempre.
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
