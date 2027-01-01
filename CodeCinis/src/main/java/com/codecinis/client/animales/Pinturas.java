package com.codecinis.client.animales;

import com.codecinis.CodeCinis;
import com.codecinis.client.calidad.Calidad;
import com.codecinis.core.animales.*;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Las pieles ya hechas. Se pintan en este equipo, sobre el dibujo que este puesto, cuando alguien de esa tierra aparece: no viene ninguna en
 * el mod. Una por tick, con tope; la que nadie mira hace rato se suelta.
 */
public final class Pinturas {
    private static final int CABEN = 320; static final ResourceLocation BLANCO = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "animal/blanco");
    static final class Hecha { ResourceLocation piel, luz; RenderType tipo, brilla; int[] colores; }
    private record Clave(ResourceLocation de, int tierra, int manera, int mal, int fuerza) { } private record Pega(Molde m, boolean arriba, int nivel) { }
    private static final LinkedHashMap<Clave, Hecha> SON = new LinkedHashMap<>(64, .75F, true); private static final Map<Pega, RenderType> PEGA = new HashMap<>(); private static final Map<ResourceLocation, int[][]> LEE = new HashMap<>(); private static final Map<Class<?>, Map<Long, Molde>> MOLDES = new HashMap<>(); private static final List<ResourceLocation> MIAS = new ArrayList<>(); private static final Map<Clave, java.util.concurrent.CompletableFuture<Pelaje.Hecho>> VAN = new HashMap<>(); private static boolean hizo, blanco; private static int n; public static long nanos; static int hechas;
    private Pinturas() { }
    static void otroTick() { hizo = false; }
    static void olvida() { var t = Minecraft.getInstance().getTextureManager(); for (ResourceLocation r : MIAS) t.release(r); MIAS.clear(); SON.clear(); VAN.clear(); PEGA.clear(); LEE.clear(); MOLDES.clear(); blanco = false; }
    private static ResourceLocation sube(String n, int[] p, int w, int h) { NativeImage i = new NativeImage(w, h, false); for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { int c = p == null ? -1 : p[y * w + x]; i.setPixelRGBA(x, y, c & 0xFF00FF00 | (c & 255) << 16 | c >> 16 & 255); } ResourceLocation r = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "animal/" + n); Minecraft.getInstance().getTextureManager().register(r, new DynamicTexture(i)); MIAS.add(r); return r; }
    static ResourceLocation blanco() { if (!blanco) { sube("blanco", null, 2, 2); blanco = true; } return BLANCO; }

    /** El dibujo que esta puesto, con el doble de pixeles si es de los chicos: asi caben las hebras. */
    private static int[][] lee(ResourceLocation r) {
        return LEE.computeIfAbsent(r, k -> { try (InputStream in = Minecraft.getInstance().getResourceManager().open(k); NativeImage i = NativeImage.read(in)) { int e = i.getWidth() <= 128 && Calidad.desde(Calidad.NORMAL) ? 2 : 1, w = i.getWidth() * e, h = i.getHeight() * e; int[] p = new int[w * h]; for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { int c = i.getPixelRGBA(x / e, y / e); p[y * w + x] = c & 0xFF00FF00 | (c & 255) << 16 | c >> 16 & 255; } return new int[][] {p, {w, h}}; } catch (IOException | RuntimeException x) { return new int[0][]; } });
    }
    static Molde molde(EntityModel<?> m, ResourceLocation de) { int[][] d = lee(de); return d.length == 0 ? null : MOLDES.computeIfAbsent(m.getClass(), k -> new HashMap<>()).computeIfAbsent((long) d[1][0] << 32 | d[1][1], k -> new Molde(m, d[1][0], d[1][1])); }

    /** La piel, o nada si todavia no le toca: entretanto se ve la de siempre. */
    static Hecha pide(EntityModel<?> m, ResourceLocation de, Tierra t, int manera, int mal, float fuerza) {
        Clave k = new Clave(de, t.ordinal(), manera, mal, (int) (fuerza * 100)); Hecha h = SON.get(k); if (h != null || hizo) return h; int[][] d = lee(de); if (d.length == 0) return null; Molde q = molde(m, de);
        // Se pinta aparte, sin frenar el juego. Aqui solo se sube a la tarjeta, de a una por tick.
        var va = VAN.get(k); if (va == null) { if (VAN.size() < 24) { VAN.put(k, java.util.concurrent.CompletableFuture.supplyAsync(() -> Pelaje.pinta(d[0], q.cuerpo, t, manera, mal, fuerza), net.minecraft.Util.backgroundExecutor())); } return null; } if (!va.isDone()) return null; VAN.remove(k); if (va.isCompletedExceptionally()) { com.mojang.logging.LogUtils.getLogger().warn("Code Cinis: no se pudo pintar {} de {}", de, t); SON.put(k, new Hecha()); return null; } hizo = true; long t0 = System.nanoTime(); Pelaje.Hecho p = va.join(); h = new Hecha(); h.piel = sube("p" + n++, p.piel(), q.w, q.h); h.tipo = RenderType.entityCutoutNoCull(h.piel); if (p.luz() != null) { h.luz = sube("p" + n++, p.luz(), q.w, q.h); h.brilla = RenderType.entityCutoutNoCull(h.luz); }
        // Unos colores suyos, para los granos que suelta.
        Random r = new Random(n); h.colores = new int[24]; for (int i = 0, v = 0; i < 24 && v < 4000; v++) { int c = p.piel()[r.nextInt(p.piel().length)]; if (c >>> 24 > 20) h.colores[i++] = c & 0xFFFFFF; }
        SON.put(k, h); hechas++; if (SON.size() > CABEN) { var i = SON.entrySet().iterator(); Hecha v = i.next().getValue(); i.remove(); if (v.piel != null) suelta(v.piel); if (v.luz != null) suelta(v.luz); } nanos += System.nanoTime() - t0; return h;
    }
    private static void suelta(ResourceLocation r) { Minecraft.getInstance().getTextureManager().release(r); MIAS.remove(r); }
    /** Lo que se le pega, en blanco: el color lo pone el lugar. */
    static RenderType pega(Molde m, boolean arriba, int nivel) { return PEGA.computeIfAbsent(new Pega(m, arriba, nivel), k -> RenderType.entityCutoutNoCull(sube("m" + n++, Pelaje.mascara(m.cuerpo, arriba, nivel), m.w, m.h))); }
    public static String dice() { return SON.size() + " pieles, " + hechas + " pintadas, " + String.format(Locale.ROOT, "%.2f ms cada una", nanos / 1e6 / Math.max(1, hechas)); }
}
