package com.codecinis.core.aldeas;

import java.util.*;

/** Una persona de una aldea, sin nada del juego adentro. Casi todo sale de su semilla; se guarda solo lo que la vida le cambio. */
public final class Alguien {
    static final int JUGADORES = 4, RECUERDA = 9;
    public final UUID id; public final long semilla; public final Rasgo uno, otro;
    public String nombre = "", oficio = ""; public Rol rol; public int edad, animo, pena; /** Dias que le quedan enferma. */ public int enferma; public long cama = Long.MIN_VALUE; public UUID pareja, maestro;
    public final List<UUID> familia = new ArrayList<>(); public final List<Suceso> pasado = new ArrayList<>(); public final Map<UUID, Trato> hacia = new LinkedHashMap<>();
    /** Lo que quiere pedir hoy, o vacio; y el ultimo dia que se la vio. */ public String pide = ""; public int visto; public boolean mujer; /** Nacio en la aldea por su cuenta: crece en semanas. A quien crio un jugador no se le cambia el paso. */ public boolean lento;

    public Alguien(UUID id) {
        this.id = id; semilla = id.getMostSignificantBits() ^ id.getLeastSignificantBits(); Random r = new Random(semilla * 0x9E3779B97F4A7C15L + 5); Rasgo[] q = Rasgo.values(); uno = q[r.nextInt(q.length)]; Rasgo b; do b = q[r.nextInt(q.length)]; while (Rasgo.choca(uno, b)); otro = b;
        int k = r.nextInt(100); edad = k < 34 ? 18 + r.nextInt(12) : k < 72 ? 30 + r.nextInt(16) : k < 92 ? 46 + r.nextInt(16) : 62 + r.nextInt(18); animo = base();
    }
    /** Un numero suyo para cada cosa, siempre el mismo. */ public int suyo(int cual, int cuantos) { long x = semilla + cual * 0x632BE59BD9B4E019L; x ^= x >>> 32; x *= 0xD6E8FEB86659FD93L; x ^= x >>> 32; return (int) Math.floorMod(x, (long) cuantos); }
    public boolean es(Rasgo r) { return uno == r || otro == r; }
    public boolean chico() { return edad < 18; } public boolean mayor() { return edad >= 62; }
    /** Donde descansa su animo cuando no pasa nada. */ public int base() { return uno.base + otro.base + suyo(7, 15) - 7; }
    public boolean tiene(String clave) { for (Suceso s : pasado) if (s.clave().equals(clave)) return true; return false; }
    public String dato(String clave) { for (Suceso s : pasado) if (s.clave().equals(clave)) return s.dato(); return ""; }
    /** Suma algo a su historia. Cabe poco: lo mas liviano y viejo se va, pero no de donde vino ni a quien perdio. */
    public void vive(String clave, String dato, int dia, int peso) { pasado.removeIf(s -> s.clave().equals(clave) && s.dato().equals(dato)); pasado.add(new Suceso(clave, dato, dia, peso)); if (pasado.size() > RECUERDA) { Suceso sale = null; for (Suceso s : pasado) if (s.peso() < 8 && s.dia() != dia && (sale == null || s.peso() < sale.peso() || s.peso() == sale.peso() && s.dia() < sale.dia())) sale = s; pasado.remove(sale == null ? pasado.get(0) : sale); } }
    /** Lo mas pesado primero; a igual peso, lo ultimo. */ public List<Suceso> porPeso() { List<Suceso> l = new ArrayList<>(pasado); l.sort(Comparator.comparingInt((Suceso s) -> -s.peso()).thenComparingInt(s -> -s.dia())); return l; }
    public void siente(int cuanto) { animo = Math.max(-100, Math.min(100, animo + cuanto)); }
    public Trato trato(UUID jugador) { return hacia.get(jugador); }
    Trato hazTrato(UUID jugador) { Trato t = hacia.get(jugador); if (t == null) { if (hacia.size() >= JUGADORES) { UUID sale = null; for (var e : hacia.entrySet()) if (sale == null || Math.abs(e.getValue().siente()) < Math.abs(hacia.get(sale).siente())) sale = e.getKey(); hacia.remove(sale); } hacia.put(jugador, t = new Trato()); } return t; }
    public int siente(UUID jugador) { Trato t = hacia.get(jugador); return t == null ? 0 : t.siente(); }
    /** Todavia le duele: se aparta. */ public boolean aparta(UUID jugador) { Trato t = hacia.get(jugador); return t != null && t.agravio > (es(Rasgo.MIEDOSA) ? 60 : es(Rasgo.TERCA) || es(Rasgo.ORGULLOSA) ? 115 : 95); }
}
