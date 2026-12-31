# El perfil del Lenovo

Los mismos 34 mods. **Solo cambian ajustes de quien juega:** ninguno toca reglas del mundo.

**Ya viene puesto** por `INSTALAR.cmd`.

## Lo que lleva

| Ajuste | Valor | Por qué |
| --- | --- | --- |
| Calidad de Code Cinis | `alto` | Se parte en Alta y se pasa a Máxima **después de medir** |
| Distancia de vista | 16 | Antes, 9: son tres veces más trozos de mundo |
| Distancia de simulación | 8 | La mueve un solo hilo del procesador, no la tarjeta: subirla mucho es lo que más frena. Con las aldeas de la 15 pesa más |
| Distancia de los seres | 1,5 | Se ven aldeanos y monstruos desde más lejos |
| Tope de cuadros | 140 | Para una pantalla de 144 Hz. **Si la auditoría dice otra, cambia:** 60 para una de 60, 160 para una de 165 |
| Sincronía vertical | sí | En el televisor, a 60 Hz, baja sola a 60 |
| Gráficos, nubes, hojas, viñeta | detallados | |
| Mezcla de biomas, mipmaps | 3 y 4 | |
| Dibujos | HD, 32 píxeles | La HD también sube los topes de granos |
| Embeddium, hilos de trozos | 0 | Los elige él |
| Xaero, mapa grande | 300 zonas en memoria | |

**Se dejan como vienen:** FerriteCore, ModernFix e ImmediatelyFast. Lo que apagan de fábrica está apagado por fallas conocidas:
- ModernFix `dynamic_resources` baja mucho la memoria, pero cambia cómo se cargan los modelos, y nosotros leemos los nuestros en vivo.
- ModernFix `faster_item_rendering`: su propia guía avisa de objetos invisibles o planos.
- ModernFix `deduplicate_location`: menos memoria a cambio de abrir más lento.
- FerriteCore `useSmallThreadingDetector`: su archivo avisa de caídas raras.
- ImmediatelyFast, todo lo `experimental`.

**Las partículas quedan en «todas».** «Menos» borra al azar, y dejaría conjuros a medio dibujar.

## La memoria: 4 GB

- **Medido en la nube:** la 14 ocupaba menos de 1 GB después de cada limpieza de Java. La 15 recorrió las catorce aldeas con 2,6 GB sin quedarse corta. Con la vista en 16 va a pedir más: hay que mirarlo.
- **Más no da más cuadros.** Java junta más basura antes de limpiar, y cuando limpia se demora más: se nota como un tirón.
- **Cuándo subir a 5 GB:** si en F3, arriba a la derecha, la memoria pasa del 85 % y no baja después de unos segundos. Nunca más de 6: Windows, el navegador y Code usan el resto.

Los demás argumentos los pone TLauncher. No hacen falta listas de internet.

**Sin probar:** los cuadros. La máquina de prueba dibuja con el procesador.
