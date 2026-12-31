# Code Cinis en el Lenovo, desde cero

**Se parte de cero.** Nada depende de otro computador: el juego con sus mods, la 15 y el proyecto vienen completos.

- **(Tú)** son pasos con las manos. **(Agente)** los hace Code: tú le dices «haz la parte 5».

| Parte | Qué | Quién |
| --- | --- | --- |
| 1 | Dejar el Lenovo al día y revisarlo | Tú |
| 2 | Instalar el juego con la 15 | Tú |
| 3 | Que use la tarjeta NVIDIA | Tú |
| 4 | El mando y la primera partida | Tú |
| 5 | El proyecto y sus herramientas | Agente |
| 6 | Medir y ajustar | Agente |

## 1. Dejar el Lenovo al día (Tú)
1. **Enchúfalo a la corriente.** Con batería rinde mucho menos.
2. **Configuración, Windows Update:** repite hasta que no quede nada. Reinicia.
3. Abre **Lenovo Vantage** y pon al día lo que ofrezca.
4. Instala el controlador de la tarjeta con la **NVIDIA App**, de nvidia.com. Reinicia.
5. **OneDrive:** si pregunta si quieres respaldar tus carpetas, di que no.
6. Doble clic en **`AUDITAR.cmd`**. Deja `AUDITORIA-LENOVO.txt` en el Escritorio: mándalo por el chat. No cambia nada ni anota claves.

## 2. Instalar el juego (Tú)
1. En **TLauncher**, que ya está instalado, crea un paquete de mods propio: nombre **`CodeCinisPrueba`**, Minecraft **1.20.1**, **Forge 47.4.28**. Si esa no aparece, sirve otra que empiece con 47.4.
2. Ábrelo una vez hasta el menú. Ciérralo, y cierra TLauncher.
3. Descomprime **`CodeCinis-15-Lenovo.zip`** en una carpeta cualquiera y haz doble clic en **`INSTALAR.cmd`**. Tiene que terminar en **TODO BIEN**. No borra nada: lo que encuentre queda apartado al lado.
4. En TLauncher, memoria: **4096 MB**.
5. Abre el juego. Arriba a la izquierda tiene que decir **Code Cinis 15.0**.

Vienen dos partidas: **Prueba**, una sala con todo a mano, y **Para comenzar**, supervivencia desde cero. Las dos te dan tu clase. La primera vez, un mod pregunta cómo quieres ver a los aldeanos: Moderno o Fantasía.

## 3. Que use la tarjeta NVIDIA (Tú)
Es lo más importante. El Lenovo tiene dos tarjetas y Windows a veces elige la chica.

1. Con Minecraft abierto en el menú: **Ctrl + Mayús + Esc**, pestaña **Detalles**. Busca `javaw.exe` (o `java.exe`), botón derecho, **Abrir ubicación del archivo**. Copia esa ruta. Cierra Minecraft.
2. **Configuración, Sistema, Pantalla, Gráficos, Agregar una aplicación de escritorio.** Elige ese `javaw.exe`, y en **Preferencia de GPU**, **Alto rendimiento**.
3. Entra a un mundo y aprieta **F3**. A la derecha tiene que decir **NVIDIA GeForce RTX 4060**.

**Energía:** siempre con su cargador, y **Fn + Q** en modo **Rendimiento**.

## 4. El mando y la primera partida (Tú)
1. DualShock 4 por Bluetooth: mantén **Share** y **PS** hasta que parpadee rápido, y agrégalo en Windows como *Wireless Controller*.
2. Préndelo **antes** de abrir el juego. No instales DS4Windows ni abras Steam.
3. Juega un rato en «Para comenzar». Las aldeas nuevas están en ese mundo desde el principio.

## 5. El proyecto (Agente)
Todo está en `PARA-CODE.md`.

## 6. Medir y ajustar (Agente)
Enchufado, en modo Rendimiento, sin tope de cuadros ni sincronía vertical, y sin nada más abierto. Con el juego en marcha y F3 a la vista:
```
powershell -ExecutionPolicy Bypass -File .\5-mide.ps1 -Nombre aldea-alta -Segundos 60
```
Lugares: la aldea de día y de noche, el hongal de noche, una cueva y el Nether, en Normal, Alta y Máxima. Queda en `Medidas`, en el Escritorio.

**Si en Máxima lo más bajo pasa de 100 cuadros, se queda en Máxima.** Si no, en Alta. Si la tarjeta queda holgada y aun así faltan cuadros, se baja la distancia de vista o de simulación, no la calidad.

---

## La llave (una sola vez)
Es la firma que hace que tu juego acepte las versiones nuevas. Code la crea en el Lenovo, en `.codecinis`, dentro de tu carpeta de usuario. **Cópiala ese mismo día a un pendrive** y guárdalo. Nunca va por chat, correo, nube ni Git.

Desde ahí las versiones vuelven a llegar solas al menú. **El segundo jugador instala una vez a mano:** su juego anterior no reconoce la firma nueva.
