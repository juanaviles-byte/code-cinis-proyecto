package com.codecinis.client.claro;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** El globo de quien habla: chico y sobre su cabeza, para que se le siga viendo la cara. Si no cabe arriba, va al lado. */
public final class Globo {
    private static final Matrix4f VISTA = new Matrix4f(); private static Vec3 ojo = Vec3.ZERO; private static float parcial; private static final Vector4f P = new Vector4f();
    /** Aire entre el globo y la cabeza, y su relleno. */ private static final int PICO = 5; public static final int AIRE = 5;
    private Globo() { }
    static { MinecraftForge.EVENT_BUS.addListener(Globo::mira); MinecraftForge.EVENT_BUS.addListener(Globo::letrero); }
    /** Mientras tiene su globo, su nombre va ahi y no flotando detras. */ private static int con = -1; private static long hasta;
    private static void letrero(net.minecraftforge.client.event.RenderNameTagEvent e) { if (e.getEntity().getId() == con && net.minecraft.Util.getMillis() < hasta) e.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY); }
    private static void mira(RenderLevelStageEvent e) { if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return; VISTA.set(e.getProjectionMatrix()).mul(e.getPoseStack().last().pose()); ojo = e.getCamera().getPosition(); parcial = e.getPartialTick(); }

    /** Letra algo menor que la de la pantalla, siempre a pixeles enteros: a medio pixel se ve borrosa. */
    public static float escala() { double g = Minecraft.getInstance().getWindow().getGuiScale(); return g < 3 ? 1 : (float) ((g - 1) / g); }
    /** Un punto del mundo en la pantalla, en medidas de la interfaz; nulo si queda detras. */
    private static float[] pantalla(Vec3 v, int w, int h) { P.set((float) (v.x - ojo.x), (float) (v.y - ojo.y), (float) (v.z - ojo.z), 1); VISTA.transform(P); return P.w < .05F ? null : new float[] {(P.x / P.w * .5F + .5F) * w, (.5F - P.y / P.w * .5F) * h}; }

    /** Donde va una caja de ese porte para esa criatura: x, y y de que lado sale el pico (0 abajo, 1 izquierda, 2 derecha, 3 ninguno). Todo en medidas de la interfaz. */
    public static int[] lugar(Entity q, int ancho, int alto, int w, int h) {
        if (q != null) { con = q.getId(); hasta = net.minecraft.Util.getMillis() + 250; }
        if (q == null || q.isRemoved()) return new int[] {(w - ancho) / 2, h - 66 - alto, 3, 0}; double x = Mth.lerp(parcial, q.xo, q.getX()), y = Mth.lerp(parcial, q.yo, q.getY()), z = Mth.lerp(parcial, q.zo, q.getZ()); float[] a = pantalla(new Vec3(x, y + q.getBbHeight() + .12, z), w, h);
        if (a == null || a[0] < -20 || a[0] > w + 20) return new int[] {(w - ancho) / 2, h - 66 - alto, 3, 0};
        int bx = Mth.clamp(Math.round(a[0]) - ancho / 2, 3, w - ancho - 3), by = Math.round(a[1]) - alto - PICO; if (by >= (Minecraft.getInstance().screen == null ? 32 : 3) /* arriba, al medio, va el nombre de lo que se mira */) return new int[] {bx, Math.min(by, h - alto - 60), 0, Mth.clamp(Math.round(a[0]), bx + 8, bx + ancho - 8)};
        // Muy cerca, arriba no hay lugar: al lado de la cara, no encima.
        Vec3 d = new Vec3(x, y + q.getEyeHeight(), z), v = d.subtract(ojo), l = new Vec3(-v.z, 0, v.x).normalize().scale(q.getBbWidth() * .75); float[] uno = pantalla(d.add(l), w, h), dos = pantalla(d.subtract(l), w, h), ojos = pantalla(d, w, h); if (uno == null || dos == null || ojos == null) return new int[] {(w - ancho) / 2, h - 66 - alto, 3, 0};
        int der = Math.round(Math.max(uno[0], dos[0])) + PICO, izq = Math.round(Math.min(uno[0], dos[0])) - PICO - ancho, oy = Mth.clamp(Math.round(ojos[1]) - alto / 2, 3, h - alto - 60); if (der + ancho <= w - 3) return new int[] {der, oy, 1, oy + alto / 2}; if (izq >= 3) return new int[] {izq, oy, 2, oy + alto / 2}; return new int[] {w - ancho - 3, oy, 3, 0};
    }
    /** El papel oscuro con su borde y su pico, en escalones de un pixel. */
    public static void papel(GuiGraphics g, int[] l, int ancho, int alto, int color, int al) {
        int x = l[0], y = l[1], f = al * 9 / 10 << 24 | 0x140E0A, c = al << 24 | color & 0xFFFFFF; g.fill(x + 1, y, x + ancho - 1, y + alto, f); g.fill(x, y + 1, x + 1, y + alto - 1, f); g.fill(x + ancho - 1, y + 1, x + ancho, y + alto - 1, f); g.fill(x + 1, y, x + ancho - 1, y + 1, c);
        int p = l[3]; for (int i = 0; i < 4 && l[2] != 3; i++) { if (l[2] == 0) g.fill(p - 3 + i, y + alto + i, p + 3 - i, y + alto + i + 1, f); else if (l[2] == 1) g.fill(x - i - 1, p - 3 + i, x - i, p + 3 - i, f); else g.fill(x + ancho + i, p - 3 + i, x + ancho + i + 1, p + 3 - i, f); }
    }
    /** Lo que dice alguien, con su nombre arriba si se sabe. */
    public static void dice(GuiGraphics g, Entity q, Component nombre, Component texto, int color, int al, int w, int h) {
        if (nombre == null && q != null) nombre = q.getName(); Font f = Minecraft.getInstance().font; float e = escala(); List<FormattedCharSequence> l = new ArrayList<>(); if (nombre != null) l.addAll(f.split(nombre, 170)); int cabeza = l.size(); l.addAll(f.split(texto, 170)); int an = 0; for (var s : l) an = Math.max(an, f.width(s)); int ancho = Mth.ceil((an + AIRE * 2) * e), alto = Mth.ceil((l.size() * 10 + AIRE * 2 - 2) * e); int[] d = lugar(q, ancho, alto, w, h); papel(g, d, ancho, alto, color, al);
        g.pose().pushPose(); g.pose().translate(d[0], d[1], 0); g.pose().scale(e, e, 1); for (int i = 0; i < l.size(); i++) g.drawString(f, l.get(i), AIRE, AIRE + i * 10, al << 24 | (i < cabeza ? 0xFFC45A : 0xF6E8C8), false); g.pose().popPose();
    }
}
