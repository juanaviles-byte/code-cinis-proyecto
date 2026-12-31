# Informe del mando — noche del 27-12-2026

**Resultado:** una falla encontrada y arreglada (0.3.1). Lo demás, sin cambios. La versión que queda es la **0.3.1**.

## Lo que se hizo

| Punto de `noche-27/MANDO.md` | Resultado | Clase |
| --- | --- | --- |
| 1. Mando quieto, reconocido, sin hacer nada | En el cliente de prueba y en el juego de Code (04:18 y 07:31): hueco 0, puente enlazado. Quieto no mueve nada (todo bajo las zonas muertas). Coste 0,035 a 0,06 ms por fotograma | Verificado |
| 1. Vuelve tras una pausa | No se pudo quitar el foco sin manos. Queda en el paso 5 de la prueba del usuario | Pendiente de prueba |
| 2. Dos mandos (Bluetooth y cable) | **Falla encontrada:** si el elegido no mandaba datos, el mod quedaba pegado a él. **0.3.1 (TD-016):** pasa al que sí manda datos y suelta todo. Ocho pruebas nuevas; 239 pasan | Verificado en pruebas JUnit; con dos mandos reales: pendiente (el cable del usuario solo carga) |
| 3. Botones de las actualizaciones 4, 5 y 2B | Mismas cuatro teclas de Code Cinis, todas con botón y sin choques. Rueda de órdenes por cruceta →, cambio de arma por cruceta ← | Verificado en el código y el registro |
| 4. 0.3.1 a Code | Instalada por Code con la 4 (04:16) y sigue en la 5 y la versión final | Verificado |
| 5. Prueba de dos minutos | `docs/reports/prueba-2-minutos.md` | Lista |

## Cómo volver atrás

- JAR anterior: `C:\dev\ArcaneController\build\libs\arcanecontroller-0.3.0.jar`. Con un solo mando, la 0.3.0 y la 0.3.1 se comportan igual.
- Code tiene sus respaldos de cada instalación en `Documentos\CodeCinis-respaldo`.
- La configuración no cambió en la 0.3.1.

## Lo que queda para el usuario

1. La prueba de dos minutos (cinco pasos).
2. Si alguna vez conecta el mando por cable con datos y por Bluetooth a la vez: debería quedarse con el que responde.
