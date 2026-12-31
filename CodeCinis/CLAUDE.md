# Code Cinis: guía para Code

Mod de rol para Minecraft 1.20.1, Forge 47.4.28, Java 17. `modId` `codecinis`, paquete `com.codecinis`. Habla con el autor en español simple.

**Este Git parte el 30-12-2026 con la 15 completa:** 725 clases y todos sus datos. No hay historial anterior. **Es privado y nunca se hace público.**

## Qué manda
1. `docs/code-cinis-bitacora.md`: lo decidido. 2. `CODE_CINIS_MANIFIESTO.md`: las reglas. 3. Los demás de `docs/`: textos del autor; no se editan.

## Reglas firmes
- No borrar nada del autor: mundos, código, historial.
- Al espacio público solo va lo que deja `tools/publicar`, y con su sí. Lo demás se queda en este Git privado.
- La llave privada vive solo en `~/.codecinis`. No se abre, no se muestra, no se copia.
- Las clases ocultas, la máscara, el pulso y los logros reservados no se nombran en notas, informes generales ni al segundo jugador.
- Un JAR para jugar sale siempre de `bash armar.sh`.
- En el servidor, `mas/Cargado` en vez de `isLoaded`, `hasChunk` o `hasChunksAt`.
- Los encargos se guardan por su número: los nuevos van al final de `encargos.txt`.
- No decir que algo funciona sin comprobarlo.

## El equipo
Lenovo LOQ 15IRH8: i7 de 13ª, RTX 4060, 16 GB. Cabe un Minecraft y una compilación a la vez; dos Minecraft, no. Mientras se mide, nada más abierto. 

## Órdenes
```
bash tools/libs.sh            una vez: trae del juego los cuatro mods para compilar
bash armar.sh                 el JAR que se juega, en build/versiones
bash tools/pruebas.sh         pruebas sin juego, en pruebas.log (pasan 246 de 261; lo conocido está en tools/publicar/conocidas.txt)
./gradlew runGameTestServer   pruebas dentro del servidor (src/humo: 533, al día el 31-12, corren con los niveles apagados; unos 10 minutos. Rara vez falla alguna por azar: repetir)
```
La primera vez, Gradle baja varios GB. Hace falta Java 17 (Microsoft OpenJDK), Git Bash y Python 3.
