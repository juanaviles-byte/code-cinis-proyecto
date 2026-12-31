package com.codecinis.core.canciller;

import java.util.*;

/**
 * El Ojo: que se puede suponer de lo que esta a la vista. Sin Minecraft. Recibe solo posiciones vistas, segundo a segundo, desde
 * quien mira; nunca objetivos, vida ni nada que no se vea. Da hasta dos hipotesis, cada una con su indicio y con lo que la desmiente.
 */
public final class Lectura {
    public enum Que { PINZA, CERCO, FLANCO, EMBUDO, RESERVA, RETIRADA, SOLO }
    /** @param firme si se vio al menos tres segundos @param grados hacia donde, desde el norte */
    public record Hipotesis(Que que, boolean firme, int grados, int cuantos) { }
    /** Uno que se ve: sus ultimas posiciones respecto de quien mira, la mas nueva al final. */
    public static final class Visto { public final double[] x, z; public final boolean arco; public Visto(double[] x, double[] z, boolean arco) { this.x = x; this.z = z; this.arco = arco; }
        double cerca() { return Math.hypot(x[x.length - 1], z[z.length - 1]); } double angulo() { return Math.toDegrees(Math.atan2(x[x.length - 1], -z[z.length - 1])); } double acerca() { return Math.hypot(x[0], z[0]) - cerca(); }
        double lado() { return Math.abs(gira(angulo() - Math.toDegrees(Math.atan2(x[0], -z[0])))); } double mueve() { return Math.hypot(x[x.length - 1] - x[0], z[z.length - 1] - z[0]); } }
    private Lectura() { }
    static double gira(double a) { a %= 360; return a > 180 ? a - 360 : a < -180 ? a + 360 : a; }

    public static List<Hipotesis> lee(List<Visto> v) {
        List<Hipotesis> l = new ArrayList<>(); if (v.isEmpty()) return l; boolean firme = v.stream().allMatch(q -> q.x.length >= 3); int n = v.size();
        if (n == 1) { Visto q = v.get(0); l.add(new Hipotesis(firme && q.acerca() < -1.5 ? Que.RETIRADA : firme && q.lado() > 25 && q.acerca() < 2 ? Que.FLANCO : Que.SOLO, false, norte(q.angulo()), 1)); return l; }
        double[] a = v.stream().mapToDouble(Visto::angulo).sorted().toArray(); double hueco = 0, segundo = 0; int en = 0; for (int i = 0; i < n; i++) { double h = i + 1 < n ? a[i + 1] - a[i] : 360 + a[0] - a[n - 1]; if (h > hueco) { segundo = hueco; hueco = h; en = i; } else segundo = Math.max(segundo, h); }
        double ancho = 360 - hueco; double medio = a[(en + 1) % n] + ancho / 2;
        if (n >= 3 && hueco < 170) l.add(new Hipotesis(Que.CERCO, firme, norte(a[en] + hueco / 2), n)); else if (segundo >= 60) l.add(new Hipotesis(Que.PINZA, firme, norte(medio), n)); else if (ancho <= 35) l.add(new Hipotesis(Que.EMBUDO, firme, norte(medio), n));
        if (firme) {
            long van = v.stream().filter(q -> q.acerca() < -1.5).count(), vienen = v.stream().filter(q -> q.acerca() > 1).count(); Visto quieto = null, lado = null; for (Visto q : v) { if (q.mueve() < .7 && q.cerca() > 9 && (q.arco || vienen > 0)) quieto = q; if (q.lado() > 25 && q.acerca() < 2 && q.cerca() > 4) lado = q; }
            if (van * 2 > n) l.add(0, new Hipotesis(Que.RETIRADA, true, norte(medio), (int) van)); else if (lado != null) l.add(new Hipotesis(Que.FLANCO, true, norte(lado.angulo()), 1)); else if (quieto != null) l.add(new Hipotesis(Que.RESERVA, true, norte(quieto.angulo()), 1));
        }
        if (l.isEmpty()) l.add(new Hipotesis(Que.SOLO, false, norte(medio), n)); return l.size() > 2 ? new ArrayList<>(l.subList(0, 2)) : l;
    }
    /** Sigue siendo posible con lo que se ve ahora. Si no, se retira. */
    public static boolean sigue(Hipotesis h, List<Visto> ahora) { if (ahora.isEmpty()) return false; if (h.que == Que.SOLO) return ahora.size() == h.cuantos; for (Hipotesis q : lee(ahora)) if (q.que == h.que) return true; return false; }
    private static int norte(double a) { return Math.floorMod((int) Math.round(a), 360); }
}
