# Para Code: la 17.4, cada criatura de su tierra

Rama `animales`. **Ya trae adentro tu 17.3 optimizada** (`5fab709`), la 17.2 y la 17.1. **Solo hay que implementarla.** Ya se probó en la nube: no repitas esas pruebas.

## Qué hacer

1. Si tienes algo sin subir, guárdalo y júntalo con esta rama. Si no, basta con bajarla.
2. Compila con `armar.sh`.
3. Abre el juego una vez, en la copia: que entre al mundo y que una vaca cerca no se vea como la de siempre.
4. Junta `animales` en `main` del Git privado y súbelo. No borres ramas.

Gasta lo mínimo: no corras la suite, no midas, no revises el código y no uses agentes. En la nube: 551 pruebas de servidor, 550 bien. La otra (`elZorroEscarbaSobreElUmbrio`) pasa sola: en la suite el zorro eligió una veta que dejó otra sala.

De tu informe se corrigió una cosa: la luna en cuevas de más de 28 bloques. Es una línea de `mundo.fsh`, en la parte del sol por las ventanas.

## Qué es, por si algo sale raro

- **La piel se pinta en cada equipo,** sobre el dibujo que esté puesto. No viene ninguna en el mod, porque las del juego no se pueden repartir. Se pinta en segundo plano y se sube de a una por tick.
- **Va como una capa encima del cuerpo de siempre,** la primera de la lista: montura, collar y manchas quedan arriba.
- **Cada criatura guarda su tierra** en sus propios datos (`codecinis_animal`). Una que ya existía toma la del lugar donde esté.
- **Los ítems tirados no guardan nada.** Solo se ven distintos: se juntan y se recogen igual.
- Nada de esto cambia vida, botín, ataque ni dónde aparecen. Las costumbres de los animales no rompen ni ponen bloques.
- Se apaga con «Mundo vivo» en Ajustes.

No publiques ni firmes.
