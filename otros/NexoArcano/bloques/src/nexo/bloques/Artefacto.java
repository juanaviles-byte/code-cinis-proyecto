package nexo.bloques;

import java.io.IOException;
import java.util.*;
import nexo.materia.*;

/**
 * Lo que comparten los artefactos nuevos: los siete estados de la ficha, el pedido con su espera y el «no» distinto para cada razón.
 * Cada artefacto solo dice cómo se toca, cómo se mueve y qué pide. Sus pedidos son propuestas: el juego todavía no los tiene.
 */
abstract class Artefacto extends Gesto {
    static final int QUIETO = 0, TOMADO = 1, LISTO = 2, ESPERA = 3, ACEPTADO = 4, NIEGA = 5, AN = 208, AL = 140; static final float DUDA = 1.4f; static final byte PARED = Materiales.PARED, NADA = Materiales.VACIO;
    int fase; float reloj, tiembla; String razon = ""; private final String pedido; private boolean llego, dijo; private float pasos; private final Brillo luces; final Random r = new Random(23);
    Artefacto(Interfaz u, String clase, String pedido) throws IOException { super(u); this.pedido = pedido; luces = Brillo.de(u, clase); ventana(AN, AL, new Materiales(u.rec.texto("comun/materia/comun.txt"), u.rec.texto("comun/materia/" + clase + ".txt"))); }
    byte de(String n) { return materia.tabla.de(n); }

    /** Lo que viaja en el pedido. */ abstract byte[] datos(); /** Un cuadro de movimiento. */ abstract void vive(float dt); void acepta() {} void rechaza() {} /** Después del «no»: queda como antes de pedir. */ abstract void vuelve();
    void entrar() {} boolean ocupado() { return fase == ESPERA; } String huella() { return fase + ""; } void fase(int n) { fase = n; reloj = 0; u.cambio(); }
    @Override void brillo(List<Cosa> l) { if (luces != null && fase == ACEPTADO) luces.pon(l, x + AN / 2f, y + AL / 2f, reloj); }
    /** Mientras sea verdadero, el tiempo para arrepentirse no corre. */ boolean tocando() { return false; }
    void respuesta(boolean si, String razon) { if (fase != ESPERA || llego) return; llego = true; dijo = si; this.razon = razon == null ? "" : razon; }
    void actualizar(float dt) {
        reloj += dt; tiembla = Math.max(0, tiembla - dt); if (fase == LISTO && tocando()) reloj = 0; if (fase == LISTO && reloj > DUDA) { llego = false; fase(ESPERA); u.pedir(pedido, datos()); }
        if (fase == ESPERA && llego && reloj > .5f) { llego = false; if (dijo) { razon = ""; fase(ACEPTADO); acepta(); u.saltos.contesta(this, true); } else { fase(NIEGA); rechaza(); u.saltos.contesta(this, false); } } if (fase == NIEGA && reloj > 3) vuelve();
        vive(dt); pasos = Math.min(3, pasos + dt * 60); while (pasos >= 1) { pasos--; materia.paso(); }
    }
    boolean no(String q) { return fase == NIEGA && razon.equals(q); }
    float sacude() { return tiembla > 0 ? (float) Math.sin(tiembla * 52) * 3 * Math.min(1, tiembla) : 0; }
    int en(int a, int b) { return a + r.nextInt(Math.max(1, b - a + 1)); }
    void echar(byte m, int x0, int y0, int x1, int y1, int n) { for (int k = 0; k < n; k++) materia.echar(en(x0, x1), en(y0, y1), m); }
    void todo(byte a, byte b) { materia.cambiar(a, b, 0, 0, AN - 1, AL - 1); } void todo(byte a, byte b, float parte) { materia.cambiar(a, b, parte, 0, 0, AN - 1, AL - 1); }
    /** Un dibujo de 16×16 puesto como materia quieta, de un solo color. */
    void sella(String s, int x, int y, byte m, int claro, int oscuro) { int[] q = u.clase.pintor.cuadro(s, 0); for (int i = 0; i < 256; i++) if (q[i] >>> 24 > 128) materia.pintar(x + i % 16, y + i / 16, m, (q[i] >> 8 & 255) > 120 ? claro : oscuro); }
    /** Caja de cualquier tamaño hecha de cajas de hasta 16, para que la textura no se estire. */
    static void pieza(Forma f, float x, float y, float z, float an, float al, float fo, Pintor.Tela t, boolean luz) { for (float j = 0; j < al; j += 16) for (float k = 0; k < fo; k += 16) for (float i = 0; i < an; i += 16) { int a = f.nv; f.caja(0, 0, 0, Math.min(16, an - i), Math.min(16, al - j), Math.min(16, fo - k), t, -1, luz); for (int n = a; n < f.nv; n++) { f.v[n * 9] += x + i; f.v[n * 9 + 1] += y + j; f.v[n * 9 + 2] += z + k; } } }
    void casillas(Lienzo l, int x, int y, int an, String[] dibujos, String[] nombres, boolean[] si) { int n = dibujos.length, paso = Math.min(44, an / n), lado = Math.min(30, paso - 1), x0 = x + (an - paso * n) / 2; for (int i = 0; i < n; i++) { int a = x0 + i * paso + (paso - lado) / 2; l.casilla(a, y, lado, lado, u.clase.panel); l.sprite(a + (lado - 16) / 2, y + (lado - 16) / 2, dibujos[i], 0); if (si[i]) l.borde(a - 1, y - 1, lado + 2, lado + 2, -1, -1); if (nombres != null) l.centrado(a + lado / 2, y + lado + 5, nombres[i], Interfaz.TINTA, false); u.zona("casilla", i, a, y, lado, lado + (nombres != null ? 14 : 0)); } }
    int dice(Lienzo l, int x, int y, int an, String t) { return u.parrafo(l, x + 1, y + 1, an - 4, t, Interfaz.TINTA); }
}

/** Gesto común «encender»: sostener el dedo junto a una mecha hasta que prende. Soltar antes la enfría. */
final class Mecha {
    float calor; private final float x, y, tarda; Mecha(float x, float y, float tarda) { this.x = x; this.y = y; this.tarda = tarda; }
    boolean cerca(float px, float py) { return Math.hypot(px - x, py - y) < 17; }
    /** Verdadero en el cuadro en que prende. */ boolean calienta(boolean toca, float dt) { float a = calor; calor = Math.max(0, Math.min(1, calor + (toca ? dt / tarda : -dt * .8f))); return a < 1 && calor >= 1; } void apaga() { calor = 0; }
}

/** Gesto común «marcar el pulso»: un latido que va y viene. Acertarle solo cambia cómo se ve; no premia ni castiga. */
final class Pulso {
    float t; private final float dura; Pulso(float dura) { this.dura = dura; } void anda(float dt) { t = (t + dt / dura) % 1; }
    /** De 0 a 1: qué tan cerca está el latido. */ float fuerza() { float d = Math.min(t, 1 - t) * 2; return Math.max(0, 1 - d * 1.6f); }
    void barra(Lienzo l, int x, int y, int an, int color) { l.barra(x, y, an, fuerza(), color); }
}
