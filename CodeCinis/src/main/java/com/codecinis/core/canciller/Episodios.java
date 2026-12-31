package com.codecinis.core.canciller;

import com.codecinis.core.canciller.Puente.*;
import java.io.*;
import java.util.*;

/** Los episodios del mundo, uno por aldea. Sin Minecraft. Que haya varios jugadores en la misma aldea no arma otro. */
public final class Episodios {
    private static final int VERSION = 2;
    private final Map<String, Puente> son = new LinkedHashMap<>();

    /** Una aldea se ocupa de una cosa por vez, aunque se la pidan dos. */
    public record Ocupa(UUID quien, int hasta) { } private final Map<String, Ocupa> ocupadas = new LinkedHashMap<>();
    public boolean ocupada(String aldea, UUID quien, int hoy) { Ocupa o = ocupadas.get(aldea); return o != null && !o.quien.equals(quien) && o.hasta > hoy; }
    public void ocupa(String aldea, UUID quien, int hasta) { ocupadas.put(aldea, new Ocupa(quien, hasta)); }
    public boolean desocupa(String aldea, UUID quien) { Ocupa o = ocupadas.get(aldea); return o != null && o.quien.equals(quien) && ocupadas.remove(aldea) != null; }

    public Puente de(String aldea) { return aldea == null ? null : son.get(aldea); }
    public Collection<Puente> todos() { return Collections.unmodifiableCollection(son.values()); }
    /** Cabe otro ahi: nunca hubo, o hubo y nadie se entero. */
    public boolean cabe(String aldea, int hoy) { Puente z = son.get(aldea); return z == null || z.puedeRepetir(hoy); }
    public boolean nace(Puente z, int hoy) { if (z.aldea.isEmpty() || !cabe(z.aldea, hoy)) return false; son.put(z.aldea, z); return true; }
    /** Uno que venia guardado con un jugador. Si la aldea ya tiene el suyo, manda el de la aldea. */
    public boolean adopta(Puente z, UUID quien) { z.esDe(quien); if (z.aldea.isEmpty() || son.containsKey(z.aldea)) return false; son.put(z.aldea, z); return true; }

    public byte[] escribe() { try { var b = new ByteArrayOutputStream(); var o = new DataOutputStream(b); o.writeByte(VERSION); o.writeInt(son.size()); for (Puente z : son.values()) z.escribe(o); o.writeInt(ocupadas.size()); for (var e : ocupadas.entrySet()) { o.writeUTF(e.getKey()); o.writeLong(e.getValue().quien.getMostSignificantBits()); o.writeLong(e.getValue().quien.getLeastSignificantBits()); o.writeInt(e.getValue().hasta); } return b.toByteArray(); } catch (IOException e) { throw new UncheckedIOException(e); } }
    /** Vacio: ninguno. Roto: lo que se alcanzo a leer. Una version mas nueva devuelve nulo: no se toca. */
    public static Episodios lee(byte[] b) { Episodios e = new Episodios(); if (b.length == 0) return e; try { var i = new DataInputStream(new ByteArrayInputStream(b)); int version = i.readByte(); if (version > VERSION) return null; for (int n = i.readInt(); n > 0; n--) { Puente z = Puente.lee(i); e.son.put(z.aldea, z); } if (version > 1) for (int n = i.readInt(); n > 0; n--) { String k = i.readUTF(); e.ocupadas.put(k, new Ocupa(new UUID(i.readLong(), i.readLong()), i.readInt())); } } catch (IOException | RuntimeException x) { /* queda lo leido */ } return e; }
}
