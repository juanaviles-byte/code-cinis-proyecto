# El actualizador: Code Cinis se actualiza desde el menú

## Para quien juega: una sola vez, en dos pasos
1. Con el juego cerrado, abre la carpeta del juego (la que tiene `mods` adentro). En `mods`, borra el archivo de Code Cinis que haya.
2. Descomprime `instalar-codecinis.zip` ahí mismo. Tienen que quedar juntas las carpetas `mods` y `codecinis`.

Listo. Desde entonces el menú avisa solo. El número de arriba a la izquierda dice qué versión tienes; al tocarlo se busca, se vuelve a la anterior o se apaga el aviso. **La carpeta `codecinis` no se borra:** ahí vive el mod.

## Para el agente de Code

### 1. Poner la ventana en el mod
| Qué | Dónde |
| --- | --- |
| 4 archivos nuevos | `parche/src/main/java` → `src/main/java`. Se registran solos |
| 1 archivo con trozos | `parche/fragmentos/BookScreen.java.txt`, 4 trozos, **después de los de Claridad**: `python3 -I trozos.py src/main/java BookScreen.java.txt` |
| 2 textos | `parche/textos.json`, en todos los idiomas |

**`mod_version`, en `gradle.properties`, tiene que subir en cada entrega** y ser de números: `7.1`, `7.2`… Hoy dice `0.1.0`. De ahí sale todo: con el mismo número no hay actualización.

No toca la red del mod ni sus datos. Sin cargador, o en desarrollo, la ventana no aparece y nada cambia.

### 2. Qué JAR se publica
**El de `build/libs`, hecho con `gradlew build`** (no con `gradlew jar` solo). Los nombres de Minecraft de un JAR de desarrollo no existen en un juego instalado: se cae al abrir. Los JAR armados en la nube (`revisor/todo/todo.jar`, `comun/*-dev.jar`) son de desarrollo; si hubiera que usar uno, `reofusca.sh DESARROLLO.jar JUGAR.jar`. `Renombra` hace el camino contrario (de juego a desarrollo): no sirve para esto. `publica.sh` rechaza el equivocado.

### 3. Una sola vez, con el autor
1. **Espacio en GitHub, público:** `juanaviles-byte/code-cinis`, rama `main`, carpeta `pruebas/`. Archivos sueltos, **no una publicación («release»):** esas saltan a otro sitio y el cargador no sigue saltos a otro sitio. La dirección, con la barra al final:
   `https://raw.githubusercontent.com/juanaviles-byte/code-cinis/main/pruebas/`
2. **La llave la genera el autor en su PC:** `bash llave-nueva.sh`. La privada queda en `~/.codecinis/llave-privada.pem`. No se copia al proyecto, a GitHub ni a un chat; el autor guarda un respaldo. La orden muestra solo la pública.
3. **Sellar el cargador:** `bash sella.sh https://raw.githubusercontent.com/juanaviles-byte/code-cinis/main/pruebas/ LLAVE_PUBLICA`. Deja `codecinis-cargador.jar`. Guardarlo: es el que va en los dos PC y no vuelve a cambiar. El que viene en `entrega/`, «sin-sellar», no acepta ninguna versión.

Si se pierde la llave o cambia la dirección, hay que sellar otro cargador y ponerlo a mano en los dos PC.

### 4. Cada versión
```
CODECINIS_CARGADOR=codecinis-cargador.jar bash publica.sh build/libs/codecinis-7.2.jar notas.txt salida-de-las-pruebas.log code-cinis/pruebas
```
- `notas.txt`: una a tres líneas, 60 letras cada una, **sin clases ocultas ni secretos**. Con `RESERVADAS=lista.txt` lo revisa solo.
- El registro es el de `runGameTestServer`: tiene que decir que pasaron todas.
- `DATOS=2` (después 3, 4…) solo si cambia lo que se guarda en los mundos. Con eso, antes de abrir cada mundo se copia lo nuestro en `codecinis/versiones/copias`.
- La carpeta es siempre la misma, `pruebas/` del espacio: de ahí sale el parche chico desde la versión anterior. Deja también un `.gitattributes`: súbelo, evita que git cambie la firma.

No sube nada. Al subir, con permiso del autor, **en dos envíos:** primero el JAR, el `.parche` y `.gitattributes`; después, solo `indice-pruebas.txt`. `instalar-codecinis.zip` no hace falta ahí.

**La dirección tarda unos cinco minutos en mostrar un cambio.** Nada se daña mientras tanto:
| Qué ve el juego | Qué pasa |
| --- | --- |
| El índice de antes | «Estás al día». Nunca baja de versión ni toca la que ya está lista |
| El índice nuevo, pero el JAR todavía no | «No se pudo bajar». Sigue con la que tiene; «Reintentar» en unos minutos |
| Un JAR distinto con el mismo nombre | Se descarta por la huella |

**Nunca subir dos JAR distintos con el mismo número:** se corrige con el número siguiente. Dejar en `pruebas/` al menos los dos últimos.

## Cómo se comporta
- Un JAR de Code Cinis en `mods`: lo dice en el menú. Si es más viejo, se usa el guardado; si es igual o más nuevo, manda ese y no hay actualizaciones. Nunca los dos. Sirve para probar un JAR a mano.
- Dos cierres seguidos antes del menú: vuelve a la anterior y no la ofrece de nuevo. Cuenta también si la caída fue por otro mod.
- Sin ninguna versión que sirva, el juego se detiene y dice qué copiar: abrir un mundo sin el mod le borraría lo suyo.
- Versiones distintas: lo ve quien entra a la partida, al volver al menú. Quien la abrió no recibe aviso.
- Todo lo del cargador vive en `codecinis/versiones`.

## Probar
- `bash pruebas/corre.sh`: la lógica, sin el juego, medio minuto. Último resultado en `pruebas/resultado.txt`: 36 de 36.
- `taller/guia/corre.sh`: un juego de verdad pasa de 7.1 a 7.2 con los archivos sueltos en un servidor HTTP común y la misma forma de dirección.
- `taller/banco-real.sh` arma un Forge 47.4.28 con nombres de juego instalado, sin internet; `taller/prepara.sh` publica 7.1 a 7.3 con una llave que solo vive en `taller`. **La carpeta `taller` no se entrega.**
