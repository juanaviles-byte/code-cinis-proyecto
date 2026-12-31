package com.codecinis.client.xp;

/**
 * Lo que la barra de experiencia muestra en cada momento, sin pantalla ni juego. Recibe el nivel y el avance que el juego
 * ya tiene y nunca los cambia. Se mueve solo cuando cambian: a los tres segundos queda quieta, con lo destapado igual a
 * la verdad, y desde ahí no gasta nada.
 */
public final class XpState {
    private XpGrains grains;
    private boolean known;
    private int level;
    private int target;
    private int quiet = XpMath.REST_TICKS;
    private int gesture = -1;
    private int age;

    /** La materia de la clase que se lleva: el renglón de su dibujo. Al cambiar de clase, los granos en el aire se sueltan. */
    public void material(String line) {
        grains = new XpGrains(line, target);
    }

    /** Olvida lo que mostraba: la próxima vez parte de la verdad, sin moverse. */
    public void forget() {
        known = false;
        quiet = XpMath.REST_TICKS;
        gesture = -1;
    }

    /** Una vez por tick, con lo que el juego dice: el nivel y el avance hacia el siguiente, de 0 a 1. */
    public void tick(int levelNow, float progress) {
        if (grains == null) {
            return;
        }
        int now = XpMath.columns(progress);
        if (!known) {
            known = true;
            level = levelNow;
            target = now;
            grains.reset(now);
            quiet = XpMath.REST_TICKS;
            gesture = -1;
            return;
        }
        boolean up = levelNow > level;
        boolean down = levelNow < level;
        boolean changed = up || down || now != target;
        level = levelNow;
        target = now;
        if (changed) {
            quiet = 0;
            if (up && gesture < 0) {
                // Sube de nivel: la barra llena hace su gesto y después parte de nuevo.
                gesture = 0;
                grains.finish();
            } else if (gesture < 0) {
                if (down && now == grains.front() && !grains.moving()) {
                    // Se pagaron niveles y el avance quedó igual: lo destapado no cambia, pero algo se fue.
                    grains.shed(XpMath.ROWS);
                } else {
                    grains.aim(now);
                }
            }
        }
        if (gesture >= 0) {
            age++;
            if (++gesture >= XpMath.GESTURE_TICKS) {
                gesture = -1;
                quiet = 0;
                grains.reset(0);
                grains.aim(target);
            }
        } else if (!changed && quiet < XpMath.REST_TICKS) {
            age++;
            if (++quiet >= XpMath.REST_TICKS) {
                grains.finish();
            }
        }
    }

    /** Un paso de los granos. La pantalla lo llama tantas veces por segundo como pida la materia; quieta no hace nada. */
    public void step() {
        if (grains != null && gesture < 0 && quiet < XpMath.REST_TICKS) {
            grains.step();
        }
    }

    /** Si está quieta: entonces no hay nada que mover ni que volver a pintar. */
    public boolean resting() {
        return gesture < 0 && quiet >= XpMath.REST_TICKS;
    }

    /** Cuántas columnas del dibujo se ven. Durante el gesto de subir de nivel, todas. */
    public int shown() {
        return grains == null ? 0 : gesture >= 0 ? XpMath.COLUMNS : grains.front();
    }

    /** Cuántas columnas debe mostrar al quedar quieta: la verdad. */
    public int target() {
        return target;
    }

    /** Ticks que lleva el gesto de subir de nivel, o -1 si no hay. */
    public int gesture() {
        return gesture;
    }

    /** Ticks que se ha movido en total: con eso avanza el dibujo mientras se mueve, y se detiene con ella. */
    public int age() {
        return age;
    }

    public XpGrains grains() {
        return grains;
    }
}
