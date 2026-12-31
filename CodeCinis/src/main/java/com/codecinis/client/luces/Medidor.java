package com.codecinis.client.luces;

import java.util.*;
import org.lwjgl.opengl.*;

/**
 * Cuanto tarda la tarjeta en cada paso, con GL_TIME_ELAPSED. Se pregunta varios cuadros despues, cuando la respuesta ya esta: asi medir no
 * frena. Si otro ya esta midiendo (la pantalla F3 lo hace), ese cuadro no se cuenta.
 */
final class Medidor {
    private record Pregunta(int id, Pasos.Paso paso) { }
    private static final Deque<Pregunta> VAN = new ArrayDeque<>(); private static final Deque<Integer> LIBRES = new ArrayDeque<>(); private static boolean abierta; static boolean prende;
    static final long[] suma = new long[Pasos.Paso.values().length], peor = new long[suma.length]; static final int[] veces = new int[suma.length];
    private Medidor() { }
    static void cero() { Arrays.fill(suma, 0); Arrays.fill(peor, 0); Arrays.fill(veces, 0); }
    static void abre(Pasos.Paso p) { if (!prende || VAN.size() > 60 || GL15C.glGetQueryi(GL33C.GL_TIME_ELAPSED, GL15C.GL_CURRENT_QUERY) != 0) return; int q = LIBRES.isEmpty() ? GL15C.glGenQueries() : LIBRES.pop(); GL15C.glBeginQuery(GL33C.GL_TIME_ELAPSED, q); VAN.add(new Pregunta(q, p)); abierta = true; }
    static void cierra() { if (abierta) { GL15C.glEndQuery(GL33C.GL_TIME_ELAPSED); abierta = false; } }
    static void recoge() { while (!VAN.isEmpty() && GL15C.glGetQueryObjecti(VAN.peek().id, GL15C.GL_QUERY_RESULT_AVAILABLE) != 0) { Pregunta q = VAN.poll(); long n = GL33C.glGetQueryObjectui64(q.id, GL15C.GL_QUERY_RESULT); int i = q.paso.ordinal(); suma[i] += n; peor[i] = Math.max(peor[i], n); veces[i]++; LIBRES.push(q.id); } }
    /** Lo que suman los pasos en un cuadro, en milesimas de segundo. */ static double cuadro() { double t = 0; for (int i = 0; i < suma.length; i++) if (veces[i] > 0) t += suma[i] / 1e6 / veces[i]; return t; }
    static String dice() { StringBuilder b = new StringBuilder(); for (Pasos.Paso p : Pasos.Paso.values()) { int i = p.ordinal(); if (veces[i] > 0) b.append(String.format(Locale.ROOT, "%s %.3f (peor %.3f)  ", p.name().toLowerCase(Locale.ROOT), suma[i] / 1e6 / veces[i], peor[i] / 1e6)); } return b.append(String.format(Locale.ROOT, "suma %.3f ms", cuadro())).toString(); }
}
