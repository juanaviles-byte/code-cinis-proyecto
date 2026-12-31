package com.codecinis.client.libro;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * La costura viva: ocho puntadas que unen las dos páginas y se encienden de abajo hacia arriba según la Brasa. Cada mitad lleva
 * el color de un pilar. Sigue la inclinación de las hojas, usa los píxeles grandes del libro y no lleva borde negro. No muestra
 * la Deuda.
 */
final class Costura {
    static final int CUANTAS = 8;
    /** De cada página que falta se sueltan estas tres. */
    private static final int DESDE = 3, HASTA = 5;
    private static final float BRAZO = 3, SOBRE = 0.16F, CENTRO = 1.0F;
    private static final ResourceLocation LISO = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    /** Por libro: izquierda, derecha y centro; apagada; y los dos tonos de la mala senda. */
    private static final Map<String, int[]> COLORES = new HashMap<>();

    private Costura() {
    }

    /** Al volver a leer los datos. */
    static void olvida() {
        COLORES.clear();
    }

    static void pilares(String id, List<String> pilares) {
        String uno = pilares.isEmpty() ? "alquimia" : pilares.get(0), dos = pilares.size() > 1 ? pilares.get(1) : uno;
        int a = color(uno, "viva", 1), b = color(dos, "viva", 1);
        COLORES.put(id, new int[] {a, b, mezcla(color(uno, "viva", 2), color(dos, "viva", 2), 0.5F), mezcla(color(uno, "carbon", 0), color(dos, "carbon", 0), 0.5F),
                color(uno, "mala", 0), color(dos, "mala", 0)});
    }

    private static int color(String pilar, String cual, int n) {
        JsonObject json = Library.EMBERS.get(com.codecinis.core.Pillar.key(pilar));
        if (json == null || !json.has(cual)) return 0xFF8A1E;
        JsonElement v = json.get(cual);
        String t = v.isJsonArray() ? v.getAsJsonArray().get(Math.min(n, v.getAsJsonArray().size() - 1)).getAsString() : v.getAsString();
        return Integer.parseInt(t.substring(1), 16);
    }

    private static int mezcla(int a, int b, float t) {
        int r = 0;
        for (int s = 16; s >= 0; s -= 8) r |= Math.round(Mth.lerp(t, a >> s & 255, b >> s & 255)) << s;
        return r;
    }

    /**
     * @param angulo cuánto se levanta cada página desde la mesa, en radianes
     * @param arriba hacia dónde mira la luz, igual que las páginas
     */
    static void dibuja(MultiBufferSource buffers, Matrix4f m, Matrix3f n, float[] arriba, float largo, float angulo, String id, float llena, float nivel, Pose p, int luz) {
        int[] c = COLORES.getOrDefault(id, COLORES.get(Bars.NONE));
        if (c == null) return;
        float co = Mth.cos(angulo), se = Mth.sin(angulo), paso = largo / CUANTAS;
        for (int vuelta = 0; vuelta < 2; vuelta++) {
            boolean viva = vuelta == 1;
            if (viva && (p.veinBad || llena <= 0.01F)) break;
            VertexConsumer out = buffers.getBuffer(viva ? RenderType.entityTranslucentEmissive(LISO) : RenderType.entityCutoutNoCull(LISO));
            for (int i = 0; i < CUANTAS; i++) {
                float parte = Mth.clamp(llena * CUANTAS - i, 0, 1);
                boolean prende = parte > 0.05F && !p.veinBad;
                float z = (i + 0.28F) * paso, brillo = Math.min(1, nivel * 1.25F) * (0.55F + 0.45F * parte) * (0.93F + 0.07F * Mth.sin(p.time * 1.7F + i * 1.3F));
                for (int l = -1; l <= 1; l += 2) {
                    // La página izquierda queda del lado positivo.
                    boolean falta = suelta(l > 0 ? p.leftTorn : p.rightTorn, i, p.sew), rota = p.veinBad && (i * 5 + l) % 4 == 0;
                    int apagada = p.veinBad ? c[l > 0 ? 4 : 5] : mezcla(c[l > 0 ? 0 : 1], c[3], 0.86F), viva1 = c[l > 0 ? 0 : 1];
                    if (!viva) cuadro(out, m, n, arriba, l, co, se, BRAZO, BRAZO + 0.7F, z + 0.12F, z + paso * 0.5F - 0.12F, mezcla(apagada, 0x140C08, 0.45F), 1, luz);
                    if (falta) {
                        // Suelto, el hilo queda corto y caído hacia el pie.
                        if (!viva) cuadro(out, m, n, arriba, l, co, se, 0.4F, 1.2F, z - 1.1F, z + 0.5F, apagada, 1, luz);
                        continue;
                    }
                    if (prende == viva) cuadro(out, m, n, arriba, l, co, se, 0.45F, rota ? 1.6F : BRAZO, z, z + paso * 0.5F, viva ? viva1 : apagada, viva ? brillo : 1, viva ? LightTexture.FULL_BRIGHT : luz);
                }
                if (prende == viva) {
                    int centro = viva ? c[2] : p.veinBad ? mezcla(c[4], c[5], 0.5F) : mezcla(c[2], c[3], 0.86F);
                    float s = viva ? brillo : 1;
                    int k = viva ? LightTexture.FULL_BRIGHT : luz;
                    punto(out, m, n, arriba, -0.5F, CENTRO, z - 0.1F, centro, s, k);
                    punto(out, m, n, arriba, 0.5F, CENTRO, z - 0.1F, centro, s, k);
                    punto(out, m, n, arriba, 0.5F, CENTRO, z + paso * 0.5F + 0.1F, centro, s, k);
                    punto(out, m, n, arriba, -0.5F, CENTRO, z + paso * 0.5F + 0.1F, centro, s, k);
                }
            }
        }
    }

    /** Al coser, vuelven de a una, de abajo hacia arriba. */
    private static boolean suelta(boolean falta, int i, float cose) {
        return falta && i >= DESDE && i <= HASTA && (cose < 0 || cose * (HASTA - DESDE + 1) < i - DESDE + 1);
    }

    /** Un tramo de hilo acostado sobre su página, de «a» a «b» píxeles desde el lomo. */
    private static void cuadro(VertexConsumer out, Matrix4f m, Matrix3f n, float[] arriba, int lado, float co, float se, float a, float b, float z0, float z1, int color, float brillo, int luz) {
        float ax = lado * (a * co - SOBRE * se), ay = a * se + SOBRE * co, bx = lado * (b * co - SOBRE * se), by = b * se + SOBRE * co;
        punto(out, m, n, arriba, ax, ay, z0, color, brillo, luz);
        punto(out, m, n, arriba, bx, by, z0, color, brillo, luz);
        punto(out, m, n, arriba, bx, by, z1, color, brillo, luz);
        punto(out, m, n, arriba, ax, ay, z1, color, brillo, luz);
    }

    private static void punto(VertexConsumer out, Matrix4f m, Matrix3f n, float[] arriba, float x, float y, float z, int color, float k, int luz) {
        out.vertex(m, x, y, z).color((color >> 16 & 255) / 255F * k, (color >> 8 & 255) / 255F * k, (color & 255) / 255F * k, 1).uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(luz).normal(n, arriba[0], arriba[1], arriba[2]).endVertex();
    }
}
