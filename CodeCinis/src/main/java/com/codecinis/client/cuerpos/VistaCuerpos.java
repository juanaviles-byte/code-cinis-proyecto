package com.codecinis.client.cuerpos;

import com.codecinis.CodeCinis;
import com.codecinis.client.RuedaDeCuerpos;
import com.codecinis.core.cuerpos.Cambio;
import com.codecinis.core.cuerpos.Cambio.Fase;
import com.codecinis.core.cuerpos.Cuerpo;
import com.codecinis.cuerpos.Cuerpos;
import com.codecinis.cuerpos.RedCuerpos;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/** Lo que este juego sabe de cada jugador con otro cuerpo, y todo lo que cambia en su pantalla. */
@Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT)
public final class VistaCuerpos {
    /** Lo último que dijo el servidor. El reloj avanza solo aquí, sin más mensajes. */
    public static final class V {
        Cuerpo cuerpo;
        Fase fase = Fase.NADA;
        int t, dura = 1, tomados, confianza;
        /** Cuando empezo a girar, en su edad de jugador. */
        int giro = -99;
        float avance(float parcial) { return Mth.clamp((t + parcial) / Math.max(1, dura), 0, 1); }
        public Cuerpo cuerpo() { return cuerpo; }
        public Fase fase() { return fase; }
        public int tomados() { return tomados; }
    }

    private static final int HIERRO = 0x34323C, GRIETA = 0xA86EFF;
    private static final Map<Integer, V> DE = new HashMap<>();
    private static final RandomSource R = RandomSource.create();
    /** Lo último que se supo de cada cuerpo, para avisar en la rueda cuánto va a doler. */
    private static final int[] CONOCE = new int[Cuerpo.cuantos()];
    @Nullable private static CameraType antes;
    /** Solo para medir cuánto cuesta dibujarlo. */
    public static long nanos;
    public static int cuadros;

    private VistaCuerpos() { }

    @Mod.EventBusSubscriber(modid = CodeCinis.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    static final class AlArmar {
        private AlArmar() { }

        @SubscribeEvent
        static void capas(EntityRenderersEvent.AddLayers e) {
            DibujoCuerpo.prepara(e.getEntityModels());
            RedCuerpos.alVer = VistaCuerpos::recibe;
            RedCuerpos.alHacer = VistaCuerpos::hace;
            Cuerpos.tamanoEnCliente = VistaCuerpos::tamano;
            Cuerpos.ocupadoEnCliente = i -> fase(i) != Fase.NADA;
        }
    }

    private static void recibe(RedCuerpos.Ve n) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        V v = DE.computeIfAbsent(n.jugador(), i -> new V());
        Fase f = Fase.values()[n.fase()], a = v.fase;
        v.fase = f;
        v.cuerpo = Cuerpo.de(n.cuerpo());
        v.t = n.t();
        v.dura = n.dura();
        v.tomados = n.tomados();
        v.confianza = n.confianza();
        if (f == Fase.NADA || v.cuerpo == null) DE.remove(n.jugador());
        Entity e = mc.level.getEntity(n.jugador());
        if (e != null && a != f) e.refreshDimensions();
        if (mc.player == null || mc.player.getId() != n.jugador()) return;
        if (v.cuerpo != null) CONOCE[v.cuerpo.ordinal()] = n.confianza();
        if (a == f) return;
        // La primera vez con cada cuerpo se mira desde afuera; después vuelve a su vista.
        if (f == Fase.ENTRA && n.confianza() == 0 && mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            antes = CameraType.FIRST_PERSON;
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        } else if (f != Fase.ENTRA && antes != null) {
            mc.options.setCameraType(antes);
            antes = null;
        }
    }

    @Nullable public static V de(int id) { return DE.get(id); }

    @Nullable public static V mia() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p == null ? null : DE.get(p.getId());
    }

    public static Fase fase(int id) {
        V v = DE.get(id);
        return v == null ? Fase.NADA : v.fase;
    }

    /** El cuerpo cuyo tamaño ya rige, o nada. */
    @Nullable private static Cuerpo tamano(int id) {
        V v = DE.get(id);
        return v != null && (v.fase == Fase.DENTRO || v.fase == Fase.SALE) ? v.cuerpo : null;
    }

    public static int confianza(Cuerpo c) { return CONOCE[c.ordinal()]; }

    @SubscribeEvent
    public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) {
        DE.clear();
        Arrays.fill(CONOCE, 0);
        if (antes != null) Minecraft.getInstance().options.setCameraType(antes);
        antes = null;
    }

    // ------------------------------------------------------------------ los granos

    @SubscribeEvent
    public static void alPasar(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused() || DE.isEmpty()) return;
        // Con otro cuerpo no se lee: el libro se guarda solo.
        if (mia() != null) RuedaDeCuerpos.guardaElLibro();
        for (Map.Entry<Integer, V> par : DE.entrySet()) {
            V v = par.getValue();
            int z0 = Cambio.zonas((float) v.t / v.dura);
            v.t++;
            if (!(mc.level.getEntity(par.getKey()) instanceof AbstractClientPlayer p) || p.distanceToSqr(mc.gameRenderer.getMainCamera().getPosition()) > 1600) continue;
            if (p.isLocalPlayer() && mc.options.getCameraType().isFirstPerson()) continue;
            if (v.fase == Fase.ENTRA) {
                int z = Cambio.zonas((float) v.t / v.dura);
                granos(p, v.cuerpo, z > z0 ? 14 : 1, z > z0 ? .10 : .03, Math.max(0, z - 1), 1);
            } else if (v.fase == Fase.SALE) {
                granos(p, v.cuerpo, 3, .04, R.nextInt(Cambio.ZONAS), .6F);
            } else if (v.t % 5 == 0) {
                respira(p, v);
            }
        }
    }

    /** Ya cambiado suelta muy poco: brasas que suben del Horno y un grano de vez en cuando de los demás. */
    private static void respira(AbstractClientPlayer p, V v) {
        Cuerpo c = v.cuerpo;
        if (c == Cuerpo.HORNO) {
            Grano.suelta(p.clientLevel, p.getX() + R.nextGaussian() * .1, p.getY() + 1.95, p.getZ() + R.nextGaussian() * .1, R.nextGaussian() * .01, .05, R.nextGaussian() * .01,
                    R.nextBoolean() ? c.brillo : c.color, .035F, 0, 16, true);
        } else {
            Grano.suelta(p.clientLevel, p.getX() + (R.nextDouble() - .5) * c.ancho, p.getY() + R.nextDouble() * c.alto, p.getZ() + (R.nextDouble() - .5) * c.ancho, 0, 0, 0, c.color, .03F, .3F, 14, false);
        }
    }

    /** Cada zona suelta los suyos: del color del cuerpo, de hierro negro y de la grieta. */
    private static void granos(AbstractClientPlayer p, Cuerpo c, int n, double fuerza, int zona, float alto) {
        float a = p.yBodyRot * Mth.DEG_TO_RAD;
        double[] h = {1.25, 1.1, 1.7, 1.25, .4}, l = {.4, 0, 0, -.4, 0};
        double x = p.getX() + Mth.cos(a) * l[zona], y = p.getY() + h[zona] * alto, z = p.getZ() + Mth.sin(a) * l[zona];
        for (int i = 0; i < n; i++) {
            int q = R.nextInt(4), color = q == 0 ? GRIETA : q == 1 ? c.brillo : q == 2 ? c.color : HIERRO;
            Grano.suelta(p.clientLevel, x + R.nextGaussian() * .15, y + R.nextGaussian() * .18, z + R.nextGaussian() * .15,
                    R.nextGaussian() * fuerza, R.nextGaussian() * fuerza + .03, R.nextGaussian() * fuerza, color, .03F + R.nextFloat() * .03F, .7F, 18 + R.nextInt(12), q < 2);
        }
    }

    private static void anillo(AbstractClientPlayer p, Cuerpo c, int n, double fuerza, float cae) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n, k = fuerza * (.8 + R.nextDouble() * .5);
            Grano.suelta(p.clientLevel, p.getX() + Math.cos(a) * c.ancho * .7, p.getY() + .15 + R.nextDouble() * .4, p.getZ() + Math.sin(a) * c.ancho * .7, Math.cos(a) * k, cae * (.08 + R.nextDouble() * .12), Math.sin(a) * k, i % 3 == 0 ? c.brillo : c.color, .05F + R.nextFloat() * .04F, cae, 16 + R.nextInt(8), i % 3 == 0);
        }
    }

    private static void chorro(AbstractClientPlayer p, Cuerpo c, Vec3 o, Vec3 d, int n, float cae) {
        for (int i = 0; i < n; i++) {
            double k = .4 + R.nextDouble() * .4;
            Grano.suelta(p.clientLevel, o.x + d.x * .7, o.y - .45 + d.y * .7, o.z + d.z * .7, d.x * k + R.nextGaussian() * .05, d.y * k + R.nextGaussian() * .05, d.z * k + R.nextGaussian() * .05, i % 3 == 0 ? c.color : c.brillo, .04F + R.nextFloat() * .05F, cae, 12 + R.nextInt(8), true);
        }
    }

    /** L2, dibujado con los mismos granos. */
    private static void hace(RedCuerpos.Hace m) {
        Minecraft mc = Minecraft.getInstance();
        V v = DE.get(m.jugador());
        if (v == null || mc.level == null || !(mc.level.getEntity(m.jugador()) instanceof AbstractClientPlayer p)) return;
        Vec3 o = p.getEyePosition(), d = p.getViewVector(1);
        switch (v.cuerpo) {
            case HORNO -> {
                for (int i = 0; i < 70; i++) {
                    double k = .35 + R.nextDouble() * .35;
                    Grano.suelta(p.clientLevel, o.x + d.x * .7, o.y - .45 + d.y * .7, o.z + d.z * .7, d.x * k + R.nextGaussian() * .05, d.y * k + R.nextGaussian() * .05, d.z * k + R.nextGaussian() * .05,
                            i % 3 == 0 ? v.cuerpo.color : i % 3 == 1 ? v.cuerpo.brillo : 0xFFE9A8, .05F + R.nextFloat() * .06F, 0, 9 + R.nextInt(8), true);
                }
            }
            case YUNQUE -> {
                for (int i = 0; i < 56; i++) {
                    double a = i * Math.PI * 2 / 56, k = .28 + R.nextDouble() * .16;
                    Grano.suelta(p.clientLevel, p.getX() + Math.cos(a) * .7, p.getY() + .1, p.getZ() + Math.sin(a) * .7, Math.cos(a) * k, .10 + R.nextDouble() * .12, Math.sin(a) * k,
                            i % 4 == 0 ? v.cuerpo.brillo : i % 2 == 0 ? HIERRO : 0x6E6A72, .05F + R.nextFloat() * .05F, 1, 18 + R.nextInt(8), i % 4 == 0);
                }
            }
            case ESCRIBA -> {
                for (int i = 0; i < 30; i++) {
                    double a = i * Math.PI * 2 / 30;
                    Grano.suelta(p.clientLevel, p.getX(), p.getY() + .3, p.getZ(), Math.cos(a) * .5, .02, Math.sin(a) * .5, v.cuerpo.brillo, .03F, 0, 16, true);
                }
            }
            case TORRE, GEODA, RASTRO -> anillo(p, v.cuerpo, v.cuerpo == Cuerpo.TORRE ? 80 : 40, v.cuerpo == Cuerpo.RASTRO ? .6 : .32, v.cuerpo == Cuerpo.RASTRO ? 0 : .8F);
            case MAREA -> chorro(p, v.cuerpo, o, d, 80, .5F);
            case VAINA -> chorro(p, v.cuerpo, o, d, 26, .1F);
            case COBRE -> { anillo(p, v.cuerpo, 30, .4, 0); chorro(p, v.cuerpo, o, d, 24, 0); }
            case RODADOR -> { v.giro = p.tickCount; anillo(p, v.cuerpo, 34, .16, 1); }
            case ENJAMBRE -> {
                for (int i = 0; i < 90; i++) Grano.suelta(p.clientLevel, p.getX() + R.nextGaussian() * 1.6, p.getY() + 1 + R.nextGaussian() * .7, p.getZ() + R.nextGaussian() * 1.6, R.nextGaussian() * .03, .01, R.nextGaussian() * .03,
                        i % 3 == 0 ? v.cuerpo.color : v.cuerpo.brillo, .03F + R.nextFloat() * .03F, .12F, 30 + R.nextInt(20), i % 3 != 0);
            }
            case VELO -> {
                for (int i = 0; i < 50; i++) Grano.suelta(p.clientLevel, p.getX() + R.nextGaussian() * .3, p.getY() + R.nextDouble() * 2.2, p.getZ() + R.nextGaussian() * .3, -d.x * .1, .02, -d.z * .1, i % 3 == 0 ? v.cuerpo.brillo : v.cuerpo.color, .05F, 0, 20, i % 3 == 0);
            }
        }
    }

    // ------------------------------------------------------------------ el cuerpo

    /** Va primero y anula lo demás: con otro cuerpo no se ven el libro, la armadura ni ninguna capa. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void alDibujar(RenderPlayerEvent.Pre e) {
        if (!(e.getEntity() instanceof AbstractClientPlayer p)) return;
        V v = DE.get(p.getId());
        if (v == null || v.cuerpo == null) return;
        e.setCanceled(true);
        if (p.isInvisible() || p.isSpectator()) return;
        long t = System.nanoTime();
        DibujoCuerpo.dibuja(p, v, e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), e.getPartialTick());
        nanos += System.nanoTime() - t;
        cuadros++;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void alDibujarMano(RenderHandEvent e) {
        V v = mia();
        if (v == null || v.cuerpo == null) return;
        e.setCanceled(true);
        DibujoCuerpo.mano(Minecraft.getInstance().player, v, e.getHand() == InteractionHand.MAIN_HAND, e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), e.getPartialTick(), e.getSwingProgress());
    }

    // ------------------------------------------------------------------ el dolor en pantalla

    /** Late en cada zona: fuerte al reventar y después baja. */
    private static float dolor(@Nullable V v, float parcial) {
        if (v == null || v.fase != Fase.ENTRA) return 0;
        float a = v.avance(parcial), m = 0;
        for (int i = 0; i < Cambio.ZONAS; i++) if (a >= Cambio.empieza(i)) m = Math.max(m, 1 - (a - Cambio.empieza(i)) * 3.2F);
        return Mth.clamp(.25F + a * .4F + m * .45F, 0, 1) * Mth.clamp((1 - a) * 8, 0, 1);
    }

    /** Cuánto se puede mover la vista: el ajuste «Efectos de distorsión» del juego. En cero no se mueve nada. */
    private static float mueve() { return com.codecinis.client.ClientPrefs.calmFx() ? 0 : Minecraft.getInstance().options.screenEffectScale().get().floatValue(); }

    @SubscribeEvent
    public static void alAbrirVista(ViewportEvent.ComputeFov e) {
        V v = mia();
        if (v != null) e.setFOV(e.getFOV() * (1 - .12 * dolor(v, (float) e.getPartialTick()) * mueve()));
    }

    @SubscribeEvent
    public static void alMirar(ViewportEvent.ComputeCameraAngles e) {
        V v = mia();
        if (v == null || !Minecraft.getInstance().options.getCameraType().isFirstPerson()) return;
        float d = dolor(v, (float) e.getPartialTick()) * mueve(), t = v.t + (float) e.getPartialTick();
        e.setRoll(e.getRoll() + Mth.sin(t * .35F) * 2 * d);
        e.setPitch(e.getPitch() + (Mth.sin(t * .21F) * 1.6F + 5) * d);
    }

    @SubscribeEvent
    public static void alPintar(RenderGuiEvent.Pre e) {
        V v = mia();
        float d = dolor(v, e.getPartialTick());
        if (d <= 0) return;
        GuiGraphics g = e.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        g.setColor(1, 1, 1, d);
        g.blit(dibujo("dolor_sombra"), 0, 0, w, h, 0, 0, 256, 144, 256, 144);
        g.setColor(1, 1, 1, d * .9F);
        g.blit(dibujo("dolor" + Math.min(2, (int) (v.avance(0) * 3))), 0, 0, w, h, 0, 0, 256, 144, 256, 144);
        g.setColor(1, 1, 1, 1);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    static ResourceLocation dibujo(String n) { return Piezas.dibujo(n); }
}
