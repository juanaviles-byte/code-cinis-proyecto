package com.codecinis.client.granos;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.logging.LogUtils;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.Random;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.*;
import net.minecraft.util.Mth;
import org.joml.*;
import org.joml.Math;

/**
 * Una pieza hecha de granos, no de cajas. Toma el mismo modelo de cajas, le redondea los bordes y reparte granos por la superficie.
 * Los granos se mueven solos: respiran, viajan hasta su lugar y se desarman. Todo se junta en dos listas y se dibuja en dos pasadas.
 */
public final class Nube {
    private static final Map<String, Nube> LEIDAS = new HashMap<>();
    /** Posicion en el grupo, en bloques; normal; dos azares; color y luz propia (0 si no tiene). */
    public float[] x = new float[4096], y = new float[4096], z = new float[4096], nx = new float[4096], ny = new float[4096], nz = new float[4096], az = new float[4096], bz = new float[4096];
    public float[] peso; public int[] col = new int[4096], brillo = new int[4096]; int n; final float lado;
    public final Map<String, int[]> grupos = new LinkedHashMap<>();

    /** Cuantos granos quiere el jugador: con «pocos», cada pieza se siembra mas abierta y con granos mas gordos. */
    public static Nube de(String modelo, float paso) { return pixeles(modelo); }
    static Nube capucha() { int cuantos = Granos.pocos() ? 1700 : 3000; return LEIDAS.computeIfAbsent("capucha" + cuantos, k -> { Nube q = new Nube(Granos.pocos() ? 1.3F : 1, true); q.peso = new float[cuantos]; Manto.siembra(q, new Random(7), cuantos); q.grupos.put("capucha", new int[] {0, q.n}); return q; }); }
    /** Un grano por cada pixel del dibujo, justo en su lugar: al llegar todos, es la misma pieza de cajas. */
    public static Nube pixeles(String modelo) { return LEIDAS.computeIfAbsent(modelo + " px", k -> new Nube(modelo, 1)); }
    private Nube(float gordo, boolean vacia) { lado = .036F * gordo; }
    /** La mano propia se mira de cerca: granos mas finos. */ public static Nube costraFina() { return LEIDAS.computeIfAbsent("costra fina", k -> new Nube(1F)); }
    /** Para lo que se mira de cerca, en primera persona: siempre con grano fino. */
    public static Nube fina(String modelo, float paso) { return pixeles(modelo); }
    public static Nube costra() { float q = 1; return LEIDAS.computeIfAbsent("costra" + q, k -> new Nube(q)); }

    // ------------------------------------------------------------------ de cajas a granos

    private record Caja(Matrix4f m, Matrix4f inv, float x, float y, float z, float w, float h, float d) { boolean adentro(Vector3f p) { Vector3f q = inv.transformPosition(p, new Vector3f()); float e = .22F; return q.x > x + e && q.x < x + w - e && q.y > y + e && q.y < y + h - e && q.z > z + e && q.z < z + d - e; } }

    private Nube(String modelo, float paso) {
        boolean px1 = paso == 1; lado = px1 ? .5F / 16 : paso * .74F / 16; Random az = new Random(modelo.hashCode()); Map<String, List<float[]>> cajas = new LinkedHashMap<>();
        try (InputStream en = Nube.class.getResourceAsStream("/assets/codecinis/cuerpos/" + modelo + ".txt"); BufferedReader r = new BufferedReader(new InputStreamReader(en, StandardCharsets.UTF_8)); NativeImage a = NativeImage.read(Nube.class.getResourceAsStream("/assets/codecinis/textures/cuerpos/" + modelo + ".png")); NativeImage l = NativeImage.read(Nube.class.getResourceAsStream("/assets/codecinis/textures/cuerpos/" + modelo + "_luz.png"))) {
            float ew = 1, eh = 1;
            for (String s; (s = r.readLine()) != null; ) { String[] p = s.split(" "); if (p[0].equals("textura")) { ew = a.getWidth() / Float.parseFloat(p[1]); eh = a.getHeight() / Float.parseFloat(p[2]); } else if (p[0].equals("grupo")) cajas.put(p[1], new ArrayList<>()); else if (p[0].equals("caja")) { float[] f = new float[18]; for (int i = 0; i < 18; i++) f[i] = Float.parseFloat(p[i + 2]); cajas.get(p[1]).add(f); } }
            // Las cajas del mismo miembro se tapan entre ellas: lo que queda adentro no se siembra.
            Map<String, List<Caja>> miembro = new HashMap<>(); Map<float[], Caja> suya = new IdentityHashMap<>();
            for (var g : cajas.entrySet()) for (float[] f : g.getValue()) { Matrix4f m = new Matrix4f().translate(f[11], f[12], f[13]).rotateZYX(f[16], f[15], f[14]); Caja c = new Caja(m, m.invert(new Matrix4f()), f[8] - f[5], f[9] - f[6], f[10] - f[7], f[2] + 2 * f[5], f[3] + 2 * f[6], f[4] + 2 * f[7]); suya.put(f, c); if (!g.getKey().endsWith(".9")) miembro.computeIfAbsent(g.getKey().contains(".") ? g.getKey().split("\\.")[0] : g.getKey(), k -> new ArrayList<>()).add(c); }
            Vector3f p = new Vector3f(), q = new Vector3f(), k = new Vector3f();
            for (var g : cajas.entrySet()) {
                int desde = n; List<Caja> otras = g.getKey().endsWith(".9") ? List.of() : miembro.get(g.getKey().contains(".") ? g.getKey().split("\\.")[0] : g.getKey());
                for (float[] f : g.getValue()) {
                    Caja c = suya.get(f); float[] t = {c.w, c.h, c.d}, o = {c.x, c.y, c.z}; float rr = px1 ? .001F : Math.min(1.5F, Math.min(c.w, Math.min(c.h, c.d)) / 2);
                    for (int cara = 0; cara < 6; cara++) {
                        int e = cara / 2, u = e == 0 ? 2 : 0, v = e == 1 ? 2 : 1; int nu = Math.max(1, Math.round(t[u] / paso)), nv = Math.max(1, Math.round(t[v] / paso));
                        for (int i = 0; i < nu; i++) for (int j = 0; j < nv; j++) {
                            float fu = (i + .5F + (px1 ? 0 : (az.nextFloat() - .5F) * .8F)) / nu, fv = (j + .5F + (px1 ? 0 : (az.nextFloat() - .5F) * .8F)) / nv; float[] w = new float[3]; w[u] = fu * t[u]; w[v] = fv * t[v]; w[e] = cara % 2 == 0 ? 0 : t[e];
                            // Al nucleo y de vuelta afuera: asi la caja queda redonda.
                            k.set(Mth.clamp(w[0], rr, t[0] - rr), Mth.clamp(w[1], rr, t[1] - rr), Mth.clamp(w[2], rr, t[2] - rr)); q.set(w[0], w[1], w[2]).sub(k); if (q.lengthSquared() < 1e-6F) continue; q.normalize(); p.set(k).fma(rr, q).add(o[0], o[1], o[2]); c.m.transformPosition(p); c.m.transformDirection(q);
                            boolean tapado = false; for (Caja z : otras) if (z != c && z.adentro(p)) { tapado = true; break; } if (tapado) continue;
                            int W = (int) f[2], H = (int) f[3], D = (int) f[4]; float U, V;
                            switch (cara) { case 0 -> { U = f[0] + (1 - fu) * D; V = f[1] + D + fv * H; } case 1 -> { U = f[0] + D + W + fu * D; V = f[1] + D + fv * H; } case 2 -> { U = f[0] + D + fu * W; V = f[1] + (1 - fv) * D; } case 3 -> { U = f[0] + D + W + fu * W; V = f[1] + (1 - fv) * D; } case 4 -> { U = f[0] + D + fu * W; V = f[1] + D + fv * H; } default -> { U = f[0] + 2 * D + W + (1 - fu) * W; V = f[1] + D + fv * H; } }
                            int px = Mth.clamp((int) (U * ew), 0, a.getWidth() - 1), py = Mth.clamp((int) (V * eh), 0, a.getHeight() - 1), ca = a.getPixelRGBA(px, py), cl = l.getPixelRGBA(px, py); if ((ca >>> 24) < 40) continue;
                            float s = px1 ? 1 : .86F + .28F * az.nextFloat(); siembra(p.x / 16, p.y / 16, p.z / 16, q, tinta(ca & 255, ca >> 8 & 255, ca >> 16 & 255, s), (cl >>> 24) > 40 && (cl & 0xFFFFFF) != 0 ? tinta(cl & 255, cl >> 8 & 255, cl >> 16 & 255, 1) : 0, az);
                        }
                    }
                }
                grupos.put(g.getKey(), new int[] {desde, n});
            }
        } catch (IOException | RuntimeException e) { LogUtils.getLogger().error("No se pudo sembrar {}", modelo, e); }
        LogUtils.getLogger().info("NUBE {}: {} granos", modelo, n);
    }

    /** La costra de la 42: placas de hierro negro que nacen de puntos al azar, con luz en las junturas. */
    private Nube(float paso) {
        lado = paso * .52F / 16; Random az = new Random(42);
        String[] g = {"torso", "brazo_d", "brazo_i", "pierna_d", "pierna_i"}; float[][] c = {{-4, 0, -2, 8, 12, 4}, {-3, -2, -2, 4, 12, 4}, {-1, -2, -2, 4, 12, 4}, {-2, 0, -2, 4, 12, 4}, {-2, 0, -2, 4, 12, 4}}; Vector3f p = new Vector3f(), k = new Vector3f(), q = new Vector3f();
        for (int b = 0; b < 5; b++) {
            int desde = n; float[] f = c[b]; float e = .75F; float[] o = {f[0] - e, f[1] - (b == 0 ? .2F : e), f[2] - e}, t = {f[3] + 2 * e, f[4] + (b == 0 ? .4F : e * 1.2F), f[5] + 2 * e}; float rr = 1.9F;
            int N = b == 0 ? 26 : 17; float[][] s = new float[N][]; for (int i = 0; i < N; i++) s[i] = new float[] {o[0] + az.nextFloat() * t[0], o[1] + az.nextFloat() * t[1], o[2] + az.nextFloat() * t[2], az.nextFloat()};
            for (int cara = 0; cara < 6; cara++) {
                int a = cara / 2, u = a == 0 ? 2 : 0, v = a == 1 ? 2 : 1; int nu = Math.round(t[u] / paso), nv = Math.round(t[v] / paso); if (b == 0 && a == 1) continue;
                for (int i = 0; i < nu; i++) for (int j = 0; j < nv; j++) {
                    float[] w = new float[3]; w[u] = (i + .5F) / nu * t[u]; w[v] = (j + .5F) / nv * t[v]; w[a] = cara % 2 == 0 ? 0 : t[a];
                    q.set(a == 0 ? cara % 2 * 2 - 1 : 0, a == 1 ? cara % 2 * 2 - 1 : 0, a == 2 ? cara % 2 * 2 - 1 : 0); p.set(w[0], w[1], w[2]).add(o[0], o[1], o[2]);
                    float d1 = 99, d2 = 99, tono = 0; for (float[] z : s) { float d = Mth.sqrt((z[0] - p.x) * (z[0] - p.x) + (z[1] - p.y) * (z[1] - p.y) * .55F + (z[2] - p.z) * (z[2] - p.z)); if (d < d1) { d2 = d1; d1 = d; tono = z[3]; } else if (d < d2) d2 = d; }
                    float junta = d2 - d1; boolean luz = junta < .55F && tono > .50F; float alto = junta > 1.1F ? .30F : 0; p.fma(alto, q);
                    float m = junta < .55F ? .45F : .85F + .5F * Math.round(tono * 3) / 3F + .10F * az.nextInt(3); int gr = tinta((int) (58 * m), (int) (55 * m), (int) (72 * m), 1);
                    siembra(p.x / 16, p.y / 16, p.z / 16, q, gr, luz ? 0xFFA86EFF : 0, az);
                }
            }
            grupos.put(g[b], new int[] {desde, n});
        }
        LogUtils.getLogger().info("NUBE costra: {} granos", n);
    }

    public static int tinta(int r, int g, int b, float s) { return 0xFF000000 | Mth.clamp((int) (r * s), 0, 255) << 16 | Mth.clamp((int) (g * s), 0, 255) << 8 | Mth.clamp((int) (b * s), 0, 255); }
    void siembra(float px, float py, float pz, Vector3f q, int c, int l, Random r) {
        if (n == x.length) { int m = n * 2; x = Arrays.copyOf(x, m); y = Arrays.copyOf(y, m); z = Arrays.copyOf(z, m); nx = Arrays.copyOf(nx, m); ny = Arrays.copyOf(ny, m); nz = Arrays.copyOf(nz, m); az = Arrays.copyOf(az, m); bz = Arrays.copyOf(bz, m); col = Arrays.copyOf(col, m); brillo = Arrays.copyOf(brillo, m); }
        x[n] = px; y[n] = py; z[n] = pz; nx[n] = q.x; ny[n] = q.y; nz[n] = q.z; az[n] = r.nextFloat(); bz[n] = r.nextFloat(); col[n] = c; brillo[n++] = l;
    }

    // ------------------------------------------------------------------ lo que se junta para dibujar

    private static float[] S = new float[4 * 32768], L = new float[4 * 16384]; private static int[] SC = new int[32768], SL = new int[32768], LC = new int[16384]; private static int ns, nl;
    static int ultimos;
    public static final float PIXEL = 1 / 32F;
    public static void solido(float px, float py, float pz, float r, int c, int luz) { if (r < .012F) return; r = r < .020F ? PIXEL / 2 : PIXEL; if (ns == SC.length) { SC = Arrays.copyOf(SC, ns * 2); SL = Arrays.copyOf(SL, ns * 2); S = Arrays.copyOf(S, ns * 8); } int i = ns * 4; S[i] = px; S[i + 1] = py; S[i + 2] = pz; S[i + 3] = r; SC[ns] = c; SL[ns++] = luz; }
    /** Con su tamaño exacto: para dibujos chicos hechos de pixeles, como una carta. */
    public static void justo(float px, float py, float pz, float r, int c, int luz) { solido(px, py, pz, 1, c, luz); S[(ns - 1) * 4 + 3] = r; }
    public static void luz(float px, float py, float pz, float r, int c) { if (true) return; if (nl == LC.length) { LC = Arrays.copyOf(LC, nl * 2); L = Arrays.copyOf(L, nl * 8); } int i = nl * 4; L[i] = px; L[i + 1] = py; L[i + 2] = pz; L[i + 3] = r; LC[nl++] = c; }
    static ShaderInstance sueltos; public static long gl;
    /** El programa de los granos sueltos. */ public static ShaderInstance sueltos() { return sueltos; }
    private static void cuadro(BufferBuilder v, float X, float Y, float Z, float r, int R, int G, int B, int A, float q, int u) { v.vertex(X - r, Y + r, Z).color(R, G, B, A).uv(-q, q).uv2(u).endVertex(); v.vertex(X - r, Y - r, Z).color(R, G, B, A).uv(-q, -q).uv2(u).endVertex(); v.vertex(X + r, Y - r, Z).color(R, G, B, A).uv(q, -q).uv2(u).endVertex(); v.vertex(X + r, Y + r, Z).color(R, G, B, A).uv(q, q).uv2(u).endVertex(); }
    private static void prepara() { net.minecraft.client.Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer(); RenderSystem.enableDepthTest(); RenderSystem.depthFunc(515); RenderSystem.disableCull(); RenderSystem.depthMask(true); RenderSystem.disableBlend(); }
    private static void limpia() { RenderSystem.depthMask(true); RenderSystem.defaultBlendFunc(); RenderSystem.disableBlend(); RenderSystem.enableCull(); }
    public static void vuelca(MultiBufferSource b) {
        ultimos = ns + nl;
        if (sueltos != null) {
            if (ns + nl == 0) return; long t0 = System.nanoTime(); BufferBuilder v = Tesselator.getInstance().getBuilder(); v.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP);
            for (int j = 0; j < ns; j++) { int i = j * 4, c = SC[j], u = SL[j]; cuadro(v, S[i], S[i + 1], S[i + 2], S[i + 3], c >> 16 & 255, c >> 8 & 255, c & 255, 255, 1, u); } int hasta = ns; ns = 0;
            var caja = v.end(); int brillos = nl; prepara(); RenderSystem.setShader(() -> sueltos); if (hasta > 0) { long g = System.nanoTime(); BufferUploader.drawWithShader(caja); gl += System.nanoTime() - g; } else caja.release();
            if (brillos > 0) { v.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP); for (int j = 0; j < brillos; j++) { int i = j * 4, c = LC[j]; cuadro(v, L[i], L[i + 1], L[i + 2], L[i + 3] * 1.45F, c >> 16 & 255, c >> 8 & 255, c & 255, Math.min(255, (int) ((c >>> 24) * 1.5F)), 2, 0); } RenderSystem.enableBlend(); RenderSystem.depthMask(false); caja = v.end(); long g = System.nanoTime(); BufferUploader.drawWithShader(caja); gl += System.nanoTime() - g; }
            nl = 0; limpia(); return;
        }
        if (ns > 0) { VertexConsumer v = b.getBuffer(RenderType.textBackground()); for (int j = 0; j < ns; j++) { int i = j * 4, c = SC[j], u = SL[j]; float X = S[i], Y = S[i + 1], Z = S[i + 2], r = S[i + 3]; int R = c >> 16 & 255, G = c >> 8 & 255, B = c & 255; v.vertex(X - r, Y + r, Z).color(R, G, B, 255).uv2(u).endVertex(); v.vertex(X - r, Y - r, Z).color(R, G, B, 255).uv2(u).endVertex(); v.vertex(X + r, Y - r, Z).color(R, G, B, 255).uv2(u).endVertex(); v.vertex(X + r, Y + r, Z).color(R, G, B, 255).uv2(u).endVertex(); } }
        if (nl > 0) { VertexConsumer v = b.getBuffer(RenderType.lightning()); for (int j = 0; j < nl; j++) { int i = j * 4, c = LC[j]; float X = L[i], Y = L[i + 1], Z = L[i + 2], r = L[i + 3]; int A = c >>> 24, R = c >> 16 & 255, G = c >> 8 & 255, B = c & 255; v.vertex(X - r, Y + r, Z).color(R, G, B, A).endVertex(); v.vertex(X - r, Y - r, Z).color(R, G, B, A).endVertex(); v.vertex(X + r, Y - r, Z).color(R, G, B, A).endVertex(); v.vertex(X + r, Y + r, Z).color(R, G, B, A).endVertex(); } }
        ns = nl = 0;
    }
    public static int mezcla(int a, int b, float k) { int r = (int) Mth.lerp(k, a >> 16 & 255, b >> 16 & 255), g = (int) Mth.lerp(k, a >> 8 & 255, b >> 8 & 255), z = (int) Mth.lerp(k, a & 255, b & 255); return 0xFF000000 | r << 16 | g << 8 | z; }
    public static int sombra(int c, float k, float brilla) { return 0xFF000000 | Mth.clamp((int) ((c >> 16 & 255) * k + brilla), 0, 255) << 16 | Mth.clamp((int) ((c >> 8 & 255) * k + brilla), 0, 255) << 8 | Mth.clamp((int) ((c & 255) * k + brilla * 1.05F), 0, 255); }

    /** Como se mueve un grupo. Lo que no se usa queda en cero. */
    public static final class Paso {
        /** Parte de los granos que anda en otro lado: no se dibuja. */ public float falta;
        public boolean dosCaras; public float edad, k = 999, dura = 1, abre = -1, cae = -1, vive = 1, fuerza = 1, metal = 1; public boolean viaja; public int caliente = 0xFFFF9632, onda = 0;
        public final Vector3f base = new Vector3f(), medio = new Vector3f(), centro = new Vector3f(0, .24F, -.18F);
    }

    // ------------------------------------------------------------------ en la tarjeta grafica

    static ShaderInstance programa; private final Map<String, VertexBuffer> cargados = new HashMap<>();
    private VertexBuffer carga(String g) {
        return cargados.computeIfAbsent(g, k -> {
            int[] r = grupos.get(k); BufferBuilder b = new BufferBuilder(Math.max(256, (r[1] - r[0]) * 144)); b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
            float[] ex = {-1, -1, 1, 1}, ey = {1, -1, -1, 1};
            for (int i = r[0]; i < r[1]; i++) for (int e = 0; e < 4; e++) { int c = col[i], l = brillo[i]; b.vertex(x[i], y[i], z[i], (c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, peso == null ? 1 : peso[i], ex[e] * (1 + az[i]), ey[e] * (1 + bz[i]), l >> 16 & 255 | (l >> 8 & 255) << 16, l & 255 | (l != 0 ? 1 << 16 : 0), nx[i], ny[i], nz[i]); }
            VertexBuffer v = new VertexBuffer(VertexBuffer.Usage.STATIC); v.bind(); v.upload(b.end()); VertexBuffer.unbind(); return v;
        });
    }
    private static void vec(String n, int c) { programa.safeGetUniform(n).set((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F); }

    /** Lo mismo que {@link #junta}, pero cada grano lo mueve la tarjeta. Un dibujo por parte y otro por su luz. */
    public void pinta(PoseStack pila, ModelPart miembro, String g, int luz, Paso w) {
        int[] r = grupos.get(g); if (r == null || r[1] == r[0]) return; if (programa == null) return;
        PoseStack q = new PoseStack(); if (miembro != null) miembro.translateAndRotate(q); Matrix4f mv = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pila.last().pose());
        VertexBuffer v = carga(g);
        programa.safeGetUniform("Miembro").set(q.last().pose()); programa.safeGetUniform("P0").set(w.edad % 7200, w.vive, w.metal, w.fuerza); programa.safeGetUniform("P1").set(w.viaja ? w.k : -999F, w.dura, w.abre, w.cae); programa.safeGetUniform("Base").set(w.base.x, w.base.y, w.base.z); programa.safeGetUniform("Medio").set(w.medio.x, w.medio.y, w.medio.z); programa.safeGetUniform("Centro").set(w.centro.x, w.centro.y, w.centro.z); vec("Caliente", w.caliente); programa.safeGetUniform("Onda").set((w.onda >> 16 & 255) / 255F, (w.onda >> 8 & 255) / 255F, (w.onda & 255) / 255F, w.onda != 0 ? 1F : 0F); programa.safeGetUniform("Luz").set((float) (luz & 0xFFFF), (float) (luz >> 16 & 0xFFFF)); programa.safeGetUniform("Forma").set(lado, 0F, w.dosCaras ? 1F : 0F, w.falta);
        prepara(); long t0 = System.nanoTime(); v.bind(); v.drawWithShader(mv, RenderSystem.getProjectionMatrix(), programa);
        programa.safeGetUniform("Forma").set(lado, 1F, w.dosCaras ? 1F : 0F, w.falta); RenderSystem.enableBlend(); RenderSystem.depthMask(false); v.drawWithShader(mv, RenderSystem.getProjectionMatrix(), programa); VertexBuffer.unbind(); gl += System.nanoTime() - t0; limpia();
    }
}
