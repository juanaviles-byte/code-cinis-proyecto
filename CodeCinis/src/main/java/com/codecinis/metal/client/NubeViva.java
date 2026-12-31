package com.codecinis.metal.client;

import com.codecinis.client.granos.Nube;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.util.*;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import org.joml.*;
import org.joml.Math;

/** El metal vivo, sembrado una vez. Cada grano guarda su distancia al corazon, su hebra, su vena y si es punta de espina. */
final class NubeViva {
    static ShaderInstance programa;
    static final class Aire { float edad, llega = 9, eriza, fuerza = 1, frente = 9, repta = 1; boolean holo; int a = 0xE8E4DA, b = 0xE8E4DA; final Vector4f hueco = new Vector4f(0, 0, 0, 0); }
    private static final float LADO = .5F * 1.03F / 16;
    private static final Map<String, float[]> G = new LinkedHashMap<>(); private static final Map<String, VertexBuffer> V = new HashMap<>(); static int total;
    private static float[] S = new float[14 * 4096]; private static int n; private static Random az;

    private static void grano(float x, float y, float z, Vector3f q, int c, float d, float vena, float fib, boolean luz, float pua) {
        if ((n + 1) * 14 > S.length) S = Arrays.copyOf(S, S.length * 2); int i = n++ * 14;
        S[i] = x / 16; S[i + 1] = y / 16; S[i + 2] = z / 16; S[i + 3] = q.x; S[i + 4] = q.y; S[i + 5] = q.z; S[i + 6] = c; S[i + 7] = Mth.clamp(d / 2, 0, 1); S[i + 8] = Mth.clamp(vena, 0, 1); S[i + 9] = Mth.clamp(fib, 0, 1); S[i + 10] = luz ? 1 : 0; S[i + 11] = Mth.clamp(pua, 0, 1); S[i + 12] = az.nextFloat(); S[i + 13] = az.nextFloat();
    }
    /** Junta lo sembrado en cubos de un pixel (o medio) y deja solo las caras que se ven. */
    private static void cubos(float paso) {
        Map<Long, float[]> hay = new LinkedHashMap<>(); for (int i = 0; i < n; i++) { int k = i * 14, a = (int) Math.floor(S[k] * 16 / paso), b = (int) Math.floor(S[k + 1] * 16 / paso), c = (int) Math.floor(S[k + 2] * 16 / paso); float[] q = Arrays.copyOfRange(S, k, k + 14), v = hay.putIfAbsent(clave(a, b, c), q); if (v != null) v[10] = Math.max(v[10], q[10]); } n = 0; int[][] D = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        for (var e : hay.entrySet()) { long l = e.getKey(); int a = (int) (l >> 42) - 100000, b = (int) (l >> 21 & 0x1FFFFF) - 100000, c = (int) (l & 0x1FFFFF) - 100000; float[] q = e.getValue(); for (int[] d : D) if (!hay.containsKey(clave(a + d[0], b + d[1], c + d[2]))) grano((a + .5F + d[0] * .5F) * paso, (b + .5F + d[1] * .5F) * paso, (c + .5F + d[2] * .5F) * paso, new Vector3f(d[0], d[1], d[2]), (int) q[6], q[7] * 2, q[8], q[9], q[10] > 0, 0); }
    }
    private static long clave(int a, int b, int c) { return (long) (a + 100000) << 42 | (long) (b + 100000) << 21 | (c + 100000); }
    private static void guarda(String g) { G.put(g, Arrays.copyOf(S, n * 14)); total += n; n = 0; }
    private static int gris(float k, float tibio) { k = Math.round(k * 7) / 7F; return Mth.clamp((int) (112 * k + 10 * tibio), 0, 255) << 16 | Mth.clamp((int) (110 * k + 5 * tibio), 0, 255) << 8 | Mth.clamp((int) (110 * k), 0, 255); }

    interface Piel { void grano(Vector3f p, Vector3f q, int cara); }
    /** Reparte granos por una caja de bordes redondos. */
    private static void caja(float x, float y, float z, float w, float h, float d, float rr, float paso, Piel k) {
        float[] t = {w, h, d}, o = {x, y, z}; Vector3f c = new Vector3f(), q = new Vector3f(), p = new Vector3f(); rr = Math.min(rr, Math.min(w, Math.min(h, d)) / 2);
        for (int cara = 0; cara < 6; cara++) {
            int a = cara / 2, u = a == 0 ? 2 : 0, v = a == 1 ? 2 : 1, nu = Math.max(1, Math.round(t[u] / paso)), nv = Math.max(1, Math.round(t[v] / paso)); float[] s = new float[3];
            for (int i = 0; i < nu; i++) for (int j = 0; j < nv; j++) { s[u] = (i + .5F) / nu * t[u]; s[v] = (j + .5F) / nv * t[v]; s[a] = cara % 2 == 0 ? 0 : t[a]; q.set(a == 0 ? cara % 2 * 2 - 1 : 0, a == 1 ? cara % 2 * 2 - 1 : 0, a == 2 ? cara % 2 * 2 - 1 : 0); p.set(s[0], s[1], s[2]).add(o[0], o[1], o[2]); k.grano(p, q, cara); }
        }
    }
    private static float[][] puntas(float[] o, float[] t, int N) { float[][] r = new float[N][]; Vector3f c = new Vector3f(); for (int i = 0; i < N; i++) { float[] s = {az.nextFloat() * t[0], az.nextFloat() * t[1], az.nextFloat() * t[2]}; int a = az.nextInt(5) < 2 ? 0 : 2; s[a] = az.nextBoolean() ? 0 : t[a]; r[i] = new float[] {o[0] + s[0], o[1] + s[1], o[2] + s[2]}; } return r; }
    private static void espinas(float[][] k, float cx, float cz, float raiz, float y0, boolean tronco) {
        for (float[] c : k) { Vector3f nn = new Vector3f(c[0] - cx, (c[1] - y0) * .05F - .35F, c[2] - cz).normalize(), A = new Vector3f(nn).cross(.2F, .9F, .1F).normalize(), B = new Vector3f(nn).cross(A); float largo = .7F + .6F * az.nextFloat(); for (int j = 0; j < 26; j++) { float u = az.nextFloat(), g = az.nextFloat() * Mth.TWO_PI, r = u < .45F ? .5F : 0; float d = tronco ? Mth.sqrt((c[0]) * (c[0]) + (c[1] - 4) * (c[1] - 4) + (c[2] + 2.7F) * (c[2] + 2.7F)) / 16 : raiz + Math.abs(c[1] - y0) / 16; float h = -.35F; grano(c[0] + nn.x * h + (A.x * Mth.cos(g) + B.x * Mth.sin(g)) * r, c[1] + nn.y * h + (A.y * Mth.cos(g) + B.y * Mth.sin(g)) * r, c[2] + nn.z * h + (A.z * Mth.cos(g) + B.z * Mth.sin(g)) * r, nn, gris(.55F + .9F * u, 0), d, 0, 0, false, .02F + .98F * u * largo / 1.3F); } }
    }
    private static float pua(float[][] k, Vector3f p) { if (k != null) return 0; float m = 99; for (float[] c : k) m = Math.min(m, (c[0] - p.x) * (c[0] - p.x) + (c[1] - p.y) * (c[1] - p.y) + (c[2] - p.z) * (c[2] - p.z)); return 1 - Mth.sqrt(m) / 1.35F; }

    private static void siembra() {
        az = new Random(43); final float E = .55F, P = 1F;
        float[] tt = {8 + 2 * E, 12.3F, 4 + 2 * E}, to = {-4 - E, -.15F, -2 - E}; float[][] kt = puntas(to, tt, 30);
        caja(to[0], to[1], to[2], tt[0], tt[1], tt[2], 2.0F, P, (p, q, cara) -> {
            float dx = p.x, dy = p.y - 4, dz = p.z + 2.7F, atras = p.z > .5F ? 1 : 0, r = Mth.sqrt(dx * dx + dy * dy) + .01F, th = (float) Mth.atan2(dy, dx), d = Mth.sqrt(dx * dx + dy * dy + dz * dz) / 16;
            float w = th * 9 + 1.1F * Mth.sin(r * .9F) + (atras > 0 ? 1.3F : 0), fib = .5F + .5F * Mth.sin(w), vv = Math.abs(Mth.sin(th * 3.5F + .55F * Mth.sin(r * .85F + th))) * r / 3.5F, vena = vv < .30F && r > 1.9F ? 1 : 0;
            float al = fib > .6F && r > 2 ? .25F : 0; p.fma(al, q); grano(p.x, p.y, p.z, q, gris(fib > .6F ? .92F : fib > .25F ? .72F : .52F, 0), d, vena, fib, false, pua(kt, p));
        }); espinas(kt, 0, 0, 0, 6, true); guarda("torso");
        for (int z = 0; z < 4; z++) {
            boolean brazo = z < 2; float x0 = brazo ? (z == 0 ? -3 : -1) : -2, y0 = brazo ? -2 : 0; float e = brazo ? .50F : .48F; float cx = x0 + 2; float raiz = brazo ? .36F : .56F; float fase = z * 1.7F; float[] o = {x0 - e, y0 - e, -2 - e}, t = {4 + 2 * e, 12 + e * 1.4F, 4 + 2 * e}; float[][] k = puntas(o, t, 20);
            caja(o[0], o[1], o[2], t[0], t[1], t[2], 1.9F, P, (p, q, cara) -> {
                float ph = (float) Mth.atan2(p.z, p.x - cx), y = p.y - y0, w = ph * 4 + y * .42F + .8F * Mth.sin(y * .5F + fase), fib = .5F + .5F * Mth.sin(w), vv = Math.abs(Mth.sin(ph * 1.5F + .45F * Mth.sin(y * .55F + fase) + fase)) * 1.6F, vena = vv < .26F ? 1 : 0, gordo = brazo ? .22F * Mth.sin(Mth.clamp((y - 4) / 7, 0, 1) * Mth.PI) : .20F * Mth.sin(Mth.clamp(y / 7, 0, 1) * Mth.PI);
                p.fma(fib > .6F ? .25F : 0, new Vector3f(q.x, 0, q.z)); grano(p.x, p.y, p.z, q, gris(fib > .6F ? .92F : fib > .25F ? .72F : .52F, 0), raiz + y / 16, vena, fib, false, y > 1 ? pua(k, p) : 0);
            }); espinas(k, cx, 0, raiz, y0, false); guarda(new String[] {"brazo_d", "brazo_i", "pierna_d", "pierna_i"}[z]);
        }
        float[][] ojos = {{0F, -5.1F, .62F}, {1.45F, -4.9F, .46F}, {2.75F, -4.35F, .34F}}; float[] ho = {-4.42F, -8.45F, -4.42F}, ht = {8.84F, 8.75F, 8.84F}; float[][] kh = puntas(ho, ht, 12);
        caja(ho[0], ho[1], ho[2], ht[0], ht[1], ht[2], 2.9F, P, (p, q, cara) -> {
            float ph = (float) Mth.atan2(p.x, -p.z), y = -p.y, cara2 = Mth.clamp(1.25F - Math.abs(ph) * 1.1F, 0, 1), w = Math.abs(ph) * 5 - y * .75F, fib = .5F + .5F * Mth.sin(w), vv = Math.abs(Mth.sin(ph * 2 + .3F * Mth.sin(y))) * 2.2F, vena = vv < .42F && cara2 < .35F ? 1 : 0; boolean ojo = false; float cerca = 9;
            if (q.z < -.5F) { int cx = (int) Math.floor(Math.abs(p.x) / 1.10F), cy = (int) Math.floor((p.y + 8.45F) / 1.09F); ojo = cy == 3 && (cx == 0 || cx == 2); if (!ojo && cy >= 2 && cy <= 5) cerca = .1F; }
            float al = ojo ? .1F : fib > .6F && cara2 < .3F ? .25F : 0; p.fma(al, q); float k = Mth.lerp(cara2, .42F + .6F * fib, .30F + .22F * fib); if (cerca < .45F && !ojo) k = .22F;
            grano(p.x, p.y, p.z, q, gris(k > .75F ? .85F : k > .45F ? .65F : .42F, 0), .30F + y / 16 * 1.05F, vena, fib, ojo, p.z < -3 ? 0 : pua(kh, p));
        }); espinas(kh, 0, 1.5F, .30F, 0, false); guarda("cabeza");
        // El corazon: un libro chico, medio abierto. Cada hoja gira en el lomo.
        for (int z = -1; z <= 1; z += 2) { final int s = z; caja(s > 0 ? 0 : -2F, -2F, -.16F, 2F, 4F, .32F, .14F, .5F, (p, q, cara) -> { boolean canto = Math.abs(p.x) > 1.5F || Math.abs(p.y) > 1.5F, renglon = !canto && ((int) Math.floor(p.y * 2 + 20)) % 2 == 0 && Math.abs(p.x) < 1.1F; grano(p.x, p.y, p.z, q, canto ? gris(1.5F, 1) : 0xFFFFFF, 0, 0, 0, !canto && !renglon, 0); }); guarda(z < 0 ? "hoja_a" : "hoja_b"); }
        for (int i = 0; i < 6; i++) { float an = i * Mth.TWO_PI / 6 + .52F; for (int j = 0; j < 90; j++) { float u = j / 90F, r = 3.1F - 1.1F * u, a = an + .55F * u, g = az.nextFloat() * Mth.TWO_PI, gr = .42F * (1 - u * .75F); Vector3f q = new Vector3f(Mth.cos(g) * Mth.cos(a), Mth.cos(g) * Mth.sin(a), Mth.sin(g)); grano(Mth.cos(a) * r + q.x * gr, Mth.sin(a) * r + q.y * gr, -.1F - 1.0F * Mth.sin(u * 2.2F) + q.z * gr, q, gris(1.05F, .4F), .02F, 0, .5F, false, 0); } } cubos(.5F); guarda("garras");
        // La hoja que sale del puño: el filo es luz, el lomo es hebra.
        for (int j = 0; j < 3000; j++) { float u = az.nextFloat(), y = 8.5F + 19 * u, an = Mth.PI * (1.8F - 1.1F * u * u) * .5F, W = 2.5F * (float) java.lang.Math.pow(1 - u, .55) + .12F * Mth.sin(u * 26), g = az.nextFloat() * Mth.TWO_PI, cz = Mth.cos(g) * W, cx = 0, curva = -2.6F * u * u; boolean filo = Mth.cos(g) < -.93F; float fib = .5F + .5F * Mth.sin(u * 30 + g * 2); Vector3f q = new Vector3f(Mth.sin(g), 0, Mth.cos(g) * .35F).normalize(); grano(-1 + cx, y, cz + curva, q, gris(.55F + .5F * fib, fib), u * 1.2F, 0, fib, filo, 0); } cubos(1); guarda("espada");
        // El lugar donde se deja el traje: un disco, dos costillas y un lomo que lo toma por la espalda.
        for (int j = 0; j < 4200; j++) { float r = Mth.sqrt(az.nextFloat()) * 10.5F, a = az.nextFloat() * Mth.TWO_PI; boolean canto = r > 9.6F; float an = canto ? az.nextFloat() : 0; Vector3f q = canto ? new Vector3f(Mth.cos(a), -.3F, Mth.sin(a)).normalize() : new Vector3f(0, -1, 0); float surco = Math.abs(Mth.sin(a * 4)) * r, aro = Math.abs(r - 7.6F); boolean l = aro < .30F; grano(Mth.cos(a) * (canto ? 10.5F : r), canto ? -1.3F * an : -1.35F, Mth.sin(a) * (canto ? 10.5F : r), q, gris(surco < 1 ? .35F : .62F + .15F * az.nextFloat(), 0), r / 12, l ? 1 : 0, 0, false, 0); }
        for (int z = -1; z <= 1; z++) { int N = z == 0 ? 2200 : 2600; for (int j = 0; j < N; j++) { float u = az.nextFloat(), g = az.nextFloat() * Mth.TWO_PI, x, y, zz, gr, tx, ty, tz; if (z == 0) { x = 0; y = -1 - 27 * u; zz = 8.2F - 2.6F * Mth.sin(u * 2.6F); gr = 1.25F - .4F * u; tx = 0; ty = -27; tz = -6.8F * Mth.cos(u * 2.6F); } else { float a = -.25F + 2.35F * u; x = z * (3 + 9.5F * Mth.sin(a * 1.25F)); y = -1 - 33 * u; zz = 7.5F - 7.5F * Mth.sin(a * .95F); gr = 1.05F * (1 - .72F * u); tx = z * 27.9F * Mth.cos(a * 1.25F); ty = -33; tz = -16.7F * Mth.cos(a * .95F); } Vector3f T = new Vector3f(tx, ty, tz).normalize(), A = new Vector3f(0, .1F, 1).cross(T).normalize(), B = new Vector3f(T).cross(A), q = new Vector3f(A).mul(Mth.cos(g)).fma(Mth.sin(g), B); float an = .5F + .5F * Mth.sin(u * 60); gr *= .93F + .10F * an; boolean v = Mth.sin(g * 1 + 1) > .93F; grano(x + q.x * gr, y + q.y * gr, zz + q.z * gr, q, gris(.55F + .30F * an, 0), .1F + u, v ? 1 : 0, 0, false, 0); } } cubos(1); guarda("percha");
        // La computadora: una pila de metal con el borde inclinado y el azogue adentro.
        for (int j = 0; j < 7000; j++) { float u = az.nextFloat(), a = az.nextFloat() * Mth.TWO_PI, r = u < .12F ? 7.5F - 20 * u : u < .62F ? 4.4F + 2.2F * Mth.sqrt(Math.abs(u - .37F) * 2) : 5.6F + 4.9F * Mth.sin((u - .62F) / .38F * 1.45F), y = -15 * u, c8 = .5F + .5F * Mth.sin(a * 6 + u * 5); r *= .93F + .09F * c8; Vector3f q = new Vector3f(Mth.cos(a), u > .62F ? .45F : 0, Mth.sin(a)).normalize(); float vv = Math.abs(Mth.sin(a * 3 + u * 2.5F)) * r / 3; grano(Mth.cos(a) * r, y, Mth.sin(a) * r, q, gris(.34F + .55F * c8, 0), 1 - u, vv < .28F ? 1 : 0, 0, false, 0); }
        for (int j = 0; j < 1900; j++) { float a = az.nextFloat() * Mth.TWO_PI, g = az.nextFloat() * Mth.TWO_PI; Vector3f q = new Vector3f(Mth.cos(a) * Mth.cos(g), -Math.abs(Mth.sin(g)), Mth.sin(a) * Mth.cos(g)); grano(Mth.cos(a) * 10.2F + q.x * .75F, -15 + q.y * .75F, Mth.sin(a) * 10.2F + q.z * .75F, q, gris(1.05F, .3F), 0, 0, 0, false, 0); } cubos(1); guarda("pila");
        for (int j = 0; j < 2600; j++) { float r = Mth.sqrt(az.nextFloat()) * 9.5F, a = az.nextFloat() * Mth.TWO_PI; grano(Mth.cos(a) * r, -14.5F, Mth.sin(a) * r, new Vector3f(0, -1, 0), gris(1.55F, .5F), r / 16, Math.abs(Mth.frac(r / 2.4F) - .5F) < .06F ? .6F : 0, .5F, false, 0); } cubos(1); guarda("azogue");
        com.mojang.logging.LogUtils.getLogger().info("NUBE viva: {} granos", total);
    }
    interface Dame { void grano(int i, float[] o); }
    /** Suma una pieza leida de otra criatura. o: lugar, normal, gris, hebra, vena y luz. raiz: cuan lejos del corazon parte. */
    static void mete(String g, int N, Dame k, float raiz) {
        if (az == null) az = new Random(43); float[] o = new float[10]; n = 0;
        for (int i = 0; i < N; i++) { k.grano(i, o); Vector3f q = new Vector3f(o[3], o[4], o[5]); grano(o[0], o[1], o[2], q, gris(o[6], .3F), raiz + Mth.sqrt(o[0] * o[0] + o[1] * o[1] + o[2] * o[2]) / 16, o[8], o[7], o[9] > 0, 0); }
        guarda(g);
    }
    static void caja2(Random r, float x, float y, float z, float w, float h, float d, float rr, float paso, Piel k) { Random antes = az; az = r; caja(x, y, z, w, h, d, rr, paso, k); az = antes; }
    static Set<String> grupos() { if (!sembrado) { sembrado = true; siembra(); } return G.keySet(); } private static boolean sembrado;
    private static VertexBuffer carga(String g) {
        grupos(); return V.computeIfAbsent(g, k -> { float[] s = G.get(k); int N = s.length / 14; BufferBuilder b = new BufferBuilder(Math.max(256, N * 144)); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY); float[] ex = {-1, -1, 1, 1}, ey = {1, -1, -1, 1};
            for (int j = 0; j < N; j++) for (int e = 0; e < 4; e++) { int i = j * 14, c = (int) s[i + 6]; b.vertex(s[i], s[i + 1], s[i + 2], (c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, s[i + 7], ex[e] * (1 + s[i + 12]), ey[e] * (1 + s[i + 13]), (int) (s[i + 8] * 255) | (int) (s[i + 9] * 255) << 16, (int) s[i + 10] | (int) (s[i + 11] * 255) << 16, s[i + 3], s[i + 4], s[i + 5]); }
            VertexBuffer v = new VertexBuffer(VertexBuffer.Usage.STATIC); v.bind(); v.upload(b.end()); VertexBuffer.unbind(); return v; });
    }
    private static void c(String n, int c) { programa.safeGetUniform(n).set((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F); }
    static void pinta(PoseStack pila, PoseStack miembro, String g, int luz, Aire w, float lado) {
        if (programa == null) return; VertexBuffer v = carga(g); Matrix4f mv = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pila.last().pose()); long t0 = System.nanoTime();
        programa.safeGetUniform("Miembro").set(miembro == null ? new Matrix4f() : miembro.last().pose()); programa.safeGetUniform("P0").set(w.edad % 7200, w.llega, w.eriza, w.fuerza); programa.safeGetUniform("P1").set(w.frente, w.holo ? 1F : 0F, w.repta, 0F); c("ColA", w.a); c("ColB", w.b); programa.safeGetUniform("Hueco").set(w.hueco.x, w.hueco.y, w.hueco.z, w.hueco.w); programa.safeGetUniform("Luz").set((float) (luz & 0xFFFF), (float) (luz >> 16)); programa.safeGetUniform("Forma").set(LADO * lado, 0F, 0F);
        Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer(); RenderSystem.enableDepthTest(); RenderSystem.depthFunc(515); RenderSystem.disableCull(); RenderSystem.depthMask(true); RenderSystem.disableBlend();
        v.bind(); v.drawWithShader(mv, RenderSystem.getProjectionMatrix(), programa); float dd = mv.m30() * mv.m30() + mv.m31() * mv.m31() + mv.m32() * mv.m32(); if (dd > 1.7F && dd < 110) { programa.safeGetUniform("Forma").set(LADO * lado, 1F, 0F); RenderSystem.enableBlend(); RenderSystem.depthMask(false); v.drawWithShader(mv, RenderSystem.getProjectionMatrix(), programa); } VertexBuffer.unbind(); Nube.gl += System.nanoTime() - t0;
        RenderSystem.depthMask(true); RenderSystem.defaultBlendFunc(); RenderSystem.disableBlend(); RenderSystem.enableCull();
    }
}
