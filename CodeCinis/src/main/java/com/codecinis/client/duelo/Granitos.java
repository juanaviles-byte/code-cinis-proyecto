package com.codecinis.client.duelo;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.*;
import org.joml.Matrix4f; import org.joml.Vector3f; import org.joml.Vector4f;

/** Los pixeles sueltos de la arena: cada uno con su lugar y su velocidad en los tres ejes. Cuadrados, planos y con tope. */
final class Granitos {
    static final int CAE = 0, SUBE = 1, JUNTA = 2, FLOTA = 3, GIRA = 4, RECTO = 5, TOPE = 1100;
    private final float[] d = new float[TOPE * 13]; private final int[] c = new int[TOPE]; private int n; final RandomSource r = RandomSource.create();
    int cuantos() { return n; }
    float al() { return r.nextFloat() * 2 - 1; }
    /** @param q en JUNTA y GIRA, hacia donde va */
    void pon(int modo, float x, float y, float z, float vx, float vy, float vz, int color, float lado, int vida, float qx, float qy, float qz) {
        if (n >= TOPE) return; int i = n * 13; d[i] = d[i + 3] = x; d[i + 1] = d[i + 4] = y; d[i + 2] = d[i + 5] = z; d[i + 6] = vx; d[i + 7] = vy; d[i + 8] = vz; d[i + 9] = 0; d[i + 10] = vida; d[i + 11] = modo; d[i + 12] = lado; c[n] = color; if (modo == JUNTA || modo == GIRA) { d[i + 6] = qx; d[i + 7] = qy; d[i + 8] = qz; } n++;
    }
    void pon(int modo, float x, float y, float z, float vx, float vy, float vz, int color, float lado, int vida) { pon(modo, x, y, z, vx, vy, vz, color, lado, vida, 0, 0, 0); }
    /** Un estallido hacia todos lados. */
    void estalla(float x, float y, float z, int cuantos, float fuerza, int... color) { for (int i = 0; i < cuantos; i++) { float a = r.nextFloat() * Mth.TWO_PI, b = al(), h = Mth.sqrt(1 - b * b), f = fuerza * (.35F + .65F * r.nextFloat()); pon(CAE, x + al() * .15F, y + al() * .15F, z + al() * .15F, Mth.cos(a) * h * f, b * f * .8F + fuerza * .35F, Mth.sin(a) * h * f, color[r.nextInt(color.length)], .05F + .07F * r.nextFloat(), 16 + r.nextInt(18)); } }
    /** De afuera hacia un cuerpo que se arma. */
    void junta(float x, float z, float ancho, float alto, int cuantos, int... color) { for (int i = 0; i < cuantos; i++) { float a = r.nextFloat() * Mth.TWO_PI, l = ancho * (1.1F + r.nextFloat() * 1.6F), y = alto * r.nextFloat(); pon(JUNTA, x + Mth.cos(a) * l, .03F, z + Mth.sin(a) * l, 0, 0, 0, color[r.nextInt(color.length)], .05F + .06F * r.nextFloat(), 14 + r.nextInt(12), x + al() * ancho * .4F, y, z + al() * ancho * .4F); } }
    void anillo(float x, float y, float z, float vel, int cuantos, int... color) { for (int i = 0; i < cuantos; i++) { float a = i * Mth.TWO_PI / cuantos; pon(RECTO, x + Mth.cos(a) * .3F, y, z + Mth.sin(a) * .3F, Mth.cos(a) * vel, .01F, Mth.sin(a) * vel, color[r.nextInt(color.length)], .08F, 12 + r.nextInt(5)); } }
    void columna(float x, float z, float ancho, int cuantos, int... color) { for (int i = 0; i < cuantos; i++) pon(SUBE, x + al() * ancho, .05F + r.nextFloat() * .4F, z + al() * ancho, 0, .06F + .09F * r.nextFloat(), 0, color[r.nextInt(color.length)], .05F + .05F * r.nextFloat(), 14 + r.nextInt(14)); }

    void pasa() {
        for (int k = 0; k < n; k++) {
            int i = k * 13; if (++d[i + 9] >= d[i + 10]) { n--; if (k != n) { System.arraycopy(d, n * 13, d, i, 13); c[k] = c[n]; } k--; continue; }
            float x = d[i], y = d[i + 1], z = d[i + 2]; d[i + 3] = x; d[i + 4] = y; d[i + 5] = z; float t = d[i + 9] / d[i + 10];
            switch ((int) d[i + 11]) {
                case CAE -> { d[i + 7] -= .032F; x += d[i + 6]; y += d[i + 7]; z += d[i + 8]; if (y < .03F && y > -.4F && Math.abs(x) < 8.5F && Math.abs(z) < 8.5F && d[i + 7] < 0) { y = .03F; d[i + 7] *= -.42F; d[i + 6] *= .6F; d[i + 8] *= .6F; } }
                case SUBE -> { x += Mth.sin(d[i + 9] * .4F + k) * .008F; y += d[i + 7]; d[i + 7] *= .97F; }
                case JUNTA -> { float f = t * t * .9F + .06F; x += (d[i + 6] - x) * f; y += (d[i + 7] - y) * f; z += (d[i + 8] - z) * f; }
                case FLOTA -> { x += d[i + 6] + Mth.sin(d[i + 9] * .11F + k) * .008F; y += d[i + 7]; z += d[i + 8]; }
                case GIRA -> { float dx = x - d[i + 6], dz = z - d[i + 8], a = .32F, q = dx * Mth.cos(a) - dz * Mth.sin(a), w = dx * Mth.sin(a) + dz * Mth.cos(a); x = d[i + 6] + q * .95F; z = d[i + 8] + w * .95F; y += (d[i + 7] - y) * .08F; }
                default -> { x += d[i + 6]; y += d[i + 7]; z += d[i + 8]; d[i + 6] *= .90F; d[i + 8] *= .90F; }
            }
            d[i] = x; d[i + 1] = y; d[i + 2] = z;
        }
    }
    void dibuja(PoseStack s, Vector3f u, Vector3f l, float pa) {
        if (n == 0) return; Matrix4f m = s.last().pose(); BufferBuilder b = Tesselator.getInstance().getBuilder(); RenderSystem.setShader(GameRenderer::getPositionColorShader); RenderSystem.enableDepthTest(); RenderSystem.disableBlend(); RenderSystem.disableCull(); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int k = 0; k < n; k++) {
            int i = k * 13, q = c[k], cr = q >> 16 & 255, cg = q >> 8 & 255, cb = q & 255; float t = (d[i + 9] + pa) / d[i + 10], h = d[i + 12] * (t > .8F ? .5F : 1) * .5F, x = Mth.lerp(pa, d[i + 3], d[i]), y = Mth.lerp(pa, d[i + 4], d[i + 1]), z = Mth.lerp(pa, d[i + 5], d[i + 2]), ax = l.x * h, ay = l.y * h, az = l.z * h, bx = u.x * h, by = u.y * h, bz = u.z * h;
            b.vertex(m, x - ax - bx, y - ay - by, z - az - bz).color(cr, cg, cb, 255).endVertex(); b.vertex(m, x - ax + bx, y - ay + by, z - az + bz).color(cr, cg, cb, 255).endVertex(); b.vertex(m, x + ax + bx, y + ay + by, z + az + bz).color(cr, cg, cb, 255).endVertex(); b.vertex(m, x + ax - bx, y + ay - by, z + az - bz).color(cr, cg, cb, 255).endVertex();
        }
        BufferUploader.drawWithShader(b.end()); RenderSystem.enableCull();
    }
}
