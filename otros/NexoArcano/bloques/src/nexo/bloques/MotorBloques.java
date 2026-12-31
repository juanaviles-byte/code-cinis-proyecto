package nexo.bloques;

import java.io.IOException;
import java.nio.*;
import java.util.*;
import nexo.motor.*;

/** Dibuja como el juego: bloques con luz horneada, objetos sueltos, la mano y, encima, la interfaz en su cuadrícula. Habla con la gráfica solo por «Gl», igual que el motor del libro. */
public final class MotorBloques {
    private final Gl gl; private final Recursos rec; private final String cabeza; private int pMundo, pObjeto, pLienzo, pCielo, pCopia, telas, tela2; private Pintor pintor; private final Map<String, Integer> lugares = new HashMap<>(); private final Map<Forma, int[]> mallas = new IdentityHashMap<>(); private final Map<Forma, Integer> versiones = new IdentityHashMap<>(); private ByteBuffer puntos = nuevo(1 << 18), indices = nuevo(1 << 16);
    /** Lienzos planos: {textura, ancho, alto, versión}. */ private final int[][] planos = {new int[4], new int[4]};
    /** Cuentas del último cuadro, para la ficha de cada artefacto. */ public int dibujos, triangulos, triangulosPieza, subidos; /** Cuántas veces hubo que dibujar el lugar de atrás. */ public int lugaresDibujados; /** Guarda el lugar quieto como una foto detrás de las ventanas. */ public boolean ahorra = true; private int foto, marco, fotoAn, fotoAl, fotoLienzo; private long fotoLugar;
    public MotorBloques(Gl gl, Recursos rec, String cabeza) { this.gl = gl; this.rec = rec; this.cabeza = cabeza; }
    private static ByteBuffer nuevo(int n) { return ByteBuffer.allocateDirect(n).order(ByteOrder.nativeOrder()); }
    public void crear() throws IOException { lugares.clear(); usada.clear(); mallas.clear(); versiones.clear(); pintor = luego = null; for (int[] p : planos) p[0] = 0; foto = marco = 0; String v = rec.texto("sombreadores/bloque.vert"), f = rec.texto("sombreadores/bloque.frag"); pMundo = gl.programa(cabeza + v, cabeza + f); pObjeto = gl.programa(cabeza + "#define OBJETO\n" + v, cabeza + "#define OBJETO\n" + f); pCielo = gl.programa(cabeza + v, cabeza + rec.texto("sombreadores/cielo.frag")); pCopia = gl.programa(cabeza + rec.texto("sombreadores/lienzo.vert"), cabeza + rec.texto("sombreadores/copia.frag")); pLienzo = gl.programa(cabeza + rec.texto("sombreadores/lienzo.vert"), cabeza + rec.texto("sombreadores/lienzo.frag")); }
    private int l(int p, String n) { String k = p + n; Integer i = lugares.get(k); if (i == null) lugares.put(k, i = gl.lugar(p, n)); return i; }

    /** Las telas de la clase que viene, ya subidas mientras los granos tapan la pantalla. */ private Pintor luego; private int telasLuego, tanda;
    private int sube(Pintor p) { int n = p.capas.size(), t = gl.arreglo(16, n, false); gl.capas(t, n, 16, p.tira()); p.soltar(); gl.reducir(t); return t; }
    private void telas(Pintor p) { if (p == pintor) return; if (pintor != null) gl.borrarTextura(telas); pintor = p; if (luego == p) telas = telasLuego; else { if (luego != null) gl.borrarTextura(telasLuego); telas = sube(p); } luego = null; }
    /** Un poco por cuadro: primero las telas y después cada parte del lugar. Así el cuadro que cambia de clase no carga con todo. */
    private void adelanta(Clase c) {
        if (c == null || c.pintor == pintor) return; if (luego != c.pintor) { if (luego != null) gl.borrarTextura(telasLuego); telasLuego = sube(c.pintor); luego = c.pintor; tanda = 0; return; }
        if (c.rincon == null || tanda > 2) return; Forma f = tanda == 0 ? c.rincon.solida : tanda == 1 ? c.rincon.clara : c.rincon.fuera; tanda++; if (f != null && f.nt > 0) malla(f);
    }
    /** Cuándo se dibujó cada malla por última vez. Lo de una clase anterior o de una ventana cerrada se suelta; mientras hay una ventana abierta no se cuenta, para no soltar el lugar que espera detrás. */
    private final Map<Forma, Integer> usada = new IdentityHashMap<>(); private int van, fotoUsada; private static final int OLVIDA = 240;
    private void barrer() { if (++van % OLVIDA != 0) return; if (foto != 0 && van - fotoUsada >= OLVIDA) { gl.borrarLienzo(marco); gl.borrarTextura(foto); foto = 0; } for (Iterator<Map.Entry<Forma, int[]>> i = mallas.entrySet().iterator(); i.hasNext(); ) { Map.Entry<Forma, int[]> k = i.next(); Forma f = k.getKey(); if (van - usada.getOrDefault(f, 0) < OLVIDA) continue; int[] g = k.getValue(); i.remove(); gl.borrarMalla(g); versiones.remove(f); usada.remove(f); } }
    private int[] malla(Forma m) {
        usada.put(m, van); int[] g = mallas.get(m); Integer ve = versiones.get(m); if (g != null && ve == m.version) return g; if (g == null) mallas.put(m, g = gl.malla()); int bp = m.nv * 40, bi = m.nt * 12; if (puntos.capacity() < bp) puntos = nuevo(bp * 3 / 2); if (indices.capacity() < bi) indices = nuevo(bi * 3 / 2);
        puntos.clear(); puntos.asFloatBuffer().put(m.v, 0, m.nv * 9); puntos.position(m.nv * 36); puntos.asIntBuffer().put(m.color, 0, m.nv); puntos.position(0).limit(bp); indices.clear(); indices.asIntBuffer().put(m.tri, 0, m.nt * 3); indices.limit(bi); gl.datos(g, puntos, m.nv, indices, bi, m.viva); versiones.put(m, m.version); subidos += bp + bi; return g;
    }
    private void plano(int cual, int[] px, int an, int al, int version) { int[] p = planos[cual]; if (p[0] == 0 || p[1] != an || p[2] != al) { if (p[0] != 0) gl.borrarTextura(p[0]); p[0] = gl.textura(an, al, Gl.RGBA); p[1] = an; p[2] = al; p[3] = version - 1; } if (p[3] == version) return; p[3] = version; int n = an * al * 4; if (puntos.capacity() < n) puntos = nuevo(n); puntos.clear(); IntBuffer q = puntos.asIntBuffer(); for (int i = 0; i < an * al; i++) q.put(Forma.rgba(px[i])); puntos.position(0).limit(n); gl.subir(p[0], an, al, puntos); subidos += n; }

    private final float[] cuatro = new float[4], tres = new float[3], dos = new float[2];
    private void v4(int l, float a, float b, float c, float d) { cuatro[0] = a; cuatro[1] = b; cuatro[2] = c; cuatro[3] = d; gl.vec(l, 4, 1, cuatro); }
    private void usar(int g, Interfaz u, float[] vp, boolean niebla, boolean pleno) {
        gl.usar(g); gl.entero(l(g, "uTelas"), 0); gl.mat(l(g, "uVP"), vp); gl.num(l(g, "uPaso"), niebla ? u.pasosLugar() : u.pasos()); gl.vec(l(g, "uCielo"), 3, 1, mezcla(u.clase.cielo, u, 1, true)); gl.vec(l(g, "uOjo"), 3, 1, u.ojo); gl.vec(l(g, "uNieblaColor"), 3, 1, mezcla(u.clase.niebla, u, .85f, false)); dos[0] = niebla ? u.clase.cerca : 1e6f; dos[1] = niebla ? u.clase.lejos : 2e6f; gl.vec(l(g, "uNiebla"), 2, 1, dos); v4(l(g, "uLuz"), pleno ? 16 : 0, 0, u.sala, u.clase.brillo); v4(l(g, "uTinte"), 0, 0, 0, 0); gl.num(l(g, "uEncanto"), 0); cortar(g); gl.mat(l(g, "uModelo"), uno);
    }
    private final float[] mezcla = new float[3];
    /** La luz y la bruma de un lugar siguen a la hora según lo abierto que sea. La luz nunca baja tanto que no se vea nada. */
    private float[] mezcla(float[] c, Interfaz u, float parte, boolean luz) { float a = u.clase.abierto * parte; for (int k = 0; k < 3; k++) mezcla[k] = c[k] * (1 - a) + a * (luz ? c[k] * Math.max(.2f, u.afuera().luz[k]) + u.afuera().rayo * .25f : u.afuera().bajo[k] * .55f + c[k] * u.afuera().luz[k] * .3f); return mezcla; }
    private void cielo(Interfaz u) {
        Forma f = u.clase.rincon.fuera; if (f.nt == 0) return; Cielo c = u.afuera(); int g = pCielo; usar(g, u, u.vp, true, false); gl.vec(l(g, "uAlto"), 3, 1, c.alto); gl.vec(l(g, "uBajo"), 3, 1, c.bajo); gl.vec(l(g, "uAfuera"), 3, 1, c.luz); gl.vec(l(g, "uAstros"), 4, 1, c.astros); v4(l(g, "uClima"), c.estrellas, c.nublado, c.rayo, c.donde); gl.vec(l(g, "uOtro"), 2, 1, c.otro); dibuja(f);
    }
    private final float[] uno = Mate.identidad();
    private void dibuja(Forma f) { if (f.nt == 0) return; gl.dibujar(malla(f), f.nt * 3); dibujos++; triangulos += f.nt; }
    private void cosas(Interfaz u, int lugar, float[] vp, boolean clara) {
        boolean alguna = false; for (Cosa c : u.cosas) if (c.visible && c.lugar == lugar && c.clara == clara && c.forma.nt > 0) { if (!alguna) { alguna = true; usar(pObjeto, u, vp, false, false); if (lugar != Cosa.INTERFAZ) gl.num(l(pObjeto, "uPaso"), u.pasosLugar()); } gl.mat(l(pObjeto, "uModelo"), c.matriz); v4(l(pObjeto, "uLuz"), c.luz, lugar == Cosa.INTERFAZ ? 0 : 3, lugar == Cosa.INTERFAZ ? u.parpadeo : u.sala, u.clase.brillo); int t = c.tinte; v4(l(pObjeto, "uTinte"), (t >> 16 & 255) / 255f, (t >> 8 & 255) / 255f, (t & 255) / 255f, (t >>> 24) / 255f); gl.num(l(pObjeto, "uEncanto"), c.encanto); int a = triangulos; dibuja(c.forma); if (lugar == Cosa.INTERFAZ) triangulosPieza += triangulos - a; }
    }

    public void dibujar(Interfaz u, int lienzo, int w, int h) {
        vista = u; altoPantalla = h; lado = 0; dibujos = triangulos = triangulosPieza = subidos = 0; telas(u.clase.pintor); adelanta(u.siguiente()); Lienzo z = u.lienzo; plano(0, u.imagen(), z.ancho, z.alto, u.version()); Gesto g = u.enVista(); if (g != null && g.materia != null) plano(1, g.px, g.materia.ancho, g.materia.alto, g.version);
        boolean guarda = ahorra && u.fondoQuieto(); if (!guarda) { lugar(u, lienzo, w, h); barrer(); }
        else {
            fotoUsada = van; if (foto == 0 || fotoAn != w || fotoAl != h) { if (foto != 0) { gl.borrarLienzo(marco); gl.borrarTextura(foto); } foto = gl.textura(w, h, Gl.RGBA); marco = gl.lienzo(foto, -1, w, h); fotoAn = w; fotoAl = h; fotoLugar = 0; }
            if (fotoLugar != u.huellaLugar() || fotoLienzo != u.version()) { fotoLugar = u.huellaLugar(); fotoLienzo = u.version(); lugar(u, marco, w, h); }
            gl.enLienzo(lienzo, w, h, false, true, 0, 0, 0); gl.modo(Gl.PLANO); gl.unir(1, false, foto); gl.usar(pCopia); gl.entero(l(pCopia, "uLienzo"), 1); v4(l(pCopia, "uCaja"), -1, -1, 1, 1); gl.num(l(pCopia, "uFondo"), 0); gl.pantalla(); dibujos++; triangulos++; gl.unir(0, true, telas); gl.modo(Gl.VIDRIO);
        }
        lado = u.ladoCorte(); if (g != null) { gl.unir(0, true, telas); gl.modo(Gl.NORMAL); cosas(u, Cosa.INTERFAZ, u.vpPlano, false); gl.modo(Gl.VIDRIO); int s = u.escala; if (g.materia != null) lienzo(1, u.origenX + g.x * s, u.origenY + g.y * s, s, h, u.fondoPlano(), g, w); gl.unir(0, true, telas); cosas(u, Cosa.INTERFAZ, u.vpPlano, true); } else if (u.conCuerpo()) { gl.unir(0, true, telas); gl.modo(Gl.NORMAL); cosas(u, Cosa.INTERFAZ, u.vpPlano, false); gl.modo(Gl.VIDRIO); u.medido(); } lado = 0; u.dibujada();
    }
    /** El lugar de atrás con la mano y, encima, los botones y textos. */
    private void lugar(Interfaz u, int lienzo, int w, int h) {
        lugaresDibujados++; float[] n = mezcla(u.clase.niebla, u, .85f, false); gl.enLienzo(lienzo, w, h, true, true, n[0], n[1], n[2]); gl.unir(0, true, telas);
        gl.modo(Gl.NORMAL); usar(pMundo, u, u.vp, true, false); dibuja(u.clase.rincon.solida); dibuja(u.ambiente.forma); cielo(u); cosas(u, Cosa.MUNDO, u.vp, false);
        gl.modo(Gl.VIDRIO); usar(pMundo, u, u.vp, true, false); dibuja(u.clase.rincon.clara); cosas(u, Cosa.MUNDO, u.vp, true); gl.modo(Gl.NORMAL); lado = -u.ladoCorte(); cosas(u, Cosa.MANO, u.vpMano, false); lado = 0;
        gl.modo(Gl.VIDRIO); lienzo(0, u.origenX, u.origenY, u.escala, h, -1, null, w);
    }
    /** De qué lado del barrido se dibuja; 0 es entero. */ private int lado; private Interfaz vista;
    private void cortar(int g) { gl.num(l(g, "uCorte"), vista.corte()); gl.num(l(g, "uCorteLado"), lado); v4(l(g, "uPantalla"), vista.origenX, vista.origenY, vista.escala, altoPantalla); } private int altoPantalla;
    private void lienzo(int cual, int x, int y, int s, int h, float fondo, Gesto g, int w) { int[] p = planos[cual]; gl.unir(1, false, p[0]); gl.usar(pLienzo); gl.entero(l(pLienzo, "uLienzo"), 1); v4(l(pLienzo, "uDonde"), x, y, s, h); dos[0] = p[1]; dos[1] = p[2]; gl.vec(l(pLienzo, "uMedida"), 2, 1, dos); gl.num(l(pLienzo, "uFondo"), fondo); cortar(pLienzo); v4(l(pLienzo, "uCaja"), x * 2f / w - 1, 1 - (y + p[2] * s) * 2f / h, (x + p[1] * s) * 2f / w - 1, 1 - y * 2f / h); gl.pantalla(); dibujos++; triangulos++; }
}
