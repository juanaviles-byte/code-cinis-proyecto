# La mesa de mando

Lo que solo hace la clase 3: estudiar un lugar en el tablero y mandar gente. Aprobado por el autor el 31-12-2026 (opción C: se manda en la mesa y, si hay alguien cerca, la gente se mueve de verdad).

## Cómo se juega

- **El tablero es el lugar real,** visto desde arriba: nueve por nueve casillas de siete bloques.
- **Se da una orden a cada grupo y se da la voz.** Los dos lados se mueven a la vez. Una batalla dura unas once jornadas, y dieciséis como mucho.
- **Tres puestos.** Quien tiene más suma cada jornada; con diez, se queda con el lugar. Quedarse quieto pierde.
- **Tres posturas:** ir a buscar, aguantar y ceder. Ceder se aprende en Llama.
- **Solo se ve lo que ve la propia gente.** Lo demás es un signo de pregunta donde estaban antes. El libro sugiere hasta dos cosas que parecen estar haciendo; nunca lee la orden del otro.
- **Provisiones:** un grupo rodeado dos jornadas pelea peor.

| Pieza | Es | Se mueve | Le gana a |
| --- | --- | --- | --- |
| Peón | Guardia | Un paso | Jinetes |
| Torre | Escudos | Dos, derecho | Aguanta más que nadie |
| Alfil | Arqueros | Dos, en diagonal; pega a dos | Escudos |
| Caballo | Jinetes | Salta en L, también el agua | Arqueros |
| Dama | Capitana | Tres, a todos lados | A casi todos |
| Rey | A quien se cuida | Un paso | Si cae, se acaba |

## De dónde sale

- **La gente es de la aldea.** Salen de cuatro a nueve grupos según rango, respaldo y seguridad. Un trato con quien decide suma dos por cuatro días.
- **Una banda viene por causas:** más donde se rompió la palabra, se lastimó gente o nadie cuida la noche. La primera llega pronto; después hay tres días de descanso.
- **Si nadie manda,** al otro día la aldea se las arregla sola, y puede salir mal.
- **Maniobras:** el lugar donde uno está, con gente imaginaria y sin consecuencias.
- **El otro aprende:** al principio se equivoca mucho, y menos con cada batalla ganada.

## Lo que no hace

No muere nadie: el que cae vuelve en dos o tres días. No rompe ni pone bloques, no quita nada del jugador y no carga terreno. Cualquier jugador puede ayudar a pie, una vez por jornada; mandar, solo la clase 3.

## Dónde está

`core/guerra` (reglas, sin Minecraft, con `BatallaTest`), `canciller/{Mando,Campo,Tropa}`, `client/canciller/{MesaMando,VistaMando,DibujoTropa}`, `tools/guerra/{dibujos,textos}.py`. Se guarda en `data/codecinis_guerra.dat`.

En un equipo chico (calidad Ligera) se dibuja una persona por grupo en vez de tres.

## Falta

El mando físico, dos jugadores, medir en un equipo chico y ajustar la dificultad jugando.
