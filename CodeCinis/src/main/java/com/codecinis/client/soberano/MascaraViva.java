package com.codecinis.client.soberano;

import com.codecinis.client.cuerpos.Piezas;
import com.codecinis.client.cuerpos.VistaCuerpos;
import com.codecinis.core.cuerpos.Cambio.Fase;
import com.codecinis.core.soberano.Vista;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * La máscara de la clase: una sola pieza viva. Sus partes se corren entre un gesto y otro, los ojos siguen a la criatura más
 * cercana, nunca a un jugador, y la luz sale por el canto. Solo se mueve la de quien se está dibujando.
 */
public final class MascaraViva {
    /** A dónde se corre cada parte (x, y, z y giro z), cuánta luz se escapa y cuánto alumbran los ojos. */
    private record Gesto(Map<String, float[]> partes, float fuga, float ojos, boolean mitad) { }

    private static final float[] QUIETA = new float[4];
    private static final Gesto CALMA = new Gesto(Map.of(), 0, .55F, false);
    private static final Gesto DORMIDA = new Gesto(Map.of("parp_d", f(0, 2.4F, -.1F, 0), "parp_i", f(0, 2.4F, -.1F, 0)), 0, 0, false);
    private static final Gesto DESAFIO = new Gesto(Map.of("ceja_i", f(0, 1.2F, -.3F, 0), "ceja_d", f(0, 1.2F, -.3F, 0), "corona", f(0, -1, 0, 0),
            "mej_i", f(0, -.6F, 0, 0), "mej_d", f(0, -.6F, 0, 0)), .15F, 1, false);
    private static final Gesto CONJURO = new Gesto(Map.of("frente_i", f(1.2F, -.7F, -.6F, 0), "frente_d", f(-1.2F, -.7F, -.6F, 0), "mej_i", f(1.1F, .3F, -.5F, 0),
            "mej_d", f(-1.1F, .3F, -.5F, 0), "parp_i", f(0, -1.5F, 0, 0), "parp_d", f(0, -1.5F, 0, 0), "corona", f(0, -1.2F, 0, 0), "puntadas", f(0, 0, 2.6F, 0)), 1, 1, false);
    private static final Gesto HERIDA = new Gesto(Map.of("parp_d", f(0, -1.6F, 0, 0), "ceja_i", f(0, .9F, 0, .05F), "frente_d", f(-.5F, 0, 0, -.06F)), .35F, .8F, true);
    /** Al tomar otro cuerpo se abre entera. */
    private static final Gesto GRITO = new Gesto(Map.of("mej_i", f(2, 1.6F, -.3F, 0), "mej_d", f(-2, 1.6F, -.3F, 0), "menton", f(0, 3.6F, .4F, 0), "parp_i", f(0, -1.8F, 0, 0),
            "parp_d", f(0, -1.8F, 0, 0), "ceja_i", f(0, -1.4F, 0, .12F), "ceja_d", f(0, -1.4F, 0, -.12F), "puntadas", f(0, 0, 2.6F, 0), "corona", f(0, -1.6F, 0, 0)), 1.2F, 1, false);
    private static final String[] PARPADOS = {"parp_d", "parp_i"}, LUCES = {"fuga", "boca"};
    /** Ticks quieto hasta que se duerme. */
    private static final int QUIETO = 300;

    private static float[] f(float... q) { return q; }

    private static final class Cara {
        final Map<String, float[]> en = new HashMap<>(), antes = new HashMap<>();
        float fuga, fugaAntes, ojos = .55F, ojosAntes = .55F, miraX, miraY, miraXAntes, miraYAntes, parpado, parpadoAntes, quiereX, quiereY;
        int parpadea = 60, quieto, vista;
        boolean mitad;
        final com.codecinis.client.granos.Manto manto = new com.codecinis.client.granos.Manto();
    }

    private static final Map<Integer, Cara> DE = new HashMap<>();

    private MascaraViva() { }

    /** El gesto de ahora, con el nombre que usa la app. */
    public static String nombre(AbstractClientPlayer p) {
        Gesto g = gesto(p, VistaSoberano.de(p), DE.computeIfAbsent(p.getId(), i -> new Cara()));
        return g == CONJURO ? "conjuro" : g == DESAFIO ? "desafio" : g == HERIDA ? "herida" : g == GRITO ? "grito" : g == DORMIDA ? "dormida" : "calma";
    }

    private static Gesto gesto(AbstractClientPlayer p, Vista v, Cara c) {
        if (VistaCuerpos.fase(p.getId()) != Fase.NADA) return GRITO;
        return switch (v.gesto()) {
            case CONJURO -> CONJURO;
            case DESAFIO -> DESAFIO;
            case HERIDA -> HERIDA;
            default -> c.quieto > QUIETO ? DORMIDA : CALMA;
        };
    }

    @SubscribeEvent
    public static void alPasar(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused() || DE.isEmpty()) return;
        // La de quien no se ve hace dos segundos se olvida.
        DE.values().removeIf(c -> --c.vista < 0);
        for (Map.Entry<Integer, Cara> par : DE.entrySet()) {
            if (mc.level.getEntity(par.getKey()) instanceof AbstractClientPlayer p) mueve(p, par.getValue(), mc);
        }
    }

    private static void mueve(AbstractClientPlayer p, Cara c, Minecraft mc) {
        Vista v = VistaSoberano.de(p);
        c.quieto = p.walkAnimation.speed() < .01F && p.yHeadRot == p.yHeadRotO ? c.quieto + 1 : 0;
        Gesto g = gesto(p, v, c);
        // Se abre de golpe y se cierra despacio.
        float k = g.fuga > .5F ? .45F : .16F;
        for (String n : Piezas.de("mascara_madre").grupos()) {
            float[] a = c.en.computeIfAbsent(n, x -> new float[4]), h = g.partes.getOrDefault(n, QUIETA);
            System.arraycopy(a, 0, c.antes.computeIfAbsent(n, x -> new float[4]), 0, 4);
            for (int i = 0; i < 4; i++) a[i] += (h[i] - a[i]) * k;
        }
        // La grieta se nota: mientras más grande, más luz se le escapa siempre.
        float fuga = Math.max(g.fuga, v.grieta() * .06F);
        // Con todo prestado queda corta: los punados salen de ella.
        c.manto.pasa(p, g == CONJURO || g == GRITO, g == HERIDA, Math.min(.42F, v.prestados() * .042F));
        c.fugaAntes = c.fuga;
        c.fuga += (fuga - c.fuga) * (fuga > c.fuga ? .5F : .06F);
        c.ojosAntes = c.ojos;
        c.ojos += (g.ojos - c.ojos) * .15F;
        c.mitad = g.mitad;
        c.parpadoAntes = c.parpado;
        c.parpado = c.parpadea < 0 ? 1 : c.parpado * .4F;
        if (--c.parpadea < -2) c.parpadea = 50 + mc.level.random.nextInt(90);
        c.miraXAntes = c.miraX;
        c.miraYAntes = c.miraY;
        if (p.tickCount % 5 == 0) busca(p, c, mc);
        c.miraX += (c.quiereX - c.miraX) * .5F;
        c.miraY += (c.quiereY - c.miraY) * .5F;
    }

    private static void busca(AbstractClientPlayer p, Cara c, Minecraft mc) {
        c.quiereX = c.quiereY = 0;
        LivingEntity q = null;
        for (LivingEntity w : mc.level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(12), w -> !(w instanceof Player) && w.isAlive() && !w.isInvisible())) {
            if (q == null || w.distanceToSqr(p) < q.distanceToSqr(p)) q = w;
        }
        if (q == null) return;
        Vec3 d = q.getEyePosition().subtract(p.getEyePosition());
        float lado = Mth.wrapDegrees((float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90 - p.getYHeadRot()), alza = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG) - p.getXRot();
        if (Math.abs(lado) < 100) {
            c.quiereX = Mth.clamp(-lado / 40, -1, 1);
            c.quiereY = Mth.clamp(alza / 35, -.7F, .7F);
        }
    }

    @SubscribeEvent
    public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { DE.clear(); }

    /** Se llama con la pila puesta en la cabeza. Las cajas están al doble de fino que el cuerpo. */
    /** Para quien la dibuja sobre otro cuerpo, mientras cambia. */
    static void dibuja(AbstractClientPlayer p, PoseStack pila, MultiBufferSource b, int luz, float parcial, float edad) {
        boolean granos = com.codecinis.client.granos.Granos.cuerpos() && com.codecinis.client.granos.Granos.para(p);
        dibuja(p, pila, b, luz, parcial, edad, granos);
        if (granos) com.codecinis.client.granos.Nube.vuelca(b);
    }

    static com.codecinis.client.granos.Manto manto(AbstractClientPlayer p) {
        Cara c = DE.computeIfAbsent(p.getId(), i -> new Cara());
        c.vista = 40;
        return c.manto;
    }

    static void dibuja(AbstractClientPlayer p, PoseStack pila, MultiBufferSource b, int luz, float parcial, float edad, boolean granos) {
        // Abierta, cada mitad se corre a su sien: se dibuja con cajas, que se pueden cortar.
        float abre = com.codecinis.client.mascara.Abierta.cuanto(p.getId(), parcial);
        if (abre > 0) { granos = false; b = com.codecinis.client.mascara.Abierta.parte(pila, b, abre); }
        Cara c = DE.computeIfAbsent(p.getId(), i -> new Cara());
        c.vista = 40;
        String cara = "mascara_" + com.codecinis.soberano.Rostros.TODOS[com.codecinis.soberano.Rostros.EN.getOrDefault(p.getId(), 0)];
        Piezas m = Piezas.de(cara);
        m.limpia();
        for (Map.Entry<String, float[]> x : c.en.entrySet()) {
            float[] a = x.getValue(), z = c.antes.get(x.getKey());
            m.mueve(x.getKey(), Mth.lerp(parcial, z[0], a[0]), Mth.lerp(parcial, z[1], a[1]), Mth.lerp(parcial, z[2], a[2]));
            m.gira(x.getKey(), 0, 0, Mth.lerp(parcial, z[3], a[3]));
        }
        float px = Mth.lerp(parcial, c.miraXAntes, c.miraX) * 1.1F, py = Mth.lerp(parcial, c.miraYAntes, c.miraY), cae = Mth.lerp(parcial, c.parpadoAntes, c.parpado) * 2.6F;
        m.mueve("pup_d", px, py, 0);
        m.mueve("pup_i", px, py, 0);
        for (String n : PARPADOS) {
            m.parte(n).y += cae;
            m.luzDe(n).y += cae;
        }
        float fuga = Mth.lerp(parcial, c.fugaAntes, c.fuga), ojos = Mth.lerp(parcial, c.ojosAntes, c.ojos), late = 1 + .12F * Mth.sin(edad * .55F);
        for (String n : LUCES) m.muestra(n, false);
        if (c.mitad) {
            m.muestra("mej_d", false);
            m.muestra("ceja_d", false);
        }
        pila.pushPose();
        pila.scale(.5F, .5F, .5F);
        if (granos) {
            com.codecinis.client.granos.Nube nu = com.codecinis.client.granos.Nube.de(cara, .66F);
            com.codecinis.client.granos.Nube.Paso w = new com.codecinis.client.granos.Nube.Paso();
            w.edad = edad;
            w.vive = .35F;
            w.metal = .55F;
            w.centro.set(0, -.4F, -.6F);
            for (String n : nu.grupos.keySet()) {
                boolean f = n.equals("fuga") || n.equals("boca");
                if (f ? fuga < .02F : !m.parte(n).visible) continue;
                w.fuerza = f ? fuga * late : Math.min(1, (.35F + .65F * ojos) * late);
                nu.pinta(pila, m.parte(n), n, luz, w);
            }
            pila.popPose();
            return;
        }
        m.todo.render(pila, b.getBuffer(m.tipo), luz, OverlayTexture.NO_OVERLAY);
        VertexConsumer l = b.getBuffer(m.luz);
        float k = Math.min(1, (.35F + .65F * ojos) * late);
        com.codecinis.client.cuerpos.Tinta.luz(m, m.brillo, pila, b, p.getId(), k, k, k); l = b.getBuffer(m.luz);
        if (fuga > .02F) for (String n : LUCES) escapa(m.luzDe(n), pila, l, fuga, Math.min(1, fuga * late));
        pila.popPose();
    }

    /** La luz del canto: tres copias cada vez más anchas y más tenues. */
    private static void escapa(ModelPart a, PoseStack pila, VertexConsumer l, float fuga, float w) {
        a.visible = true;
        for (int i = 0; i < 3; i++) {
            float q = w / (1 + i * 1.3F);
            a.xScale = a.zScale = 1 + i * .035F * fuga;
            a.yScale = 1 + i * .02F;
            a.render(pila, l, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, q, q, q, 1);
        }
    }
}
