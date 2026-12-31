package com.codecinis.client.libro;

import com.codecinis.CodeCinis;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Un libro abierto visto de frente, para escribir encima. Usa los mismos dibujos de hoja que el libro de cajas. Se pinta una
 * sola vez por tamaño y queda como textura: mostrarlo cuesta un par de caras y no una por celda.
 */
public final class Hojas {
    /** Celdas de alto que busca: con eso el dibujo de la hoja (44 por 56) entra casi justo. */
    private static final int ALTO = 62, BORDE = 3, GUARDADAS = 6, FONDO = 64;
    private static ResourceLocation fondo;
    private static final LinkedHashMap<String, Hoja> PINTADAS = new LinkedHashMap<>();
    private static int cuenta;

    private record Hoja(ResourceLocation textura, int ancho, int alto) { }

    private Hojas() { }

    /** Lo que se ve al fondo de un hueco: casi nada. Se repite, y siempre se busca por lugar de la pantalla. */
    public static ResourceLocation fondo() {
        if (fondo == null) {
            int[] c = new int[FONDO * FONDO];
            java.util.Arrays.fill(c, 0xFF000000);
            java.util.Random r = new java.util.Random(7);
            for (int i = 0; i < 46; i++) c[r.nextInt(c.length)] = i < 30 ? 0xFF07080D : i < 41 ? 0xFF10131F : 0xFF2A3350;
            fondo = registra("fondo", c, FONDO, FONDO);
        }
        return fondo;
    }

    private static ResourceLocation registra(String nombre, int[] c, int w, int h) {
        NativeImage im = new NativeImage(w, h, true);
        for (int i = 0; i < c.length; i++) im.setPixelRGBA(i % w, i / w, c[i] & 0xFF00FF00 | (c[i] & 0xFF) << 16 | c[i] >> 16 & 0xFF);
        ResourceLocation l = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "libro_armado/" + nombre);
        Minecraft.getInstance().getTextureManager().register(l, new DynamicTexture(im));
        return l;
    }

    static void olvida() {
        PINTADAS.values().forEach(h -> Minecraft.getInstance().getTextureManager().release(h.textura));
        PINTADAS.clear();
    }

    /** Cuántos puntos de la interfaz mide una celda para ese alto. Siempre entero: los cuadrados salen cuadrados. */
    public static int celda(int alto) {
        return Math.max(1, Math.round(alto / (float) ALTO));
    }

    /**
     * Las dos hojas abiertas. {@code lamina}: con toda su tinta y sus renglones, para mirarlas; si no, el dibujo queda
     * tenue y sin renglones, para escribir encima.
     */
    public static void dibuja(GuiGraphics g, String cual, int etapa, boolean lamina, int x, int y, int ancho, int alto) {
        JsonObject def = Library.datos(cual);
        if (def == null || ancho < 16 || alto < 16) return;
        int k = celda(alto), w = Math.max(1, ancho / k), h = Math.max(1, alto / k);
        String clave = cual + "/" + etapa + "/" + w + "x" + h + lamina;
        Hoja hoja = PINTADAS.remove(clave);
        if (hoja == null) {
            hoja = new Hoja(registra("hoja_" + cuenta++, pinta(def, etapa, lamina, w, h), w, h), w, h);
            while (PINTADAS.size() >= GUARDADAS) {
                Hoja vieja = PINTADAS.remove(PINTADAS.keySet().iterator().next());
                Minecraft.getInstance().getTextureManager().release(vieja.textura);
            }
        }
        PINTADAS.put(clave, hoja);
        for (int i = 0; i < 6; i++) cinta(g, def, i, cinta(i, x, y, ancho, alto), k);
        if (GsonHelper.getAsBoolean(def, "come", false)) {
            // Lo comido es un hueco: detrás se ve el fondo, quieto en la pantalla aunque el libro se mueva.
            int b = BORDE * k;
            g.blit(fondo(), x + b, y + b, x + b, y + b, w * k - 2 * b, h * k - 2 * b, FONDO, FONDO);
        }
        g.blit(hoja.textura, x, y, w * k, h * k, 0, 0, w, h, w, h);
    }

    /** Dónde cuelga cada cinta bajo el libro: x, y, ancho y alto. De izquierda a derecha, de 0 a 5. */
    public static int[] cinta(int i, int x, int y, int ancho, int alto) {
        int k = celda(alto);
        float[] en = {0.306F, 0.389F, 0.468F, 0.56F, 0.645F, 0.723F};
        int[] largo = {7, 9, 6, 8, 6, 7};
        return new int[] {x + Math.round(ancho * en[Mth.clamp(i, 0, 5)]) - 2 * k, y + alto / k * k - k, 4 * k, largo[Mth.clamp(i, 0, 5)] * k};
    }

    private static void cinta(GuiGraphics g, JsonObject def, int i, int[] r, int k) {
        Material m = material(def, TomoBuilder.RIBBONS[i]);
        for (int f = 0; f < r[3] / k; f++) {
            // La punta va comida: le falta un pedazo a la derecha.
            int falta = f * k >= r[3] - k ? 2 : f * k >= r[3] - 2 * k ? 1 : 0;
            g.fill(r[0], r[1] + f * k, r[0] + r[2] - falta * k, r[1] + (f + 1) * k, m.color(0, f, 3));
        }
    }

    public static int colorDeCinta(String cual, int i) {
        JsonObject def = Library.datos(cual);
        return def == null ? 0xFFFFFFFF : material(def, TomoBuilder.RIBBONS[Mth.clamp(i, 0, 5)]).color(0, 0, 3);
    }

    /** Un color suelto de los datos del libro, o el que se diga. */
    public static int color(String cual, String clave, int si) {
        JsonObject def = Library.datos(cual);
        return def == null || !def.has(clave) ? si : 0xFF000000 | Integer.parseInt(def.get(clave).getAsString().substring(1), 16);
    }

    /** Lugar para escribir en una hoja (0 izquierda, 1 derecha): x, y, ancho y alto. Deja afuera los bordes y lo comido. */
    public static int[] zona(String cual, int etapa, int lado, int x, int y, int ancho, int alto) {
        int k = celda(alto), w = ancho / k, h = alto / k, hoja = (w - 2 * BORDE) / 2, x0 = x + (BORDE + 3 + lado * hoja) * k;
        int alturas = h - 2 * BORDE - 7;
        JsonObject def = Library.datos(cual);
        if (lado == 1 && def != null && def.has("come_desde")) {
            alturas = Math.round(alturas * def.getAsJsonArray("come_desde").get(Mth.clamp(etapa, 1, 5) - 1).getAsFloat());
        }
        return new int[] {x0, y + (BORDE + 4) * k, (hoja - 6) * k, alturas * k};
    }

    private static int[] pinta(JsonObject def, int etapa, boolean lamina, int w, int h) {
        int[] c = new int[w * h];
        Map<Character, String> letras = new HashMap<>(Library.LEGEND);
        if (def.has("leyenda")) def.getAsJsonObject("leyenda").entrySet().forEach(e -> letras.put(e.getKey().charAt(0), e.getValue().getAsString()));
        Map<Character, Material> cache = new HashMap<>();
        Material papel = material(def, "pagina"), tapa = material(def, "tapa"), canto = material(def, "canto"), esquina = material(def, "esquina");
        String renglones = GsonHelper.getAsString(def, "renglones", ""), libres = GsonHelper.getAsString(def, "papeles", "");
        float tenue = GsonHelper.getAsFloat(def, "tenue", 0.4F);
        String[][] arte = {dibujo(def, "hoja_izq", etapa), dibujo(def, "hoja_der", etapa)};
        int hoja = (w - 2 * BORDE) / 2, medio = BORDE + hoja;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int bx = Math.min(x, w - 1 - x), by = Math.min(y, h - 1 - y), color;
            if (bx < BORDE - 1 || by < BORDE - 1) {
                boolean punta = bx + by < 9 && bx < 7 && by < 7;
                color = (punta ? esquina : tapa).color(x, y, 11);
                if (y == h - 1 || x == w - 1) color = mezcla(color, 0xFF000000, 0.3F);
            } else if (bx < BORDE || by < BORDE) {
                color = canto.color(x, y, 13);
                if (y > h / 2) color = mezcla(color, 0xFF000000, 0.25F);
            } else {
                int lado = x < medio ? 0 : 1, px = x - BORDE - lado * hoja, py = y - BORDE;
                color = papel.color(px, py, 5 + lado);
                String[] a = arte[lado];
                if (a != null) {
                    int aw = a[0].length(), ah = a.length, ax = px - (hoja - aw) / 2, ay = py - (h - 2 * BORDE - ah) / 2;
                    // Más allá del dibujo, lo comido sigue hasta el borde.
                    char cerca = a[Mth.clamp(ay, 0, ah - 1)].charAt(Mth.clamp(ax, 0, aw - 1));
                    char l = ax >= 0 && ay >= 0 && ax < aw && ay < ah ? cerca : cerca == 'O' || libres.indexOf(cerca) >= 0 ? cerca : '.';
                    if (l == 'O') { c[y * w + x] = 0; continue; }
                    if (l != '.' && l != ' ' && (lamina || renglones.indexOf(l) < 0)) {
                        Material m = cache.computeIfAbsent(l, q -> material(def, letras.getOrDefault(q, "")));
                        int tinta = m.glows() ? m.litColor(px, py, 5) : m.color(px, py, 5);
                        color = lamina ? tinta : mezcla(color, tinta, libres.indexOf(l) >= 0 ? 0.4F : tenue);
                    }
                }
                // La hoja se hunde hacia el lomo.
                int lomo = lado == 0 ? hoja - 1 - px : px;
                if (lomo < 3) color = mezcla(color, 0xFF000000, lomo == 0 ? 0.42F : lomo == 1 ? 0.2F : 0.08F);
            }
            c[y * w + x] = color;
        }
        return c;
    }

    /** El dibujo de esa etapa, o el que vale para todas. Nulo si el libro no trae. */
    @Nullable
    static String[] dibujo(JsonObject def, String nombre, int etapa) {
        if (!def.has("dibujos")) return null;
        JsonObject d = def.getAsJsonObject("dibujos");
        return d.has(nombre + "_" + etapa) ? Library.rows(d.get(nombre + "_" + etapa)) : d.has(nombre) ? Library.rows(d.get(nombre)) : null;
    }

    private static Material material(JsonObject def, String nombre) {
        if (def.has("materiales") && def.getAsJsonObject("materiales").has(nombre)) {
            return Material.read(def.getAsJsonObject("materiales").getAsJsonObject(nombre));
        }
        // Un libro de clase no nombra su tapa ni su esquina: se usan las comunes.
        return Library.MATERIALS.getOrDefault(nombre.equals("tapa") ? "cuero_oscuro" : nombre.equals("esquina") ? "cantonera" : nombre, Material.MISSING);
    }

    private static int mezcla(int a, int b, float t) {
        int r = 0xFF;
        for (int s = 16; s >= 0; s -= 8) r = r << 8 | Math.round(Mth.lerp(t, a >> s & 255, b >> s & 255));
        return r;
    }
}
