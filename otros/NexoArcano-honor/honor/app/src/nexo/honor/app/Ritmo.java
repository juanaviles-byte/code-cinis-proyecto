package nexo.honor.app;

/** Cada cuánto toca él, en milisegundos. Con eso los avisos y los cambios de hoja van a su paso. Nada más sale de aquí. */
final class Ritmo {
    static final float NORMAL = 1200; float ms = NORMAL; private long antes;
    void toque(long ya) { long d = ya - antes; antes = ya; if (d >= 150 && d <= 4000) ms += (d - ms) * .08f; }
    /** 1 es normal; menos es más rápido. */ float paso() { return Math.max(.75f, Math.min(1.35f, ms / NORMAL)); }
    String nombre() { float p = paso(); return p < .85f ? "rápido" : p > 1.15f ? "pausado" : "normal"; }
    String guarda() { return "" + Math.round(ms); }
    void lee(String s) { try { float v = Float.parseFloat(s); if (v >= 150 && v <= 4000) ms = v; } catch (NumberFormatException x) { ms = NORMAL; } }
}
