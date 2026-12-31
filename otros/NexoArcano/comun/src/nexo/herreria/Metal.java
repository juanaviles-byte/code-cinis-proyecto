package nexo.herreria;

/** Cómo se ve cada material de «Aleacion»: su nombre y sus tres tonos, sacados de las láminas. No cambia ninguna cuenta. */
public final class Metal {
    public static final String[] NOMBRE = {"Hierro", "Cobre", "Oro", "Netherita", "Diamante", "Cuarzo", "Amatista", "Hueso", "Madera", "Cuero", "Cinisita", "Vigilita", "Umbrío", "Ámbar de Raíz", "Fulgurio", "Resonita", "Gravita", "Azogue", "Verdacero", "Nubarita", "Vacuita", "Rencorio"};
    /** Cuerpo, canto con luz y canto en sombra. */
    private static final int[][] TONO = {{0x838b95, 0xbec6d0, 0x565e68}, {0xcb793d, 0xecaa6e, 0x854f28}, {0xe8b23a, 0xffe08a, 0x9a6a1c}, {0x4e484c, 0x827a7e, 0x2c282a}, {0x58d0ca, 0xc4fff8, 0x2a8884}, {0xe2dad0, 0xffffff, 0xa89c90}, {0x8a5cc8, 0xcfa8f4, 0x553488}, {0xdad2b0, 0xf8f4de, 0x9c9474}, {0x714e32, 0x966a46, 0x4a3220}, {0x7e5232, 0xb07a50, 0x54361f},
        {0xd16c27, 0xff9737, 0x8a4418}, {0xc3cbd3, 0xfffff0, 0x818993}, {0x3e3058, 0x9e5cf0, 0x2a2044}, {0xbf7d2b, 0xffce6e, 0x794f1b}, {0xeacb57, 0xffee96, 0xa08430}, {0xa574dd, 0xd6b2ff, 0x74509e}, {0x605873, 0x8c82aa, 0x443e54}, {0xb1bdcb, 0xeef6ff, 0x7e8894}, {0x639b63, 0xa8dc8c, 0x426c42}, {0xd5e6f4, 0xffffff, 0x9cacba}, {0x3b2d5e, 0x9660e6, 0x241a3c}, {0x9b3533, 0xf06e50, 0x662020}};
    private Metal() { }

    public static int tono(int material, int cual) { return TONO[material][cual]; }
    /** Metal frío en un punto de la hoja. «canto» es 1 donde da la luz, -1 en la sombra y 0 adentro. */
    public static int frio(int material, int x, int y, int canto) {
        int[] t = TONO[material]; if (canto > 0) return t[1]; if (canto < 0) return t[2]; float a = azar(x, y); return a > .955f ? mezcla(t[0], t[1], .7f) : luz(t[0], .87f + .24f * a);
    }
    /** Metal al rojo: más claro por dentro que en las orillas. */
    public static int rojo(int x, int y, int canto) { float a = azar(x, y); return canto > 0 ? 0xffd070 : canto < 0 ? 0xb8340a : mezcla(0xf2560f, 0xff9426, a); }
    /** El molde vacío: lo hondo, con un poco del metal que lo espera. */
    public static int hueco(int material, int x, int y, int canto) { int c = canto > 0 ? 0x0e0c10 : canto < 0 ? 0x6a5c4c : luz(0x241f22, .85f + .3f * azar(x, y)); return material < 0 ? c : mezcla(c, frio(material, x, y, canto), canto == 0 ? .52f : .3f); }

    public static int mezcla(int a, int b, float t) { int c = 0; for (int s = 0; s < 24; s += 8) c |= Math.round((a >> s & 255) * (1 - t) + (b >> s & 255) * t) << s; return c; }
    public static int luz(int c, float l) { int r = 0; for (int s = 0; s < 24; s += 8) r |= Math.min(255, Math.round((c >> s & 255) * l)) << s; return r; }
    /** Siempre el mismo azar para el mismo punto: el grano del metal no tiembla. */
    public static float azar(int x, int y) { int h = x * 374761393 + y * 668265263 + 83 * 1274126177; h = (h ^ h >>> 13) * 1274126177; return ((h ^ h >>> 16) & 0xffff) / 65536f; }
}
