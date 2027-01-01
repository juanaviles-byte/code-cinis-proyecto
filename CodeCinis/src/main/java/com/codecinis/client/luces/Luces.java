package com.codecinis.client.luces;

import com.codecinis.client.*;
import com.codecinis.client.bloques.Gusto;
import com.codecinis.client.calidad.Calidad;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.FloatBuffer;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * La luz del mundo. Se dibuja despues del mundo y antes de la mano, del libro y de la interfaz: a ellos no los toca. En Ligero y Normal
 * no se compila, no se guarda ni se calcula nada. Lo que ve la tarjeta sale de {@code luces.json}, del relieve, de los focos y del estado
 * de quien juega; aqui solo se junta y se manda.
 */
public final class Luces {
    private static boolean lista, viva; /** El paso al que bajo el freno; se olvida al elegir otra calidad. */ private static Calidad tope = Calidad.MAXIMO; /** Solo para medir. */ static Calidad obliga;
    private static final Matrix4f DIRECTA = new Matrix4f(), INVERSA = new Matrix4f(); private static final Vector4f V = new Vector4f(); private static float hondo, antesHondo; private static final long ARRANCA = System.nanoTime();
    /** Un conjuro alumbra donde cae, con el color de su accion. */ private static final class Destello { Vec3 p; float r, g, b; int t; } private static final List<Destello> DESTELLOS = new ArrayList<>();
    /** Lo que cuesta en el procesador. */ public static long nanos, porTick, junta; public static int cuadros, ticks;
    private Luces() { }

    public static void conecta(IEventBus bus) {
        bus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener((ResourceManagerReloadListener) m -> { lista = Tonos.lee(m); RenderSystem.recordRenderCall(() -> { Pasos.olvida(); Materia.olvida(); }); }));
        MinecraftForge.EVENT_BUS.register(Luces.class); MinecraftForge.EVENT_BUS.register(Freno.class); MinecraftForge.EVENT_BUS.addListener(Prueba::orden); Calidad.alCambiar(() -> { tope = Calidad.MAXIMO; Freno.espera(); });
    }
    /** El nivel que de verdad se dibuja: el elegido, o el paso al que bajo el freno. */
    public static Calidad nivel() { if (obliga != null) return obliga; if (!Gusto.LUZ.si()) return Calidad.LIGERO; Calidad c = Calidad.actual(); return c.ordinal() > tope.ordinal() ? tope : c; }
    static boolean baja() { Calidad c = nivel(); if (c.ordinal() < Calidad.ALTO.ordinal()) return false; tope = Calidad.values()[c.ordinal() - 1]; return true; }
    /** Lo que se lee en Ajustes. */ public static String estado() { return !Gusto.LUZ.si() ? "no" : Pasos.roto() ? "roto" : !Calidad.desde(Calidad.ALTO) ? "espera" : nivel() != Calidad.actual() ? "freno" : "si"; }
    public static void cambia() { if (nivel() != Calidad.actual() && Gusto.LUZ.si() && Calidad.desde(Calidad.ALTO)) { tope = Calidad.MAXIMO; Freno.espera(); return; } Gusto.LUZ.cambia(); tope = Calidad.MAXIMO; Freno.espera(); }
    private static boolean va() { return lista && !Pasos.roto() && nivel().ordinal() >= Calidad.ALTO.ordinal(); }
    public static void accion(Vec3 p, int c) { if (!viva) return; if (DESTELLOS.size() >= 3) DESTELLOS.remove(0); Destello d = new Destello(); d.p = p; d.r = (c >> 16 & 255) / 255F; d.g = (c >> 8 & 255) / 255F; d.b = (c & 255) / 255F; d.r *= d.r; d.g *= d.g; d.b *= d.b; DESTELLOS.add(d); }

    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return; Minecraft m = Minecraft.getInstance(); ClientLevel l = m.level;
        if (!va() || l == null || m.player == null) { if (viva) { viva = false; Pasos.suelta(); Relieve.suelta(); Focos.suelta(); Materia.suelta(); Tonos.olvida(); DESTELLOS.clear(); } return; }
        if (m.isPaused()) return; long t0 = System.nanoTime(); viva = true; boolean max = nivel() == Calidad.MAXIMO; Vec3 p = m.gameRenderer.getMainCamera().getPosition(); BlockPos b = BlockPos.containing(p); float alto = Mth.cos(l.getSunAngle(1));
        if (l.getGameTime() % 20 == 0) aguaCae = l.getBiome(b).value().getPrecipitationAt(b) == Biome.Precipitation.RAIN;
        Tonos.pasa(l, p, alto, aguaCae); Relieve.pasa(l, b, Tonos.relieve()); Focos.pasa(l, b, max ? 12 : 6); if (max) Materia.pasa(l, p, 8); else if (Materia.telaA() != 0) Materia.suelta(); DESTELLOS.removeIf(d -> ++d.t > 16);
        antesHondo = hondo; float q = 0; if (Tonos.relieve() && Relieve.listo() > 0 && !Relieve.agua(b.getX(), b.getZ())) q = Mth.clamp((Math.min(Relieve.suelo(b.getX(), b.getZ()), Relieve.piso(b.getX(), b.getZ())) - (float) p.y - 2) / 7, 0, 1); hondo += (q - hondo) * .12F; if (Relieve.listo() < 1) { hondo = q; antesHondo = q; }
        porTick += System.nanoTime() - t0; ticks++;
    }
    private static boolean aguaCae, hayVista;
    @SubscribeEvent public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { DESTELLOS.clear(); Freno.espera(); }

    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alMundo(RenderLevelStageEvent e) {
        if (!viva) return;
        // Al final del mundo la pila puede venir movida por lo que dibujaron otros: la vista se toma al principio, recien puesta.
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) { DIRECTA.set(e.getProjectionMatrix()).mul(e.getPoseStack().last().pose()); hayVista = true; return; }
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || !hayVista || !va()) return; hayVista = false; Minecraft m = Minecraft.getInstance(); ClientLevel l = m.level; if (l == null || m.player == null) return; RenderTarget t = m.getMainRenderTarget(); if (t.getDepthTextureId() <= 0) return;
        long t0 = System.nanoTime(); boolean max = nivel() == Calidad.MAXIMO; float pa = e.getPartialTick(); Vec3 c = e.getCamera().getPosition(); DIRECTA.invert(INVERSA); FloatBuffer u = Pasos.U; u.clear(); INVERSA.get(0, u); DIRECTA.get(16, u); u.position(32);
        float[] A = Tonos.AIRE, H = Tonos.HONDO; float hon = Mth.lerp(pa, antesHondo, hondo), calma = ClientPrefs.calmFx() ? 1 : 0; boolean ciega = m.player.hasEffect(MobEffects.BLINDNESS) || m.player.hasEffect(MobEffects.DARKNESS); FogType f = e.getCamera().getFluidInCamera(); boolean mete = f != FogType.NONE;
        pon((float) Mth.positiveModulo(c.x, 128), (float) c.y, (float) Mth.positiveModulo(c.z, 128), (float) ((System.nanoTime() - ARRANCA) / 1e9 % 3600)); pon(t.width, t.height, 1F / t.width, 1F / t.height); pon(Relieve.listo(), hon, f == FogType.WATER && !ciega ? 2 : ciega || mete ? 1 : 0, Float.isNaN(l.effects().getCloudHeight()) || c.y > l.effects().getCloudHeight() - 8 ? 9999 : l.effects().getCloudHeight() - 1);
        // El sol sale por el este, pasa por arriba y cae al oeste. La sombra va un poco ladeada, para que se lea el volumen.
        float a = l.getSunAngle(pa), ax = -Mth.sin(a), ay = Mth.cos(a); boolean luna = ay < 0; if (luna) { ax = -ax; ay = -ay; } float seco = 1 - Tonos.lluvia * .9F, brilla = l.getMoonBrightness(), fuerza = !Tonos.astro() ? 0 : Mth.clamp((ay - .03F) / .20F, 0, 1) * seco * (luna ? .20F + .45F * brilla : 1), inc = 1F / Mth.sqrt(ax * ax + ay * ay + .0625F), bajo = 1 - Mth.clamp((ay - .1F) / .5F, 0, 1);
        pon(ax * inc, ay * inc, .25F * inc, fuerza); float rr = luna ? .80F : 1, rg = luna ? 1.10F : Mth.lerp(bajo, .88F, .58F), rb = luna ? 1.55F : Mth.lerp(bajo, .66F, .26F); float rayos = 0, sx = 0, sy = 0;
        if (max && Tonos.astro() && !mete && ay > -.02F) { V.set(ax, ay, 0, 0); DIRECTA.transform(V); if (V.w > .05F) { sx = V.x / V.w * .5F + .5F; sy = V.y / V.w * .5F + .5F; float fuera = Math.max(Math.abs(sx - .5F), Math.abs(sy - .5F)); rayos = seco * (luna ? .16F * brilla : .16F + .34F * bajo) * Mth.clamp((1.15F - fuera) / .5F, 0, 1) * Mth.clamp((ay + .02F) / .08F, 0, 1); if (rayos < .01F) rayos = 0; } }
        pon(rr, rg, rb, rayos); float[] fo = RenderSystem.getShaderFogColor(); float mz = A[Tonos.MEZCLA]; pon(Mth.lerp(mz, fo[0] * fo[0], A[Tonos.NIEBLA]), Mth.lerp(mz, fo[1] * fo[1], A[Tonos.NIEBLA + 1]), Mth.lerp(mz, fo[2] * fo[2], A[Tonos.NIEBLA + 2]), A[Tonos.ESPESOR]);
        base += ((Relieve.listo() > 0 ? Relieve.suelo(Mth.floor(c.x), Mth.floor(c.z)) : base) - base) * .02F; if (Math.abs(base - Relieve.suelo(Mth.floor(c.x), Mth.floor(c.z))) > 24) base = Relieve.suelo(Mth.floor(c.x), Mth.floor(c.z)); pon(base, A[Tonos.GRUESO], max && !mete && Relieve.listo() > 0 && base > -200 ? A[Tonos.BAJA] * Relieve.listo() : 0, 1); pon(H[Tonos.NIEBLA], H[Tonos.NIEBLA + 1], H[Tonos.NIEBLA + 2], H[Tonos.ESPESOR]);
        float dia = luna || !Tonos.relieve() ? 0 : Mth.clamp(ay / .35F, 0, 1) * (1 - Tonos.lluvia * .4F) * (Tonos.astro() ? 1 : 0); for (int i = 0; i < 2; i++) { float[] q = i == 0 ? A : H; pon(q[0], q[1], q[2], q[Tonos.SAT]); pon(q[4], q[5], q[6], q[Tonos.CONTRASTE]); pon(q[Tonos.EXPO], q[Tonos.PISO], q[Tonos.BORDE], i == 0 ? dia : 0); }
        pon(Mth.lerp(hon, A[Tonos.UMBRAL], H[Tonos.UMBRAL]), Mth.lerp(hon, A[Tonos.BRILLO], H[Tonos.BRILLO]), Mth.lerp(hon, A[Tonos.COLOR], H[Tonos.COLOR]), A[Tonos.CIELO]);
        float brasa = ClientBook.ember() / 100F, deuda = Mth.clamp(ClientBook.state().debt() / 100F, 0, 1); pon(max ? Tonos.humedad : 0, brasa, deuda, calma);
        // Focos: primero lo que acaba de pasar, luego la Brasa del libro y despues los del lugar.
        int lugar = u.position(); u.position(lugar + 4); int n = 0; for (Destello d : DESTELLOS) { float k = (d.t + pa) / 16F; k = calma > 0 ? Mth.sin(Math.min(1, k) * Mth.PI) * .5F : Math.min(1, k * 8) * (1 - k) * (1 - k) * 1.8F; foco(d.p.x - c.x, d.p.y + 1.1 - c.y, d.p.z - c.z, 7, d.r * k, d.g * k, d.b * k); n++; }
        if (ClientBook.isActive() && brasa > .02F) { Vec3 q = m.player.getEyePosition(pa).add(m.player.getViewVector(pa).scale(.6)).add(0, -.25, 0); /* Solo entibia lo que se tiene al lado: de noche lo oscuro se aclara mucho con muy poco, y con mas alcance encendia la escena entera. */ float k = .05F + .11F * brasa; int tu = com.codecinis.client.armadura.Vetas.color(com.codecinis.client.story.ClientStory.archetype(), false); float tr = (tu >> 16 & 255) / 255F, tg = (tu >> 8 & 255) / 255F, tb = (tu & 255) / 255F, tm = Math.max(.2F, Math.max(tr, Math.max(tg, tb))); tr = tr / tm * tr / tm; tg = tg / tm * tg / tm; tb = tb / tm * tb / tm; /* la brasa de siempre, tirada hacia el color de su clase */ foco(q.x - c.x, q.y - c.y, q.z - c.z, 1.7F + 1.1F * brasa, k * Mth.lerp(.6F, 1, tr), k * Mth.lerp(.6F, .42F, tg), k * Mth.lerp(.6F, .12F, tb)); u.put(u.position() - 1, 1); n++; }
        /* con vision nocturna ya esta todo claro: una luz encima no alumbra, mancha */ float ojo = Minecraft.getInstance().player != null && Minecraft.getInstance().player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION) ? .2F : 1; int caben = max ? 16 : 10; for (Focos.Foco q : Focos.puestos()) { if (n >= caben) break; float k = q.fuerza() * q.va * ojo; foco(q.x - c.x, q.y - c.y, q.z - c.z, q.q.radio(), q.r * k, q.g * k, q.b * k); n++; } int fin = u.position(); u.position(lugar); pon(Focos.PRESENCIA[0], Focos.PRESENCIA[1], Focos.PRESENCIA[2], n); u.position(57 * 4); com.codecinis.client.vivo.Estados.paraLaLuz(u, c, 4); while (u.position() < 65 * 4) u.put(0); Vec3 ci = l.getSkyColor(c, pa); pon((float) (ci.x * ci.x), (float) (ci.y * ci.y), (float) (ci.z * ci.z), l.getRainLevel(pa)); pon(ax, ay, luna ? 1 : 0, bajo); u.position(0); u.limit(u.capacity());
        if (max && Materia.telaA() == 0) max = false; if (max) cubo(l, c, pa, calma > 0, ojo);
        junta += System.nanoTime() - t0; Pasos.dibuja(t, max, Relieve.tela(), rayos > 0, sx, sy, fuerza > 0); nanos += System.nanoTime() - t0; cuadros++; Medidor.recoge();
    }
    /** El cubo de materia, los faroles que mas pesan y quien les hace sombra. */
    private static void cubo(ClientLevel l, Vec3 c, float pa, boolean calma, float ojo) {
        FloatBuffer f = Pasos.F; f.clear(); f.put((float) (Materia.x() - c.x)).put((float) (Materia.y() - c.y)).put((float) (Materia.z() - c.z)).put(Materia.listo()); var q = Materia.faroles(); int n = Math.min(8, q.size()); f.put(n).put(0).put(Materia.grano()).put(0); double t = (System.nanoTime() - ARRANCA) / 1e9;
        for (int i = 0; i < 8; i++) { if (i >= n) { for (int j = 0; j < 8; j++) f.put(0); continue; } var w = q.get(i); double fase = (w.id & 1023) * .7; /* una llama respira y se mece un poco; un farol cerrado no */ float k = w.va * ojo, mx = 0, mz = 0; if (w.llama && !calma) { k *= .94F + .06F * (float) (Math.sin(t * 7.3 + fase) * Math.sin(t * 4.1 + fase * 2)); mx = .035F * (float) Math.sin(t * 3.7 + fase); mz = .035F * (float) Math.cos(t * 2.9 + fase); } f.put((float) (w.x - c.x) + mx).put((float) (w.y - c.y)).put((float) (w.z - c.z) + mz).put(1 / (w.radio * w.radio)); f.put(w.r * k).put(w.g * k).put(w.b * k).put(0); }
        int b = Materia.cuerpos(l, f, c, pa, 12); while (f.position() < f.capacity()) f.put(0); f.put(5, b); f.flip();
    }
    private static float base = 64;
    private static void pon(float a, float b, float c, float d) { Pasos.U.put(a).put(b).put(c).put(d); }
    private static void foco(double x, double y, double z, float radio, float r, float g, float b) { pon((float) x, (float) y, (float) z, 1 / (radio * radio)); pon(r, g, b, 0); }
}
