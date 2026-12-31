package nexo.honor.app;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import java.util.*;

/** La pantalla entera: pasa el tiempo, reparte el dedo y dibuja la hoja que toca. */
final class Lienzo extends View {
    static final int SI = 0, FALTAN = 1, NO = 2, BRASA = 3, HERIDO = 4, PUNTADA = 5, TOQUE = 6;
    interface Respuesta { void llego(boolean si, String razon); }
    /** Lo que la pantalla le pide al teléfono. */
    interface Casa {
        void vibra(int que); /** Suena algo que cae, en su lado. */ void cae(float lado, float fuerza); void pide(String clave, byte[] datos, Respuesta r); boolean unido(); String lee(String k, String si); void anota(String k, String v); void escribe(String ya, java.util.function.Consumer<String> cada, Runnable fin); /** Vuelve a mostrar el teclado sin perder lo escrito. */ void teclas(); void deja(); int dibujos(); void libro(int cinta); float[] suelo(); boolean quieto(); void ocupado(boolean si); Conexion conexion(); void vista(boolean bloques); void borra(); /** Pide permiso solo ahora, y responde si quedó encendido. */ void recuerda(boolean si, java.util.function.Consumer<Boolean> r);
    }
    final Casa casa; final Pincel p = new Pincel(); final Map<String, Pantalla> hojas = new HashMap<>(); Pantalla hoja; String cual = ""; Datos datos; Cuidado cuidado; final Esporas esporas = new Esporas(); float brasa = .73f, brasaVe = .73f; /** La Brasa vino del juego: la app ya no la mueve sola, ni con el vínculo cortado. */ boolean delJuego; final Ritmo ritmo = new Ritmo(); final float[] tira = new float[Pincel.PUNTADAS]; boolean calma, inclina = true; String bloqueada;
    private long antes, ultimo, sono; private double hora; private float entra = 1; private String aviso = ""; private float avisa; private float e = 1, ox, oy, sube; private boolean dibujando; float campo, dedo;
    Lienzo(Context c, Casa casa, Datos datos) { super(c); this.casa = casa; this.datos = datos; ritmo.lee(casa.lee("ritmo", "")); cuidado = Cuidado.lee(casa.lee("cuidado", "")); setFocusable(true); }
    boolean lista() { return p.capas != null && hoja != null; }

    void va(String n, Object trae) { Pantalla q = hojas.get(n); if (q == null) return; if (hoja != null) hoja.sale(); casa.deja(); boolean misma = n.equals(cual); hoja = q; cual = n; if (!misma) entra = 0; q.entra(trae); int v = 0; try { v = Integer.parseInt(casa.lee("uso-" + n, "0")); } catch (NumberFormatException x) { /* se cuenta de nuevo */ } if (!misma) { casa.anota("uso-" + n, "" + Math.min(9999, v + 1)); casa.anota("ritmo", ritmo.guarda()); } toco(); }
    /** Pasa el tiempo para la colonia. En modo combate no corre. */
    void pasa() { long ya = System.currentTimeMillis(); if (cual.equals("combate")) cuidado.salta(ya); else { cuidado.avanza(ya, TimeZone.getDefault().getOffset(ya), datos.todos.size(), i -> datos.todos.get(i).vivo && !datos.todos.get(i).afuera()); crece(ya); } }
    private long riego = -1;
    /** Las siembras crecen mientras tengan agua, también con la app cerrada. */
    private void crece(long ya) { if (riego < 0) try { riego = Long.parseLong(casa.lee("riego", "0")); } catch (NumberFormatException x) { riego = 0; } if (riego <= 0 || ya < riego) { riego = ya; casa.anota("riego", "" + ya); return; } if (ya - riego < 5000) return; float m = (ya - riego) / 60000f; riego = ya; casa.anota("riego", "" + ya); if (datos.siembras.isEmpty()) return; datos.crecen(m); colonia(); }
    /** Lo que se guarda de la colonia. */ void colonia() { casa.anota("colonia", datos.texto()); }
    /** Este dedo ya hizo lo suyo: al soltarlo no toca nada más. */ void olvida() { zona = null; suya = false; fuera = true; p.pulsada = null; }
    /** El dedo que venía de la hoja anterior sigue en esta. */ boolean toma() { if (!apoyado) return false; zona = null; cose = false; suya = true; fuera = true; return true; } float dedoX() { return x1; } float dedoY() { return y1; }
    /** Lo que contesta el juego, dicho corto. */ String razon(String r) { switch (r) { case "materiales": return "Faltan materiales"; case "lugar": return "No hay lugar"; case "mala": case "": return "El juego no lo aceptó"; default: return r; } }
    private final Set<String> vistas = new HashSet<>(); private String gesto = ""; private float gestoT;
    /** Una mano muestra el gesto la primera vez, una sola vez por gesto. Verdadero mientras se ve. */
    boolean mano(String clave, float dt, float ax, float ay, float bx, float by) {
        if (vistas.contains(clave)) return false; if (!casa.lee("mano-" + clave, "").isEmpty()) { vistas.add(clave); return false; } if (!gesto.equals(clave)) { gesto = clave; gestoT = 0; } gestoT += dt; if (gestoT < .8f) return true; float t = gestoT - .8f; if (t > 5.2f) { hecho(clave); return false; }
        float k = t % 1.73f / 1.73f, m = Math.max(0, Math.min(1, (k - .2f) / .55f)), s = m * m * (3 - 2 * m), a = k < .12f ? 1.15f - k : 1; p.figura(p.capas.de("mano"), ax + (bx - ax) * s, ay + (by - ay) * s + 150, a, a, -14, 0, false); if (k > .1f && k < .85f) p.brillo(ax + (bx - ax) * s, ay + (by - ay) * s, 80, 80, Pincel.VIVO, .5f); return true;
    }
    /** Ya lo hizo: esa mano no vuelve. */ void hecho(String clave) { if (vistas.add(clave)) casa.anota("mano-" + clave, "si"); }
    /** El primer amigo queda en el álbum. */ void amigos(Datos.Esbirro a, Datos.Esbirro b) { if (cuidado.recuerda(Cuidado.AMIGO, dia(), datos.todos.indexOf(a), datos.todos.indexOf(b))) guarda(); }
    private static final Set<String> SOLAS = new HashSet<>(Arrays.asList("inicio", "ajustes", "guardado", "guia", "accesos", "conexion", "altar", "album")); private float llega;
    /** Al que confía en él lo acompaña por las páginas, arriba y chico, sin tapar nada. */
    private void compania(float dt) { if (!SOLAS.contains(cual) || cuidado == null) { llega = 0; return; } Datos.Esbirro e = null; int m = 2; for (Datos.Esbirro x : datos.vivos()) { Cuidado.Uno u = cuidado.de(datos.todos.indexOf(x)); if (!u.dormido && u.paso() > m) { m = u.paso(); e = x; } } if (e == null) return; llega = calma ? 1 : Math.min(1, llega + dt * 1.1f); float s = .02f * (float) Math.sin(hora * 2.2), pasos = (1 - llega) * 9, alza = llega < 1 ? 26 * (float) Math.abs(Math.sin(pasos * 1.6)) : 0; p.figura(p.esbirro(e, 1, hora % 4.4 < .13), 1130 + (1 - llega) * 260, 590, .40f * (1 - s), .40f * (1 + s), 0, alza, true); p.zona(1070, 440, 130, 150, null, () -> { casa.vibra(PUNTADA); va("colonia", null); }); }
    long dia() { return java.time.LocalDate.now().toEpochDay(); } void guarda() { casa.anota("cuidado", cuidado.texto()); }
    /** Con PC, el juego se entera de cómo está cada uno; él decide qué hace con eso. */ void mandaTodo() { for (int i = 0; i < datos.todos.size(); i++) if (datos.todos.get(i).vivo) manda(i); } void manda(int i) { if (casa.unido()) casa.pide("cuidar", cuidado.pedido(i), (si, razon) -> { }); }
    /** Lo que estaba anotado parte ahora, si el juego dice que sí. */
    void parten() { for (Datos.Esbirro e : datos.vivos()) if (e.encargo >= 0 && !e.sale) { int k = e.encargo; casa.pide("encargar", new byte[] {(byte) datos.todos.indexOf(e), (byte) k}, (si, razon) -> { if (si) Salidas.sale(this, e, k); else if (!razon.equals("El juego no contestó")) { e.encargo = -1; colonia(); di(razon(razon)); } refresca(); }); } }
    void refresca() { if (cual.equals("colonia")) hoja.entra(null); toco(); }
    private float corrido; /** Con el juego abierto corre lo que falta; el juego lo corrige. */
    private void corren(float dt) { if (!casa.unido()) return; corrido += dt; if (corrido < 1) return; for (Datos.Esbirro e : datos.todos) if (e.afuera()) e.falta = Math.max(0, e.falta - corrido / 60); for (Datos.Siembra s : datos.siembras) if (s.suya) s.falta = Math.max(.01f, s.falta - corrido / 60); corrido = 0; }
    void di(String t) { aviso = t; avisa = Math.max(2.4f, t.length() * .075f) * ritmo.paso(); toco(); }
    void toco() { ultimo = SystemClock.uptimeMillis(); postInvalidateOnAnimation(); }
    boolean despierto() { return SystemClock.uptimeMillis() - ultimo < 3500; }
    /** Cuánto hay que subir para que el teclado no tape lo que se escribe. */ void teclado(float alto) { sube = campo <= 0 || alto <= 0 ? 0 : Math.max(0, campo + 40 - (Pincel.H - alto / Math.max(.01f, e))); toco(); }

    @Override protected void onSizeChanged(int w, int h, int a, int b) { e = Math.min(w / (float) Pincel.W, h / (float) Pincel.H); ox = (w - Pincel.W * e) / 2; oy = (h - Pincel.H * e) / 2; setSystemGestureExclusionRects(Collections.singletonList(new Rect(0, (int) (oy + 1000 * e), (int) (ox + 200 * e), (int) (oy + 1720 * e)))); }
    @Override protected void onDraw(Canvas c) {
        c.drawColor(0xff000000); if (!lista()) return; long ya = System.nanoTime(); float dt = antes == 0 ? .016f : Math.min(.05f, (ya - antes) / 1e9f); antes = ya; hora += dt; entra = Math.min(1, entra + dt * 6 / ritmo.paso()); avisa -= dt; brasaVe += (brasa - brasaVe) * Math.min(1, dt * 5); p.hundida += ((p.pulsada != null ? 1 : 0) - p.hundida) * Math.min(1, dt * 30); for (int i = 0; i < tira.length; i++) tira[i] = Math.max(0, tira[i] - dt * 2.6f);
        c.save(); c.clipRect(ox, oy, ox + Pincel.W * e, oy + Pincel.H * e); c.translate(ox, oy - sube * e); c.scale(e, e); p.empieza(c, hora); corren(dt); hoja.dibuja(p, dt); compania(dt); if (!calma) { float[] s = casa.suelo(); esporas.paso(dt, inclina ? s[0] : 0, inclina ? s[1] : 9.8f); if (esporas.posadas > 2 && ya - sono > 110000000L) { sono = ya; casa.cae(esporas.lado, Math.min(1, esporas.posadas / 14f)); esporas.oidas(); } esporas.dibuja(c, p.noche); }
        if (entra < 1) telon(c); if (avisa > 0) { boolean alto = hoja != null && !hoja.cose(); int m = alto ? 716 : 1675; if (alto) p.panel(134, 590, 996, 252); else p.panel(Pincel.C - 492, 1480, 984, 390); int k = p.letras.cabe(aviso, 2, 900); List<String> r = parte(aviso, 1, 900); if (k >= 1 && p.letras.ancho(aviso, k) <= 900) p.centro(alto ? 632 : Pincel.C, m - p.letras.alto(k) / 2f, aviso, k, p.tinta()); else for (int i = 0; i < r.size(); i++) p.centro(alto ? 632 : Pincel.C, m - r.size() * 36 + i * 72, r.get(i), 1, p.tinta()); }
        c.restore(); dibujando = despierto() || hoja.viva() || esporas.quedan() || entra < 1 || avisa > 0 || Math.abs(brasa - brasaVe) > .004f; if (dibujando) postInvalidateOnAnimation(); else if (!calma) postInvalidateDelayed(p.noche ? 90 : 33); casa.ocupado(dibujando);
    }
    /** Al pasar de hoja, las hebras se abren desde la costura. */
    private void telon(Canvas c) { float f = 1 - entra; for (int i = 0; i < 24; i++) { float an = (Pincel.W - 40) * f * (.6f + .4f * ((i * 7) % 5) / 4f), y = 346 + i * 60; p.caja(36, y, an, 60, i % 4 == 1 ? 0x2a1c3a : 0x0d2f2d, .82f * f); p.caja(36 + an, y + 18, 26, 14, i % 4 == 1 ? 0xb98ae6 : Pincel.VIVO, f); } }
    List<String> parte(String t, int k, int max) { List<String> r = new ArrayList<>(); String b = ""; for (String q : t.split(" ")) { String s = b.isEmpty() ? q : b + " " + q; if (p.letras.ancho(s, k) > max && !b.isEmpty()) { r.add(b); b = q; } else b = s; } if (!b.isEmpty()) r.add(b); return r; }
    void costura() { p.costura(brasaVe, tira); }
    /** Los seis objetos y las seis cintas hacen lo mismo en todas las hojas. */
    void objetos() { p.objetos(this::objeto); } void cintas(int activa) { p.cintas(activa, this::cinta); }
    void cinta(int i) { casa.vibra(TOQUE); if (i == 0) va("inicio", null); else if (i == 5) va("ajustes", null); else casa.libro(i); }
    void objeto(int i) { casa.vibra(TOQUE); switch (i) { case 0: va("guia", null); break; case 1: casa.libro(3); break; case 2: va("firma", null); break; case 3: va("accesos", null); break; case 4: va("conexion", null); break; default: va("apoyada", null); } }

    // ---- el dedo ----
    private Pincel.Zona zona; private float x0, y0, x1, y1; private long t0; private boolean suya, fuera, cose, apoyado; private int cosida;
    @Override public boolean onTouchEvent(MotionEvent m) {
        if (!lista()) return true; float x = (m.getX() - ox) / e, y = (m.getY() - oy) / e + sube; int que = m.getActionMasked(); dedo = Math.max(-1, Math.min(1, x / 632 - 1)); toco();
        if (que == MotionEvent.ACTION_UP || que == MotionEvent.ACTION_CANCEL) apoyado = false; if (que == MotionEvent.ACTION_DOWN) { apoyado = true; ritmo.toque(SystemClock.uptimeMillis()); avisa = Math.min(avisa, .2f); x0 = x1 = x; y0 = y1 = y; t0 = SystemClock.uptimeMillis(); fuera = false; cose = false; zona = null; List<Pincel.Zona> z = p.zonas; for (int i = z.size() - 1; i >= 0 && zona == null; i--) if (z.get(i).toca(x, y)) zona = z.get(i); if (zona != null) { p.pulsada = zona.clave; casa.vibra(TOQUE); } suya = hoja.baja(x, y); if (zona == null && !suya && hoja.cose() && x < 230 && y > 440 && y < 1760) { cose = true; cosida = -1; cose(y); } }
        else if (que == MotionEvent.ACTION_MOVE) { if (Math.hypot(x - x0, y - y0) > 40) fuera = true; if (cose) { cose(y); return true; } if (suya) hoja.mueve(x, y); if (zona != null && !zona.toca(x, y)) { p.pulsada = null; } x1 = x; y1 = y; }
        else if (que == MotionEvent.ACTION_UP || que == MotionEvent.ACTION_CANCEL) { p.pulsada = null; boolean toque = que == MotionEvent.ACTION_UP && !fuera; if (suya) hoja.sube(x, y, toque); Pincel.Zona z = zona; zona = null; boolean pasa = que == MotionEvent.ACTION_UP && !suya && !cose && Math.abs(x - x0) > 220 && Math.abs(x - x0) > 2 * Math.abs(y - y0) && y0 < 1780 && SystemClock.uptimeMillis() - t0 < 700; if (pasa) hoja.desliza(x < x0 ? 1 : -1); else if (que == MotionEvent.ACTION_UP && z != null && z.toca(x, y) && (toque || !suya)) { performClick(); z.haz.run(); } else if (toque && z == null && !suya && !cose) hoja.afuera(x, y); }
        return true;
    }
    @Override public boolean performClick() { return super.performClick(); }
    /** Pasar el dedo por la costura: cada puntada responde con un golpecito. */
    private void cose(float y) { int k = Math.round((Pincel.Y1 - y) * (Pincel.PUNTADAS - 1) / (float) (Pincel.Y1 - Pincel.Y0)); if (k < 0 || k >= Pincel.PUNTADAS || k == cosida) return; cosida = k; tira[k] = 1; casa.vibra(PUNTADA); if (!calma) esporas.suelta(190, Pincel.yPuntada(k), k % 2 == 0 ? Pincel.HILO : Pincel.MORADO, 5, 6); }
}
