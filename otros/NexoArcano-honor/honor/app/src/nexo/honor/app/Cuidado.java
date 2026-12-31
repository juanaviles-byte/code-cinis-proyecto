package nexo.honor.app;

import java.util.*;

/** Lo que necesita cada esbirro y cuánto confía en él. Nadie muere, nada baja de 25 y entrar más veces no da nada extra. No conoce la pantalla: se prueba en el PC. */
final class Cuidado {
    static final int COMIDA = 0, AGUA = 1, COMPANIA = 2, DESCANSO = 3; static final float PISO = 25, BIEN = 70, MAL = 35, LLENO = 85, NORMAL = 50; private static final float[] BAJA = {1.6f, 1.9f, 1.3f, 1};
    static final String[] COMIDAS = {"Hojas", "Madera", "Abono"}, PASOS = {"Te mira de lejos", "Se acerca", "Come de tu mano", "Te sigue por las páginas", "Te muestra algo suyo"};
    /** Cuántos días de cuidados distintos pide cada paso. */ static final int[] PIDE = {0, 1, 3, 5, 8}; static final long HORA = 3600000L, DIA = 24 * HORA; static final int HOJA = 0, OSCURO = 1, SUMA = 0, LLENA = 1, ESPERA = 2;

    static final class Uno {
        final float[] tiene = {60, 60, 60, 60}; boolean dormido, falto; /** Días que contaron, el último y con qué cuidado. */ int dias, ultimo = -1; long dia = -1; /** Qué comidas ya probó, y si ya se sabe lo suyo. */ int probo; boolean suyo;
        int paso() { int p = 0; for (int i = 0; i < PIDE.length; i++) if (dias >= PIDE[i]) p = i; return p; }
        /** 0 descuidado, 1 en el punto normal, 2 bien cuidado. */ int estado(int que) { return tiene[que] < MAL ? 0 : tiene[que] > BIEN ? 2 : 1; }
        /** Lo que viaja al juego: dos bits por necesidad. */ int estados() { int r = 0; for (int i = 0; i < 4; i++) r |= estado(i) << 2 * i; return r; }
        String texto() { StringBuilder s = new StringBuilder(); for (float f : tiene) s.append(Math.round(f * 100)).append(';'); return s.append(dormido ? 1 : 0).append(';').append(falto ? 1 : 0).append(';').append(dias).append(';').append(ultimo).append(';').append(dia).append(';').append(probo).append(';').append(suyo ? 1 : 0).toString(); }
        static Uno de(String t) { Uno u = new Uno(); try { String[] p = t.split(";"); float[] f = new float[4]; for (int i = 0; i < 4; i++) f[i] = Datos.rango(p[i], 2500, 10000) / 100f; int d = Datos.rango(p[6], 0, 9999), k = Datos.rango(p[7], -1, 3), z = Datos.rango(p[9], 0, 7); long n = Long.parseLong(p[8]); System.arraycopy(f, 0, u.tiene, 0, 4); u.dormido = p[4].equals("1"); u.falto = p[5].equals("1"); u.dias = d; u.ultimo = k; u.dia = n; u.probo = z; u.suyo = p[10].equals("1"); return u; } catch (RuntimeException e) { return new Uno(); } }
    }
    /** Lo que guarda el álbum: el primer día, el primer amigo y cada herencia (el que nace y el que cayó). */
    static final int PRIMERO = 0, AMIGO = 1, HEREDA = 2; static final class Recuerdo { final int tipo, a, b; final long dia; Recuerdo(int tipo, long dia, int a, int b) { this.tipo = tipo; this.dia = dia; this.a = a; this.b = b; } } final List<Recuerdo> recuerdos = new ArrayList<>();
    /** El primer día y el primer amigo van una sola vez; las herencias, todas, sin repetir. */
    boolean recuerda(int tipo, long dia, int a, int b) { for (Recuerdo r : recuerdos) if (r.tipo == tipo && (tipo != HEREDA || r.a == a && r.b == b)) return false; if (recuerdos.size() >= 60) return false; recuerdos.add(new Recuerdo(tipo, dia, a, b)); return true; }
    private final List<Uno> unos = new ArrayList<>(); /** Hasta cuándo se llevó la cuenta. */ long visto; /** El día en que ya se atendió a alguien primero, y a quién. */ private long diaPrimero = -1; private int primero = -1;

    /** El que descansa en su maceta no necesita nada. */ static final Uno PLENO = new Uno(); static { Arrays.fill(PLENO.tiene, 100); }
    /** Van por su lugar en la lista de la colonia, que nunca cambia. */
    Uno de(int i) { while (unos.size() <= i) unos.add(new Uno()); return unos.get(i); }
    static boolean noche(int hora) { return hora >= 22 || hora < 7; }
    /** Pasa el tiempo para los que están afuera; en el vivero nadie necesita nada. «desfase» es la hora local menos la universal. */
    void avanza(long ahora, long desfase, int cuantos, java.util.function.IntPredicate vivo) {
        if (visto <= 0 || ahora < visto) { visto = ahora; return; } long falta = ahora - visto; if (falta < 1000) return; visto = ahora; float h = 0; long t = ahora - Math.min(falta, 30 * DIA); while (t < ahora) { long fin = Math.min(ahora, Math.floorDiv(t + desfase, HORA) * HORA + HORA - desfase); h += (fin - t) / (float) HORA * (noche((int) Math.floorMod(Math.floorDiv(t + desfase, HORA), 24L)) ? .25f : 1); t = fin; }
        for (int i = 0; i < cuantos; i++) { if (!vivo.test(i)) continue; Uno u = de(i); for (int k = 0; k < 4; k++) u.tiene[k] = Math.max(PISO, u.tiene[k] - BAJA[k] * h); if (falta >= 3 * DIA) u.falto = true; if (falta >= 7 * DIA) u.dormido = true; }
    }
    /** Aprender y salir cansan: después piden comida y descanso. Nunca baja del piso. */
    void cansa(int i, float comida, float descanso) { Uno u = de(i); u.tiene[COMIDA] = Math.max(PISO, u.tiene[COMIDA] - comida); u.tiene[DESCANSO] = Math.max(PISO, u.tiene[DESCANSO] - descanso); }
    /** Qué darle si él no elige: lo que le gusta, si ya se sabe; si no, lo que falta probar. */
    int plato(Datos.Esbirro e, int i) { int p = de(i).probo, g = gusto(e); if ((p >> g & 1) != 0) return g; for (int k = 0; k < 3; k++) if ((p >> k & 1) == 0) return k; return g; }
    /** En modo combate no corre el tiempo. */ void salta(long ahora) { if (ahora > visto) visto = ahora; }

    /** Lo que más le gusta comer: fijo para cada uno y se descubre probando. */
    static int gusto(Datos.Esbirro e) { return (e.hongo * 7 + e.caracter * 5 + (e.acompana + 1)) % 3; }
    /** Cada carácter pide distinto. «como»: qué comida, o cómo se le hace descansar. */
    private float sube(Datos.Esbirro e, int i, int que, int como, long dia) {
        float s = 48; if (que == COMIDA) s = como == gusto(e) ? 55 : 42; if (que == DESCANSO) s = e.caracter == Datos.MIEDOSO ? como == OSCURO ? 55 : 40 : 48; if (e.caracter == Datos.MANDON) s = diaPrimero != dia || primero == i ? 55 : 40; if (e.caracter == Datos.GLOTON && que == COMIDA) s /= 2; return s;
    }
    /** ¿Lo quiere? El Pegote pide compañía antes que nada. */
    int quiere(Datos.Esbirro e, int i, int que) { Uno u = de(i); return e.caracter == Datos.PEGOTE && que != COMPANIA && !u.dormido && u.tiene[COMPANIA] < NORMAL ? ESPERA : u.tiene[que] >= LLENO ? LLENA : SUMA; }
    /** Lo cuida. Verdadero si subió un paso de amistad. Nada que hacer si está lleno o espera otra cosa. */
    boolean cuida(Datos.Esbirro e, int i, int que, int como, long dia) {
        Uno u = de(i); int q = quiere(e, i, que); if (que == COMIDA && q != ESPERA) u.probo |= 1 << como; if (q != SUMA) return false; if (u.falto || u.dormido) { for (int k = 0; k < 4; k++) u.tiene[k] = Math.max(NORMAL, u.tiene[k]); u.falto = u.dormido = false; }
        u.tiene[que] = Math.min(100, u.tiene[que] + sube(e, i, que, como, dia)); if (diaPrimero != dia) { diaPrimero = dia; primero = i; } int antes = u.paso(); if (dia > u.dia && que != u.ultimo) { u.dias = Math.min(9999, u.dias + 1); u.dia = dia; u.ultimo = que; } return u.paso() > antes;
    }
    /** Lo que más le falta, o -1 si nada se le nota. */
    int pide(int i) { Uno u = de(i); int r = -1; for (int k = 0; k < 4; k++) if (u.tiene[k] < NORMAL && (r < 0 || u.tiene[k] < u.tiene[r])) r = k; return r; }
    /** Propuesta «cuidar»: quién y cómo está, sin números. El juego decide qué hace con eso. */
    byte[] pedido(int i) { return new byte[] {(byte) i, (byte) de(i).estados()}; }

    /** Lo que dice el aviso, o nulo si nadie necesita nada. No cambia lo guardado. */
    static String falta(Datos d, Cuidado c, long ya, long desfase) { c.avanza(ya, desfase, d.todos.size(), i -> d.todos.get(i).vivo); boolean[] falta = new boolean[4]; for (int i = 0; i < d.todos.size(); i++) if (d.todos.get(i).vivo) for (int k = 0; k < 4; k++) falta[k] |= c.de(i).tiene[k] < Cuidado.BIEN; StringBuilder s = new StringBuilder(); String[] n = {"comida", "agua", "compañía", "descanso"}; for (int k = 0; k < 4; k++) if (falta[k]) s.append(s.length() == 0 ? "" : ", ").append(n[k]); return s.length() == 0 ? null : "Falta: " + s; }
    String texto() { StringBuilder s = new StringBuilder("t " + visto + ";" + diaPrimero + ";" + primero + "\n"); for (Uno u : unos) s.append("u ").append(u.texto()).append('\n'); for (Recuerdo r : recuerdos) s.append("r ").append(r.tipo + ";" + r.dia + ";" + r.a + ";" + r.b).append('\n'); return s.toString(); }
    static Cuidado lee(String t) { Cuidado c = new Cuidado(); for (String l : t.split("\n")) { if (l.startsWith("t ")) try { String[] p = l.substring(2).split(";"); c.visto = Long.parseLong(p[0]); c.diaPrimero = Long.parseLong(p[1]); c.primero = Datos.rango(p[2], -1, Datos.VIVOS + Datos.GUARIDA); } catch (RuntimeException e) { c.visto = 0; } else if (l.startsWith("u ") && c.unos.size() < Datos.VIVOS + Datos.GUARIDA) c.unos.add(Uno.de(l.substring(2))); else if (l.startsWith("r ")) try { String[] p = l.substring(2).split(";"); int tope = Datos.VIVOS + Datos.GUARIDA - 1; c.recuerda(Datos.rango(p[0], 0, 2), Long.parseLong(p[1]), Datos.rango(p[2], -1, tope), Datos.rango(p[3], -1, tope)); } catch (RuntimeException e) { /* renglón dañado: se ignora */ } } return c; }
}
