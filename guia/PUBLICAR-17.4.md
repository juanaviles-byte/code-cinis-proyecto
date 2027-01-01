# Para Code: publicar la 17.4

El autor dijo «publica» el 01-01-2027, para todos. Sale una sola versión, la **17.4**, que trae adentro 17.1, 17.2 y 17.3. Reemplaza a la 17.0.

1. Baja `main`. Del mod no cambió nada desde tu último informe: solo la prueba del zorro, las notas y esta guía.
2. `bash armar.sh`.
3. Corre `runGameTestServer` una vez, en segundo plano y con la salida a `pruebas.log`. Mira solo la última línea: tiene que decir que pasaron todas. Si falla alguna, **para y avisa**; no cambies el publicador ni el registro.
4. Publica igual que la 17.0 (`HECHO.md`, «Publicada: la 17.0»), con `DATOS=5`, `tools/publicar/notas.txt` y la misma carpeta `publicado`, para que salga el parche desde la 17.0.
5. Sube a `juanaviles-byte/code-cinis` en dos envíos: primero el JAR y el parche, después el índice. **Solo lo de la carpeta `publicado`.** Nada de mods ajenos, ni la llave, ni el ZIP de la edición de una sola clase.
6. Baja lo subido y compara la huella con la firmada.
7. Anótalo en `HECHO.md` y sube `main` del Git privado.

Los mundos no se tocan: el juego copia lo nuestro antes de abrir cada uno, porque sube `datos`.

**Si algo sale mal después de subir el índice,** vuelve a poner el índice de la 17.0 y avisa. No borres versiones.

Gasta lo mínimo: sin revisar código y sin agentes.
