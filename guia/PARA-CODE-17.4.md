# Para Code: la 17.4, cada criatura de su tierra

Rama `animales`. Sale de `luz-4060` (`d7c9395`) y trae todo lo anterior. **Solo hay que integrarla.** Ya se probó en la nube: no repitas esas pruebas.

## Qué hacer

1. Guarda lo que tengas a medias y junta: `git merge origin/animales`. Casi todo son archivos nuevos, en `core/animales`, `animales` y `client/animales`. Toca además, en pocas líneas: `CodeCinis.java`, `client/vivo/Estados.java`, `client/monstruos/VistaMonstruos.java`, `novedades.txt`, `gradle.properties` y la bitácora. No toca `luces` ni los sombreadores. Si chocan `gradle.properties` o la bitácora, vale lo de esta rama.
2. Compila con `armar.sh`.
3. Abre el juego una vez, en la copia: que entre al mundo y que una vaca cerca no se vea como la de siempre. Nada más.
4. Sigue con lo tuyo. Tus medidas de la luz conviene sacarlas **con esto ya puesto**.

## Qué es, por si algo sale raro

- **La piel se pinta en cada equipo,** sobre el dibujo que esté puesto. No viene ninguna en el mod, porque las del juego no se pueden repartir. Se pinta en segundo plano y se sube de a una por tick.
- **Va como una capa encima del cuerpo de siempre,** la primera de la lista: montura, collar y manchas quedan arriba.
- **Cada criatura guarda su tierra** en sus propios datos (`codecinis_animal`). Una que ya existía toma la del lugar donde esté.
- **Los ítems tirados no guardan nada.** Solo se ven distintos: se juntan y se recogen igual.
- Nada de esto cambia vida, botín, ataque ni dónde aparecen. Las costumbres de los animales no rompen ni ponen bloques.
- Se apaga con «Mundo vivo» en Ajustes.

No publiques ni firmes.
