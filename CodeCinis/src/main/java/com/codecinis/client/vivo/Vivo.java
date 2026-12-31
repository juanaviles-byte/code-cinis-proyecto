package com.codecinis.client.vivo;

import com.codecinis.CodeCinis;
import com.codecinis.client.ClientPrefs;
import com.codecinis.client.bloques.Gusto;
import com.codecinis.client.calidad.Calidad;
import com.codecinis.core.vivo.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.senales.*;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.*;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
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
import org.joml.*;
import org.lwjgl.opengl.*;

/**
 * El mundo vivo. {@link Ojo} dice donde hay que, {@link Olas} que esta pasando, {@link Estados} como esta el lugar, y la tarjeta lo mueve
 * todo con dos programas: por cuadro, el procesador manda unos numeros y tres ordenes. En Ligero no existe: ni memoria ni cuentas.
 */
public final class Vivo {
    private static Tarjeta tarjeta; private static boolean leido, roto; private static ClientLevel mundo; private static Calidad nivel; private static final Regla.Momento M = new Regla.Momento(); private static final Matrix4f VISTA = new Matrix4f(); private static boolean hayVista;
    private static final ResourceLocation LAMINA = ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "textures/vivo/setas.png"); private static final float[] VALE = new float[Regla.CABEN];
    private static long tics; private static float abre, sol, vx, vz, freno = 1; /** Solo para probar: el tiempo que se ve, en segundos. */ public static float reloj = -1;
    /** Lo que cuesta en el procesador. */ public static long nanos, porTick, peor; public static int cuadros, ticks;
    private Vivo() { }
    static int de(int normal, int alto, int maximo) { return switch (nivel == null ? Calidad.NORMAL : nivel) { case LIGERO, NORMAL -> normal; case ALTO -> alto; case MAXIMO -> maximo; }; }

    public static void conecta(IEventBus bus) {
        bus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener((ResourceManagerReloadListener) m -> { leido = Libreta.lee(m); RenderSystem.recordRenderCall(() -> { apaga(); roto = false; }); })); bus.addListener(SetaViva::hornea);
        MinecraftForge.EVENT_BUS.register(Vivo.class); Hilo.escucha("vivo", Estados::llega); Hilo.escucha(Senales.QUE, Vivo::senal);
    }
    private static void senal(CompoundTag t) {
        ClientLevel l = Minecraft.getInstance().level; int q = t.getInt("q"), m = t.getInt("m"); if (l == null || tarjeta == null || q < 0 || q >= Senal.Que.values().length || m < 0 || m >= Senal.Medio.values().length) return; Olas.oye(l, Senal.Que.values()[q], Senal.Medio.values()[m], BlockPos.of(t.getLong("b")), t.getFloat("f"), t.getString("d"));
    }
    /** Con «particulas minimas» no sale nada suelto; los hongos siguen vivos, que no son particulas. */ private static float particulas() { return switch (Minecraft.getInstance().options.particles().get()) { case ALL -> 1; case DECREASED -> .5F; case MINIMAL -> 0; }; }
    private static boolean va() { return leido && !roto && Gusto.VIVO.si() && Calidad.desde(Calidad.NORMAL); }
    private static String lee(String n) { try (InputStream i = Minecraft.getInstance().getResourceManager().open(ResourceLocation.fromNamespaceAndPath(CodeCinis.ID, "shaders/vivo/" + n))) { return new String(i.readAllBytes(), StandardCharsets.UTF_8); } catch (IOException e) { throw new UncheckedIOException(e); } }
    private static void apaga() { Ojo.suelta(tarjeta); Olas.suelta(); Estados.suelta(); if (tarjeta != null) { tarjeta.suelta(); tarjeta = null; } mundo = null; hayVista = false; }

    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return; Minecraft m = Minecraft.getInstance(); ClientLevel l = m.level; if (!va() || l == null || m.player == null) { if (tarjeta != null) apaga(); return; } if (m.isPaused()) return; long t0 = System.nanoTime();
        try {
            if (tarjeta != null && (nivel != Calidad.actual() || mundo != l)) apaga(); if (tarjeta == null) { nivel = Calidad.actual(); mundo = l; Libreta.olvida(); tarjeta = new Tarjeta(Vivo::lee, de(5120, 17600, 40960), de(6400, 17600, 38400), de(3200, 9600, 20800), de(0, 12800, 28800)); SetaViva.cuales = Libreta.aparte(nivel != Calidad.NORMAL); com.mojang.blaze3d.vertex.BufferUploader.invalidate(); M.humedo = 0; }
            tics++; Vec3 p = m.gameRenderer.getMainCamera().getPosition(); BlockPos b = BlockPos.containing(p); momento(l, b); Estados.pasa(p); Ojo.pasa(l, b, tarjeta, nivel.ordinal(), de(2, 3, 4), de(220_000, 420_000, 650_000)); Olas.pasa(l, m.player, M, ClientPrefs.calmFx());
            float k = particulas() * freno; for (Regla r : Libreta.REGLAS) { float v = r.vale(M) * k; VALE[r.numero] += (v - VALE[r.numero]) * .06F; if (VALE[r.numero] < .004F) VALE[r.numero] = 0; } GL15C.glBindBuffer(GL15C.GL_ARRAY_BUFFER, 0);
        } catch (RuntimeException x) { falla(x); }
        long q = System.nanoTime() - t0; porTick += q; peor = java.lang.Math.max(peor, q); ticks++;
    }
    private static void falla(RuntimeException x) { roto = true; com.mojang.logging.LogUtils.getLogger().error("Code Cinis: lo vivo no anda en este equipo; se apaga y el juego sigue igual", x); try { apaga(); } catch (RuntimeException y) { tarjeta = null; } }
    /** La hora, el cielo y el viento, suaves: nada salta. */
    private static void momento(ClientLevel l, BlockPos b) {
        boolean cielo = l.dimensionType().hasSkyLight(), fija = l.dimensionType().hasFixedTime(); float alto = Mth.cos(l.getSunAngle(1)); if (!cielo) { M.noche = 1; M.ocaso = 0; sol = 0; abre = 1; } else if (fija) { M.noche = .8F; M.ocaso = .3F; sol = Mth.clamp((l.getSkyDarken(1) - .2F) / .8F, 0, 1) * .5F; abre = .85F; }
        else { M.noche = Mth.clamp((.06F - alto) / .26F, 0, 1); M.ocaso = Mth.clamp(1 - java.lang.Math.abs(alto - .02F) / .22F, 0, 1); sol = Mth.clamp((l.getSkyDarken(1) - .2F) / .8F, 0, 1); abre = Mth.clamp((.22F - alto) / .42F, 0, 1); } M.luna = l.getMoonBrightness();
        Biome.Precipitation q = tics % 20 == 1 ? l.getBiome(b).value().getPrecipitationAt(b) : cae; cae = q; float ll = q == Biome.Precipitation.NONE || !cielo ? 0 : l.getRainLevel(1); M.lluvia += (ll - M.lluvia) * .02F; M.tormenta = l.getThunderLevel(1); M.humedo = Mth.clamp(M.humedo + (M.lluvia > .3F && q == Biome.Precipitation.RAIN ? .003F * M.lluvia : -.0006F), 0, 1);
        double t = (tics + Mth.murmurHash3Mixer(l.dimension().location().hashCode()) % 9999) * .05; float a = (float) (t * .011 + 1.1 * java.lang.Math.sin(t * .017)), f = (cielo ? .55F : .25F) * (1 + .5F * (float) java.lang.Math.sin(t * .09)) + 1.5F * M.lluvia + 1.6F * M.lluvia * M.tormenta + (cielo ? Mth.clamp((b.getY() - 110) / 90F, 0, 1.2F) : 0); vx += (Mth.cos(a) * f - vx) * .02F; vz += (Mth.sin(a) * f - vz) * .02F;
    }
    private static Biome.Precipitation cae = Biome.Precipitation.NONE;

    @SubscribeEvent(priority = EventPriority.HIGH) public static void alMundo(RenderLevelStageEvent e) {
        if (tarjeta == null || mundo == null) return; if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) { VISTA.set(e.getProjectionMatrix()).mul(e.getPoseStack().last().pose()); hayVista = true; return; }
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || !hayVista) return; hayVista = false; Minecraft m = Minecraft.getInstance(); if (m.player == null || Ojo.PINTA.isEmpty() || m.player.hasEffect(MobEffects.BLINDNESS)) return; Camera c = e.getCamera(); FogType f = c.getFluidInCamera(); if (f == FogType.LAVA || f == FogType.POWDER_SNOW) return; long t0 = System.nanoTime();
        frena(t0); float pa = e.getPartialTick(), lejos = de(30, 46, 62); if (f == FogType.WATER) lejos = java.lang.Math.min(lejos, 26); Vec3 o = c.getPosition(); FloatBuffer V = tarjeta.V; VISTA.get(0, V); float t = reloj >= 0 ? reloj : (float) ((tics + pa) * .05 % 8192); Vector3f iz = c.getLeftVector(), ar = c.getUpVector(), mi = c.getLookVector();
        pon(V, 4, (float) (Ojo.bx - o.x), (float) (Ojo.by - o.y), (float) (Ojo.bz - o.z), t); pon(V, 5, M.noche, M.lluvia, M.humedo, sol); pon(V, 6, vx, vz, .25F + .75F * M.luna, lejos); pon(V, 7, iz.x, iz.y, iz.z, abre); pon(V, 8, ar.x, ar.y, ar.z, 1); V.put(39, ClientPrefs.calmFx() ? 1 : 0); Olas.escribe(V, pa); Estados.escribe(V); V.put(58 * 4, VALE);
        // Lo que queda a la espalda no se manda a pintar.
        for (Tarjeta.Trozo q : Ojo.PINTA) { float x = q.x + Ojo.bx - (float) o.x, y = q.y + Ojo.by - (float) o.y, z = q.z + Ojo.bz - (float) o.z; q.seVe = x * mi.x + y * mi.y + z * mi.z > -16 && x * x + z * z < (lejos + 12) * (lejos + 12); }
        try { pinta(m); } catch (RuntimeException x) { falla(x); } nanos += System.nanoTime() - t0; cuadros++;
    }
    private static void pon(FloatBuffer V, int k, float a, float b, float c, float d) { V.put(k * 4, a).put(k * 4 + 1, b).put(k * 4 + 2, c).put(k * 4 + 3, d); }
    private static void pinta(Minecraft m) {
        m.gameRenderer.lightTexture().turnOnLightLayer(); int claro = RenderSystem.getShaderTexture(2), lamina = m.getTextureManager().getTexture(LAMINA).getId(); RenderSystem.activeTexture(GL13C.GL_TEXTURE1); RenderSystem.bindTexture(lamina); RenderSystem.activeTexture(GL13C.GL_TEXTURE0); RenderSystem.bindTexture(claro);
        RenderSystem.enableDepthTest(); RenderSystem.depthFunc(515); RenderSystem.depthMask(true); RenderSystem.disableBlend(); RenderSystem.disableCull(); tarjeta.pintados = tarjeta.ordenes = 0; tarjeta.pinta(Tarjeta.CUERPOS, Ojo.PINTA); if (nivel != Calidad.NORMAL) { RenderSystem.activeTexture(GL13C.GL_TEXTURE1); RenderSystem.bindTexture(m.getModelManager().getAtlas(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS).getId()); tarjeta.pinta(Tarjeta.PLANTAS, Ojo.PINTA); RenderSystem.bindTexture(lamina); }
        RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc(); tarjeta.pinta(Tarjeta.MOTAS, Ojo.PINTA); RenderSystem.depthMask(false); RenderSystem.enablePolygonOffset(); RenderSystem.polygonOffset(-1, -10); tarjeta.pinta(Tarjeta.SUELOS, Ojo.PINTA);
        RenderSystem.polygonOffset(0, 0); RenderSystem.disablePolygonOffset(); RenderSystem.depthMask(true); RenderSystem.disableBlend(); RenderSystem.enableCull(); GlStateManager._glUseProgram(0); GlStateManager._glBindVertexArray(0); GL15C.glBindBuffer(GL15C.GL_ARRAY_BUFFER, 0); com.mojang.blaze3d.vertex.BufferUploader.invalidate();
        RenderSystem.activeTexture(GL13C.GL_TEXTURE1); RenderSystem.bindTexture(0); RenderSystem.activeTexture(GL13C.GL_TEXTURE0); RenderSystem.bindTexture(0); m.gameRenderer.lightTexture().turnOffLightLayer();
    }
    /** El mismo freno de los granos: si el equipo va justo, sale menos. */
    private static long ultimo; private static void frena(long t) { if (ultimo != 0) { float ms = (t - ultimo) / 1e6F; if (ms < 200) freno = Mth.clamp(freno + (ms > com.codecinis.client.calidad.Topes.justo() * 1.1F ? -.004F : .003F), .35F, 1); } ultimo = t; }

    /** De que color alumbra el hongo de ese bloque, o -1 si no es uno. */ public static int luzDe(net.minecraft.world.level.block.state.BlockState s, int x, int z) { if (!leido) return -1; Clase c = Libreta.de(s); return c.seta >= 0 ? Seta.luz(c.seta, x, z) : c.gigante >= 0 ? Seta.luz(c.gigante, x, z) : -1; }
    public static boolean anda() { return tarjeta != null; }
    /** Lo que se lee en Ajustes. */ public static String estado() { return !Gusto.VIVO.si() ? "no" : roto ? "roto" : Calidad.desde(Calidad.NORMAL) ? "si" : "espera"; }
    /** Cuanto alumbran ahora los hongos, de 0 a 1. */ public static float deNoche() { return tarjeta == null ? 0 : abre * (1 - .8F * M.lluvia); }
    public static String dice() { return tarjeta == null ? "apagado, roto " + roto : nivel + ", " + Ojo.dice() + "; " + Olas.dice() + "; " + Estados.dice() + String.format("; llenas %d %d %d; pintados %d; freno %.2f; noche %.2f abre %.2f lluvia %.2f humedo %.2f viento %.2f,%.2f", tarjeta.llenas(0), tarjeta.llenas(1), tarjeta.llenas(2), tarjeta.pintados, freno, M.noche, abre, M.lluvia, M.humedo, vx, vz); }
}
