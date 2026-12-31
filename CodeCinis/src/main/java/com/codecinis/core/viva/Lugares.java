package com.codecinis.core.viva;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * Los lugares que una clase recuerda de un jugador: sellos, sitios quemados, escondrijos. Hasta {@value #TOPE}. Sin Minecraft.
 * Si no cabe otro, {@link #pone} dice que no: nunca olvida uno por su cuenta.
 */
public final class Lugares {
    public static final int TOPE = 16;
    private static final byte VERSION = 1;
    private static final int UNO = 8 + 4 + 1 + 1 + 4;

    /** @param pos {@code BlockPos.asLong()}  @param mundo {@link #mundo}  @param tipo y dato de 0 a 255  @param hora en segundos de juego */
    public record Lugar(long pos, int mundo, int tipo, int dato, int hora) { }

    private final List<Lugar> todos = new ArrayList<>(4);
    private boolean sucio;

    /** El número de una dimensión, por su nombre. */
    public static int mundo(String nombre) { return nombre.hashCode(); }

    public List<Lugar> todos() { return List.copyOf(todos); }
    public boolean vacio() { return todos.isEmpty(); }

    public List<Lugar> de(int tipo) {
        List<Lugar> l = new ArrayList<>(4);
        for (Lugar x : todos) if (x.tipo == tipo) l.add(x);
        return l;
    }

    public Lugar en(long pos, int mundo) {
        for (Lugar x : todos) if (x.pos == pos && x.mundo == mundo) return x;
        return null;
    }

    /** Anota un lugar, o cambia el que ya estaba ahí. Falso si no cabe. */
    public boolean pone(Lugar n) {
        Lugar v = en(n.pos, n.mundo);
        if (v == null && todos.size() >= TOPE) return false;
        if (n.equals(v)) return true;
        todos.remove(v);
        todos.add(new Lugar(n.pos, n.mundo, n.tipo & 255, n.dato & 255, n.hora));
        return sucio = true;
    }

    public boolean quita(Lugar x) { return todos.remove(x) && (sucio = true); }

    /** Al preguntarlo se da por guardado. */
    public boolean sucio() {
        boolean s = sucio;
        sucio = false;
        return s;
    }

    public byte[] escribe() {
        ByteBuffer b = ByteBuffer.allocate(2 + todos.size() * UNO).put(VERSION).put((byte) todos.size());
        for (Lugar x : todos) b.putLong(x.pos).putInt(x.mundo).put((byte) x.tipo).put((byte) x.dato).putInt(x.hora);
        return b.array();
    }

    /** Lo dañado o de otra versión se ignora desde donde falla. */
    public static Lugares lee(byte[] a) {
        Lugares l = new Lugares();
        if (a == null || a.length < 2 || a[0] != VERSION) return l;
        ByteBuffer b = ByteBuffer.wrap(a, 2, a.length - 2);
        for (int i = 0; i < Math.min(TOPE, a[1]) && b.remaining() >= UNO; i++) l.todos.add(new Lugar(b.getLong(), b.getInt(), b.get() & 255, b.get() & 255, b.getInt()));
        return l;
    }
}
