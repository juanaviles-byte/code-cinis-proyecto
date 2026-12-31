package nexo.motor;

import java.io.IOException;
import java.nio.*;
import java.util.*;

/** Motor a medida: sombras, luces cercanas, resplandor y un solo paso grande por cuadro. */
public final class MotorPropio {
    private final Gl gl; private final Recursos rec; private final String cabeza;
    private final Map<String, Integer> lugares = new HashMap<>();
    private final Map<Malla, int[]> mallas = new IdentityHashMap<>(); private final Map<Malla, Integer> versiones = new IdentityHashMap<>();
    private final Map<Pagina, int[]> tintas = new IdentityHashMap<>();
    private int pOpaco, pPagina, pOpaco4, pPagina4, pVidrio, pLuz, pLuzPagina, pSombra, pDifuso, pResplandor, colores, relieves, tSombra, fSombra, ladoSombra;
    private int[] tB = new int[5], fB = new int[5]; private int ancho, alto, an4, al4;
    private ByteBuffer puntos = nuevo(1 << 16), indices = nuevo(1 << 16);
    private final float[] apoyos = new float[24], posLuz = new float[20], colLuz = new float[15], amb = new float[3], ambAbajo = new float[3];
    /** 1 ligero, 2 medio, 3 completo. */
    public int nivel = 2;
    /** Modo simple, para una gráfica que no soporta el dibujo completo: sin materiales por capas, sin sombras y sin resplandor. Se elige antes de crear. */ public boolean llano; private float[][] medios;
    private static float[] medio(byte[] c) { double[] s = new double[4]; for (int i = 0; i < c.length; i++) { double v = (c[i] & 255) / 255.0; s[i & 3] += (i & 3) == 3 ? v : Math.pow(v, 2.2); } float[] r = new float[4]; for (int i = 0; i < 4; i++) r[i] = (float) (s[i] * 4 / c.length); return r; }
    /** Mientras el libro se abre, cuenta por qué paso va: si la gráfica se cae, se sabe dónde. */ public java.util.function.Consumer<String> paso; public void anota(String p) { if (paso != null) paso.accept(p); }
    /** Solo para medir: apaga partes del dibujo y así se sabe cuánto cuesta cada una. */
    public static int quita;
    private final Map<Malla, float[]> bultos = new IdentityHashMap<>(); private final float[] planos = new float[24];
    /** Centro, radio y si algo brilla. Lo que cambia en cada cuadro no se mide: siempre se dibuja. */
    private static float[] bulto(Malla m, boolean viva) {
        if (viva) return new float[] {0, 0, 0, 1e9f, 1}; float[] a = {1e9f, 1e9f, 1e9f}, b = {-1e9f, -1e9f, -1e9f}; float luz = 0;
        for (int i = 0, k = 0; i < m.nv; i++, k += Malla.NUMEROS) { for (int j = 0; j < 3; j++) { a[j] = Math.min(a[j], m.v[k + j]); b[j] = Math.max(b[j], m.v[k + j]); } if ((m.color[i] >>> 24) != 0) luz = 1; }
        float x = b[0] - a[0], y = b[1] - a[1], z = b[2] - a[2]; return new float[] {(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2, (float) Math.sqrt(x * x + y * y + z * z) / 2, luz};
    }
    private void planos(float[] m) { for (int i = 0; i < 6; i++) { int e = i / 2; float s = i % 2 == 0 ? 1 : -1, l = 0; for (int k = 0; k < 4; k++) { planos[i * 4 + k] = m[k * 4 + 3] + s * m[k * 4 + e]; if (k < 3) l += planos[i * 4 + k] * planos[i * 4 + k]; } l = (float) Math.sqrt(l); for (int k = 0; k < 4; k++) planos[i * 4 + k] /= l; } }
    /** Falso si la pieza queda entera fuera de lo que se mira. */
    private boolean cabe(Escena.Pieza p) {
        float[] c = bultos.get(p.malla), m = p.matriz; if (c == null || c[3] > 1e8f) return true; float x = m[0] * c[0] + m[4] * c[1] + m[8] * c[2] + m[12], y = m[1] * c[0] + m[5] * c[1] + m[9] * c[2] + m[13], z = m[2] * c[0] + m[6] * c[1] + m[10] * c[2] + m[14];
        float g = Math.max(m[0] * m[0] + m[1] * m[1] + m[2] * m[2], Math.max(m[4] * m[4] + m[5] * m[5] + m[6] * m[6], m[8] * m[8] + m[9] * m[9] + m[10] * m[10])), r = c[3] * (float) Math.sqrt(g);
        for (int i = 0; i < 24; i += 4) if (planos[i] * x + planos[i + 1] * y + planos[i + 2] * z + planos[i + 3] < -r) return false; return true;
    }
    private boolean brilla(Escena.Pieza p) { float[] c = bultos.get(p.malla); return p.pagina != null || c == null || c[4] > 0 && p.brillo > 0; }

    public MotorPropio(Gl gl, Recursos rec, String cabeza) { this.gl = gl; this.rec = rec; this.cabeza = cabeza; }
    private static ByteBuffer nuevo(int n) { return ByteBuffer.allocateDirect(n).order(ByteOrder.nativeOrder()); }

    /** Sube los materiales pintados y los suelta: desde ahí viven solo en la gráfica. */ public void crear(Texturas[] tex) throws IOException {
        lugares.clear(); mallas.clear(); bultos.clear(); versiones.clear(); tintas.clear(); ancho = 0; ladoSombra = 0;
        String v = rec.texto("sombreadores/pieza.vert"), f = rec.texto("sombreadores/pieza.frag"), pv = cabeza + rec.texto("sombreadores/pantalla.vert");
        if (llano) { pOpaco = pOpaco4 = pieza(v, f, "LLANO"); pPagina = pPagina4 = pieza(v, f, "LLANO", "PAGINA"); pVidrio = pieza(v, f, "LLANO", "VIDRIO"); medios = new float[tex.length][]; for (int i = 0; i < tex.length; i++) { medios[i] = medio(tex[i].color); tex[i] = null; } return; }
        pOpaco = pieza(v, f, "CON_SOMBRA"); pPagina = pieza(v, f, "CON_SOMBRA", "PAGINA"); pOpaco4 = pieza(v, f, "CON_SOMBRA", "SOMBRA_CUATRO"); pPagina4 = pieza(v, f, "CON_SOMBRA", "SOMBRA_CUATRO", "PAGINA"); pVidrio = pieza(v, f, "VIDRIO"); pLuz = pieza(v, f, "SOLO_LUZ"); pLuzPagina = pieza(v, f, "SOLO_LUZ", "PAGINA");
        anota("programa de sombra"); pSombra = gl.programa(cabeza + rec.texto("sombreadores/sombra.vert"), cabeza + rec.texto("sombreadores/sombra.frag"));
        anota("programas de resplandor"); pDifuso = gl.programa(pv, cabeza + rec.texto("sombreadores/difuso.frag")); pResplandor = gl.programa(pv, cabeza + rec.texto("sombreadores/resplandor.frag"));
        anota("pedir materiales"); colores = gl.arreglo(Texturas.LADO, tex.length, true); relieves = gl.arreglo(Texturas.LADO, tex.length, false);
        ByteBuffer b = nuevo(Texturas.LADO * Texturas.LADO * 4);
        for (int i = 0; i < tex.length; i++) { anota("subir material " + i); b.clear(); b.put(tex[i].color).flip(); gl.capa(colores, i, Texturas.LADO, b); b.clear(); b.put(tex[i].relieve).flip(); gl.capa(relieves, i, Texturas.LADO, b); tex[i] = null; }
        anota("reducir materiales"); gl.reducir(colores); gl.reducir(relieves);
    }

    private int pieza(String v, String f, String... que) { anota("programa " + String.join(" ", que)); StringBuilder b = new StringBuilder(cabeza); for (String q : que) b.append("#define ").append(q).append('\n'); return gl.programa(b + v, b + f); }
    /** De adelante hacia atrás: lo tapado no se calcula. */
    private Escena.Pieza[] orden = {};
    private void ordenar(Escena e) { if (orden.length == e.piezas.size() && orden.length > 0 && orden[orden.length - 1] == ultima && de == e) return; de = e; orden = e.piezas.toArray(new Escena.Pieza[0]); Arrays.sort(orden, (a, b) -> a.turno - b.turno); ultima = orden[orden.length - 1]; }
    private Escena de; private Escena.Pieza ultima;

    private void medidas(int w, int h) {
        int lado = nivel == 3 ? 2048 : 1024;
        if (lado != ladoSombra) { if (ladoSombra != 0) { gl.borrarLienzo(fSombra); gl.borrarTextura(tSombra); } ladoSombra = lado; tSombra = gl.textura(lado, lado, Gl.SOMBRA); fSombra = gl.lienzo(0, tSombra, lado, lado); }
        if (w == ancho && h == alto) return;
        if (ancho != 0) for (int i = 0; i < 5; i++) { gl.borrarLienzo(fB[i]); gl.borrarTextura(tB[i]); }
        ancho = w; alto = h; an4 = Math.max(8, w / 5); al4 = Math.max(8, h / 5);
        for (int i = 0; i < 5; i++) { int d = i == 0 ? 1 : i < 3 ? 2 : 6; tB[i] = gl.textura(an4 / d, al4 / d, Gl.RGBA); fB[i] = gl.lienzo(tB[i], i == 0 ? -1 : 0, an4 / d, al4 / d); }
    }

    private int l(int p, String n) { String k = p + n; Integer i = lugares.get(k); if (i == null) lugares.put(k, i = gl.lugar(p, n)); return i; }

    private int[] malla(Malla m, boolean viva) {
        int[] g = mallas.get(m); Integer ve = versiones.get(m); if (g != null && ve == m.version) return g;
        if (g == null) mallas.put(m, g = gl.malla());
        int bp = m.nv * 40, bi = m.nt * 12;
        if (puntos.capacity() < bp) puntos = nuevo(bp * 3 / 2); if (indices.capacity() < bi) indices = nuevo(bi * 3 / 2);
        puntos.clear(); puntos.asFloatBuffer().put(m.v, 0, m.nv * Malla.NUMEROS); puntos.position(m.nv * 36); puntos.asIntBuffer().put(m.color, 0, m.nv); puntos.position(0).limit(bp);
        indices.clear(); indices.asIntBuffer().put(m.tri, 0, m.nt * 3); indices.limit(bi);
        gl.datos(g, puntos, m.nv, indices, bi, viva); bultos.put(m, bulto(m, viva)); versiones.put(m, m.version); return g;
    }
    private int tinta(Pagina p) {
        int[] t = tintas.get(p); if (t == null) { t = new int[] {gl.textura(Pagina.ANCHO, Pagina.ALTO, Gl.RGBA), 0}; tintas.put(p, t); }
        if (t[1] != p.version) { int n = p.tinta.length; if (puntos.capacity() < n) puntos = nuevo(n); puntos.clear(); puntos.put(p.tinta).flip(); gl.subir(t[0], Pagina.ANCHO, Pagina.ALTO, puntos); t[1] = p.version; }
        return t[0];
    }

    public void dibujar(Escena e, int lienzoFinal, int w, int h) {
        anota("medidas " + w + "x" + h); if (!llano) medidas(w, h); ordenar(e); anota("subir piezas"); float asp = (float) w / h;
        float[] vp = Mate.por(e.proyeccion(asp), e.vista()), ojo = e.ojo();
        float[] d = e.solDir, sol = Mate.por(Mate.caja(-26, 26, -26, 26, 20, 105), Mate.mirar(e.centroX() - d[0] * 65, -d[1] * 65, e.centroZ() - d[2] * 65, e.centroX(), 0, e.centroZ(), 0, 0, -1));
        for (int i = 0; i < 5; i++) { Escena.Luz l = e.luces[i]; posLuz[i * 4] = l.x; posLuz[i * 4 + 1] = l.y; posLuz[i * 4 + 2] = l.z; posLuz[i * 4 + 3] = l.fuerza; colLuz[i * 3] = l.r; colLuz[i * 3 + 1] = l.g; colLuz[i * 3 + 2] = l.b; }
        e.apoyos(apoyos);
        for (Escena.Pieza p : e.piezas) if (p.visible && p.malla.nt > 0) { malla(p.malla, p.viva); if (p.pagina != null) tinta(p.pagina); }

        if (llano) { planos(vp); principal(e, vp, sol, ojo, lienzoFinal, w, h); return; }
        anota("dibujar sombra"); gl.enLienzo(fSombra, ladoSombra, ladoSombra, false, true, 0, 0, 0); gl.modo(Gl.MOLDE); gl.usar(pSombra); gl.mat(l(pSombra, "uVP"), sol); planos(sol);
        for (Escena.Pieza p : e.piezas) if (p.visible && p.sombra && p.malla.nt > 0 && ((quita & 1) != 0 || cabe(p)) && ((quita & 4) == 0 || !p.nombre.startsWith("tapa abierta"))) { gl.mat(l(pSombra, "uModelo"), p.matriz); gl.dibujar(mallas.get(p.malla), p.malla.nt * 3); }

        // resplandor: solo lo que brilla, en chico
        anota("dibujar resplandor"); planos(vp); gl.enLienzo(fB[0], an4, al4, true, true, 0, 0, 0); gl.modo(Gl.NORMAL); if ((quita & 8) == 0) piezas(e, vp, sol, ojo, true, false);
        anota("suavizar resplandor"); gl.modo(Gl.PLANO); gl.usar(pDifuso); gl.entero(l(pDifuso, "uA"), 0);
        difuso(0, 1, 2, true, 1); difuso(1, 2, 2, false, 2); difuso(2, 3, 6, true, 2); difuso(3, 4, 6, false, 6);

        principal(e, vp, sol, ojo, lienzoFinal, w, h);
        anota("sumar resplandor"); gl.modo(Gl.SUMA); gl.usar(pResplandor); gl.unir(0, false, tB[2]); gl.unir(1, false, tB[4]); gl.entero(l(pResplandor, "uA"), 0); gl.entero(l(pResplandor, "uB"), 1); gl.num(l(pResplandor, "uFuerza"), 1.15f); gl.pantalla();
    }
    private void principal(Escena e, float[] vp, float[] sol, float[] ojo, int lienzoFinal, int w, int h) { anota("dibujar el libro"); gl.enLienzo(lienzoFinal, w, h, true, true, .058f, .038f, .028f); gl.modo(Gl.NORMAL); piezas(e, vp, sol, ojo, false, false); anota("dibujar vidrios"); gl.modo(Gl.VIDRIO); piezas(e, vp, sol, ojo, false, true); }
    private void difuso(int de, int a, int d, boolean acostado, int dDe) {
        gl.enLienzo(fB[a], an4 / d, al4 / d, true, false, 0, 0, 0); gl.unir(0, false, tB[de]);
        gl.vec(l(pDifuso, "uPaso"), 2, 1, new float[] {acostado ? 1f / (an4 / d) : 0, acostado ? 0 : 1f / (al4 / d)}); gl.pantalla();
    }

    private final float[] suelto = new float[3];
    private void color(int g, String n, int c) { Aspecto.lineal(c, suelto); gl.vec(l(g, n), 3, 1, suelto); }
    /** Papel y tinta de cada lado; mientras el libro cambia de clase, una onda ardiente separa el papel viejo del nuevo. */
    private void paginas(Escena e, int g, int lado) {
        boolean i = lado < 0; Aspecto va = e.viste, ya = e.vestia; color(g, "uPapel", i ? va.papelI : va.papelD); color(g, "uPapelAntes", i ? ya.papelI : ya.papelD); int t = i ? ya.tintaI : ya.tintaD; color(g, "uTintaColor", t);
        gl.num(l(g, "uTintaLuz"), .3f * suelto[0] + .6f * suelto[1] + .1f * suelto[2] > .3f ? .30f : 0); color(g, "uBrasaA", ya.viva.lava); color(g, "uBrasaB", ya.viva.vivo); gl.num(l(g, "uOnda"), e.onda()); gl.num(l(g, "uLado"), lado);
    }

    private void piezas(Escena e, float[] vp, float[] sol, float[] ojo, boolean soloLuz, boolean vidrio) {
        if (!llano) { gl.unir(0, true, colores); gl.unir(1, true, relieves); gl.unir(2, false, soloLuz ? tintas.values().iterator().next()[0] : tSombra); } int usado = 0;
        for (Escena.Pieza p : orden) {
            if (!p.visible || p.malla.nt == 0 || (p.acabado == Escena.VIDRIO) != vidrio) continue; if ((quita & 1) == 0 && !cabe(p) || (quita & 2) == 0 && soloLuz && !brilla(p) || (quita & 32) != 0 && p.nombre.startsWith("tapa abierta")) continue;
            boolean pag = p.acabado == Escena.PAGINA; int g = vidrio ? pVidrio : soloLuz ? (pag ? pLuzPagina : pLuz) : nivel < 3 && (quita & 64) == 0 ? pag ? pPagina4 : pOpaco4 : pag ? pPagina : pOpaco;
            if (g != usado) {
                usado = g; gl.usar(g); gl.mat(l(g, "uVP"), vp); gl.mat(l(g, "uSombraVP"), sol); gl.entero(l(g, "uColores"), 0); gl.entero(l(g, "uRelieves"), 1); gl.entero(l(g, "uSombra"), 2); gl.entero(l(g, "uTinta"), 3);
                gl.vec(l(g, "uOjo"), 3, 1, ojo); gl.vec(l(g, "uSolDir"), 3, 1, e.solDir); gl.vec(l(g, "uLinea"), 4, 1, e.linea); gl.num(l(g, "uLineaViva"), e.lineaViva); gl.vec(l(g, "uSolColor"), 3, 1, e.solColor); for (int i = 0; i < 3; i++) { amb[i] = e.ambiente[i] * e.claro; ambAbajo[i] = e.ambienteAbajo[i] * e.claro; } gl.vec(l(g, "uAmbiente"), 3, 1, amb); gl.vec(l(g, "uAmbienteAbajo"), 3, 1, ambAbajo);
                gl.num(l(g, "uSol"), e.sol); gl.num(l(g, "uSuave"), (quita & 16) != 0 ? 0 : nivel == 1 ? .8f : (nivel == 2 ? 1.5f : 2.8f) * e.penumbra()); gl.vec(l(g, "uLuzPos"), 4, 5, posLuz); gl.vec(l(g, "uLuzColor"), 3, 5, colLuz); gl.vec(l(g, "uApoyos"), 4, 6, apoyos);
            }
            if (pag) paginas(e, g, p.lado);
            gl.vec(l(g, "uTinte"), 4, 1, p.tinte); gl.vec(l(g, "uGrieta"), 3, 1, e.grieta);
            if (pag) { gl.unir(3, false, tintas.get(p.pagina)[0]); gl.num(l(g, "uUmbral"), p.pagina.umbral()); }
            gl.mat(l(g, "uModelo"), p.matriz); gl.num(l(g, "uCapa"), p.textura); if (llano) gl.vec(l(g, "uBase"), 4, 1, medios[Math.max(0, Math.min(medios.length - 1, Math.round(p.textura)))]); gl.num(l(g, "uMetal"), p.metal); gl.num(l(g, "uAspereza"), p.aspereza); gl.num(l(g, "uRelieve"), p.relieve); gl.num(l(g, "uBrillo"), p.brillo);
            gl.dibujar(mallas.get(p.malla), p.malla.nt * 3);
        }
    }
}
