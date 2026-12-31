package com.codecinis.client.armadura;

import com.codecinis.CodeCinis;
import com.google.gson.*;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Lo que cada clase le hace a una armadura cualquiera: vetas de pixeles que corren por su superficie. El dibujo se calcula en el
 * espacio del cuerpo, no en la hoja, asi que una veta sigue de una cara a otra. Se arma una vez por clase y por cuadro.
 */
public final class Vetas {
    public static final int CUADROS = 8;
    static final class Una { String dib = "rios"; String a = "FFFFFF", b = "FFFFFF"; boolean brilla; float cuanto = 1; int cada = 4; }
    private static final Map<Integer, Una> TODAS = new HashMap<>();
    private static final Map<Integer, ResourceLocation> HECHAS = new HashMap<>();
    private static boolean[][] tapa;

    static {
        try (Reader r = new InputStreamReader(Vetas.class.getResourceAsStream("/assets/codecinis/armadura/vetas.json"), StandardCharsets.UTF_8)) {
            JsonObject j = JsonParser.parseReader(r).getAsJsonObject(); for (String k : j.keySet()) TODAS.put(Integer.parseInt(k), new Gson().fromJson(j.get(k), Una.class));
        } catch (IOException | RuntimeException e) { org.slf4j.LoggerFactory.getLogger("Code Cinis").error("Code Cinis: las vetas no se pudieron leer", e); }
    }
    private Vetas() { }
    public static boolean hay(int clase) { return TODAS.containsKey(clase); }
    static boolean brilla(int clase) { return TODAS.get(clase).brilla; }
    public static int color(int clase, boolean segundo) { Una u = TODAS.get(clase); return u == null ? 0xFFFFFF : Integer.parseInt(segundo ? u.b : u.a, 16); }
    static void olvida() { HECHAS.values().forEach(r -> Minecraft.getInstance().getTextureManager().release(r)); HECHAS.clear(); tapa = null; }

    /** @param capa 0 casco, peto y botas; 1 pantalones */
    public static ResourceLocation textura(int clase, int capa, float edad) {
        Una u = TODAS.get(clase); int c = Math.floorMod((int) (edad / u.cada), CUADROS); return HECHAS.computeIfAbsent(clase * 100 + capa * 10 + c, k -> hace(clase, u, capa, c));
    }
    /** Donde hay armadura de verdad, tomado de la de hierro: las vetas no pintan el aire. */
    private static boolean[][] tapa() {
        if (tapa != null) return tapa; tapa = new boolean[2][64 * 32];
        for (int k = 0; k < 2; k++) try (InputStream en = Minecraft.getInstance().getResourceManager().open(new ResourceLocation("textures/models/armor/iron_layer_" + (k + 1) + ".png")); NativeImage i = NativeImage.read(en)) { int e = Math.max(1, i.getWidth() / 64); for (int y = 0; y < 32; y++) for (int x = 0; x < 64; x++) tapa[k][y * 64 + x] = (i.getPixelRGBA(x * e, y * e) >>> 24) > 100; }
        catch (IOException e) { Arrays.fill(tapa[k], true); }
        return tapa;
    }
    /** Las cajas de la hoja: esquina u, v; medidas; y donde empiezan en el cuerpo. */
    private static final int[][] CAJAS = {{0, 0, 8, 8, 8, -4, -8, -4}, {32, 0, 8, 8, 8, -4, -8, -4}, {16, 16, 8, 12, 4, -4, 0, -2}, {40, 16, 4, 12, 4, 4, 0, -2}, {0, 16, 4, 12, 4, 0, 12, -2}};

    private static ResourceLocation hace(int clase, Una u, int capa, int cuadro) {
        NativeImage i = new NativeImage(64, 32, true); boolean[] t = tapa()[capa]; int a = abgr(u.a), b = abgr(u.b);
        for (int[] q : CAJAS) { int dx = q[2], dy = q[3], dz = q[4]; for (int cara = 0; cara < 6; cara++) {
            int U = q[0] + switch (cara) { case 0 -> dz; case 1 -> dz + dx; case 2 -> 0; case 3 -> dz; case 4 -> dz + dx; default -> 2 * dz + dx; }, V = q[1] + (cara < 2 ? 0 : dz), w = cara == 2 || cara == 4 ? dz : dx, h = cara < 2 ? dz : dy;
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int px = U + x, py = V + y; if (px >= 64 || py >= 32 || !t[py * 64 + px]) continue; float X, Y, Z;
                switch (cara) { case 0 -> { X = x; Y = -.5F; Z = dz - 1 - y; } case 1 -> { X = x; Y = dy; Z = dz - 1 - y; } case 2 -> { X = -.5F; Y = y; Z = dz - 1 - x; } case 3 -> { X = x; Y = y; Z = -.5F; } case 4 -> { X = dx; Y = y; Z = x; } default -> { X = dx - 1 - x; Y = y; Z = dz; } }
                int c = pinta(u, clase, q[5] + X, q[6] + Y, q[7] + Z, cuadro / (float) CUADROS); if (c != 0) i.setPixelRGBA(px, py, c == 1 ? a : b);
            } } }
        ResourceLocation r = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "vetas/" + clase + "_" + capa + "_" + cuadro); Minecraft.getInstance().getTextureManager().register(r, new DynamicTexture(i)); return r;
    }
    private static int abgr(String h) { int c = Integer.parseInt(h, 16); return 0xFF000000 | (c & 255) << 16 | c & 0xFF00 | c >> 16 & 255; }

    // ------------------------------------------------------------------ los dibujos. 0 nada, 1 el color de la veta, 2 su nucleo

    private static float azar(int x, int y, int z) { int h = x * 374761393 + y * 668265263 + z * 1274126177; h = (h ^ h >>> 13) * 1274126177; return ((h ^ h >>> 16) & 0xFFFF) / 65535F; }
    /** Ruido suave, para que las lineas ondulen. */
    private static float suave(float x, float y, float z) {
        int a = Mth.floor(x), b = Mth.floor(y), c = Mth.floor(z); float u = x - a, v = y - b, w = z - c, s = 0; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v); w = w * w * (3 - 2 * w);
        for (int i = 0; i < 8; i++) s += azar(a + (i & 1), b + (i >> 1 & 1), c + (i >> 2)) * ((i & 1) == 0 ? 1 - u : u) * ((i >> 1 & 1) == 0 ? 1 - v : v) * ((i >> 2) == 0 ? 1 - w : w); return s;
    }
    private static float vuelta(float t) { return .5F + .5F * Mth.sin(t * Mth.TWO_PI); }
    /** Se enciende un tramo que avanza: {@code en} es el lugar a lo largo de la veta. */
    private static int corre(float en, float t, float largo) { float d = Mth.frac(en - t); return d < largo ? 2 : 1; }

    private static int pinta(Una u, int s, float x, float y, float z, float t) {
        float k = u.cuanto, ax = Math.abs(x), n = suave(x * .32F + s * 9, y * .32F, z * .32F), g = 1 - Math.abs(2 * n - 1); int X = Mth.floor(x), Y = Mth.floor(y), Z = Mth.floor(z);
        return switch (u.dib) {
            // hilos de luz que suben como raices, rios o venas
            case "rios" -> g > 1 - .10F * k ? corre(y / 24 + n, t, .22F) : 0;
            case "raices" -> { float r = Math.abs(Mth.sin((ax + 1.7F * suave(y * .3F, s, z * .4F) * 4) * .9F)); yield r < .26F * k * (1 - Math.max(0, (14 - y) / 34)) ? corre(-y / 20, t, .25F) : 0; }
            // piedra que se abre: grietas quietas que respiran
            case "grietas" -> { float r = Math.abs(suave(x * .5F + 3, y * .28F + s, z * .5F) - .5F); yield r < .035F * k ? r < .018F && vuelta(t) > .35F ? 2 : 1 : 0; }
            // filos cruzados
            case "tajos" -> { int q = Math.floorMod(X + Y * 2 + Z, 13); yield q == 0 && azar(Y / 4, s, X / 5) < .75F * k ? corre((x + y) / 18, t, .16F) : 0; }
            case "rayo" -> { float c = 2.4F * (Math.abs(Mth.frac(y / 6 + azar(s, Mth.floor(y / 6), 2)) * 2 - 1) - .5F); boolean q = Math.abs(ax - 2.4F - c) < .6F || Math.abs(ax - 6 - c) < .6F; yield q ? corre(y / 24, t * 2, .3F) : 0; }
            // placas pequenas
            case "escamas" -> { int f = Math.floorMod(Y, 3), q = Math.floorMod(X + (Math.floorMod(Y, 6) < 3 ? 0 : 2) + Z, 4); yield f == 2 && q != 1 || f == 1 && q == 3 ? azar(X / 4, Y / 3, s + Mth.floor(t * 4)) > .8F ? 2 : 1 : 0; }
            case "circuito" -> { boolean v = Math.floorMod(X + Z, 5) == 2 && azar(X / 5, Y / 4, s) < .7F, h = Math.floorMod(Y, 4) == 1 && azar(X / 5, Y / 4, s + 5) < .55F; yield v || h ? corre((ax + y) / 14, t, .2F) : 0; }
            // hecho a mano: puntadas, tinta, sellos y cadenas
            case "costura" -> { boolean l = X == 0 || X == -4 || X == 3 || Y == 5 || Y == 17; yield l && Math.floorMod(Y + X, 3) != 0 ? 1 : l ? 0 : Math.floorMod(Y, 6) == 3 && ax < 1.6F ? 2 : 0; }
            case "tinta" -> { boolean l = Math.floorMod(Y, 3) == 1 && azar(X, Y, s) < .62F * k && ax < 7; yield l ? Math.floorMod(Y / 3, 8) == (int) (t * 8) ? 2 : 1 : 0; }
            case "sello" -> { float cy = y < 0 ? -4 : y < 12 ? 5 : 18, d = Mth.sqrt(x * x + (y - cy) * (y - cy)); yield Math.abs(d - 3.2F) < .5F || Math.abs(d - 1) < .5F || ax < .6F && d > 3 && d < 5.5F ? vuelta(t + d * .08F) > .6F ? 2 : 1 : 0; }
            case "cadena" -> { int q = Math.floorMod(X + Y, 8), w = Math.floorMod(X - Y, 8); yield (q == 0 || w == 0) && Math.floorMod(Y, 2) == 0 ? 1 : q == 0 && w == 0 ? 2 : 0; }
            case "tejas" -> Math.floorMod(Y, 4) == 0 ? 1 : Math.floorMod(X + (Math.floorMod(Y, 8) < 4 ? 0 : 2), 4) == 0 && Math.floorMod(Y, 4) < 2 ? 1 : 0;
            case "plano" -> Math.floorMod(X, 4) == 0 && Math.floorMod(Y, 2) == 0 || Math.floorMod(Y, 6) == 0 && Math.floorMod(X, 2) == 0 ? 1 : Math.floorMod(X, 4) == 0 && Math.floorMod(Y, 6) == 0 ? 2 : 0;
            // luz
            case "halo" -> { float d = Mth.sqrt(x * x + (y - 4) * (y - 4) + z * z * .4F), f = Mth.frac(d / 7 - t); yield f < .10F * k ? 2 : f < .2F * k && azar(X, Y, Z) < .6F ? 1 : 0; }
            case "alba" -> { float r = Math.abs(ax - (y + 2) * .42F); yield y < 13 && r < .7F ? corre(y / 14, t, .3F) : y >= 13 && Math.floorMod(Y, 5) == 0 ? 1 : 0; }
            case "astros" -> azar(X, Y, Z + s) < .065F * k ? azar(X, Y, Mth.floor(t * 4)) > .6F ? 2 : 1 : Math.abs(y - 5 - x * .5F) < .4F && azar(X, s, 1) < .5F ? 1 : 0;
            case "mitad" -> x < 0 ? azar(X, Y, Z) < .30F * k ? 1 : 0 : azar(X, Y, Z + 7) < .30F * k ? 2 : 0;
            // sombra, humo y agua: suben o bajan enteros
            case "sombra" -> { float h = (24 - y) / 30 + .28F * suave(x * .5F, s + t * 2, z * .5F) - .14F; yield h < .42F * k ? h > .34F * k && azar(X, Y, (int) (t * 8)) < .5F ? 2 : 1 : 0; }
            case "humo" -> { float q = suave(x * .34F, y * .30F + t * 0 + s, z * .34F + Mth.sin(t * Mth.TWO_PI) * .35F); yield q > .66F - .08F * (k - 1) ? q > .76F ? 2 : 1 : 0; }
            case "olas" -> { float r = Mth.frac((y + 1.3F * Mth.sin(x * .8F + t * Mth.TWO_PI)) / 5); yield r < .16F * k ? 1 : r < .28F * k && azar(X, Y, s) < .4F ? 2 : 0; }
            // calor en los bordes
            case "brasas" -> { boolean l = azar(X, Y, Z) < .10F * k + .16F * Mth.clamp((y - 16) / 10, 0, 1); yield l ? vuelta(t + azar(X, Z, Y)) > .55F ? 2 : 1 : 0; }
            case "cuatro" -> { float q = suave(x * .3F, y * .25F, z * .3F + s); yield g > .90F ? y + 6 * q < 12 ? 2 : 1 : 0; }
            case "esporas" -> { float q = azar(X / 2, Y / 2, Z / 2); yield q < .10F * k ? Math.floorMod(X, 2) == 0 && Math.floorMod(Y, 2) == 0 ? 2 : 1 : 0; }
            case "ojivas" -> { float r = Mth.frac(y / 8), l = 3.2F * Mth.sqrt(Math.max(0, r)); yield Math.abs(ax - l) < .55F ? 1 : ax < .5F && r > .8F ? 2 : 0; }
            default -> 0;
        };
    }
}
