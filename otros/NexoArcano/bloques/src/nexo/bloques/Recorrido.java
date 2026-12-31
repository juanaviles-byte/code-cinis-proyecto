package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.motor.Escena;

/** Toca la interfaz sola, siempre igual, para medir. Lee tramos de un archivo: «[nombre]» y debajo las mismas órdenes que usa «vista.sh». */
public final class Recorrido {
    private static final class Tramo { final String nombre; final List<String> ordenes = new ArrayList<>(); Tramo(String n) { nombre = n; } }
    private final List<Tramo> tramos = new ArrayList<>(); private int tramo, orden; private float t; private boolean empezo, apretado; private String que = ""; private float[] q = {};
    public Recorrido(String texto) { for (String l : texto.split("\n")) { l = l.trim(); if (l.isEmpty() || l.startsWith("#")) continue; if (l.startsWith("[")) tramos.add(new Tramo(l.substring(1, l.indexOf(']')))); else tramos.get(tramos.size() - 1).ordenes.addAll(Arrays.asList(l.split("\\s+"))); } }
    public int cuantos() { return tramos.size(); } /** El tramo que se está tocando. */ public int tramo() { return tramo; } public String nombre(int i) { return tramos.get(i).nombre; } public boolean termino() { return tramo >= tramos.size(); }
    /** Un cuadro. Se llama antes de «actualizar». */
    public void paso(Interfaz u, float dt) throws IOException {
        while (!termino()) {
            Tramo r = tramos.get(tramo); if (orden >= r.ordenes.size()) { tramo++; orden = 0; empezo = false; return; }
            if (!empezo) { String[] p = r.ordenes.get(orden).split("="); que = p[0]; String x = p.length > 1 ? p[1] : ""; q = "arrastra desliza gira remueve firma espera brasa mala".contains(que) ? numeros(x) : new float[0]; t = 0; empezo = true; abre(u, x); } else t += dt;
            if (!sigue(u)) return; empezo = false; orden++; if (dt > 0 && !que.equals("mala") && !que.equals("brasa")) return;
        }
    }
    private static float[] numeros(String s) { String[] p = s.split(","); float[] r = new float[p.length]; for (int i = 0; i < r.length; i++) r[i] = Float.parseFloat(p[i]); return r; }
    /** Suelta el dedo si la prueba se corta a mitad de un movimiento. */ public void suelta(Interfaz u) { if (apretado) { apretado = false; u.arriba(); } }
    private Escena.Avisos avisos; private Interfaz.App app; private Map<String, byte[]> dibujos; private float brasa; private boolean mala; private nexo.ficha.Estado estaba; private String encima;
    /** La prueba juega en un aparte: nada sale hacia el juego ni se guarda en la tableta. Se llama antes del primer paso. */
    public void empieza(Interfaz u) { avisos = u.avisos; app = u.app; dibujos = new HashMap<>(u.guardados); brasa = u.brasa; mala = u.malaSenda; estaba = new nexo.ficha.Estado(); u.dejar(estaba); u.sinAire(); encima = u.abierta(); u.avisos = new Escena.Avisos() { public void pedir(String c, byte[] d) { u.respuesta(true, ""); } public void guardar(String n, byte[] d) {} }; u.app = new Interfaz.App() { public void ajuste(String n, int v) {} public void enlace(String q, String d) {} }; }
    /** Todo vuelve a como estaba: la clase, la página, los dibujos guardados, la brasa, la senda, la hora y el clima. */
    public void acaba(Interfaz u) throws IOException { suelta(u); if (avisos != null) { u.avisos = avisos; u.app = app; u.guardados.clear(); u.guardados.putAll(dibujos); u.brasa = brasa; u.malaSenda = mala; avisos = null; u.tomar(estaba); if (!encima.isEmpty() && !encima.equals(u.abierta())) u.encima(encima); } u.hora(); }
    private int hora = 1, clima, mundo;
    private void abre(Interfaz u, String x) throws IOException {
        switch (que) { case "clase": u.vestir(x); break; case "cambia": u.cambiar(x); break; case "abre": u.abrirGesto(x); break; case "cierra": u.cerrar(); break; case "brasa": u.brasa = q[0]; break; case "mala": u.malaSenda = q[0] > 0; break; case "hora": hora = Integer.parseInt(x); u.ejemplo(hora, clima, mundo); break; case "clima": clima = Integer.parseInt(x); u.ejemplo(hora, clima, mundo); break; case "mundo": mundo = Integer.parseInt(x); u.ejemplo(hora, clima, mundo); break;
            case "zona": { String[] z = x.split(":"); float[] c = u.centro(z[0], Integer.parseInt(z[1])); if (c != null) { apretado = true; u.abajo(c[0], c[1]); } break; } default: }
    }
    /** Dónde va el dedo ahora, o nada si ya terminó. */
    private float[] dedo(Interfaz u) {
        float f, g; switch (que) {
            case "arrastra": if (t > q[4]) return null; f = Math.min(1, t / (q[4] * .5f)); return u.enPantalla(q[0] + (q[2] - q[0]) * f, q[1] + (q[3] - q[1]) * f);
            case "desliza": if (t > q[4]) return null; f = t / q[4]; return u.enGrilla(q[0] + (q[2] - q[0]) * f, q[1] + (q[3] - q[1]) * f);
            case "gira": if (t > q[1]) return null; g = (float) Math.toRadians(-90 + q[0] * t / q[1]); return u.enPantalla(144 + 44 * (float) Math.cos(g), 70 + 44 * (float) Math.sin(g));
            case "remueve": if (t > q[0]) return null; g = t * 6.6f; return u.enPantalla(104 + 15 * (float) Math.cos(g), 90 + 10 * (float) Math.sin(g));
            case "firma": if (t > q[0]) return null; f = t / q[0]; return u.enPantalla(17 + 46 * f + 5 * (float) Math.sin(f * 22), 92 + 8 * (float) Math.cos(f * 22) * (1 - f * .6f)); default: return null; }
    }
    /** Verdadero cuando la orden ya terminó. */
    private boolean sigue(Interfaz u) {
        switch (que) { case "espera": return t >= q[0]; case "zona": if (t < .1f) return false; suelta(u); return t >= .2f; case "abre": case "cierra": return t >= .2f;
            case "arrastra": case "desliza": case "gira": case "remueve": case "firma": { if (!u.enGesto() && !que.equals("desliza")) return true; float[] c = dedo(u); if (c == null) { suelta(u); return true; } if (!apretado) { apretado = true; u.abajo(c[0], c[1]); } else u.mueve(c[0], c[1]); return false; } default: return true; }
    }
}
