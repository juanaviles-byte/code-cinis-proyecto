1. **El encargo del día está hecho en el PC.** Nada se instaló, se conectó ni se subió.
2. **Eliges la clase en un estante de libros,** cada uno con su lomo y su ícono. Lo sacas, lo miras y decides si lo abres.
3. **El cielo sigue la hora y el clima** en 12 lugares con ventanas o al aire libre. Por ahora son datos de ejemplo.
4. **Cada lugar tiene uno o dos detalles vivos:** luciérnagas de noche, polvo en la luz, gotas, hojas, y un fuego que baja al anochecer.
5. **Las 26 frases aprobadas están puestas,** tal cual. Todas caben, acostada y parada.
6. **Gasta menos:** se redibuja solo lo que cambia. Con el lugar quieto, la gráfica del PC trabaja unas 17 veces menos.
7. El sello del Inquisidor es una llave, y la brasa del Boticario es dorada con humo rosado.
8. **La app de prueba 0.3** recorre sola los 26 libros y mide cuadros, temperatura y batería: `entregas/bloques-prueba.apk`.
9. **Sin comprobar:** la app 0.3 no se abrió todavía, ni en la tablet ni en un emulador.
10. `RELEVO.md` está escrito para el chat del libro. Este chat queda cerrado.

# Informe del día · Bloques

## Qué quedó listo
- **Hora y clima:** en Hoy hay dos botones para probarlos: amanecer, día, tarde, noche o que avance sola; despejado, lluvia o tormenta. La casita de Hoy cambia también. Lo que hay que pedirle al juego está en `INTEGRAR.md`: dos números, una vez por minuto y cuando el clima cambia.
- **Lugares quietos:** a los 20 segundos sin toques el lugar deja de moverse y solo respira la brasa. Detrás de una ventana abierta también se queda quieto.
- **Quien no tiene clase:** queda preparado que su portada muestre solo el nombre cuando el libro lo acepte. Falta que el juego mande ese aviso.
- **Unión con el libro:** rehíce el parche para su última versión. Entra y compila en una copia. No está conectado.
- **Dos líneas del documento del libro,** cambiadas como pidió el director.

## Cuánto se ahorra, medido en el PC

| Momento | Antes | Ahora |
| --- | --- | --- |
| Lugar quieto, sin tocar | 15,4 ms por cuadro | 0,9 ms |
| Ajustes abierto | 15,0 ms | 0,7 ms |
| Hoy, de día | 14,1 ms | 2,1 ms |
| Mezcla, con los frascos en uso | 11,7 ms | 4,6 ms |
| Tres pruebas, en uso | 10,0 ms | 4,9 ms |

En el lugar recién abierto y en movimiento no hay ahorro: ahí todo cambia.

## Qué comprobé
- **Lectura y botones:** repasé todas las pantallas, clases y gestos comunes, los lugares de los grupos 2, 3 y 4 y tres artefactos, en las dos posiciones. Lo que menos se lee tiene contraste de 7,0 a 1, justo en la meta. Ningún botón mide menos de 1 cm.
- **Toques y prueba de los 26 libros:** 128 de 128. **Materia:** 27 de 27.
- **Recorrido de los 26 libros:** corrió entero en el PC, y cada artefacto llegó a pedirle al juego lo suyo.
- **Un revisor que no construyó nada** repasó todo. Halló nueve puntos: arreglé ocho y el otro está en «Decidido sin ti». El más serio: la prueba de los 26 libros guardaba encima de un dibujo tuyo y, con el PC conectado, habría mandado pedidos de verdad. Ahora no manda ni guarda nada, y deja todo como estaba.
- **A la vista:** miré los 26 lugares, los seis estados del cielo, el estante y Hoy.

## Qué no comprobé
- **La tablet:** fluidez, calor, batería, dos dedos e inclinación. Para medirlo, sigue `entregas/LEEME-TABLET.md`.
- **La app 0.3 abierta.** Se arma y su firma es válida; no la vi funcionando.
- **La app unida abierta** con el parche nuevo. Solo compila.
- No hice videos nuevos, como pediste. Los del 1 al 32 son de antes: no muestran el cielo ni las frases nuevas.

## Decidido sin ti
Todo se puede deshacer.
1. **El sello del Inquisidor es una llave.** El libro usa lo mismo.
2. **La brasa del Juez** es más celeste, por la bitácora.
3. **Los lugares cerrados no cambian con la hora.** Los que tienen vidrios de color se encienden y se apagan con la luz de afuera.
4. **El Vigía, el Cazador y el Filo** ya no están siempre de noche o en tormenta: siguen la hora.
5. **En el estante,** tocar el hueco devuelve el libro. El tuyo tiene el borde blanco.
6. **«Prueba corta» ahora se llama «Probar los 26 libros»** y dura unos cinco minutos.
7. La lluvia y la tormenta no tienen sonido.
8. **En mala senda, el rastro del Cazador** muestra ojos entre el pasto. Los dejé: son de criaturas al acecho y el grupo 3 ya estaba aprobado.
9. **En las salas cerradas,** con la tableta parada, el muro sigue hacia arriba. Antes quedaba una franja lisa.

## Imágenes para el celular
En `entregas/dia/`:
- `1-estante.png`, `1-estante-libro_afuera.png` y `1-estante-parada.png`
- `2-cielo.png`: el mismo lugar en seis momentos
- `3-hoy-hora_y_clima.png`
- `4-las_26_portadas.png`

## Preguntas
1. ¿Te gusta que el Vigía, el Cazador y el Filo sigan la hora, o prefieres que alguno conserve siempre su noche o su tormenta?
2. ¿Qué cielo quieres en el Nether y en el End, donde no hay sol ni lluvia?
