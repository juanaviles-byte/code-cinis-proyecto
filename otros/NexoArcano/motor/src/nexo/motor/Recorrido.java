package nexo.motor;

import java.util.*;

/** La prueba de todos los libros: los abre uno por uno, pasa una hoja y juega su gesto, sin que nadie toque la tablet. Aquí solo está lo que se hace; quien dibuja cuenta los cuadros. */
public final class Recorrido {
    private final List<String> ids; private int k; private float t, queda; private Guion gesto; private boolean dedo, /** El escudo y la fragua responden a un compás: apurarlos los echa a perder. */ ritmo; /** Cuánto se apura el dedo. El camino y el incienso, si van muy rápido, no alcanzan a terminar. */ private float prisa; private int pide; /** Los gestos que llegaron al final y pidieron algo al juego. */ public int pedidos; /** Para probar: cada dedo termina cortado por Android. */ public boolean corta;
    /** Cuánto se mira el final de cada gesto, en segundos. Así todos los libros caben en cinco minutos. */ private static final float FINAL = .3f;
    public Recorrido(Collection<Aspecto> libros) { ids = new ArrayList<>(); for (Aspecto a : libros) ids.add(a.id); }
    public int cuantos() { return ids.size(); } /** Cuál va, desde 0. */ public int va() { return k; } public String libro() { return ids.get(Math.min(k, ids.size() - 1)); }
    /** No cuenta el primer instante, en que el libro se viste. */ public boolean mide() { return gesto != null && t > .8f; }
    /** Más o menos cuántos minutos dura entero. */ public int minutos() { return Math.round(ids.size() * 10.5f / 60); }
    /** Lo llama quien contesta los pedidos. */ public void pidio() { if (pide++ == 0) pedidos++; }
    /** Un paso. Falso cuando terminó todos los libros. */
    public boolean paso(Escena e, float dt, float asp) {
        if (k >= ids.size()) return false; if (gesto == null) { e.cancelar(); e.abrir(true); e.vestir(ids.get(k)); e.saltar(Escena.PORTADA); pide = 0; t = 0; queda = FINAL; String que = guion(e.libro(ids.get(k)).gesto); ritmo = que.equals("escudo") || que.equals("forja") || que.equals("trazo_corto"); prisa = que.equals("camino") || que.equals("incienso") ? 1.2f : 1.75f; gesto = new Guion(que); gesto.corta = corta; } t += dt; float g = gesto.hora();
        if (g < 2.4f && t > .8f && t < 1.3f) { float[] d = e.enPantalla(16.4f - (t - .8f) * 56, 2.4f, 2, asp); if (dedo) e.dedoMueve(d[0], d[1], asp); else { e.mirarPagina(1); e.dedoAbajo(d[0], d[1], asp); dedo = true; } } else if (dedo) { e.dedoArriba(); dedo = false; } // una hoja con el dedo mientras el libro se viste
        // la espera del comienzo se acorta; si una hoja va en camino, el gesto la espera; el paso de la hoja va casi a su ritmo; el dedo, apenas más rápido que en los videos
        boolean sigue = gesto.paso(e, g > 2 && g < 2.6f && (dedo || !e.listo()) ? 0 : dt * (g < 2 ? 4 : g < 5.1f ? 1.1f : ritmo ? 1 : prisa), asp); if (pide > 0) queda -= dt; if (!sigue || queda <= 0) { if (sigue) e.cancelar(); gesto = null; k++; } return k < ids.size();
    }
    /** Cada libro juega su gesto; el que no tiene clase dibuja un trazo. */ static String guion(String g) { return g == null || g.isEmpty() ? "trazo_corto" : g.equals("umbral") ? "camino" : g; }
    /** Suelta todo si se corta a medias. */ public void suelta(Escena e) { e.cancelar(); dedo = false; e.abrir(true); }
}
