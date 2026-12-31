package com.codecinis.core.viva;

import com.codecinis.core.viva.Receta.Gesto;
import com.codecinis.core.viva.Receta.Paso;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

/** Un oficio a medio hacer. Sin Minecraft: recibe gestos y dice cómo va. No se guarda: nada se gasta hasta el final. */
public final class Trabajo {
    /** NADA: ese gesto no tocaba. SIGUE: va bien dentro del paso. BIEN y TOSCO: paso hecho. */
    public enum Da { NADA, SIGUE, BIEN, TOSCO }

    public final Receta receta;
    private int paso, veces, buenos;
    private boolean torcido;
    private long desde, ultimo;
    private double anduvo;
    private final Set<Long> tocados = new HashSet<>(4);

    public Trabajo(Receta r, long ahora) {
        receta = r;
        desde = ultimo = ahora;
    }

    public boolean termino() { return paso >= receta.pasos.size(); }
    public Paso ahora() { return termino() ? null : receta.pasos.get(paso); }
    public int paso() { return paso; }
    /** 2 todo a tiempo, 1 al menos la mitad, 0 tosco. */
    public int calidad() { return buenos == receta.pasos.size() ? 2 : buenos * 2 >= receta.pasos.size() ? 1 : 0; }
    /** Un minuto sin avanzar, además de lo que pide el paso: se deja. */
    public boolean abandonado(long t) { return !termino() && t - ultimo > receta.dura * 20L + ahora().ticks; }

    private boolean es(Gesto g) { return !termino() && ahora().gesto == g; }

    private Da pasa(boolean bien, long t) {
        paso++;
        veces = 0;
        torcido = false;
        anduvo = 0;
        tocados.clear();
        desde = ultimo = t;
        if (bien) buenos++;
        return bien ? Da.BIEN : Da.TOSCO;
    }

    /** L2: pone lo que lleva en la mano, o saca lo que esperaba. */
    public Da usa(Predicate<String> enLaMano, long t) {
        if (es(Gesto.PON)) return enLaMano.test(ahora().que) ? pasa(true, t) : Da.NADA;
        if (es(Gesto.ESPERA)) {
            long van = t - desde;
            return van < ahora().ticks ? Da.NADA : pasa(van <= ahora().ticks + ahora().margen, t);
        }
        return Da.NADA;
    }

    /** R2. */
    public Da golpea(long t) {
        if (!es(Gesto.GOLPEA)) return Da.NADA;
        Paso p = ahora();
        if (veces > 0 && p.ticks > 0 && Math.abs(t - ultimo - p.ticks) > p.margen) torcido = true;
        ultimo = t;
        return ++veces >= p.veces ? pasa(!torcido, t) : Da.SIGUE;
    }

    /** R2 soltado después de tantos ticks. Si fue muy corto, se puede repetir. */
    public Da suelta(long aguanto, long t) {
        if (!es(Gesto.MANTEN) || aguanto < ahora().ticks - ahora().margen) return Da.NADA;
        return pasa(aguanto <= ahora().ticks + ahora().margen, t);
    }

    /** L2 en un bloque que sirve. Cada bloque cuenta una vez. */
    public Da toca(long pos, long t) {
        if (!es(Gesto.TOCA) || !tocados.add(pos)) return Da.NADA;
        ultimo = t;
        return tocados.size() >= ahora().veces ? pasa(true, t) : Da.SIGUE;
    }

    public Da camina(double bloques, long t) {
        if (!es(Gesto.CAMINA) || bloques <= 0) return Da.NADA;
        anduvo += bloques;
        ultimo = t;
        return anduvo >= ahora().veces ? pasa(true, t) : Da.NADA;
    }

    /** El próximo punto de SIGUE, o nulo si el paso no es ese. */
    public float[] punto() { return es(Gesto.SIGUE) ? ahora().puntos[veces] : null; }

    /** La mirada fue de un punto a otro de la cara, con R2 apretado. */
    public Da mira(double ax, double ay, double bx, double by, long t) {
        if (!es(Gesto.SIGUE)) return Da.NADA;
        float[] p = punto();
        double vx = bx - ax, vy = by - ay, l = vx * vx + vy * vy;
        double k = l == 0 ? 0 : Math.max(0, Math.min(1, ((p[0] - ax) * vx + (p[1] - ay) * vy) / l));
        double dx = ax + k * vx - p[0], dy = ay + k * vy - p[1];
        if (dx * dx + dy * dy > ahora().margen * ahora().margen) return Da.NADA;
        ultimo = t;
        return ++veces >= ahora().puntos.length ? pasa(!torcido, t) : Da.SIGUE;
    }

    /** Soltó a medio trazo: sigue donde iba, pero queda tosco. */
    public void corta() { if (es(Gesto.SIGUE) && veces > 0) torcido = true; }

    public Da hecho(Hecho h, long t) {
        if (!es(Gesto.HECHO) || ahora().hecho != h) return Da.NADA;
        ultimo = t;
        return ++veces >= ahora().veces ? pasa(true, t) : Da.SIGUE;
    }
}
