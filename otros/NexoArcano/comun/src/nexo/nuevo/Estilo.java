package nexo.nuevo;

/** Cómo se ve una misma página en cada vista: hojas de papel con sus hilos en el libro, ventana de piedra y casillas en Bloques. Los colores son los de la clase. */
public final class Estilo {
    public final boolean cubos; public int papelI, papelD, tinta, suave, acento, cuero, metal, boton, letraBoton, hilo, hiloVivo, sombra; final int[] tPapelI, tPapelD, tFondo;
    private Estilo(boolean cubos, int papelI, int papelD, int tinta, int cuero, int metal, int boton, int hilo, int hiloVivo) {
        this.cubos = cubos; this.papelI = papelI | 0xff000000; this.papelD = papelD | 0xff000000; this.tinta = tinta | 0xff000000; suave = Granos.mezcla(this.tinta, this.papelD, .30f); this.cuero = cuero | 0xff000000; this.metal = metal | 0xff000000; this.boton = boton | 0xff000000; this.hilo = hilo | 0xff000000; this.hiloVivo = hiloVivo | 0xff000000; letraBoton = 0xfffff6e2; sombra = Granos.luz(this.papelD, .62f); acento = oscuro(this.hilo, clara(this.papelD) ? .52f : 1.1f);
        tPapelI = trama(this.papelI, cubos ? 16 : 64, cubos ? .05f : .035f, 3); tPapelD = trama(this.papelD, cubos ? 16 : 64, cubos ? .05f : .035f, 5); tFondo = cubos ? ladrillo(this.cuero) : trama(this.cuero, 64, .16f, 9);
    }
    public static Estilo libro(int papelI, int papelD, int tinta, int cuero, int metal, int hilo, int hiloVivo) { if ((cuero & 0xffffff) == 0xffffff) cuero = 0x5a3a26; /* ese cuero trae su propio dibujo, sin teñir */ return new Estilo(false, papelI, papelD, tinta, cuero, metal, Granos.luz(cuero, 1.15f), hilo, hiloVivo); }
    public static Estilo cubos(int panel, int boton, int hilo, int hiloVivo) { return new Estilo(true, panel, panel, 0x2c2a28, Granos.luz(boton, .55f), 0x8a8a8a, boton, hilo, hiloVivo); }
    static boolean clara(int c) { return ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10 > 120; }
    /** El tono de la clase, llevado a una luz en la que se lee sobre el papel. */ private static int oscuro(int c, float hasta) { int l = Math.max(1, ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10); float k = 255 * hasta / 2.2f / l; return Granos.luz(c | 0xff000000, Math.min(1.6f, k)); }
    private static int[] trama(int c, int lado, float cuanto, int semilla) { int[] r = new int[lado * lado]; for (int i = 0; i < r.length; i++) { int x = i % lado, y = i / lado; r[i] = Granos.tono(Granos.tono(c, x / 3 + semilla, y, cuanto * .6f), x, y + semilla * 31, cuanto); } return r; }
    private static int[] ladrillo(int c) { int[] r = trama(c, 16, .14f, 2); for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (y % 8 == 7 || (x + (y / 8) * 8) % 16 == 15) r[y * 16 + x] = Granos.luz(c, .55f); return r; }
}
