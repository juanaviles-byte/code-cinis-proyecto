package com.codecinis.core.vestuario;

import java.util.*;

/**
 * Un vestido ya cosido: las caras que se alcanzan a ver, agrupadas por lo que las mueve. Se arma una vez y se dibuja
 * muchas. No cambia ni guarda nada de quien lo lleva.
 */
public final class Armado {
    /** Adonde van los vértices. {@code propia}: con luz propia. */
    public interface Salida { void v(float x, float y, float z, int color, float u, float v, boolean propia, float nx, float ny, float nz); }

    private static final int CARA = 23, POS = 0, UV = 12, NOR = 20;
    /** Esquinas de cada cara, como bits x, y, z: visto desde afuera, partiendo por la izquierda de arriba. */
    private static final int[][] ESQ = {{2, 0, 1, 3}, {7, 5, 4, 6}, {5, 1, 0, 4}, {2, 3, 7, 6}, {6, 4, 0, 2}, {3, 1, 5, 7}};
    private static final float[][] HACIA = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};

    private static final class Movil { int parte, corrida; float x, y, z, lado = 1; Vestuario.Termino[] mueve = {}; Vestuario.Termino solo; int desde, hasta; }
    private static final class Caja { int movil, parte, indice; float x0, y0, z0, x1, y1, z1, gx, gy, gz, tono; Vestuario.Material m; boolean suelo, luz, detalle, fijo; float[] pieza; }

    public final Vestuario.Ser ser;
    /** Cubos que quedaron y los que no cupieron en el tope. */
    public final int cubos, sobraron;
    private final Movil[] moviles;
    private final float[] caras;
    private final int[] tinte; private final byte[] marca; // 1 luz propia, 2 detalle, 4 color del suelo
    /** Caras que se dibujaron la última vez: para medir. */
    public int dibujadas;

    public static Armado de(Vestuario v, Vestuario.Ser ser, List<Puesta> puestas, long semilla, int edad, byte[] gasto, byte[] remiendo) { return new Armado(v, ser, puestas, semilla, edad, gasto, remiendo); }

    private Armado(Vestuario v, Vestuario.Ser ser, List<Puesta> puestas, long semilla, int edad, byte[] gasto, byte[] remiendo) {
        this.ser = ser;
        List<Movil> mov = new ArrayList<>(); List<Caja> cajas = new ArrayList<>();
        for (int i = 0; i < ser.partes().size(); i++) { Movil m = new Movil(); m.parte = i; mov.add(m); }
        for (Puesta p : puestas) coser(v, p, edad, mov, cajas);
        int todas = cajas.size();
        // Si no caben, se van primero los detalles y después lo último que se puso.
        for (int pasada = 0; pasada < 2 && cajas.size() > ser.tope(); pasada++) for (int i = cajas.size() - 1; i >= 0 && cajas.size() > ser.tope(); i--) if (!cajas.get(i).fijo && (pasada == 1 || cajas.get(i).detalle)) cajas.remove(i);
        while (cajas.size() > ser.tope()) cajas.remove(cajas.size() - 1);
        sobraron = todas - cajas.size();
        gastar(v, semilla, gasto, remiendo, cajas);
        cubos = cajas.size();
        cajas.sort(Comparator.comparingInt(c -> c.movil));
        float[] f = new float[cajas.size() * 6 * CARA]; int[] t = new int[cajas.size() * 6]; byte[] s = new byte[t.length]; int n = 0, k = 0;
        for (int m = 0; m < mov.size(); m++) { mov.get(m).desde = n; for (; k < cajas.size() && cajas.get(k).movil == m; k++) n = caras(cajas, cajas.get(k), mov.get(m), f, t, s, n, semilla); mov.get(m).hasta = n; }
        mov.removeIf(m -> m.desde == m.hasta);
        moviles = mov.toArray(new Movil[0]); caras = Arrays.copyOf(f, n * CARA); tinte = Arrays.copyOf(t, n); marca = Arrays.copyOf(s, n);
    }

    /** La parte del otro lado: la que se llama igual con «left» en vez de «right». */
    private int enfrente(int parte) {
        String r = ser.partes().get(parte).ruta(), o = r.contains("right") ? r.replace("right", "left") : r.replace("left", "right");
        for (int i = 0; i < ser.partes().size(); i++) if (ser.partes().get(i).ruta().equals(o)) return i;
        return parte;
    }

    private void coser(Vestuario v, Puesta p, int edad, List<Movil> mov, List<Caja> cajas) {
        Vestuario.Pieza z = v.piezas.get(p.pieza()); if (z == null) return;
        boolean igual = p.medida() == 0 && p.ladeo() == 0;
        Map<String, Integer> derecho = new HashMap<>(), otro = new HashMap<>();
        for (Vestuario.Cubo c : z.cubos()) {
            if (c.edad() > edad) continue;
            for (int lado = 0; lado < (c.espejo() ? 2 : 1); lado++) {
                boolean dado = p.espejo() ^ lado == 1; Vestuario.Grupo g = null;
                for (Vestuario.Grupo q : z.grupos()) if (q.nombre().equals(c.donde())) g = q;
                Caja q = new Caja(); int parte = ser.parte(g == null ? c.donde().charAt(0) : g.parte()); if (parte < 0) continue; if (dado) parte = enfrente(parte);
                q.parte = q.movil = parte; float[] medio = igual ? null : apoyo(parte, p);
                if (g != null) {
                    Map<String, Integer> ya = dado ? otro : derecho; Integer i = ya.get(g.nombre());
                    if (i == null) { Movil m = new Movil(); m.parte = parte; m.corrida = lado; m.lado = dado ? -1 : 1; Vestuario.Parte a = ser.partes().get(parte); float[] e = {dado ? -g.x() : g.x(), g.y(), g.z()}; encaja(medio, e); m.x = e[0] - a.x(); m.y = e[1] - a.y(); m.z = e[2] - a.z(); m.mueve = g.mueve().toArray(new Vestuario.Termino[0]); m.solo = g.solo(); i = mov.size(); mov.add(m); ya.put(g.nombre(), i); }
                    q.movil = i;
                }
                float x = dado ? -(c.x() + c.w()) : c.x(), s = dado ? -1 : 1, r = (float) (Math.PI / 180);
                q.indice = cajas.size(); q.x0 = x; q.y0 = c.y(); q.z0 = c.z(); q.x1 = x + c.w(); q.y1 = c.y() + c.h(); q.z1 = c.z() + c.d(); q.gx = c.gx() * r; q.gy = c.gy() * r * s; q.gz = c.gz() * r * s;
                q.tono = c.tono(); q.luz = c.luz(); q.detalle = c.detalle(); q.fijo = c.fijo(); q.pieza = medio; q.suelo = c.color().equals("SUELO");
                q.m = v.materiales.get(q.suelo ? "suelo" : c.color().equals("A") ? p.a() : c.color().equals("B") ? p.b() : c.color()); if (q.m == null) continue;
                cajas.add(q);
            }
        }
    }
    /** De dónde crece y se ladea: de lo alto de la parte que la lleva. Así nada queda en el aire. */
    private float[] apoyo(int parte, Puesta p) {
        float x = 0, y = ser.partes().get(parte).y(), z = 0; boolean hay = false;
        for (Vestuario.Caja c : ser.cajas()) if (ser.parte(c.parte()) == parte && (!hay || c.y() + c.h() > y)) { hay = true; x = c.x() + c.w() / 2; y = c.y() + c.h(); z = c.z() + c.d() / 2; }
        return new float[] {x, y, z, 1 + .08F * p.medida(), (float) Math.toRadians(3 * p.ladeo())};
    }
    private static void encaja(float[] medio, float[] e) {
        if (medio == null) return; float x = (e[0] - medio[0]) * medio[3], y = (e[1] - medio[1]) * medio[3], z = (e[2] - medio[2]) * medio[3], c = (float) Math.cos(medio[4]), s = (float) Math.sin(medio[4]);
        e[0] = medio[0] + x * c - y * s; e[1] = medio[1] + x * s + y * c; e[2] = medio[2] + z;
    }

    static int revuelve(long a, int b) { long h = (a ^ b * 0x9E3779B97F4A7C15L) * 0xBF58476D1CE4E5B9L; h ^= h >>> 29; h *= 0x94D049BB133111EBL; return (int) (h >>> 33); }

    /** Lo que se gastó se oscurece, se suelta o se pierde. Lo reparado vuelve con otro material: se nota. */
    private void gastar(Vestuario v, long semilla, byte[] gasto, byte[] remiendo, List<Caja> cajas) {
        for (int parte = 0; parte < ser.partes().size(); parte++) {
            int g = gasto == null || parte >= gasto.length ? 0 : gasto[parte], r = remiendo == null || parte >= remiendo.length ? 0 : remiendo[parte];
            if (g > 0) for (Iterator<Caja> it = cajas.iterator(); it.hasNext(); ) { Caja c = it.next(); if (c.parte != parte) continue; int h = revuelve(semilla, c.indice), q = h % 3;
                if (q == 2 && !c.fijo && (g >= 3 || g == 2 && (h & 16) == 0)) { it.remove(); continue; } if (q != 0) c.tono *= 1 - .12F * g; if (q == 1) { c.gz += (h & 8) == 0 ? .07F * g : -.07F * g; c.gx += .04F * g; } }
            Vestuario.Material m = r == 0 ? null : v.materiales.get("remiendo" + r); if (m == null) continue;
            Caja mayor = null; float mas = 0;
            for (Caja c : cajas) if (c.parte == parte && !c.luz && !c.suelo) { float a = Math.min(c.x1 - c.x0, 8) * Math.min(c.y1 - c.y0, 8) + Math.min(c.z1 - c.z0, 8) * 4 - (c.fijo ? 30 : 0); if (mayor == null || a > mas) { mayor = c; mas = a; } }
            if (mayor != null) { mayor.m = m; mayor.tono = 1.06F; continue; }
            for (Vestuario.Caja b : ser.cajas()) if (ser.parte(b.parte()) == parte && cajas.size() < ser.tope()) { // no lleva nada ahí: una placa sobre el cuerpo
                Caja c = new Caja(); c.parte = c.movil = parte; c.indice = 900 + parte; float a = Math.min(4, b.w() * .7F), x = b.x() + (b.w() - a) / 2 + .4F, y = b.y() + b.h() * .55F; c.x0 = x; c.x1 = x + a; c.y0 = y; c.y1 = y + 5; c.z0 = b.z() - .6F; c.z1 = b.z() + .4F; c.gz = .12F; c.tono = 1; c.m = m; cajas.add(c); break; }
        }
    }

    private int caras(List<Caja> todas, Caja c, Movil m, float[] f, int[] t, byte[] s, int n, long semilla) {
        Vestuario.Parte a = ser.partes().get(c.parte); float x = .012F + .011F * (c.indice % 12); // cada cubo un pelo distinto: dos caras juntas no titilan
        float cx = (c.x0 + c.x1) / 2, cy = (c.y0 + c.y1) / 2, cz = (c.z0 + c.z1) / 2, hx = (c.x1 - c.x0) / 2 + x, hy = (c.y1 - c.y0) / 2 + x, hz = (c.z1 - c.z0) / 2 + x; boolean recto = c.gx == 0 && c.gy == 0 && c.gz == 0 && c.pieza == null;
        float[][] p = new float[8][];
        for (int i = 0; i < 8; i++) { float[] e = giro(c, (i & 4) != 0 ? hx : -hx, (i & 2) != 0 ? hy : -hy, (i & 1) != 0 ? hz : -hz); e[0] += cx; e[1] += cy; e[2] += cz; encaja(c.pieza, e); p[i] = e; }
        // cuadro del material y desde dónde se recorta: distinto en cada cubo
        int h = revuelve(semilla, c.indice * 31 + 7), tono = Math.max(0, Math.min(255, Math.round(c.tono * (244 + h % 12)))), color = 0xff000000 | tono << 16 | tono << 8 | tono;
        for (int k = 0; k < 6; k++) {
            if (recto && c.movil < ser.partes().size() && tapada(todas, c, p, k)) continue;

            float w = k < 2 ? c.z1 - c.z0 : c.x1 - c.x0, alto = k == 2 || k == 3 ? c.z1 - c.z0 : c.y1 - c.y0; w = Math.max(.5F, Math.min(32, w)); alto = Math.max(.5F, Math.min(32, alto));
            int q = revuelve(semilla, c.indice * 8 + k), u0 = q % (33 - (int) Math.ceil(w)), v0 = (q >>> 8) % (33 - (int) Math.ceil(alto)); float u = c.m.lugar() % 16 * 32 + u0, w0 = c.m.lugar() / 16 * 32 + v0; int o = n * CARA;
            for (int i = 0; i < 4; i++) { float[] e = p[ESQ[k][i]]; f[o + i * 3] = e[0] - a.x(); f[o + i * 3 + 1] = e[1] - a.y(); f[o + i * 3 + 2] = e[2] - a.z(); f[o + UV + i * 2] = (u + (i == 1 || i == 0 ? .03F : w - .03F)) / Vestuario.HOJA; f[o + UV + i * 2 + 1] = (w0 + (i == 0 || i == 3 ? .03F : alto - .03F)) / Vestuario.HOJA; }
            float[] e = giro(c, HACIA[k][0], HACIA[k][1], HACIA[k][2]); if (c.pieza != null) { float co = (float) Math.cos(c.pieza[4]), se = (float) Math.sin(c.pieza[4]), ex = e[0] * co - e[1] * se; e[1] = e[0] * se + e[1] * co; e[0] = ex; }
            f[o + NOR] = e[0]; f[o + NOR + 1] = e[1]; f[o + NOR + 2] = e[2]; t[n] = color; s[n] = (byte) ((c.luz ? 1 : 0) | (c.detalle ? 2 : 0) | (c.suelo ? 4 : 0)); n++;
        }
        return n;
    }
    private static float[] giro(Caja c, float x, float y, float z) {
        if (c.gx != 0) { float co = (float) Math.cos(c.gx), se = (float) Math.sin(c.gx), q = y * co - z * se; z = y * se + z * co; y = q; }
        if (c.gy != 0) { float co = (float) Math.cos(c.gy), se = (float) Math.sin(c.gy), q = x * co + z * se; z = -x * se + z * co; x = q; }
        if (c.gz != 0) { float co = (float) Math.cos(c.gz), se = (float) Math.sin(c.gz), q = x * co - y * se; y = x * se + y * co; x = q; }
        return new float[] {x, y, z};
    }
    /** Si la cara entera queda dentro del cuerpo o de otro cubo quieto. */
    private boolean tapada(List<Caja> todas, Caja c, float[][] p, int k) {
        for (Vestuario.Caja b : ser.cajas()) if (ser.parte(b.parte()) == c.parte && dentro(p, k, b.x(), b.y(), b.z(), b.x() + b.w(), b.y() + b.h(), b.z() + b.d())) return true;
        for (Caja b : todas) if (b != c && b.movil == c.movil && b.gx == 0 && b.gy == 0 && b.gz == 0 && b.pieza == null && dentro(p, k, b.x0, b.y0, b.z0, b.x1, b.y1, b.z1)) return true;
        return false;
    }
    private static boolean dentro(float[][] p, int k, float x0, float y0, float z0, float x1, float y1, float z1) { for (int i : ESQ[k]) { float[] e = p[i]; if (e[0] < x0 || e[0] > x1 || e[1] < y0 || e[1] > y1 || e[2] < z0 || e[2] > z1) return false; } return true; }

    // ---- dibujo ----
    private final float[] g = new float[12];

    /**
     * Dibuja. {@code partes}: por cada parte, tres filas de cuatro que llevan de píxeles (Y arriba) a donde mira la cámara;
     * nulo si esa parte no se ve. {@code mira}: hacia dónde se mira si no hay perspectiva; nulo si la cámara está en el origen.
     */
    public void pinta(float[][] partes, Senales s, boolean lejos, float[] mira, int suelo, Salida salida) {
        int hechas = 0; float[] c = caras;
        for (Movil m : moviles) {
            float[] a = partes[m.parte]; if (a == null) continue; if (m.solo != null && suma(m.solo, s, m.corrida) < .02F) continue;
            float[] b = a; if (m.mueve.length > 0) { if (!mueve(m, s, a)) continue; b = g; }
            float largo = 1 / (float) Math.sqrt(b[0] * b[0] + b[4] * b[4] + b[8] * b[8] + 1e-12F);
            for (int i = m.desde; i < m.hasta; i++) {
                int q = marca[i]; if (lejos && (q & 2) != 0) continue; int o = i * CARA;
                float x = c[o + NOR], y = c[o + NOR + 1], z = c[o + NOR + 2], nx = (b[0] * x + b[1] * y + b[2] * z) * largo, ny = (b[4] * x + b[5] * y + b[6] * z) * largo, nz = (b[8] * x + b[9] * y + b[10] * z) * largo;
                x = c[o]; y = c[o + 1]; z = c[o + 2]; float vx = b[0] * x + b[1] * y + b[2] * z + b[3], vy = b[4] * x + b[5] * y + b[6] * z + b[7], vz = b[8] * x + b[9] * y + b[10] * z + b[11];
                if ((mira == null ? vx * nx + vy * ny + vz * nz : mira[0] * nx + mira[1] * ny + mira[2] * nz) >= 0) continue; // mira hacia el otro lado
                int color = (q & 4) != 0 ? suelo : tinte[i]; boolean propia = (q & 1) != 0; hechas++;
                salida.v(vx, vy, vz, color, c[o + UV], c[o + UV + 1], propia, nx, ny, nz);
                for (int k = 1; k < 4; k++) { x = c[o + k * 3]; y = c[o + k * 3 + 1]; z = c[o + k * 3 + 2]; salida.v(b[0] * x + b[1] * y + b[2] * z + b[3], b[4] * x + b[5] * y + b[6] * z + b[7], b[8] * x + b[9] * y + b[10] * z + b[11], color, c[o + UV + k * 2], c[o + UV + k * 2 + 1], propia, nx, ny, nz); }
            }
        }
        dibujadas = hechas;
    }

    private static float suma(Vestuario.Termino t, Senales s, int corrida) {
        float v = t.cuanto(); int[] q = t.senal();
        for (int i = 0; i < q.length && v != 0; i++) { float x = s.vale(q[i], t.n()[i], t.d()[i], t.desde()[i], corrida); v *= t.alReves()[i] ? 1 - x : x; }
        return v;
    }

    /** Deja en «g» la parte con el movimiento de este grupo. Falso: quedó tan chico que no se ve. */
    private boolean mueve(Movil m, Senales s, float[] a) {
        float rx = 0, ry = 0, rz = 0, tx = 0, ty = 0, tz = 0, k = 1;
        for (Vestuario.Termino t : m.mueve) { float v = suma(t, s, m.corrida); switch (t.que()) { case 0: rx += v; break; case 1: ry += v; break; case 2: rz += v; break; case 3: tx += v; break; case 4: ty += v; break; case 5: tz += v; break; default: k += v; } }
        if (k < .03F) return false; float r = (float) (Math.PI / 180); rx *= r; ry *= r * m.lado; rz *= r * m.lado; tx *= m.lado;
        float cx = (float) Math.cos(rx), sx = (float) Math.sin(rx), cy = (float) Math.cos(ry), sy = (float) Math.sin(ry), cz = (float) Math.cos(rz), sz = (float) Math.sin(rz);
        float r0 = cz * cy * k, r1 = (cz * sy * sx - sz * cx) * k, r2 = (cz * sy * cx + sz * sx) * k, r4 = sz * cy * k, r5 = (sz * sy * sx + cz * cx) * k, r6 = (sz * sy * cx - cz * sx) * k, r8 = -sy * k, r9 = cy * sx * k, r10 = cy * cx * k;
        float px = m.x + tx - (r0 * m.x + r1 * m.y + r2 * m.z), py = m.y + ty - (r4 * m.x + r5 * m.y + r6 * m.z), pz = m.z + tz - (r8 * m.x + r9 * m.y + r10 * m.z);
        for (int i = 0; i < 12; i += 4) { float u = a[i], v = a[i + 1], w = a[i + 2]; g[i] = u * r0 + v * r4 + w * r8; g[i + 1] = u * r1 + v * r5 + w * r9; g[i + 2] = u * r2 + v * r6 + w * r10; g[i + 3] = u * px + v * py + w * pz + a[i + 3]; }
        return true;
    }
}
