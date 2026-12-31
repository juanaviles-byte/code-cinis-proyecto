package com.codecinis.client.interfaz;

import com.codecinis.CodeCinis;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.io.InputStream;
import java.io.Reader;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

/**
 * El dibujo de una clase: una imagen y un archivo de datos, con el mismo nombre. En la memoria hay una sola hoja, la que se usa.
 * Lo que vive el jugador se pinta sobre ella solo cuando cambia; después, dibujarla es una sola orden a la gráfica.
 */
final class Hoja {
    static final int ANCHO = 256, ALTO = 582;
    /** La barra dentro de la hoja: 228 por 46, con la esquina de la barra de verdad en (16, 24). */
    static final int BARRA_W = 228, BARRA_H = 46, BX = 16, BY = 24;
    static final int BROCHE_Y = 46, BROCHE_W = 30, BROCHE_H = 34, MANO_X = 32, MANO_Y = 46, MANO = 22;
    /** El inventario: 228 por 200, con la esquina de la ventana en (16, 26). */
    static final int INV_Y = 82, INV_W = 228, INV_H = 200, IX = 16, IY = 26;
    static final int FONDO_Y = 282, FONDO_W = 138, FONDO_H = 96, LIBRO_Y = 380;
    static final String SIN = "sin";

    private static final Map<Integer, String> LISTA = new HashMap<>();
    static int[] menu = new int[0];
    private static final Set<String> MALAS = new HashSet<>();
    private static final Map<Integer, int[][]> ADORNOS = new HashMap<>();
    @Nullable private static Hoja puesta;
    /** Las grietas y el gasto, iguales para todas. Rojo: ceniza; verde: hueco; azul: grieta. */
    @Nullable private static int[] gasto;

    final String id;
    final ResourceLocation lugar;
    final DynamicTexture textura;
    private final int[] barra, inventario;
    /** Los colores de sus partículas, en RRGGBB. */
    final int[] granos;
    private final int luz, aprieta;
    /** Ancho y alto del libro del menú, y dónde dobla su tapa: abajo del lomo, abajo a la derecha y arriba del lomo. Nulo si no abre. */
    final int libroW, libroH;
    @Nullable final float[] tapa;
    private int estadoBarra = -1, estadoInventario = -1;

    private Hoja(String id, NativeImage imagen, JsonObject j) {
        this.id = id;
        lugar = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "interfaz_" + id);
        barra = trozo(imagen, 0, BARRA_W, BARRA_H);
        inventario = trozo(imagen, INV_Y, INV_W, INV_H);
        JsonArray g = GsonHelper.getAsJsonArray(j, "granos");
        granos = new int[g.size()];
        for (int i = 0; i < granos.length; i++) granos[i] = clara(color(g.get(i)));
        luz = color(j.get("luz"));
        aprieta = color(j.get("aprieta"));
        JsonObject l = j.has("libro") ? j.getAsJsonObject("libro") : null;
        libroW = l == null ? 0 : GsonHelper.getAsInt(l, "w");
        libroH = l == null ? 0 : GsonHelper.getAsInt(l, "h");
        float[] t = null;
        if (l != null && l.has("tapa")) {
            JsonArray a = l.getAsJsonArray("tapa");
            t = new float[6];
            for (int i = 0; i < 6; i++) t[i] = a.get(i).getAsFloat();
        }
        tapa = t;
        textura = new DynamicTexture(imagen);
        Minecraft.getInstance().getTextureManager().register(lugar, textura);
    }

    /** Un pixel suelto y oscuro no se ve: conserva su tono, pero nunca baja de media luz. */
    private static int clara(int c) {
        float r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255, k = Math.max(1, 135 / Math.max(1, .3F * r + .59F * g + .11F * b));
        return Math.min(255, (int) (r * k)) << 16 | Math.min(255, (int) (g * k)) << 8 | Math.min(255, (int) (b * k));
    }

    private static int color(JsonElement e) { return Integer.parseInt(e.getAsString(), 16); }

    private static int[] trozo(NativeImage im, int y0, int w, int h) {
        int[] s = new int[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) s[y * w + x] = im.getPixelRGBA(x, y0 + y);
        return s;
    }

    // ---------------------------------------------------------------- cuál

    static void recarga(ResourceManager m) {
        suelta();
        LISTA.clear();
        MALAS.clear();
        ADORNOS.clear();
        gasto = null;
        menu = new int[0];
        try (Reader r = m.openAsReader(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "interfaz.json"))) {
            JsonObject j = GsonHelper.parse(r);
            j.getAsJsonObject("clases").entrySet().forEach(e -> LISTA.put(Integer.parseInt(e.getKey()), e.getValue().getAsString()));
            JsonArray a = j.getAsJsonArray("menu");
            menu = new int[a.size()];
            for (int i = 0; i < menu.length; i++) menu[i] = a.get(i).getAsInt();
        } catch (Exception e) {
            LogUtils.getLogger().error("Code Cinis: no se pudo leer la lista de la interfaz; queda la de Minecraft.", e);
        }
    }

    static boolean tiene(int clase) { return LISTA.containsKey(clase); }

    /** La hoja de esa clase, o la de quien no tiene. Nula si algo falla: entonces se ve lo de Minecraft. */
    @Nullable
    static Hoja de(int clase) {
        String id = LISTA.getOrDefault(clase, SIN);
        if (puesta != null && puesta.id.equals(id)) return puesta;
        if (LISTA.isEmpty() || MALAS.contains(id)) return null;
        ResourceManager m = Minecraft.getInstance().getResourceManager();
        NativeImage im = null;
        try (Reader r = m.openAsReader(lugar("interfaz/" + id + ".json")); InputStream s = m.open(lugar("textures/gui/interfaz/" + id + ".png"))) {
            im = NativeImage.read(s);
            if (im.getWidth() != ANCHO || im.getHeight() != ALTO) throw new IllegalStateException("la imagen no mide " + ANCHO + " por " + ALTO);
            Hoja h = new Hoja(id, im, GsonHelper.parse(r));
            suelta();
            return puesta = h;
        } catch (Exception e) {
            if (im != null) im.close();
            MALAS.add(id);
            LogUtils.getLogger().error("Code Cinis: no se pudo leer la interfaz {}; queda la de Minecraft.", id, e);
            return null;
        }
    }

    static void suelta() {
        if (puesta == null) return;
        Minecraft.getInstance().getTextureManager().release(puesta.lugar);
        puesta = null;
    }

    private static ResourceLocation lugar(String n) { return ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, n); }

    // ---------------------------------------------------------------- lo que vive

    /** Pinta la barra si lo que vive cambió. */
    void barra(int e) {
        if (e == estadoBarra) return;
        estadoBarra = e;
        NativeImage im = textura.getPixels();
        if (im == null) return;
        int[] g = gasto();
        float deuda = Estado.deuda(e) / 4F;
        boolean senda = Estado.senda(e);
        for (int y = 0; y < BARRA_H; y++) for (int x = 0; x < BARRA_W; x++) {
            int c = barra[y * BARRA_W + x], X = x - BX, Y = y - BY;
            if (c >>> 24 != 0 && !dentro(X, Y)) {
                c = tono(c, e);
                int v = g[y * BARRA_W + x];
                if (deuda > 0) {
                    if ((v >> 8 & 255) < 200 * deuda) c = Y > 17 || X > 182 ? 0 : 0xFF121012;
                    else if ((v & 255) < 200 * deuda) { float k = .6F + .6F * ((x * 73 + y * 151 ^ x * y) % 17) / 17F; c = 0xFF000000 | (int) (86 * k) << 16 | (int) (88 * k) << 8 | (int) (92 * k); }
                }
                if (senda && c != 0) {
                    int q = v >> 16 & 255;
                    if (q == 255) c = 0xFF070406;
                    else if (q == 128) c = 0xFF000000 | Math.min(255, (c >> 16 & 255) / 2 + 96) << 16 | Math.min(255, (c >> 8 & 255) / 2 + 92) << 8 | Math.min(255, (c & 255) / 2 + 98);
                }
            }
            im.setPixelRGBA(x, y, c);
        }
        // El rango: una piedra de luz sobre más casillas en cada paso.
        for (int i = 0; i < 9; i++) if ((GEMAS[Estado.rango(e)] >> i & 1) != 0) {
            int x = BX + 20 * i + 8, c = abgr(luz);
            im.setPixelRGBA(x + 1, BY, c); im.setPixelRGBA(x, BY + 1, c); im.setPixelRGBA(x + 2, BY + 1, c); im.setPixelRGBA(x + 1, BY + 2, c);
            im.setPixelRGBA(x + 1, BY + 1, -1);
        }
        // Poca vida: el marco se cierra uno o dos pixeles sobre el hueco, por detrás del objeto.
        for (int a = 0; a < Estado.vida(e); a++) for (int i = 0; i < 9; i++) for (int k = a; k < 16 - a; k++) {
            int x = BX + 20 * i + 3, y = BY + 3, c = abgr(aprieta);
            im.setPixelRGBA(x + k, y + a, c); im.setPixelRGBA(x + k, y + 15 - a, c); im.setPixelRGBA(x + a, y + k, c); im.setPixelRGBA(x + 15 - a, y + k, c);
        }
        int[][] d = adorno(Estado.antes(e));
        if (d != null) for (int y = -1; y <= d.length; y++) for (int x = -1; x <= d[0].length; x++) {
            boolean b = y < 0 || x < 0 || y == d.length || x == d[0].length;
            if (b && (y < 0 || y == d.length) && (x < 0 || x == d[0].length)) continue;
            im.setPixelRGBA(BX - 6 + x, BY + 10 + y, b ? 0xFF100C0E : abgr(d[y][x]));
        }
        sube(im, 0, BARRA_W, BARRA_H);
    }

    /** Lo mismo para el marco del inventario: brillo de rango y Brasa baja. El papel no cambia nunca. */
    void inventario(int e) {
        e &= Estado.DEL_INVENTARIO;
        if (e == estadoInventario) return;
        estadoInventario = e;
        NativeImage im = textura.getPixels();
        if (im == null) return;
        for (int y = 0; y < INV_H; y++) for (int x = 0; x < INV_W; x++) {
            int c = inventario[y * INV_W + x], X = x - IX, Y = y - IY;
            if (c >>> 24 != 0 && (X < 6 || Y < 6 || X >= 170 || Y >= 160) && !(Y >= 3 && Y < 7 && X >= 93 && X < 164)) im.setPixelRGBA(x, INV_Y + y, tono(c, e));
        }
        sube(im, INV_Y, INV_W, INV_H);
    }

    private void sube(NativeImage im, int y, int w, int h) {
        textura.bind();
        im.upload(0, 0, y, 0, y, w, h, false, false);
    }

    private static final int[] GEMAS = {0, 1 << 4, 1 | 1 << 4 | 1 << 8, 1 | 1 << 2 | 1 << 4 | 1 << 6 | 1 << 8, 511};
    private static final float[] BRILLO = {1, 1.05F, 1.1F, 1.16F, 1.22F};

    /** La casilla por dentro: ahí manda el objeto, y nada de lo que vive el jugador la toca, salvo el borde de poca vida. */
    static boolean dentro(int x, int y) { return x >= 3 && x < 182 && y >= 3 && y < 19 && (x - 3) % 20 < 16; }

    private static int tono(int c, int e) {
        float k = BRILLO[Estado.rango(e)], mas = 2 * Estado.rango(e), a = Estado.apagada(e) / 3F;
        float r = (c & 255) * k + mas, g = (c >> 8 & 255) * k + mas, b = (c >> 16 & 255) * k + mas;
        if (a > 0) {
            float l = (.3F * r + .59F * g + .11F * b) * .7F;
            r += ((r * .3F + l) * .62F - r) * a; g += ((g * .3F + l) * .62F - g) * a; b += ((b * .3F + l) * .62F - b) * a;
        }
        return c & 0xFF000000 | Math.min(255, (int) b) << 16 | Math.min(255, (int) g) << 8 | Math.min(255, (int) r);
    }

    static int abgr(int rgb) { return 0xFF000000 | (rgb & 255) << 16 | rgb & 0xFF00 | rgb >> 16 & 255; }

    private static int[] gasto() {
        if (gasto == null) {
            gasto = new int[BARRA_W * BARRA_H];
            java.util.Arrays.fill(gasto, 0xFFFF);
            try (InputStream s = Minecraft.getInstance().getResourceManager().open(lugar("textures/gui/interfaz/_estado.png")); NativeImage im = NativeImage.read(s)) {
                gasto = trozo(im, 0, BARRA_W, BARRA_H);
            } catch (Exception e) {
                LogUtils.getLogger().error("Code Cinis: no se pudo leer el gasto de la interfaz; se sigue sin él.", e);
            }
        }
        return gasto;
    }

    /** El libro diminuto de la clase anterior. Se leen solo sus datos, no su imagen. */
    @Nullable
    private static int[][] adorno(int clase) {
        String id = LISTA.get(clase);
        if (id == null) return null;
        return ADORNOS.computeIfAbsent(clase, n -> {
            try (Reader r = Minecraft.getInstance().getResourceManager().openAsReader(lugar("interfaz/" + id + ".json"))) {
                JsonArray f = GsonHelper.getAsJsonArray(GsonHelper.parse(r), "adorno");
                int[][] s = new int[f.size()][f.get(0).getAsJsonArray().size()];
                for (int y = 0; y < s.length; y++) for (int x = 0; x < s[y].length; x++) s[y][x] = color(f.get(y).getAsJsonArray().get(x));
                return s;
            } catch (Exception e) {
                LogUtils.getLogger().error("Code Cinis: no se pudo leer el adorno {}.", id, e);
                return null;
            }
        });
    }
}
