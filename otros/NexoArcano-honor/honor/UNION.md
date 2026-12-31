# Notas para la unión

## Archivos comunes que toqué

Solo la costura viva, igual a la de la tablet: `bloques/.../Brasa.java`, `bloques/.../Interfaz.java`, `motor/.../Costura.java`, `motor/.../Escena.java`, `vista/.../VerCostura.java`. Todo lo demás está en `honor/`.

La app de siempre se copia al armar y se adapta con `app/adapta.py`. El original no cambia.

## Pedidos nuevos, como propuesta

El juego todavía no los conoce. Se prueban con el juego de prueba.

| Clave | Datos |
| --- | --- |
| `injertar` | 9 bytes: 5 en cero y los 4 hongos (cabeza, torso, brazos, piernas) |
| `mezclar` | 1 byte: el que manda × 6 + el que acompaña; después, el nombre |
| `pintar` | 7 bytes: esbirro, parte y gotas de los 9 colores (4 bits cada uno; el último color, en su propio byte) |
| `conjurar` | 1 byte: 0 Chispa, 1 Candil |
| `guardar_esbirro`, `traer_esbirro` | 1 byte: cuál |
| `cuidar` | 2 bytes: cuál, y cómo está. Dos bits por necesidad, desde el más bajo: comida, agua, compañía, descanso. 0 descuidado, 1 normal, 2 bien |

Estados que el teléfono entiende: `herencia=nace;cayó` (lugares en la lista de la colonia; va al álbum), `brasa=0.73` y `vida-0=80` (también 1 y 2).

## Lo que decidí solo

- La clase se llama `maestro_fungico` dentro de la app. Se crea al armar y no entra en la app de la tablet.
- La app se llama «Nexo Fúngico», con paquete `app.nexoarcano.honor` y llave propia.
- Los injertos se ven sobre el cuerpo del recién nacido.
- «Vivos: n de 3». Los demás esperan en el vivero.
- Sin PC, el carácter sale de la hora, de cuántos hay, de si el teléfono está quieto y de si hubo combate hace poco.

## Agregado en la 1.1

- **Amistades:** en la app son de práctica. Dos esbirros que comen juntos en tres días distintos se hacen amigos; dos mandones, no. Con el PC unido la app no las cuenta: las tendrá que mandar el juego. La cifra de tres días es provisoria.
- **Brasa:** cuando el juego la manda, la app ya no la mueve sola, aunque se corte el vínculo. El juego debe repetir sus estados cada vez que se une.
- **Ritmo:** se guarda solo en el teléfono y no se envía.

## Agregado en la 1.2: cuidar la colonia

- **Pedido propuesto `cuidar`.** Se manda al unirse y cada vez que cambia el estado de uno. Nunca lleva números. Si el juego no lo conoce, la app sigue igual.
- **Lo que haría el juego** (aprobado el 26-12-2026; el punto normal no da ni quita nada):

| Necesidad | Bien | Descuidado |
| --- | --- | --- |
| Comida | aguanta 15 % más | aguanta 15 % menos y picotea lo que cosecha |
| Agua | sus esporas curan un poco más | se esconde antes en las peleas |
| Compañía | acude al instante y ayuda a su amigo | tarda un segundo en hacer caso |
| Descanso | pega 10 % más rápido | pega 15 % más lento y bosteza |

- Los costos no se acumulan. Tras tres días sin entrar, el primer cuidado deja a cada uno en el punto normal.
- **Cifras que puse yo:** los pasos de amistad piden 1, 3, 5 y 8 días de cuidados distintos; sobre 85 ya no quiere más; el gusto de comida sale de su hongo y su carácter.
- El panel con el carácter del elegido salió de la colonia para dar lugar a las casillas del cuidado. El carácter sigue en su nombre y completo en su ficha.

## 1.3: reglas comunes copiadas sin cambios (27‑12)
- `comun/src/nexo/micelio/` y `comun/src/nexo/herreria/` vienen de `para-honor-3/piezas.zip`, iguales byte a byte. Si la rama principal ya las tiene, manda la suya.
- `honor/clase/libro-vivo.json`: el libro de la clase, solo de esta edición.
- Pedidos nuevos: `entrenar`, `encargar` y `sembrar_esbirro`, con los bytes de `pedidos.md`. `sembrar_esbirro` reemplaza a `injertar` en la cama.
- Propuesta de lo que cuenta el juego (no está en `pedidos.md`): `vivero=cosas;macetas`, `siembra-MACETA=minutos` (0 es que brotó), `etapa-CUÁL=etapa;lecciones;rama`, `encargo-CUÁL=tipo;minutos`, `vuelve-CUÁL=tipo;cuántas;cómo;extra`.
