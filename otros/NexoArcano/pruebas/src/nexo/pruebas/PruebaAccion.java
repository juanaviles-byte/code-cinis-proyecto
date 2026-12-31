package nexo.pruebas;

import nexo.materia.Accion;

/** El brillo de cada acción: un tercio de los granos con luz, entra y se va a tiempo, y las cuatro formas se distinguen sin mirar el color. */
public final class PruebaAccion {
    static int bien, mal; static void que(String q, boolean si) { if (si) bien++; else { mal++; System.out.println("MAL " + q); } }
    /** Ancho, alto, altura media y radio medio en un momento: lo que se ve en gris. */
    static float[] silueta(Accion a, float t) { float[] o = new float[5]; float x0 = 9, x1 = -9, y0 = 9, y1 = -9, y = 0, r = 0; int n = 0; for (int i = 0; i < Accion.GRANOS; i++) if (a.grano(i, t, o)) { x0 = Math.min(x0, o[0]); x1 = Math.max(x1, o[0]); y0 = Math.min(y0, o[1]); y1 = Math.max(y1, o[1]); y += o[1]; r += Math.hypot(o[0], o[2]); n++; } return new float[] {x1 - x0, y1 - y0, y / Math.max(1, n), r / Math.max(1, n), n, (x0 + x1) / 2}; }
    public static void main(String[] z) {
        float[] o = new float[5]; for (Accion a : Accion.values()) { int max = 0, luces = 0; float fuera = 0, salto = 0; float[][] antes = new float[Accion.GRANOS][]; for (int c = 0; c <= 110; c++) { float t = c / 60f; int n = 0, l = 0; for (int i = 0; i < Accion.GRANOS; i++) { boolean si = a.grano(i, t, o); if (!si) { antes[i] = null; continue; } n++; if (o[4] > 0) l++; fuera = Math.max(fuera, Math.max(Math.abs(o[0]), Math.abs(o[1]))); que(a + ": números sanos", o[3] > 0 && o[3] < .3f && o[4] >= 0 && o[4] <= 1 && Float.isFinite(o[2])); if (antes[i] != null && a != Accion.ATACA) salto = Math.max(salto, (float) Math.hypot(o[0] - antes[i][0], o[1] - antes[i][1])); antes[i] = o.clone(); } max = Math.max(max, n); luces = Math.max(luces, l); if (t >= Accion.DURA) que(a + ": al final no queda nada", n == 0); }
            que(a + ": 60 granos y un tercio con luz, " + max + " y " + luces, max == 60 && luces == 20); que(a + ": no se sale, " + fuera, fuera < 2.1f); que(a + ": sin saltos, " + salto, salto < .2f); }
        float[] at = silueta(Accion.ATACA, .5f), cu0 = silueta(Accion.CURA, .3f), cu1 = silueta(Accion.CURA, 1.15f), p0 = silueta(Accion.PROTEGE, .1f), p1 = silueta(Accion.PROTEGE, 1), s0 = silueta(Accion.SUJETA, .25f), s1 = silueta(Accion.SUJETA, 1.1f);
        que("atacar va hacia un lado", at[5] > .2f); que("curar sube", cu1[2] > cu0[2] + .6f); que("proteger llega de a una", p0[4] < p1[4]); que("sujetar se cierra", s1[3] < s0[3] - .4f); que("proteger rodea por los cuatro lados", p1[0] > 2 && p1[1] > 2);
        for (String c : new String[] {"inicial", "gran_alquimista", "ingeniero_de_lo_arcano", "monarca_del_abismo", ""}) que(c + ": sin brillo de acción", Accion.de(c) == null); System.out.println("Acciones: " + bien + " bien, " + mal + " mal."); if (mal > 0) System.exit(1);
    }
}
