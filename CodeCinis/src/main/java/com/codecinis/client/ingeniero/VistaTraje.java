package com.codecinis.client.ingeniero;

import com.codecinis.client.cuerpos.Grano;
import com.codecinis.client.cuerpos.Piezas;
import com.codecinis.client.granos.Granos;
import com.codecinis.ingeniero.*;
import com.codecinis.ingeniero.Traje.Accion;
import com.mojang.blaze3d.vertex.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;
import org.joml.*;
import org.joml.Math;

/** Lo que este juego sabe de cada piel puesta, y lo que se ve en el mundo: el rayo de la palma, el tiron y la cupula. */
public final class VistaTraje {
    /** Ticks que tarda en correr por el cuerpo. */
    public static final int TARDA = 44;
    public static final class V { public String modelo = "piel"; public int tinte = 0xFF9632; boolean puesta; int t = 99; Accion que = Accion.NADA; int a, q = 99; Vec3 v = Vec3.ZERO; int abre = -1, abierta = 99; float cubre(float parcial) { float k = (t + parcial) / TARDA; return Mth.clamp(puesta ? k : 1 - k * 1.4F, 0, 1); } boolean seVe() { return puesta || cubre(0) > 0; } }
    private static final class D { Vec3 c; int t, nace, fin = -1; final List<float[]> toques = new ArrayList<>(); }
    private static final Map<Integer, V> DE = new HashMap<>();
    private static final Map<Integer, D> DOMOS = new HashMap<>();
    private static final RandomSource R = RandomSource.create();
    static V de(int id) { return DE.get(id); }

    /** Lo que se sabe de la piel llega por {@link VistaIngeniero}: aqui solo se nota cuando se pone, se saca o se abre. */
    static void piel(int id, int antes, int ahora) {
        V v = DE.computeIfAbsent(id, i -> new V());
        if (ahora > 0 && !v.puesta) { v.puesta = true; v.t = v.que == Accion.CUNA && v.q < Traje.CUNA ? TARDA + 9 : 0; }
        else if (ahora == 0 && v.puesta && !(v.que == Accion.CUNA && v.q < Traje.CUNA)) { v.puesta = false; v.t = 0; }
        else if (ahora < antes - 1 && v.t > TARDA && v.abierta > 30) { v.abre = R.nextInt(4); v.abierta = 0; }
    }
    /** Lo que la app dibuja del traje: cuanto cubre, el arma, la armadura y que esta haciendo. */
    public static void paraNexo(net.minecraft.client.player.LocalPlayer p, Map<String, Object> m) {
        V v = DE.get(p.getId());
        if (v == null || !v.seVe() || !v.modelo.equals("piel")) { m.put("piel", ""); m.put("cuna", ""); return; }
        m.put("piel", Math.round(v.cubre(0) * 100) + "|1|" + VistaIngeniero.nombreArma(p) + "|" + VistaIngeniero.nombreArmadura(p) + "|" + (v.q < 20 || v.que == Accion.SUJETA && v.q < Traje.SUJETA ? v.que.name().toLowerCase(java.util.Locale.ROOT) : ""));
        m.put("cuna", v.que == Accion.CUNA && v.q < Traje.CUNA ? String.valueOf(v.q * 100 / Traje.CUNA) : "");
    }

    /** El otro traje, que no usa la piel del Ingeniero pero corre y se abre igual. */
    public static V otro(int id, String modelo, int tinte, boolean puesta, boolean ya) {
        V v = DE.computeIfAbsent(id, i -> new V()); v.modelo = modelo; v.tinte = tinte; if (puesta != v.puesta) { v.puesta = puesta; v.t = ya ? TARDA + 9 : 0; v.que = Accion.NADA; } return v;
    }
    public static void abre(int id) { V v = DE.get(id); if (v != null && v.t > TARDA && v.abierta > 30) { v.abre = R.nextInt(4); v.abierta = 0; } }
    public static void olvida(int id) { DE.remove(id); }
    public static float cubre(int id) { V v = DE.get(id); return v == null || !v.puesta ? 0 : v.cubre(0); }
    /** La piel ya termino de correr. */
    static boolean puesta(Player p) { V v = DE.get(p.getId()); return v != null && v.puesta && v.t >= TARDA; }
    public static boolean cubierto(int id) { V v = DE.get(id); return v != null && v.puesta && v.t >= TARDA; }
    static boolean sujeta(Player p) { V v = DE.get(p.getId()); return v != null && v.que == Accion.SUJETA && v.q < Traje.SUJETA; }
    /** La cubre los granos: esta cerca y la grafica los mueve. */
    public static V conGranos(Player p) { V v = DE.get(p.getId()); return v != null && v.seVe() && Granos.para(p) ? v : null; }
    public static void recibe(RedIngeniero.TrajeHace m) {
        V v = DE.computeIfAbsent(m.jugador(), i -> new V()); Accion q = Accion.values()[m.que()];
        if (q == Accion.ABRE) { v.abre = m.a(); v.abierta = 0; return; }
        boolean corta = q == Accion.NADA && v.que == Accion.CUNA;
        v.que = q; v.a = m.a(); v.q = 0; v.v = new Vec3(m.x(), m.y(), m.z());
        // En la cuna la piel nace desde el primer momento; si un golpe la corta antes de tiempo, lo que habia se cae.
        if (q == Accion.CUNA) { v.puesta = true; v.t = TARDA + 9; }
        else if (corta && !VistaIngeniero.cubre(m.jugador())) { v.puesta = false; v.t = 0; }
    }
    public static void recibe(RedIngeniero.Cupula m) {
        D d = DOMOS.get(m.id());
        if (d == null) { if (m.t() == 0) return; d = new D(); d.c = new Vec3(m.cx(), m.cy(), m.cz()); DOMOS.put(m.id(), d); }
        d.t = m.t(); if (m.t() == 0 && d.fin < 0) d.fin = 0;
        if (m.toca()) { Vec3 n = new Vec3(m.x(), m.y(), m.z()).subtract(d.c).normalize(); d.toques.add(new float[] {(float) n.x, (float) n.y, (float) n.z, 0}); var l = Minecraft.getInstance().level; if (l != null) for (int i = 0; i < 8; i++) Grano.suelta(l, m.x(), m.y(), m.z(), R.nextGaussian() * .1, R.nextGaussian() * .1, R.nextGaussian() * .1, 0xFFC850, .04F, .3F, 14, true); }
    }
    @SubscribeEvent public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { DE.clear(); DOMOS.clear(); }

    @SubscribeEvent
    public static void alPasar(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused()) return;
        for (var x : DE.entrySet()) {
            V v = x.getValue(); v.t++; v.q++; v.abierta++;
            if (!(mc.level.getEntity(x.getKey()) instanceof AbstractClientPlayer p) || !v.seVe()) continue;
            boolean desde = p.isLocalPlayer() && mc.options.getCameraType().isFirstPerson();
            if (v.puesta && v.t < TARDA && !desde) { float k = (float) v.t / TARDA; for (int i = 0; i < 2; i++) Grano.suelta(mc.level, p.getX() + R.nextGaussian() * .25, p.getY() + 1.2 + R.nextGaussian() * (.1 + k * .5), p.getZ() + R.nextGaussian() * .25, 0, -.02, 0, i == 0 ? v.tinte : 0x62687A, .03F, .6F, 14, i == 0); }
            if (v.que == Accion.PALMA && v.q == 1) for (int i = 0; i < 8; i++) Grano.suelta(mc.level, v.v.x, v.v.y, v.v.z, R.nextGaussian() * .15, R.nextGaussian() * .15, R.nextGaussian() * .15, 0xFF9632, .045F, .5F, 14, true);
        }
        for (var i = DOMOS.values().iterator(); i.hasNext(); ) { D d = i.next(); d.nace++; if (d.t > 0) d.t--; if (d.fin >= 0 && ++d.fin > 14) i.remove(); d.toques.forEach(q -> q[3]++); d.toques.removeIf(q -> q[3] > 16); }
    }

    // ------------------------------------------------------------------ el cuerpo

    /** Mientras hace algo con el traje, el cuerpo entero toma esa pose: se dibuja aparte y vuelve al de siempre al terminar. */
    private static boolean posa(V v) {
        return v != null && Granos.hay() && switch (v.que) { case NADA, ABRE -> false; case CUNA -> v.q < Traje.CUNA; case SUJETA -> v.q < Traje.SUJETA + 5; case CAE -> v.q < 21; default -> v.q < 17; };
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void alDibujar(RenderPlayerEvent.Pre e) {
        if (e.isCanceled() || !(e.getEntity() instanceof AbstractClientPlayer p) || p.isInvisible() || p.isSpectator() || !Granos.para(p)) return;
        V v = DE.get(p.getId());
        if (!posa(v)) return;
        e.setCanceled(true);
        long t = com.codecinis.client.soberano.Reloj.empieza();
        DibujoTraje.ZONA = com.codecinis.armadura.Traje.zonas(p, 43);
        DibujoTraje.dibuja(p, v, e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), e.getPartialTick());
        com.codecinis.client.soberano.Reloj.termina(t);
    }

    @SubscribeEvent
    public static void alDibujarMano(RenderHandEvent e) {
        var p = Minecraft.getInstance().player; V v = p == null ? null : DE.get(p.getId());
        if (e.isCanceled() || !posa(v) || !com.codecinis.manos.Manos.libre(p) || !com.codecinis.armadura.Traje.lleva(p, net.minecraft.world.entity.EquipmentSlot.CHEST, 43)) return;
        e.setCanceled(true);
        if (e.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) DibujoTraje.manos(p, v, e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), e.getPartialTick());
    }

    // ------------------------------------------------------------------ en el mundo

    public static Vec3 mano(AbstractClientPlayer p, float parcial, float lado) {
        boolean desde = p.isLocalPlayer() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        Vec3 m = p.getViewVector(parcial), d = Vec3.directionFromRotation(0, p.getViewYRot(parcial) + 90);
        return p.getEyePosition(parcial).add(m.scale(desde ? .75 : .85)).add(d.scale(lado * (desde ? .24 : .30))).add(0, desde ? -.20 : -.22, 0);
    }

    @SubscribeEvent
    public static void alMundo(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance(); float parcial = e.getPartialTick();
        if (mc.level == null || DE.isEmpty() && DOMOS.isEmpty()) return;
        PoseStack pila = e.getPoseStack(); Vec3 o = e.getCamera().getPosition(); var b = mc.renderBuffers().bufferSource();
        pila.pushPose(); pila.translate(-o.x, -o.y, -o.z);
        for (var x : DE.entrySet()) {
            V v = x.getValue(); float q = v.q + parcial;
            if (!(mc.level.getEntity(x.getKey()) instanceof AbstractClientPlayer p)) continue;
            if (v.que == Accion.PALMA && q < 7) {
                float k = 1 - q / 7; boolean yo = p.isLocalPlayer() && mc.options.getCameraType().isFirstPerson(); Vec3 a = mano(p, parcial, 1), az = o.subtract(a).normalize().scale(.03);
                float g = yo ? .3F : 1; tubo(b.getBuffer(RenderType.lightning()), pila, a.add(az), v.v.add(az), o, .07F * k * g, 255, 232, 170, (int) (255 * k)); tubo(b.getBuffer(RenderType.lightning()), pila, a, v.v, o, .20F * k * g, 255, 120, 30, (int) (130 * k));
            }
            Entity w = v.que == Accion.TIRA && q < 13 ? mc.level.getEntity(v.a) : null;
            if (w != null) {
                Vec3 a = mano(p, parcial, 1), z = w.getPosition(parcial).add(0, w.getBbHeight() * .62, 0); float va = Mth.clamp(q / 3, 0, 1); z = a.lerp(z, va);
                float yo = p.isLocalPlayer() && mc.options.getCameraType().isFirstPerson() ? .35F : 1; Vec3 u = a; int n = 9; for (int i = 1; i <= n; i++) { float k = (float) i / n; Vec3 g = a.lerp(z, k).add(0, -Mth.sin(k * Mth.PI) * .18 * (1 - q / 13), 0).add(Mth.sin(i * 2.1F + q) * .03, Mth.cos(i * 1.7F + q) * .03, 0); tubo(b.getBuffer(RenderType.debugQuads()), pila, u, g, o, (.085F - .035F * k + (i % 3 == 0 ? .03F : 0)) * Mth.lerp(k, yo, 1), 84, 90, 106, 255); Vec3 az = o.subtract(u.lerp(g, .5)).normalize().scale(.04); tubo(b.getBuffer(RenderType.lightning()), pila, u.add(az), g.add(az), o, .03F * Mth.lerp(k, yo, 1), 255, 150, 50, 190); u = g; }
            }
        }
        for (D d : DOMOS.values()) cupula(d, pila, b, o, parcial);
        b.endBatch(RenderType.debugQuads()); b.endBatch(RenderType.lightning()); b.endBatch();
        pila.popPose();
    }

    /** Una cinta que siempre mira a la camara. */
    public static void tubo(VertexConsumer c, PoseStack pila, Vec3 a, Vec3 z, Vec3 ojo, float r, int R, int G, int B, int A) {
        if (r <= .002F || A < 4) return;
        Vec3 d = z.subtract(a), s = d.cross(ojo.subtract(a.lerp(z, .5))).normalize().scale(r); Matrix4f m = pila.last().pose();
        p(c, m, a.add(s), R, G, B, A); p(c, m, z.add(s), R, G, B, A); p(c, m, z.subtract(s), R, G, B, A); p(c, m, a.subtract(s), R, G, B, A);
        p(c, m, a.subtract(s), R, G, B, A); p(c, m, z.subtract(s), R, G, B, A); p(c, m, z.add(s), R, G, B, A); p(c, m, a.add(s), R, G, B, A);
    }
    private static void p(VertexConsumer c, Matrix4f m, Vec3 v, int R, int G, int B, int A) { c.vertex(m, (float) v.x, (float) v.y, (float) v.z).color(R, G, B, A).endVertex(); }

    /** La cupula: 162 puntos de una esfera hecha de triangulos; cada punto es una celda de seis lados (doce son de cinco). */
    private static Vec3[] centros; public static Vec3[][] celdas;
    public static void arma() {
        double f = (1 + java.lang.Math.sqrt(5)) / 2; List<Vec3> v = new ArrayList<>(); for (double[] q : new double[][] {{-1, f, 0}, {1, f, 0}, {-1, -f, 0}, {1, -f, 0}, {0, -1, f}, {0, 1, f}, {0, -1, -f}, {0, 1, -f}, {f, 0, -1}, {f, 0, 1}, {-f, 0, -1}, {-f, 0, 1}}) v.add(new Vec3(q[0], q[1], q[2]).normalize());
        int[][] t = {{0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11}, {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8}, {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9}, {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}};
        for (int k = 0; k < 2; k++) { Map<Long, Integer> h = new HashMap<>(); List<int[]> n = new ArrayList<>(); for (int[] q : t) { int[] m = new int[3]; for (int i = 0; i < 3; i++) { int a = q[i], b = q[(i + 1) % 3]; m[i] = h.computeIfAbsent((long) java.lang.Math.min(a, b) << 32 | java.lang.Math.max(a, b), z -> { v.add(v.get(a).add(v.get(b)).normalize()); return v.size() - 1; }); } n.add(new int[] {q[0], m[0], m[2]}); n.add(new int[] {q[1], m[1], m[0]}); n.add(new int[] {q[2], m[2], m[1]}); n.add(m); } t = n.toArray(new int[0][]); }
        List<List<Vec3>> l = new ArrayList<>(); for (int i = 0; i < v.size(); i++) l.add(new ArrayList<>());
        for (int[] q : t) { Vec3 c = v.get(q[0]).add(v.get(q[1])).add(v.get(q[2])).normalize(); for (int i : q) l.get(i).add(c); }
        centros = v.toArray(new Vec3[0]); celdas = new Vec3[centros.length][];
        for (int i = 0; i < centros.length; i++) { Vec3 n = centros[i], a = l.get(i).get(0).subtract(n).normalize(), s = n.cross(a); l.get(i).sort(Comparator.comparingDouble(q -> java.lang.Math.atan2(q.subtract(n).dot(s), q.subtract(n).dot(a)))); celdas[i] = l.get(i).toArray(new Vec3[0]); }
    }

    private static void cupula(D d, PoseStack pila, MultiBufferSource b, Vec3 ojo, float parcial) {
        if (centros == null) arma();
        float dentro = ojo.distanceTo(d.c) < Traje.RADIO ? .38F : 1, n = d.nace + parcial, fin = d.fin < 0 ? 0 : (d.fin + parcial) / 14;
        pila.pushPose(); pila.translate(d.c.x, d.c.y, d.c.z);
        Piezas c = Piezas.de("disco"); pila.pushPose(); pila.translate(0, 1.5, 0); pila.scale(-1, -1, 1); c.limpia(); c.gira("d", 0, n * .06F, 0);
        c.todo.render(pila, b.getBuffer(c.tipo), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY); c.brillo.render(pila, b.getBuffer(c.luz), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY); pila.popPose();
        VertexConsumer q = b.getBuffer(RenderType.lightning()); Matrix4f m = pila.last().pose(); float r = (float) Traje.RADIO;
        for (int i = 0; i < centros.length; i++) {
            Vec3 k = centros[i]; if (k.y < -.08) continue;
            // Sube desde el suelo hasta la punta y se apaga al reves.
            float en = Mth.clamp((n - 3 - (float) k.y * 9) / 4, 0, 1) * Mth.clamp(1.6F - fin * 1.6F - (float) k.y * .6F, 0, 1); if (en <= 0) continue;
            float toque = 0; for (float[] w : d.toques) { float x = (float) java.lang.Math.acos(Mth.clamp(k.x * w[0] + k.y * w[1] + k.z * w[2], -1, 1)), t = w[3] + parcial; toque = Math.max(toque, Math.max(0, 1 - Math.abs(x - t * .09F) * 3.2F) * (1 - t / 17)); }
            float nace = Mth.clamp(1 - Math.abs(n - 7 - (float) k.y * 9) / 5, 0, 1), lat = .5F + .5F * Mth.sin(n * .08F + i * 1.7F);
            int borde = (int) (dentro * en * (75 + 180 * Math.max(toque, nace))), fondo = (int) (dentro * en * (9 + 8 * lat + 130 * toque + 60 * nace)); Vec3[] v = celdas[i];
            for (int j = 0; j < v.length; j++) {
                Vec3 a = v[j], z = v[(j + 1) % v.length], a1 = a.lerp(k, .03).scale(r), z1 = z.lerp(k, .03).scale(r), a2 = a.lerp(k, .14).scale(r), z2 = z.lerp(k, .14).scale(r), o = k.scale(r);
                dos(q, m, a1, z1, z2, a2, 255, 200, 80, borde); dos(q, m, a2, z2, o, o, 255, 190, 70, fondo);
            }
        }
        pila.popPose();
    }
    private static void dos(VertexConsumer c, Matrix4f m, Vec3 a, Vec3 b, Vec3 d, Vec3 e, int R, int G, int B, int A) { p(c, m, a, R, G, B, A); p(c, m, b, R, G, B, A); p(c, m, d, R, G, B, A); p(c, m, e, R, G, B, A); p(c, m, e, R, G, B, A); p(c, m, d, R, G, B, A); p(c, m, b, R, G, B, A); p(c, m, a, R, G, B, A); }
}
