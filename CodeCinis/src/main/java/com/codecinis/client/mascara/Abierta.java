package com.codecinis.client.mascara;

import com.mojang.blaze3d.vertex.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.*;

/**
 * La máscara abierta. No se saca: se parte por el lomo de la nariz, como un libro, y cada tapa se corre hasta su sien. Sirve para
 * cualquier dibujo de ella: lo que se le pasa se corta por la mitad de la cabeza y se gira, sin tocar el modelo.
 */
public final class Abierta {
    private static final class E { boolean quiere; float va, antes; }
    private static final Map<Integer, E> DE = new HashMap<>();
    /** Cuánto gira cada tapa, en radianes, y en cuántos ticks. */
    private static final float GIRA = 1.42F, PASO = 1 / 9F;
    private Abierta() { }

    static void pone(int id, boolean si) { E e = DE.get(id); if (e == null) { if (!si) return; DE.put(id, e = new E()); } e.quiere = si; }
    /** Como quedó la de ese jugador, sin contar el movimiento. */
    public static boolean es(int id) { E e = DE.get(id); return e != null && e.quiere; }
    /** De cerrada a abierta, suave. Mientras se toma otro cuerpo está cerrada. */
    public static float cuanto(int id, float parcial) { E e = DE.get(id); if (e == null || e.va == 0 && e.antes == 0 || com.codecinis.client.cuerpos.VistaCuerpos.fase(id) != com.codecinis.core.cuerpos.Cambio.Fase.NADA) return 0; float k = Mth.lerp(parcial, e.antes, e.va); return k * k * (3 - 2 * k); }

    @SubscribeEvent public static void alPasar(TickEvent.ClientTickEvent ev) { if (ev.phase != TickEvent.Phase.END || DE.isEmpty() || Minecraft.getInstance().isPaused()) return; DE.values().removeIf(e -> { e.antes = e.va; e.va = Mth.clamp(e.va + (e.quiere ? PASO : -PASO * 1.6F), 0, 1); return !e.quiere && e.va == 0 && e.antes == 0; }); }
    @SubscribeEvent public static void alSalir(ClientPlayerNetworkEvent.LoggingOut e) { DE.clear(); }

    /** El mismo destino, con las tapas corridas. La pila tiene que estar puesta en la cabeza. */
    public static MultiBufferSource parte(PoseStack pila, MultiBufferSource b, float k) { if (k <= 0) return b; Corte c = new Corte(pila.last(), k); return t -> { c.a = b.getBuffer(t); c.n = 0; return c; }; }

    private static final class Corte implements VertexConsumer {
        /** Por punto: lugar, dibujo y cara; el color, la luz y el golpe son iguales para los cuatro. */
        private static final int L = 8;
        private final Matrix4f va, vuelve; private final Matrix3f nva, nvuelve; private final float co, se, sale; private final float[] q = new float[4 * L], p = new float[8 * L]; private final Vector3f v = new Vector3f();
        VertexConsumer a; int n; private int r, g, b, t, sobre, luz;
        Corte(PoseStack.Pose x, float k) { va = new Matrix4f(x.pose()); vuelve = new Matrix4f(va).invert(); nva = new Matrix3f(x.normal()); nvuelve = new Matrix3f(nva).invert(); co = Mth.cos(GIRA * k); se = Mth.sin(GIRA * k); sale = 1 + .06F * k; }
        @Override public VertexConsumer vertex(double x, double y, double z) { vuelve.transformPosition((float) x, (float) y, (float) z, v); int i = n * L; q[i] = v.x; q[i + 1] = v.y; q[i + 2] = v.z; return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { this.r = r; this.g = g; this.b = b; t = a; return this; }
        @Override public VertexConsumer uv(float u, float w) { q[n * L + 3] = u; q[n * L + 4] = w; return this; }
        @Override public VertexConsumer overlayCoords(int u, int w) { sobre = u & 0xFFFF | w << 16; return this; }
        @Override public VertexConsumer uv2(int u, int w) { luz = u & 0xFFFF | w << 16; return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { v.set(x, y, z).mul(nvuelve); int i = n * L; q[i + 5] = v.x; q[i + 6] = v.y; q[i + 7] = v.z; return this; }
        @Override public void endVertex() { if (++n == 4) { n = 0; tapa(1); tapa(-1); } }
        @Override public void defaultColor(int r, int g, int b, int a) { }
        @Override public void unsetDefaultColor() { }
        /** La parte de la cara que cae de este lado, y luego su giro. */
        private void tapa(int lado) {
            int m = 0; for (int i = 0; i < 4; i++) { int c = i * L, d = (i + 1) % 4 * L; float x = q[c] * lado, y = q[d] * lado; if (x >= 0) System.arraycopy(q, c, p, m++ * L, L); if (x > 0 && y < 0 || x < 0 && y > 0) { float f = x / (x - y); for (int j = 0; j < L; j++) p[m * L + j] = q[c + j] + (q[d + j] - q[c + j]) * f; p[m++ * L] = 0; } }
            if (m < 3) return; pon(0, lado); pon(1, lado); pon(2, lado); pon(m > 3 ? 3 : 2, lado); if (m == 5) { pon(0, lado); pon(3, lado); pon(4, lado); pon(4, lado); }
        }
        private void pon(int i, int lado) {
            i *= L; float x = p[i], z = p[i + 2], nx = p[i + 5], nz = p[i + 7], s = se * lado; va.transformPosition((x * co - z * s) * sale, p[i + 1], (x * s + z * co) * sale, v); float X = v.x, Y = v.y, Z = v.z; v.set(nx * co - nz * s, p[i + 6], nx * s + nz * co).mul(nva);
            a.vertex(X, Y, Z).color(r, g, b, t).uv(p[i + 3], p[i + 4]).overlayCoords(sobre & 0xFFFF, sobre >>> 16).uv2(luz & 0xFFFF, luz >>> 16).normal(v.x, v.y, v.z).endVertex();
        }
    }
}
