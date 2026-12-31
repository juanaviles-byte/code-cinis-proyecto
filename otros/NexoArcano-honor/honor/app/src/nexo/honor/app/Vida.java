package nexo.honor.app;

import java.util.*;

/** Cómo viven los tres en la pantalla: caminan a saltitos y, cuando están tranquilos, aparece una escena corta. No conoce la pantalla. */
final class Vida {
    static final int NADA = -1, SOMBRERO = 0, POLILLA = 1, SALTO = 2, LLUVIA = 3, COMIDA = 4, DISCUTEN = 5, FLOR = 6, SUSTO = 7, GALLINA = 8, HOMBRO = 9, FOGATA = 10, NACIDO = 11, ESCENAS = 12;
    static final int[][] SITIO = {{370, 1500}, {700, 1385}, {1040, 1490}}; /** Uno solo se queda al medio. */ int[] sitio(int i) { return SITIO[seres.size() == 1 ? 1 : i]; } /** Sin fogata no hay ronda ni donde guarecerse. */ boolean afuera = true; private static final float[] DURA = {6.5f, 7, 1.6f, 7, 5, 4.5f, 5.5f, 3.2f, 4.5f, 6, 6, 5};
    static final class Ser { final Datos.Esbirro e; float x, y, alza, sube, sx = 1, sy = 1, giro, paso, tiembla, guino; int lado; float ax, ay; boolean duerme, sinGorro; Ser(Datos.Esbirro e, float x, float y) { this.e = e; this.x = ax = x; this.y = ay = y; } boolean llego() { return Math.hypot(ax - x, ay - y) < 6; } void va(float a, float b) { ax = Math.max(290, Math.min(1110, a)); ay = Math.max(1385, Math.min(1515, b)); } void salta(float f) { if (alza <= 0 && sube <= 0) sube = f; } }
    final List<Ser> seres = new ArrayList<>(); int escena = NADA; float t, espera = 3; private int turno = -1; private final Random z; /** Lo que aparece en la escena: dónde y a qué altura. */ float cosaX, cosaY, cosaAlza; boolean cosa; private boolean hecho; /** Quiénes se sientan juntos esta vez. */ private int par; /** Los dos que acaban de comer juntos, o nulo. */ Ser[] comieron; /** Los amigos se prestan el sombrero, o nulo. */ Ser[] prestan; Ser quien(int i) { return prestan != null && seres.contains(prestan[0]) && seres.contains(prestan[1]) ? prestan[i] : seres.get(i); }
    /** Qué pasó en este paso, para el sonido y los granos: posición de cada caída. */ final List<float[]> caidas = new ArrayList<>();
    Vida(long semilla) { z = new Random(semilla); }
    void pon(List<Datos.Esbirro> vivos) { List<Ser> q = new ArrayList<>(); for (int i = 0; i < vivos.size(); i++) { Ser s = null; for (Ser v : seres) if (v.e == vivos.get(i)) s = v; if (s == null) s = new Ser(vivos.get(i), SITIO[vivos.size() == 1 ? 1 : i][0], SITIO[vivos.size() == 1 ? 1 : i][1]); s.va(SITIO[vivos.size() == 1 ? 1 : i][0], SITIO[vivos.size() == 1 ? 1 : i][1]); q.add(s); } boolean otros = !q.equals(seres); seres.clear(); seres.addAll(q); if (otros) termina(); }
    private int mandones() { int n = 0; for (Ser s : seres) if (s.e.caracter == Datos.MANDON) n++; return n; }
    boolean puede(int e) { int n = seres.size(); if (afuera && (e == FOGATA || e == LLUVIA)) return false; if (e == SOMBRERO) for (Ser s : seres) if (s.e.etapa < 2) return false; return n > 0 && (e == DISCUTEN ? mandones() > 1 : e == SOMBRERO || e == FLOR || e == HOMBRO || e == COMIDA || e == NACIDO ? n > 1 : e != SALTO); }
    void empieza(int e) { if (seres.isEmpty() || !puede(e) && e != SALTO) return; termina(); par = z.nextInt(3); escena = e; t = 0; hecho = false; cosa = false; }
    void termina() { escena = NADA; cosa = false; espera = 5 + z.nextFloat() * 6; for (int i = 0; i < seres.size(); i++) { Ser s = seres.get(i); s.va(sitio(i)[0], sitio(i)[1]); s.sinGorro = false; s.tiembla = 0; s.duerme = false; } }
    /** «quieta»: solo respiran, sin escenas. */
    void paso(float dt, boolean quieta, boolean noche) {
        caidas.clear(); if (escena == NADA) { espera -= dt; if (espera <= 0 && !quieta && !seres.isEmpty()) { for (int k = 0; k < ESCENAS; k++) { turno = (turno + 1 + (k == 0 ? z.nextInt(3) : 0)) % ESCENAS; if (turno != SALTO && turno != NACIDO && puede(turno)) break; } if (puede(turno) && turno != SALTO && turno != NACIDO) empieza(turno); else espera = 4; } } else { t += dt; guion(dt); if (escena != NADA && t > DURA[escena]) termina(); }
        for (int i = 0; i < seres.size(); i++) { Ser s = seres.get(i); s.guino -= dt; if (s.guino < -.14f) s.guino = 2 + z.nextFloat() * 4; mueve(s, dt); if (escena == NADA && !quieta) { if (s.llego() && s.alza <= 0 && z.nextFloat() < dt * .12f) s.salta(170); s.duerme = noche && (i * 3.1 + espera) % 9 > 5; } }
    }
    private static void mueve(Ser s, float dt) {
        float dx = s.ax - s.x, dy = s.ay - s.y, d = (float) Math.hypot(dx, dy); if (d > 4) { float v = Math.min(d, 210 * dt); s.x += dx / d * v; s.y += dy / d * v; if (Math.abs(dx) > 8) s.lado = dx > 0 ? 0 : 1; if (s.alza <= 0 && s.sube <= 0) s.sube = 200; }
        if (s.sube != 0 || s.alza > 0) { s.alza += s.sube * dt; s.sube -= 1500 * dt; if (s.alza <= 0) { s.alza = 0; s.paso = Math.min(1, -s.sube / 420); s.sube = 0; } } else s.paso = Math.max(0, s.paso - dt * 5);
        float ap = s.alza > 0 ? Math.max(-.08f, Math.min(.1f, s.sube / 3400)) : -s.paso * .16f; s.sy += (1 + ap - s.sy) * Math.min(1, dt * 22); s.sx += (1 - ap * .8f - s.sx) * Math.min(1, dt * 22); s.giro *= Math.max(0, 1 - dt * 8);
    }
    private void mira(Ser a, Ser b) { a.lado = b.x > a.x ? 0 : 1; }
    private void guion(float dt) {
        int n = seres.size(); Ser a = seres.get(0), b = seres.get(n > 1 ? 1 : 0), c = seres.get(n - 1); float k = t; if (escena == COMIDA && n > 2) { a = seres.get(par); b = seres.get((par + 1) % 3); c = seres.get((par + 2) % 3); }
        if (escena == SOMBRERO && n > 1) { a = quien(0); b = quien(1); }
        switch (escena) {
            case SOMBRERO: if (k < 1) { b.va(a.x + (a.x < 700 ? 150 : -150), a.y); } else if (k < 4.6f) { a.sinGorro = true; cosa = true; if (!hecho) { hecho = true; b.salta(330); } b.va(700 + 300 * (float) Math.cos(k * 2), 1450 + 50 * (float) Math.sin(k * 2)); a.va(b.x - (b.lado == 0 ? 150 : -150), b.y); cosaX = b.x; cosaY = b.y; cosaAlza = b.alza + 330; } else { a.sinGorro = false; cosa = false; int i = seres.indexOf(b); b.va(sitio(i)[0], sitio(i)[1]); a.salta(240); mira(b, a); } break;
            case POLILLA: cosa = true; cosaX = 700 + 360 * (float) Math.sin(k * 1.1); cosaY = 1450; cosaAlza = 330 + 70 * (float) Math.sin(k * 3.7); for (int i = 0; i < n; i++) { Ser s = seres.get(i); s.va(cosaX - 110 + i * 110, 1400 + (i % 2) * 90); if (Math.abs(s.x - cosaX) < 130 && z.nextFloat() < dt * 2.4f) s.salta(420); } break;
            case SALTO: for (int i = 0; i < n; i++) if (k > .05f + i * .09f && k < .4f + i * .09f) seres.get(i).salta(460); break;
            case LLUVIA: for (int i = 0; i < n; i++) { Ser s = seres.get(i); if (k < DURA[LLUVIA] - .8f) { s.va(620 + i * 90, 1385 + i % 2 * 24); if (s.llego()) s.tiembla = 1; } else s.tiembla = 0; } break;
            case COMIDA: if (k >= 4.2f && !hecho) { hecho = true; comieron = new Ser[] {a, b}; } cosa = k < 4.2f; cosaX = 540; cosaY = 1500; cosaAlza = 0; a.va(420, 1495); b.va(670, 1495); if (a.llego() && b.llego() && k < 4.2f) { mira(a, b); mira(b, a); float m = (float) Math.sin(k * 13); a.giro = 5 * Math.max(0, m); b.giro = -5 * Math.max(0, -m); } if (n > 2 && k > 2.4f) c.va(545, 1410); break;
            case DISCUTEN: { Ser p = null, q = null; for (Ser s : seres) if (s.e.caracter == Datos.MANDON) { if (p == null) p = s; else if (q == null) q = s; } if (q == null) { termina(); return; } p.va(590, 1470); q.va(810, 1470); if (p.llego() && q.llego()) { p.lado = 0; q.lado = 1; ((int) (k * 3) % 2 == 0 ? p : q).salta(230); } break; }
            case FLOR: { cosa = true; cosaAlza = 120; if (k < 2.6f) { a.va(b.x - 150, b.y + 40); cosaX = a.x + 70; cosaY = a.y + 4; } else { cosaX = b.x - 70; cosaY = b.y + 4; if (!hecho) { hecho = true; b.salta(400); } mira(a, b); mira(b, a); } break; }
            case SUSTO: for (Ser s : seres) { if (k < .3f) s.salta(380); s.tiembla = k < 2.4f ? 1 : 0; if (k > .3f && k < 1) s.va(s.x + (s.x < 700 ? -60 : 60), s.y); if (k > 2.2f) s.lado = (int) (k * 3) % 2; } break;
            case GALLINA: for (int i = 0; i < n; i++) { Ser s = seres.get(i); if (i > 0 && k < 1.3f) continue; float q = (float) Math.sin(k * 15 + i); s.giro = 9 * Math.max(0, q) * (s.lado == 0 ? 1 : -1); if ((int) (k * 1.4f) % 2 == 0) s.va(sitio(i)[0] + 60, sitio(i)[1]); else s.va(sitio(i)[0], sitio(i)[1]); } break;
            case HOMBRO: if (k < 2.2f) for (int i = 0; i < n; i++) seres.get(i).va(520 + i * 190, 1490); else if (k < 5) { b.va(a.x, a.y + 1); if (!hecho) { hecho = true; b.salta(560); } if (hecho && k > 2.55f) { b.x = a.x; b.y = a.y + 1; b.alza = Math.max(b.alza, 360 * Datos.ALTO[a.e.etapa]); b.sube = 0; } a.giro = 2.5f * (float) Math.sin(k * 5); } else b.va(SITIO[1][0], SITIO[1][1]); break;
            case FOGATA: for (int i = 0; i < n; i++) { double g = k * .9 + i * 2.1; seres.get(i).va(700 + 330 * (float) Math.cos(g), 1450 + 62 * (float) Math.sin(g)); } break;
            case NACIDO: { c.va(700, 1475); for (int i = 0; i < n - 1; i++) { Ser s = seres.get(i); s.va(i == 0 ? 480 : 920, 1450); if (s.llego()) { mira(s, c); if (z.nextFloat() < dt * 3) s.salta(300); } } if (k > 1.6f && !hecho) { hecho = true; c.salta(460); } break; }
            default: }
    }
}
