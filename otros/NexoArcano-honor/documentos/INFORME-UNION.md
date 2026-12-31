# Informe de la unión

26-12-2026. Libro y Bloques en una sola app, la 0.4.8.

## Resumen
1. La app ya es una sola, con dos vistas: Libro y Bloques. Está instalada en la tablet.
2. El PC la ofrece para actualizar desde la app. La guía de diez minutos es `entregas/LEEME-0.4.8.md`.
3. Nombres, frases, brasa, fichas, materia y juego de mentira existen una sola vez.
4. Elegir clase es igual en las dos: mismo orden, mismo gesto, un toque elige.
5. Cambiar de vista conserva la clase, la página, los dibujos y el signo sin grabar.
6. La vista que duerme suelta su memoria. En el PC, con el libro dormido se pasó de 99,5 a unos 5 MB.
7. En Frontera viva el dibujo pide el toque, sin textos nuevos. La prueba de los 26 libros vuelve a tu página.
8. Bloques tiene cielo de Nether y de End, y el Filo Tempestuoso nunca pierde su tormenta. Son datos de ejemplo.
9. Las pruebas del PC pasan. En la tablet, el libro va a 60 cuadros y Bloques a 58,4.
10. La revisó alguien que no construyó nada; lo grave que halló quedó corregido y la app se armó de nuevo.

## Qué quedó unido, y qué versión elegí

| Qué | Cuál vale |
| --- | --- |
| Color de la brasa | La de Bloques. La del libro en la mala senda del inicial, Botánico, Gran Alquimista y Juez. El Nigromante lleva un verde ajustado |
| Clase inicial | «Libro inicial» en las dos, y saluda «Hola». La ayuda de portada queda solo en el libro |
| Reglas de la materia | Las de Bloques. Las del libro en Monarca y Señor de los Elementos |
| Frases de portada | Las 26 aprobadas, iguales en las dos |
| Orden de las clases | `motor/recursos/aspectos/lista.txt` |
| Juego de mentira | El simulador del libro |

Los dibujos de cada vista siguen separados.

## Memoria, medida en el PC

| Momento | Antes | Después |
| --- | --- | --- |
| Solo el libro | 97,0 MB | 43,0 MB |
| Bloques en uso, después de pasar por el libro | 99,5 MB | 4,8 MB |
| Bloques tras ver seis clases | 27,4 MB | 8,3 MB |
| El libro tras ver seis clases | 108,3 MB | 54,4 MB |

Tras cuatro idas y vueltas no crece. A cambio, la vista se arma de nuevo: el libro en 1,2 a 2,1 segundos y Bloques en 0,2 a 0,4, en el PC.

## Qué comprobé en el PC
- Los gestos de los 26 libros, con el sí, los tres «no» y el dedo cortado: sin faltas.
- Las páginas de los 26 libros, de día y de noche, en las dos posiciones: sin faltas.
- Bloques entero: sin problemas; el texto más débil tiene contraste 7,0 a 1.
- Toques de Bloques, 131 de 131. Ida y vuelta entre vistas, 218 de 218.
- Materia, enlace, actualización, simulador y estante: sin faltas.

## Qué no comprobé
- La tablet acostada, con el PC conectado y la actualización desde la app a esta versión.
- El regreso automático al libro si Bloques no logra abrirse: compila, pero no se pudo provocar.

## Decidido sin ti
- En Bloques se quitó el paso «Abrir este libro»: un toque elige, como en el libro.
- Se quitó la prueba de diez minutos de Bloques. En «Ajustes» queda una sola prueba por vista, de menos de cinco minutos. Las otras del libro siguen por USB.
- Al cambiar de vista se ve una foto de la anterior mientras se arma la nueva. Si el juego está por contestar, el cambio espera.
- La tormenta del Filo sigue también en el Nether y en el End.
- En «Hoy» de Bloques hay un botón «Lugar» y la frase «Estás en el Nether» o «Estás en el End». La casa cambia de materiales con el lugar.
- En Frontera viva de Bloques, tocar la figura confirma y «Caminar» también.
- Corregí un toque de más en Rastro.
- Se retiraron el parche, la app de prueba suelta de Bloques y los diseños repetidos. Siguen en git y en el respaldo.
- Con la rama entró `bloques/entregas`, que pesa 702 MB.
- No toqué una carpeta suelta de 170 MB, `agent-a05e07b72ab8a992f`, con el git roto.

## Volver atrás
La etiqueta `antes-de-unir` guarda el código de antes; `entregas/punto-de-retorno-0.4.7/`, la app. `C:\dev\NexoArcano-bloques` sigue intacta.

## Lo que falta pedirle al juego
Está todo en `documentos/datos-que-necesito-de-code-cinis.md`: hora, clima, lugar, el aviso de que el libro te aceptó y los pedidos propuestos.

## Imagen para el celular
Nigromante, Juez y la clase inicial, en las dos vistas: `entregas/capturas-0.4.8/tres-clases-dos-vistas.png`.

![Las mismas clases en las dos vistas](../entregas/capturas-0.4.8/tres-clases-dos-vistas.png)

## Preguntas
1. Al pasar del libro a Bloques tres veces, ¿la espera te molesta?
2. ¿La tormenta del Filo debe seguir en el Nether y en el End?
