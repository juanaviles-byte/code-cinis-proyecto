package com.codecinis.metal.client;

import com.codecinis.client.granos.Nube;
import com.codecinis.metal.vivo.Red7;
import com.codecinis.metal.cartas.*;
import com.codecinis.metal.core.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.client.*;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;
import org.joml.Vector3f;

/** El mazo en el brazo: el metal se abre y proyecta las cartas en abanico, con su criatura encima. Y lo que se ve al corromper. */
public final class VistaCartas {
    /** Como se ve el mazo de una clase. Cambian la tinta, el fondo y de que esta hecho el hilo; el sistema es el mismo. */
    public record Estilo(int tinta, int fondo, int hilo) { }
    public static final Estilo OSCURO = new Estilo(0xA078FF, 0x120E1A, 0xA078FF);
    /** Los siete pilares. Cada clase puede traer el suyo. */
    public static final Map<String, Estilo> PILAR = Map.of("alquimia", new Estilo(0xFF9632, 0x1C120A, 0xFF9632), "vigilia", new Estilo(0xBEE8FF, 0x0E1620, 0xBEE8FF), "sombras", OSCURO, "corrupcion", new Estilo(0xA02840, 0x1A080E, 0xA02840), "virtud", new Estilo(0xFFC850, 0x1C1608, 0xFFC850), "naturaleza", new Estilo(0x78DC64, 0x0C1A0E, 0x78DC64), "temple", new Estilo(0xC85A32, 0x1A0E0A, 0xC85A32));
    public static Estilo estilo = OSCURO;
    /** Que se hace al elegir: «cuerpo» o «invoca». La clase del metal lo manda a su canal; las demas ponen el suyo. */
    public static BiConsumer<RedCartas.Una, String> AL_ELEGIR = (c, q) -> Red7.pide(q.equals("cuerpo") ? "cuerpo " + c.especie() : "traje " + c.especie());
    public static List<RedCartas.Una> TODAS = List.of(); private static long cuando;
    private static boolean abierto; private static int elegida, t = 99, ts = 99; private static float corre, corre0;
    private static final List<Mal> MALES = new ArrayList<>();
    private static final class Mal { Entity q; int jugador, que, t, n; Vec3 p; float an, al; }

    public static boolean abre(String parte) { return parte.equals("-") || parte.equals("zombi") || TODAS.stream().anyMatch(c -> Especie.abre(c.especie()).contains(parte)); }
    private static long ahora() { var l = Minecraft.getInstance().level; return l == null ? 0 : l.getGameTime(); }
    private static int descansa(RedCartas.Una c) { return (int) Math.max(0, c.descansa() - (ahora() - cuando)); }
    public static void recibe(RedCartas.Todas m) { TODAS = List.copyOf(m.l()); cuando = ahora(); elegida = Mth.clamp(elegida, 0, Math.max(0, TODAS.size() - 1)); }
    public static void recibe(RedCartas.Hace m) {
        var l = Minecraft.getInstance().level; if (l == null) return; if (m.que() == 0) { Mal z = new Mal(); z.q = l.getEntity(m.presa()); if (z.q == null) return; z.jugador = m.jugador(); z.n = m.n(); z.p = z.q.position(); z.an = z.q.getBbWidth(); z.al = z.q.getBbHeight(); MALES.add(z); return; }
        for (Mal z : MALES) if (z.jugador == m.jugador() && z.que < 2) { z.que = m.que(); z.t = 0; z.n = m.n(); }
    }

    /** Para el mando: abre, cierra, mueve y elige sin tocar el teclado. */
    public static void alterna() { if (!abierto && TODAS.isEmpty()) { Minecraft.getInstance().gui.setOverlayMessage(Component.translatable("codecinis.formas.cartas.vacio"), false); return; } abierto = !abierto; t = 0; corre = corre0 = elegida; }
    public static void mueve(int d) { if (abierto && !TODAS.isEmpty()) elegida = Mth.clamp(elegida + d, 0, TODAS.size() - 1); }
    public static void elige(String q) { if (!abierto || TODAS.isEmpty() || ts < 20) return; var c = TODAS.get(elegida); if (c.uso() != 0 || descansa(c) > 0) return; AL_ELEGIR.accept(c, q); ts = 0; }
    public static boolean abierto() { return abierto; }

    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END || mc.level == null || mc.player == null || mc.isPaused()) return;
        t++; ts++; corre0 = corre; corre += (elegida - corre) * .35F; if (ts == 18 && abierto) { abierto = false; t = 0; }
        for (Iterator<Mal> i = MALES.iterator(); i.hasNext(); ) { Mal z = i.next(); z.t++; if (z.q != null && !z.q.isRemoved()) z.p = z.q.position(); else if (z.que < 2 && z.t > 5) z.que = 3; if (z.que == 2 && z.t > 44 || z.que == 3 && z.t > 20) i.remove(); }
    }
    @SubscribeEvent public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { TODAS = List.of(); abierto = false; MALES.clear(); }

    /** El nombre de la elegida, y que hace cada boton. */
    static void rotuloEn(net.minecraft.client.gui.GuiGraphics g, int ancho, int alto) {
        Minecraft mc = Minecraft.getInstance(); if (!abierto || TODAS.isEmpty() || t < 10 || mc.options.hideGui) return; var c = TODAS.get(elegida); int x = 12, y = alto - 78; Component n = EntityType.byString(c.especie()).map(EntityType::getDescription).orElse(Component.literal(c.especie())), q = Component.translatable(c.uso() != 0 ? "codecinis.formas.cartas.afuera" : descansa(c) > 0 ? "codecinis.formas.cartas.descansa" : "codecinis.formas.cartas.botones", descansa(c) / 20); int w = Math.max(mc.font.width(n), mc.font.width(q));
        g.fill(x - 6, y - 4, x + w + 6, y + 23, 0x90101116); g.fill(x - 6, y - 4, x - 4, y + 23, 0xFF000000 | estilo.tinta()); g.drawString(mc.font, n, x, y, 0xFFF0ECE4, false); g.drawString(mc.font, q, x, y + 12, 0xFFB4B8C4, false);
    }

    // ------------------------------------------------------------------ en el mundo

    @SubscribeEvent public static void alMundo(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return; Minecraft mc = Minecraft.getInstance(); if (mc.player == null) return; float pa = e.getPartialTick(); Vec3 o = e.getCamera().getPosition(); PoseStack s = e.getPoseStack(); var buf = mc.renderBuffers().bufferSource();
        if (!MALES.isEmpty()) { buf.endBatch(); for (Mal z : MALES) mal(s, o, z, pa); Nube.vuelca(buf); }
        float k = t + pa, ab = abierto ? sua(k / 14) : 1 - sua(k / 9); if (ab <= 0 || TODAS.isEmpty()) return; buf.endBatch(); s.pushPose(); boolean yo = mc.options.getCameraType().isFirstPerson();
        if (yo) { s.mulPose(e.getCamera().rotation()); s.scale(-1, -1, 1); s.translate(-.40F, .36F, 1.25F); }
        else { Vec3 p = mc.player.getPosition(pa).subtract(o); s.translate(p.x, p.y, p.z); s.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(pa, mc.player.yBodyRotO, mc.player.yBodyRot))); s.scale(-1, -1, 1); s.translate(-.55F, -1.15F, .62F); }
        abanico(s, ab, mc.player.tickCount + pa, pa, yo); s.popPose(); Nube.vuelca(buf);
    }
    private static float sua(float x) { x = Mth.clamp(x, 0, 1); return x * x * (3 - 2 * x); }

    /** Origen: el antebrazo. X a la derecha, Y hacia abajo, Z hacia adelante. */
    private static void abanico(PoseStack s, float ab, float edad, float pa, boolean yo) {
        float c = Mth.lerp(pa, corre0, corre); Estilo q = estilo; Vector3f v = new Vector3f();
        // La hoja del brazo: placas que se abren una detras de otra.
        for (int i = 0; i < 7; i++) { float u = sua(ab * 2.2F - i * .16F); if (u <= 0) continue; float a = (i - 3) * .27F * u; for (int y = 0; y < 5; y++) for (int x = 0; x < 3; x++) { float r = .20F + y * .026F; v.set(Mth.sin(a) * r + (x - 1) * .026F, .34F - Mth.cos(a) * r, .004F * i); s.last().pose().transformPosition(v); boolean b = y == 4; Nube.justo(v.x, v.y, v.z, .0135F, b ? 0xFF000000 | q.tinta : 0xFF000000 | GRIS[(i * 3 + y + x) % 4], b ? LightTexture.FULL_BRIGHT : LightTexture.pack(9, 9)); } }
        for (int i = Math.max(0, (int) c - 3); i < Math.min(TODAS.size(), (int) c + 5); i++) {
            float d = i - c, cerca = Math.max(0, 1 - Math.abs(d)), nace = sua(ab * 2.4F - .5F - Math.abs(d) * .22F) * Mth.clamp(3 - Math.abs(d), 0, 1); if (nace <= .02F) continue; boolean es = i == elegida; float va = es ? Mth.clamp((ts + pa) / 16, 0, 1) : 0; if (ts > 30) va = 0;
            float a = d * .30F, r = .62F * nace + .05F * cerca; s.pushPose(); s.translate(Mth.sin(a) * r * 1.15F, .34F - Mth.cos(a) * r - .20F * va, .05F * Math.abs(d) - .06F * cerca); s.mulPose(Axis.ZP.rotation(a)); if (va > 0) s.mulPose(Axis.YP.rotation(va * va * 9)); float g = (.80F + .22F * cerca) * nace; s.scale(g, g, g);
            carta(s, TODAS.get(i), edad, cerca, va, q); s.popPose();
        }
    }
    private static final int[] GRIS = {0x2A2830, 0x3A3842, 0x4C4A56, 0x625F6E};
    static final int CW = 13, CH = 19; static final float PX = .0155F;
    /** Una carta: trece por diecinueve pixeles, con la criatura de pie sobre ella. */
    private static void carta(PoseStack s, RedCartas.Una c, float edad, float cerca, float va, Estilo q) {
        boolean fuera = c.uso() != 0, cansa = descansa(c) > 0; int tinta = 0xFF000000 | (fuera ? 0x5A5866 : cansa ? 0x8A3A48 : q.tinta), claro = Nube.mezcla(tinta, 0xFFFFFFFF, .45F); Vector3f v = new Vector3f(); var P = s.last().pose(); float barre = edad * .45F % (CH + 14);
        for (int y = 0; y < CH; y++) for (int x = 0; x < CW; x++) {
            boolean es = x == 0 || y == 0 || x == CW - 1 || y == CH - 1, esq = (x == 0 || x == CW - 1) && (y == 0 || y == CH - 1), marco = (x == 2 || x == CW - 3) && y > 1 && y < 14 || (y == 2 || y == 13) && x > 1 && x < CW - 2, punto = y == 16 && x >= 4 && x <= 8 && x % 2 == 0; int n = (x - 4) / 2; if (esq) continue; float h = ((x * 7 + y * 13) * .618034F) % 1; if (va > h) continue;
            int k = es ? (h + edad * .02F) % 1 > .86F ? claro : tinta : marco ? Nube.mezcla(tinta, 0xFF000000 | q.fondo, .55F) : punto ? n < c.nivel() ? claro : 0xFF33303C : Nube.mezcla(0xFF000000 | q.fondo, tinta, Math.abs(y - barre) < 1 ? .35F : (y & 1) == 0 ? .10F : .03F); if (cansa && y == 14 && x > 1 && x < CW - 2) k = x - 2 < (CW - 4) * (1 - descansa(c) / 3600F) ? claro : 0xFF33303C;
            v.set((x - (CW - 1) / 2F) * PX, (y - (CH - 1) / 2F) * PX, 0); P.transformPosition(v); Nube.justo(v.x, v.y, v.z, PX * .56F * esc(s), k, LightTexture.FULL_BRIGHT);
        }
        String cu = Mazo.cuerpo(c.especie()); if (cu == null || va > .8F) return; Cuerpo6 b = Especie.entera(cu); s.pushPose(); s.translate(0, .066F, -.030F - .05F * cerca); float e = .088F * (1 + .28F * cerca) * (cu.equals("escriba") ? .8F : 1); s.scale(e, e, e); s.mulPose(Axis.YP.rotation(Mth.sin(edad * .05F) * .5F * cerca)); s.translate(0, -1.5F, 0);
        NubeViva.Aire w = new NubeViva.Aire(); w.edad = edad; w.a = w.b = tinta & 0xFFFFFF; w.repta = 0; w.fuerza = fuera ? .2F : 1.1F; w.holo = fuera; Quimera.armado = 9999; Quimera.dibuja(s, new Quimera.Receta(b.torso(), b.cabeza(), b.bd(), b.bi(), b.patas(), b.espalda()), w, LightTexture.FULL_BRIGHT, edad, 0, 0, 1); Quimera.armado = -1; s.popPose();
    }
    private static float esc(PoseStack s) { return s.last().pose().getScale(new Vector3f()).x; }

    // ------------------------------------------------------------------ lo que se ve al corromper
    private static void mal(PoseStack s, Vec3 o, Mal z, float pa) {
        var l = Minecraft.getInstance().level; float k = z.t + pa, sube = z.que == 0 ? Mth.clamp(k / z.n, 0, 1) : 1; Vec3 p = z.q != null && !z.q.isRemoved() ? z.q.getPosition(pa) : z.p; Entity j = l.getEntity(z.jugador); Vec3 mano = j == null ? p : j.getPosition(pa).add(0, j.getBbHeight() * .62, 0), al = mano.subtract(p).multiply(1, 0, 1).normalize(), la = new Vec3(-al.z, 0, al.x); int N = 260; Vector3f v = new Vector3f(); s.pushPose(); s.translate(-o.x, -o.y, -o.z); var P = s.last().pose();
        for (int i = 0; i < N; i++) {
            float h = (i * .618034F) % 1, g = (i * .7548777F) % 1, f = (i * .5698403F) % 1; int lado = i & 3; double r = z.an / 2 + .035, w = (g - .5) * z.an, x = lado == 0 ? r : lado == 1 ? -r : w, y = h * z.al, c = lado == 0 || lado == 1 ? w : lado == 2 ? r : -r; x = Math.round(x * 16) / 16D; c = Math.round(c * 16) / 16D; y = Math.round(y * 16) / 16D; if (h > sube) continue;
            Vec3 a = p.add(x, y + (z.que == 1 && f > .7F ? (k * .01F + f) % .3F : 0), c); boolean luz = z.que == 0 ? sube - h < .08F : Mth.sin(k * .15F + i) > .86F; float ta = .030F;
            // Se dobla en una carta y la carta vuela al brazo.
            if (z.que == 2) { float u = sua((k - f * 5) / 16), t2 = sua((k - 24) / 14); int cx = i % 13, cy = i / 13; Vec3 en = p.add(0, z.al * .55 + .3, 0).add(la.scale((cx - 6) * .040)).add(0, (9.5 - cy) * .040, 0), m = en.lerp(mano, t2); a = a.lerp(en, u); if (t2 > 0) a = m.lerp(mano, t2 * .6); luz = cx == 0 || cx == 12 || cy == 0 || cy == 19; ta = Mth.lerp(u, .030F, .021F) * (1 - .6F * t2); if (k > 40) continue; }
            if (z.que == 3) { a = a.add(0, -k * k * .006, 0); if (f < k / 20) continue; }
            v.set((float) a.x, (float) a.y, (float) a.z); P.transformPosition(v); Nube.solido(v.x, v.y, v.z, ta, luz ? 0xFFC8A8FF : f > .5F ? 0xFF1A1424 : f > .25F ? 0xFF3A2A5A : 0xFF6A48B0, luz ? LightTexture.FULL_BRIGHT : LightTexture.pack(10, 10));
        }
        // El hilo que va de la mano a la presa mientras la dobla.
        if (z.que == 0) for (int i = 0; i < 70; i++) { float u = (i / 70F + k * .02F) % 1, f = (i * .618034F) % 1; Vec3 a = mano.lerp(p.add(0, z.al * .6, 0), u).add(la.scale(.12 * Mth.sin(u * 9 + k * .3F) * Mth.sin(u * Mth.PI))).add(0, .10 * Mth.cos(u * 7 - k * .25F) * Mth.sin(u * Mth.PI), 0); v.set((float) a.x, (float) a.y, (float) a.z); P.transformPosition(v); if (u > .12F) Nube.solido(v.x, v.y, v.z, .022F, f > .7F ? 0xFFC8A8FF : 0xFF3A2A5A, f > .7F ? LightTexture.FULL_BRIGHT : LightTexture.pack(10, 10)); }
        s.popPose();
    }
}
