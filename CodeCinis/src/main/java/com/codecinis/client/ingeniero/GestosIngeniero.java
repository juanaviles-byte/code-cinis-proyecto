package com.codecinis.client.ingeniero;

import com.codecinis.client.soberano.Reloj;
import com.codecinis.core.piel.Surco;
import com.codecinis.ingeniero.Ingeniero;
import com.codecinis.ingeniero.RedIngeniero;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Vector3f;

/**
 * Lo que dejan en el mundo las armas del Ingeniero: el suelo que levanta el mazo y las chispas del taladro. El suelo son
 * cuatro trozos dibujados con la textura del bloque que hay ahí, una grieta de luz y partículas del mismo bloque: no se toca
 * ningún bloque ni se crea ninguna entidad. Salen del suelo, se inclinan y vuelven a él.
 */
public final class GestosIngeniero {
    /** Atacar es siempre este rojo; dar forma, este naranja. */
    static final int ATACA = 0xE8323C;
    private static final DustParticleOptions CHISPA = polvo(ATACA), VIRUTA = polvo(0xFF9632);
    private static final ResourceLocation LISO = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final int TROZOS = 4, SUBE = 3, DURA = 16, A_LA_VEZ = 4;

    /** Un golpe en el suelo que se está viendo. Se reutilizan: nunca hay más de cuatro. */
    private static final class Golpe {
        long desde = Long.MIN_VALUE / 2;
        Surco surco;
        float lado;
        final BlockState[] bloque = new BlockState[5];
        final TextureAtlasSprite[] dibujo = new TextureAtlasSprite[5];
        final int[] luz = new int[5];
        final BlockPos[] donde = new BlockPos[5];
    }

    private static final Golpe[] GOLPES = new Golpe[A_LA_VEZ];
    private static int siguiente;
    /** Hasta cuándo hay algo que dibujar: fuera de eso no se hace nada. */
    private static long hasta = Long.MIN_VALUE / 2;

    static {
        for (int i = 0; i < A_LA_VEZ; i++) GOLPES[i] = new Golpe();
    }

    private GestosIngeniero() { }

    private static DustParticleOptions polvo(int c) { return new DustParticleOptions(new Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F), .6F); }

    private static boolean pocas() { return Minecraft.getInstance().options.particles().get() == ParticleStatus.MINIMAL; }

    // ---------------------------------------------------------------- lo que llega del servidor

    public static void recibe(RedIngeniero.Hace m) {
        ClientLevel l = Minecraft.getInstance().level;
        if (l == null) return;
        VistaIngeniero.hace(m.jugador(), m.gesto(), l.getGameTime());
        if (m.gesto() == Ingeniero.Gesto.SUELO && m.dato() > 0) suelo(l, m);
        else if (m.gesto() == Ingeniero.Gesto.PERFORA && m.dato() > 0 && !pocas()) {
            for (int i = 0; i < 2; i++) l.addParticle(CHISPA, m.x() + azar(l, .5), m.y() + azar(l, .5), m.z() + azar(l, .5), 0, 0, 0);
            l.addParticle(ParticleTypes.CRIT, m.x(), m.y(), m.z(), azar(l, .6), .1, azar(l, .6));
        }
    }

    private static double azar(ClientLevel l, double ancho) { return (l.random.nextDouble() - .5) * ancho; }

    private static void suelo(ClientLevel l, RedIngeniero.Hace m) {
        Golpe g = GOLPES[siguiente];
        siguiente = (siguiente + 1) % A_LA_VEZ;
        double dx = -Mth.sin(m.lado() * Mth.DEG_TO_RAD), dz = Mth.cos(m.lado() * Mth.DEG_TO_RAD);
        g.surco = Ingeniero.surco(l, m.x(), m.y(), m.z(), dx, dz);
        g.lado = m.lado();
        for (int i = 0; i < g.surco.largo(); i++) {
            BlockPos b = BlockPos.containing(g.surco.x + dx * (i + 1), g.surco.suelo(i) - .01, g.surco.z + dz * (i + 1));
            BlockState s = l.getBlockState(b);
            g.donde[i] = b;
            g.bloque[i] = s;
            g.dibujo[i] = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getTexture(s, l, b);
            g.luz[i] = LevelRenderer.getLightColor(l, b.above());
        }
        g.desde = l.getGameTime();
        hasta = g.desde + DURA + TROZOS;
    }

    // ---------------------------------------------------------------- las partículas, un paso por tick

    @SubscribeEvent
    public static void alPasarGestos(TickEvent.ClientTickEvent e) {
        ClientLevel l = Minecraft.getInstance().level;
        if (e.phase != TickEvent.Phase.END || l == null || l.getGameTime() > hasta || Minecraft.getInstance().isPaused()) return;
        int cuantas = pocas() ? 2 : 6;
        for (Golpe g : GOLPES) {
            int i = (int) Mth.clamp(l.getGameTime() - g.desde, -1, 99);
            if (g.surco == null || i < 0 || i >= g.surco.largo()) continue;
            BlockParticleOption polvo = new BlockParticleOption(ParticleTypes.BLOCK, g.bloque[i]).setPos(g.donde[i]);
            double x = g.surco.x + g.surco.dx * (i + 1), z = g.surco.z + g.surco.dz * (i + 1);
            for (int k = 0; k < cuantas; k++) l.addParticle(polvo, x + azar(l, 1.2), g.surco.suelo(i) + .1, z + azar(l, 1.2), azar(l, .3), .25, azar(l, .3));
        }
    }

    @SubscribeEvent
    public static void alSalirGestos(ClientPlayerNetworkEvent.LoggingOut e) {
        hasta = Long.MIN_VALUE / 2;
        for (Golpe g : GOLPES) g.surco = null;
    }

    // ---------------------------------------------------------------- el dibujo

    @SubscribeEvent
    public static void alDibujarGestos(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.getGameTime() > hasta) return;
        long desde = Reloj.empieza();
        MultiBufferSource b = mc.renderBuffers().bufferSource();
        Vec3 c = e.getCamera().getPosition();
        PoseStack pila = e.getPoseStack();
        for (Golpe g : GOLPES) {
            if (g.surco == null) continue;
            float edad = mc.level.getGameTime() - g.desde + e.getPartialTick();
            if (edad < 0 || edad > DURA + TROZOS) continue;
            trozos(g, edad, pila, b, c);
            grieta(g, edad, pila, b, c);
        }
        Reloj.termina(desde);
    }

    /** De 0 a 1: cuánto asoma algo que empezó hace esos ticks. Sube de golpe y baja despacio. */
    private static float asoma(float t) {
        if (t <= 0 || t >= DURA) return 0;
        if (t < SUBE) return 1 - (1 - t / SUBE) * (1 - t / SUBE);
        float k = (t - SUBE) / (DURA - SUBE);
        return 1 - k * k;
    }

    private static void trozos(Golpe g, float edad, PoseStack pila, MultiBufferSource b, Vec3 c) {
        VertexConsumer out = b.getBuffer(Sheets.cutoutBlockSheet());
        int largo = g.surco.largo();
        for (int i = 0; i < Math.min(TROZOS, largo); i++) {
            float a = asoma(edad - i);
            if (a <= 0) continue;
            // El primero sale a un bloque del jugador y el último, al final de la línea.
            int paso = largo <= TROZOS ? i : Math.round(i * (largo - 1) / (TROZOS - 1F));
            float medio = .3F + .05F * i, costado = (i & 1) == 0 ? .18F : -.18F;
            pila.pushPose();
            pila.translate(g.surco.x + g.surco.dx * (paso + 1) - g.surco.dz * costado - c.x, g.surco.suelo(paso) - c.y, g.surco.z + g.surco.dz * (paso + 1) + g.surco.dx * costado - c.z);
            pila.mulPose(Axis.YP.rotationDegrees(-g.lado + (i * 37 % 40 - 20)));
            // Se inclina hacia adelante, como una losa que alguien empujó desde abajo.
            pila.mulPose(Axis.XP.rotationDegrees(26 * a));
            // Un cuarto del trozo queda siempre bajo el suelo: nada flota.
            pila.translate(0, medio * 1.7F * (.75F * a - 1) - .02F, 0);
            caja(out, pila.last(), medio, medio * 1.7F, medio * .7F, g.dibujo[paso], g.luz[paso]);
            pila.popPose();
        }
    }

    /** Una caja de medidas dadas, del suelo hacia arriba, con la textura del bloque recortada a su tamaño. */
    private static void caja(VertexConsumer o, PoseStack.Pose p, float x, float y, float z, TextureAtlasSprite s, int luz) {
        float u0 = s.getU(2), u1 = s.getU(14), v0 = s.getV(2), v1 = s.getV(14);
        cara(o, p, -x, 0, z, x, 0, z, x, y, z, -x, y, z, 0, 0, 1, u0, u1, v0, v1, luz);
        cara(o, p, x, 0, -z, -x, 0, -z, -x, y, -z, x, y, -z, 0, 0, -1, u0, u1, v0, v1, luz);
        cara(o, p, x, 0, z, x, 0, -z, x, y, -z, x, y, z, 1, 0, 0, u0, u1, v0, v1, luz);
        cara(o, p, -x, 0, -z, -x, 0, z, -x, y, z, -x, y, -z, -1, 0, 0, u0, u1, v0, v1, luz);
        cara(o, p, -x, y, z, x, y, z, x, y, -z, -x, y, -z, 0, 1, 0, u0, u1, v0, v1, luz);
    }

    private static void cara(VertexConsumer o, PoseStack.Pose p, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz,
            float nx, float ny, float nz, float u0, float u1, float v0, float v1, int luz) {
        punto(o, p, ax, ay, az, 0xFFFFFF, 1, u0, v1, luz, nx, ny, nz);
        punto(o, p, bx, by, bz, 0xFFFFFF, 1, u1, v1, luz, nx, ny, nz);
        punto(o, p, cx, cy, cz, 0xFFFFFF, 1, u1, v0, luz, nx, ny, nz);
        punto(o, p, dx, dy, dz, 0xFFFFFF, 1, u0, v0, luz, nx, ny, nz);
    }

    /** La luz de la acción: una línea roja pegada al suelo que corre con el golpe y se apaga desde el jugador. */
    private static void grieta(Golpe g, float edad, PoseStack pila, MultiBufferSource b, Vec3 c) {
        VertexConsumer out = b.getBuffer(RenderType.entityTranslucentEmissive(LISO));
        float sx = (float) -g.surco.dz, sz = (float) g.surco.dx;
        for (int i = 0; i < g.surco.largo(); i++) {
            float a = asoma((edad - i) * 1.5F);
            if (a <= 0) continue;
            float ancho = .05F * a, tuerce = (i & 1) == 0 ? .12F : -.12F;
            pila.pushPose();
            pila.translate(g.surco.x + g.surco.dx * (i + .5) - c.x, g.surco.suelo(i) + .02 - c.y, g.surco.z + g.surco.dz * (i + .5) - c.z);
            PoseStack.Pose p = pila.last();
            float fx = (float) g.surco.dx, fz = (float) g.surco.dz;
            // En zigzag: cada tramo empieza donde terminó el anterior.
            punto(out, p, -sx * (ancho + tuerce), 0, -sz * (ancho + tuerce), ATACA, a, .5F, .5F, LightTexture.FULL_BRIGHT, 0, 1, 0);
            punto(out, p, sx * (ancho - tuerce), 0, sz * (ancho - tuerce), ATACA, a, .5F, .5F, LightTexture.FULL_BRIGHT, 0, 1, 0);
            punto(out, p, fx + sx * (ancho + tuerce), 0, fz + sz * (ancho + tuerce), ATACA, a, .5F, .5F, LightTexture.FULL_BRIGHT, 0, 1, 0);
            punto(out, p, fx - sx * (ancho - tuerce), 0, fz - sz * (ancho - tuerce), ATACA, a, .5F, .5F, LightTexture.FULL_BRIGHT, 0, 1, 0);
            pila.popPose();
        }
    }

    static void punto(VertexConsumer o, PoseStack.Pose p, float x, float y, float z, int c, float a, float u, float v, int luz, float nx, float ny, float nz) {
        o.vertex(p.pose(), x, y, z).color((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(luz).normal(p.normal(), nx, ny, nz).endVertex();
    }

    // ---------------------------------------------------------------- el taladro sobre un bloque

    /** Chispas donde muerde y un zumbido bajo. Lo llama {@link EntradaIngeniero} mientras quien juega pica con el taladro. */
    static void muerde(ClientLevel l, Vec3 c, int cuenta) {
        if (cuenta % 3 == 0 && !pocas()) l.addParticle(VIRUTA, c.x + azar(l, .2), c.y + azar(l, .2), c.z + azar(l, .2), 0, 0, 0);
        if (cuenta % 8 == 0) l.playLocalSound(c.x, c.y, c.z, net.minecraft.sounds.SoundEvents.GRINDSTONE_USE, net.minecraft.sounds.SoundSource.PLAYERS, .15F, 1.8F, false);
    }
}
