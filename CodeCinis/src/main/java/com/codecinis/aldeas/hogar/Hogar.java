package com.codecinis.aldeas.hogar;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;

/** Lo que el mundo recuerda de una casa: quien vivia cuando se amueblo, que puso el amoblador y donde. Lo que ya no este igual, dejo de ser suyo. */
final class Hogar {
    /** Estados. NADA: falta. CAMAS: ya hay donde dormir, falta saber quien es. HECHA. AJENA: la cambio alguien antes; no se toca mas. */ static final byte NADA = 0, CAMAS = 1, HECHA = 2, AJENA = 3;
    final long clave, aldea; final String pieza, tipo; /** La esquina desde donde se cuenta. */ final BlockPos o; byte estado; boolean deMuestra; UUID quien; String rol = "", cuenta = ""; int nivel = -1, animo, dia = -99, veces;
    /** Lugar (x, y, z en un byte cada uno) y bloque (numero en la lista del mundo). */ int[] donde = new int[0], que = new int[0]; int[] accesos = new int[0]; List<String> vistos = List.of(); final List<String> espera = new ArrayList<>(); /** Ya se miro si le faltaba ensancharse. */ boolean ancha;
    Hogar(long clave, long aldea, String pieza, String tipo, BlockPos o) { this.clave = clave; this.aldea = aldea; this.pieza = pieza; this.tipo = tipo; this.o = o; }

    static int junta(int x, int y, int z) { return x << 16 | y << 8 | z; }
    BlockPos lugar(int p) { return o.offset(p >> 16 & 255, p >> 8 & 255, p & 255); }
    void suma(List<int[]> l) { int n = donde.length; donde = Arrays.copyOf(donde, n + l.size()); que = Arrays.copyOf(que, n + l.size()); for (int i = 0; i < l.size(); i++) { donde[n + i] = l.get(i)[0]; que[n + i] = l.get(i)[1]; } }
    /** Deja de ser suyo: lo cambio un jugador, o se saco. */ boolean suelta(int p) { int n = 0; for (int i = 0; i < donde.length; i++) if (donde[i] != p) { donde[n] = donde[i]; que[n++] = que[i]; } boolean b = n < donde.length; if (b) { donde = Arrays.copyOf(donde, n); que = Arrays.copyOf(que, n); } return b; }
    /** Donde se pone algo se guarda en {@code p}. */ int indice(int p) { for (int i = 0; i < donde.length; i++) if (donde[i] == p) return i; return -1; }

    CompoundTag guarda() {
        CompoundTag t = new CompoundTag(); t.putLong("c", clave); t.putLong("a", aldea); t.putString("p", pieza); t.putString("t", tipo); t.putLong("o", o.asLong()); t.putByte("e", estado); if (deMuestra) t.putBoolean("m", true); if (ancha) t.putBoolean("h", true); if (quien != null) t.putUUID("q", quien); t.putString("r", rol); t.putString("u", cuenta); t.putInt("n", nivel); t.putInt("an", animo); t.putInt("d", dia); t.putInt("v", veces); t.putIntArray("x", donde); t.putIntArray("b", que); t.putIntArray("s", accesos); t.putString("w", String.join(";", vistos)); if (!espera.isEmpty()) t.putString("z", String.join(";", espera)); return t;
    }
    static Hogar lee(CompoundTag t) {
        Hogar h = new Hogar(t.getLong("c"), t.getLong("a"), t.getString("p"), t.getString("t"), BlockPos.of(t.getLong("o"))); h.estado = t.getByte("e"); h.deMuestra = t.getBoolean("m"); h.ancha = t.getBoolean("h"); h.quien = t.hasUUID("q") ? t.getUUID("q") : null; h.rol = t.getString("r"); h.cuenta = t.getString("u"); h.nivel = t.getInt("n"); h.animo = t.getInt("an"); h.dia = t.getInt("d"); h.veces = t.getInt("v"); h.donde = t.getIntArray("x"); h.que = t.getIntArray("b"); h.accesos = t.getIntArray("s"); if (h.que.length != h.donde.length) { h.donde = new int[0]; h.que = new int[0]; } String w = t.getString("w"); h.vistos = w.isEmpty() ? List.of() : List.of(w.split(";")); String z = t.getString("z"); if (!z.isEmpty()) h.espera.addAll(List.of(z.split(";"))); return h;
    }
}
