package com.codecinis.core.carga;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Lo que carga un jugador. Es una sola y es suya, tenga la clase que tenga: la clase cambia la manera de guardar, nunca lo
 * guardado. Lo que no calza al cambiar queda «pendiente», de donde solo se puede sacar. Nunca va a la tumba.
 */
public final class Carga {
    /** Montones por rango del libro. Sin clase, el primero. */
    public static final int[] ESPACIO = {18, 27, 36, 45, 54};
    /** Lo más que pesa guardada la carga de un jugador. */
    public static final int BYTES = 65536;
    /** Montones distintos que se pueden adoptar de mochilas anteriores antes de tener que vaciar. */
    public static final int FILAS = 256;
    private static final int VERSION = 1, SECCIONES = 8;

    private final List<Seccion> secciones = new ArrayList<>();
    private final List<Seccion.Fila> pendiente = new ArrayList<>();
    private int vuelta, bytes;

    public Carga(int[] modos, int rango) {
        reparte(modos, ESPACIO[rango]);
    }

    /** Partes iguales; lo que sobra va a la primera. */
    private void reparte(int[] modos, int espacio) {
        if (modos.length == 0 || modos.length > SECCIONES) throw new IllegalArgumentException("secciones");
        int cada = espacio / modos.length, sobra = espacio - cada * modos.length;
        secciones.clear();
        for (int i = 0; i < modos.length; i++) secciones.add(new Seccion(modos[i], cada + (i == 0 ? sobra : 0)));
    }

    /** Sube con cada cambio. El pedido de la pantalla trae la que vio: si ya no es la misma se rechaza, y nada se hace dos veces. */
    public int vuelta() {
        return vuelta;
    }

    public List<Seccion> secciones() {
        return Collections.unmodifiableList(secciones);
    }

    public int espacio() {
        int n = 0;
        for (Seccion s : secciones) n += s.espacio;
        return n;
    }

    /** Mete en una sección. Devuelve cuántas entraron; el resto sigue en la mano. Con algo pendiente no recibe. */
    public int mete(int vista, int seccion, Cosa c, int n) {
        if (vista != vuelta || seccion < 0 || seccion >= secciones.size() || c == null || !c.entra() || n <= 0 || !pendiente.isEmpty()) return 0;
        n = Math.min(n, secciones.get(seccion).caben(c));
        int libres = (BYTES - bytes) / (c.bytes + 8);
        n = Math.min(n, libres * c.tope);
        if (n <= 0) return 0;
        secciones.get(seccion).mete(c, n);
        cambio();
        return n;
    }

    /** Primero donde ya haya de esa cosa y, si no, donde quepa. */
    public int meteDonde(Cosa c, int n) {
        int van = 0;
        for (int paso = 0; paso < 2 && c != null; paso++) for (int i = 0; i < secciones.size() && van < n; i++)
            if (paso == 1 || secciones.get(i).hay(c.clave) > 0) van += mete(vuelta, i, c, n - van);
        return van;
    }

    /** Lo del suelo entra solo si ya se lleva de eso: nunca se llena de cosas que el jugador no eligió. */
    public int junta(Cosa c, int n) {
        return c != null && hay(c.clave) > 0 ? meteDonde(c, n) : 0;
    }

    public int saca(int vista, int seccion, String clave, int n) {
        if (vista != vuelta || seccion < 0 || seccion >= secciones.size() || clave == null || n <= 0) return 0;
        int e = Seccion.quita(secciones.get(seccion).filas, clave, n);
        if (e > 0) cambio();
        return e;
    }

    public int sacaPendiente(int vista, String clave, int n) {
        if (vista != vuelta || clave == null || n <= 0) return 0;
        int e = Seccion.quita(pendiente, clave, n);
        if (e > 0) cambio();
        return e;
    }

    public int hay(String clave) {
        int n = pendiente(clave);
        for (Seccion s : secciones) n += s.hay(clave);
        return n;
    }

    /** Cuántas hay pendientes de esa cosa, o de todas con nulo. */
    public int pendiente(String clave) {
        int n = 0;
        for (Seccion.Fila f : pendiente) if (clave == null || f.cosa.clave.equals(clave)) n += f.cuantas;
        return n;
    }

    /** Cambia la manera de guardar o el rango. Acomoda todo de nuevo; lo que no calza queda pendiente. Nada sale de aquí. */
    public void cambia(int[] modos, int rango) {
        List<Seccion.Fila> todo = new ArrayList<>(pendiente);
        for (Seccion s : secciones) todo.addAll(s.filas);
        reparte(modos, ESPACIO[rango]);
        pendiente.clear();
        for (Seccion.Fila f : todo) coloca(f.cosa, f.cuantas);
        cambio();
    }

    private void coloca(Cosa c, int n) {
        for (int i = 0; i < secciones.size() && n > 0; i++) n -= secciones.get(i).mete(c, n);
        if (n <= 0) return;
        for (Seccion.Fila f : pendiente) if (f.cosa.clave.equals(c.clave)) {
            f.cuantas += n;
            return;
        }
        pendiente.add(new Seccion.Fila(c, n));
    }

    /** Vuelve a meter lo pendiente donde ya quepa. */
    public void acomoda() {
        List<Seccion.Fila> p = new ArrayList<>(pendiente);
        pendiente.clear();
        for (Seccion.Fila f : p) coloca(f.cosa, f.cuantas);
        cambio();
    }

    /** Recibe de una vez el contenido de una mochila anterior. O entra todo o no entra nada, y entonces la mochila queda como estaba. */
    public boolean adopta(List<Cosa> cosas, int[] cuantas) {
        if (cosas.size() != cuantas.length || !pendiente.isEmpty()) return false;
        long b = bytes;
        int m = 0;
        for (int i = 0; i < cuantas.length; i++) {
            Cosa c = cosas.get(i);
            if (c == null || !c.entra() || cuantas[i] <= 0) return false;
            m += c.montones(cuantas[i]);
            b += (long) c.montones(cuantas[i]) * (c.bytes + 8);
        }
        if (m > FILAS || b > BYTES) return false;
        for (int i = 0; i < cuantas.length; i++) coloca(cosas.get(i), cuantas[i]);
        cambio();
        return true;
    }

    public int cuantasPendientes() { return pendiente.size(); }
    public Cosa cosaPendiente(int i) { return pendiente.get(i).cosa; }
    public int cuantasPendiente(int i) { return pendiente.get(i).cuantas; }
    /** Junta los restos y ordena cada sección. No mueve nada de una sección a otra. */
    public void ordena(java.util.Comparator<String> como) {
        for (Seccion s : secciones) { List<Seccion.Fila> l = new ArrayList<>(s.filas); l.sort((a, b) -> como.compare(a.cosa.clave, b.cosa.clave)); s.filas.clear(); for (Seccion.Fila f : l) { int van = s.mete(f.cosa, f.cuantas); if (van < f.cuantas) pendiente.add(new Seccion.Fila(f.cosa, f.cuantas - van)); } }
        cambio();
    }

    private void cambio() {
        vuelta++;
        bytes = 0;
        for (Seccion s : secciones) for (Seccion.Fila f : s.filas) bytes += f.cosa.montones(f.cuantas) * (f.cosa.bytes + 8);
        for (Seccion.Fila f : pendiente) bytes += f.cosa.montones(f.cuantas) * (f.cosa.bytes + 8);
    }

    public int bytes() {
        return bytes;
    }

    // ---------------------------------------------------------------- guardar

    public byte[] guarda() {
        try {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            DataOutputStream d = new DataOutputStream(b);
            d.writeByte(VERSION);
            d.writeInt(vuelta);
            d.writeByte(secciones.size());
            for (Seccion s : secciones) {
                d.writeByte(s.modo);
                d.writeByte(s.espacio);
                filas(d, s.filas);
            }
            filas(d, pendiente);
            return b.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void filas(DataOutputStream d, List<Seccion.Fila> l) throws IOException {
        d.writeShort(l.size());
        for (Seccion.Fila f : l) {
            d.writeUTF(f.cosa.clave);
            d.writeByte(f.cosa.tope);
            d.writeShort(f.cosa.bytes);
            d.writeInt(f.cuantas);
        }
    }

    /** Nulo si los datos están dañados: quien llama conserva los bytes aparte y avisa. Nunca los borra ni los reemplaza por una carga vacía. */
    public static Carga lee(byte[] b) {
        if (b == null) return null;
        try {
            DataInputStream d = new DataInputStream(new ByteArrayInputStream(b));
            if (d.readByte() != VERSION) return null;
            int v = d.readInt(), n = d.readByte(), total = 0;
            if (n < 1 || n > SECCIONES) return null;
            Carga c = new Carga(new int[n], 0);
            c.secciones.clear();
            for (int i = 0; i < n; i++) {
                int m = d.readByte(), e = d.readByte();
                total += e;
                if (m < 0 || m > Seccion.GRANEL || e < 0 || total > ESPACIO[ESPACIO.length - 1]) return null;
                Seccion s = new Seccion(m, e);
                if (!filas(d, s.filas)) return null;
                while (s.filas.size() > s.topeDeFilas()) c.pendiente.add(s.filas.remove(s.filas.size() - 1));
                c.secciones.add(s);
            }
            if (!filas(d, c.pendiente) || d.available() > 0) return null;
            c.cambio();
            c.vuelta = v;
            return c;
        } catch (IOException e) {
            return null;
        }
    }

    private static boolean filas(DataInputStream d, List<Seccion.Fila> l) throws IOException {
        int n = d.readShort();
        if (n < 0 || n > FILAS + 64) return false;
        for (int i = 0; i < n; i++) {
            Cosa c = new Cosa(d.readUTF(), d.readByte(), d.readShort(), false);
            int k = d.readInt();
            if (!c.entra() || k < 1 || k > (FILAS + 64) * 64) return false;
            l.add(new Seccion.Fila(c, k));
        }
        return true;
    }
}
