package com.codecinis.client.canciller;

import static com.codecinis.client.cuerpos.Cubitos.cubo;

import com.codecinis.client.cuerpos.*;
import com.codecinis.core.canciller.Ajedrez.Pieza;
import com.codecinis.hilo.Hilo;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** El tablero del Canciller en el suelo: las casillas por donde pasa la jugada y la pieza que la hace. Nada queda en el mundo. */
final class VistaAjedrez {
    private static final float P = 1 / 16F; private static final int CLARA = 0xEED197, OSCURA = 0x1F5F61, BORDE = 0x17140F, LUZ = 0xFFF0CC, ROJO = 0xC9372E, ORO = 0xC89A3C;
    /** alto desde el suelo, alto de la caja, ancho, corrido a los lados, y color: 0 claro, 1 luz, 2 rojo, 3 oro. En pixeles. */
    private static final float[][][] FORMA = {
        {{0, 1.5F, 6, 0, 0}, {1.5F, 1, 4, 0, 1}, {2.5F, 3, 2.4F, 0, 0}, {5.5F, .8F, 4, 0, 1}, {6.3F, 3, 3.2F, 0, 0}},
        {{0, 1.5F, 7, 0, 0}, {1.5F, 1, 5.4F, 0, 1}, {2.5F, 5, 4, 0, 0}, {7.5F, 1.2F, 6, 0, 1}, {8.7F, 1.6F, 1.6F, -2.2F, 0}, {8.7F, 1.6F, 1.6F, 0, 0}, {8.7F, 1.6F, 1.6F, 2.2F, 0}},
        {{0, 1.5F, 7, 0, 0}, {1.5F, 1, 5, 0, 1}, {2.5F, 4, 2.8F, 0, 0}, {6.5F, .9F, 4.6F, 0, 1}, {7.4F, 3.4F, 3.2F, 0, 0}, {10.8F, 1.6F, 1.6F, 0, 2}},
        {{0, 1.5F, 7, 0, 0}, {1.5F, 1, 5, 0, 1}, {2.5F, 4, 3, .4F, 0}, {6.5F, 3.4F, 3, -.4F, 0}, {7.4F, 2, 3, -2.4F, 1}, {9.9F, 1.4F, 1, .4F, 0}},
        {{0, 1.6F, 7.6F, 0, 0}, {1.6F, 1, 5.6F, 0, 1}, {2.6F, 5.4F, 3, 0, 0}, {8, 1, 5.2F, 0, 1}, {9, 2, 4, 0, 0}, {11, 1.6F, 1.1F, -2, 3}, {11, 1.6F, 1.1F, 0, 3}, {11, 1.6F, 1.1F, 2, 3}, {12.6F, 1.4F, 1.4F, 0, 2}},
        {{0, 1.6F, 7.6F, 0, 0}, {1.6F, 1, 5.6F, 0, 1}, {2.6F, 6, 3.4F, 0, 0}, {8.6F, 1, 5.4F, 0, 1}, {9.6F, 2, 3.8F, 0, 0}, {11.6F, 3.6F, 1.1F, 0, 2}, {12.8F, 1.1F, 3.2F, 0, 2}}};
    private static final int REY = 5;
    private static final class Una { final String que; final int de, p; final Vec3 a, b; int t; final int dura; Una(String que, int de, int p, Vec3 a, Vec3 b) { this.que = que; this.de = de; this.p = p; this.a = a; this.b = b; dura = switch (que) { case "punto" -> 300; case "mueve" -> 44; case "salta" -> 16; case "mate" -> 50; default -> 34; }; } }
    private static final List<Una> SON = new ArrayList<>(); private static ClientLevel donde; private VistaAjedrez() { }
    static void conecta() { MinecraftForge.EVENT_BUS.register(VistaAjedrez.class); Hilo.escucha("ajedrez", VistaAjedrez::llega); }

    private static void llega(CompoundTag t) {
        String q = t.getString("que"); int de = t.getInt("de"); if (q.equals("mueve") || q.equals("cae")) SON.removeIf(u -> u.de == de && u.que.equals("punto")); if (q.equals("punto")) { int n = 0; for (Una u : SON) if (u.de == de && u.que.equals("punto")) n++; if (n >= 4) for (Iterator<Una> i = SON.iterator(); i.hasNext(); ) { Una u = i.next(); if (u.de == de && u.que.equals("punto")) { i.remove(); break; } } }
        if (SON.size() < 48) SON.add(new Una(q, de, t.getInt("p"), new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")), new Vec3(t.getDouble("a"), t.getDouble("b"), t.getDouble("c"))));
    }
    @SubscribeEvent public static void pasa(TickEvent.ClientTickEvent e) {
        Minecraft m = Minecraft.getInstance(); if (e.phase != TickEvent.Phase.END || m.isPaused()) return; if (m.level != donde) { donde = m.level; SON.clear(); } if (m.level == null || SON.isEmpty()) return;
        for (Una u : SON) { u.t++; if (u.que.equals("mueve") && u.t == 10 || u.que.equals("salta") && u.t == 8) polvo(m.level, u.b, 10); if (u.que.equals("mate") && u.t == 18) polvo(m.level, u.b.add(0, .6, 0), 16); } SON.removeIf(u -> u.t >= u.dura);
    }
    private static void polvo(ClientLevel l, Vec3 v, int n) { var r = l.random; for (int i = 0; i < n; i++) Grano.suelta(l, v.x, v.y + .05, v.z, r.nextGaussian() * .06, .04 + r.nextDouble() * .06, r.nextGaussian() * .06, i % 2 == 0 ? CLARA : OSCURA, .06F, .5F, 10 + r.nextInt(8), false); }

    @SubscribeEvent public static void alMundo(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || SON.isEmpty()) return; Minecraft m = Minecraft.getInstance(); float pa = m.isPaused() ? 0 : e.getPartialTick(); Cubitos.abre(e);
        for (Una u : SON) { float t = u.t + pa, sale = Mth.clamp(t / 6, 0, 1), fin = Mth.clamp((u.dura - t) / 8, 0, 1), g = sale * fin; boolean mia = m.player != null && u.de == m.player.getId(); switch (u.que) {
            case "punto" -> { casillas(u.a, u.b, g * .55F, 1); pieza(u.p, u.b, (.55F + .45F * sale) * fin * .8F, 0, mia, u.a); }
            case "mueve" -> { casillas(u.a, u.b, fin, Mth.clamp(t / 8, 0, 1)); float f = Mth.clamp(t / 10, 0, 1); f = f * f * (3 - 2 * f); Vec3 v = u.a.lerp(u.b, f); pieza(u.p, v.add(0, u.p == Pieza.CABALLO.ordinal() ? Math.sin(f * Math.PI) * 1.2 : 0, 0), 1.5F * fin, 0, mia, u.a); }
            case "salta" -> { float f = Mth.clamp(t / 8, 0, 1); Vec3 v = u.a.lerp(u.b, f); pieza(Pieza.CABALLO.ordinal(), v.add(0, Math.sin(f * Math.PI) * 1.6, 0), 1.6F * fin, 0, mia, u.a); }
            // jaque: una corona roja sobre el; mate: el rey se acuesta.
            case "jaque" -> { float y = .35F + .12F * (1 - sale); for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; cubo(u.b.x + Math.cos(a) * .28, u.b.y + y, u.b.z + Math.sin(a) * .28, P * 2.2F * g, P * 2 * g, P * 2.2F * g, i % 2 == 0 ? ROJO : LUZ); if (i % 2 == 0) cubo(u.b.x + Math.cos(a) * .28, u.b.y + y + P * 2.2, u.b.z + Math.sin(a) * .28, P * 1.3F * g, P * 2.4F * g, P * 1.3F * g, ROJO); } }
            case "mate" -> { float c = Mth.clamp((t - 8) / 10, 0, 1); pieza(REY, u.b.add(0, .3, 0), 1.7F * g, c * c, false, u.a.add(1, 0, 0)); }
            case "cae" -> { float c = Mth.clamp((t - 3) / 9, 0, 1); pieza(Pieza.DAMA.ordinal(), u.b, 1.6F * g, c * c, mia, u.a.add(0, 0, 1)); }
            case "enroque" -> { float f = Mth.clamp(t / 12, 0, 1); casillas(u.a, u.b, fin, 1); pieza(REY, u.b.lerp(u.a, f), 1.4F * fin, 0, false, u.a); pieza(Pieza.TORRE.ordinal(), u.a.lerp(u.b, f).add(0, Math.sin(f * Math.PI) * 1.1, 0), 1.4F * fin, 0, mia, u.a); }
            default -> { } } }
        Cubitos.cierra();
    }
    /** Las casillas del camino, pegadas a los bloques: por eso se nota el tablero. */
    private static void casillas(Vec3 a, Vec3 b, float k, float hasta) { double l = Math.max(Math.abs(b.x - a.x), Math.abs(b.z - a.z)); int n = Math.min(16, (int) Math.round(l)); long antes = Long.MIN_VALUE; for (int i = 0; i <= n; i++) { double f = n == 0 ? 1 : i / (double) n; if (f > hasta) return; Vec3 v = a.lerp(b, f); int x = Mth.floor(v.x), z = Mth.floor(v.z); long id = (long) x << 32 ^ z & 0xFFFFFFFFL; if (id == antes) continue; antes = id; boolean c = (x + z & 1) == 0; float g = .92F * k; double y = piso(x, v.y, z); cubo(x + .5, y + .015, z + .5, g, .02F, g, c ? CLARA : OSCURA); cubo(x + .5, y + .02, z + .5, g * .8F, .03F, g * .8F, c ? 0xF8E4B8 : 0x2C7A7A); } }
    /** Encima de lo que haya: una capa de nieve tambien es suelo. */
    private static double piso(int x, double y, int z) { ClientLevel l = Minecraft.getInstance().level; if (l == null) return y; var b = new net.minecraft.core.BlockPos.MutableBlockPos(); for (int i = 1; i >= -2; i--) { var s = l.getBlockState(b.set(x, Mth.floor(y + .01) + i, z)); if (s.isAir()) continue; var f = s.getCollisionShape(l, b); double alto = s.getBlock() instanceof net.minecraft.world.level.block.SnowLayerBlock ? s.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) / 8.0 : f.isEmpty() ? -1 : f.max(net.minecraft.core.Direction.Axis.Y); if (alto >= 0) return b.getY() + alto; } return y; }
    /** @param cae de 0 parada a 1 acostada @param mira hacia donde queda la espalda */
    private static void pieza(int cual, Vec3 v, float g, float cae, boolean mia, Vec3 mira) {
        if (cual < 0 || cual >= FORMA.length || g <= .02F) return; v = new Vec3(v.x, Math.max(v.y, piso(Mth.floor(v.x), v.y, Mth.floor(v.z))), v.z); double dx = v.x - mira.x, dz = v.z - mira.z, l = Math.hypot(dx, dz); if (l < .01) { dx = 0; dz = 1; l = 1; } dx /= l; dz /= l; double an = cae * Math.PI / 2, co = Math.cos(an), si = Math.sin(an);
        for (float[] c : FORMA[cual]) { double h = (c[0] + c[1] / 2) * P * g, w = c[3] * P * g; double y = h * co, f = h * si; float alto = Mth.lerp(cae, c[1], c[2]) * P * g, an2 = c[2] * P * g, lar = Mth.lerp(cae, c[2], c[1]) * P * g; boolean ex = Math.abs(dx) > Math.abs(dz); int k = switch ((int) c[4]) { case 1 -> mia ? LUZ : 0x3E8C8A; case 2 -> ROJO; case 3 -> ORO; default -> mia ? CLARA : OSCURA; }; double y2 = v.y + y + (cae > 0 ? cae * c[2] * P * g / 2 : 0); /* un borde oscuro por debajo de cada caja la separa del suelo */ cubo(v.x - dx * w + dx * f, y2, v.z - dz * w + dz * f, ex ? lar : an2, alto, ex ? an2 : lar, k); }
        cubo(v.x, v.y + P * .3 * g, v.z, (1 - cae) * 8.4F * P * g, P * .5F * g, (1 - cae) * 8.4F * P * g, BORDE);
    }
}
