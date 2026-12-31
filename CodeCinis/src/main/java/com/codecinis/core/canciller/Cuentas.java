package com.codecinis.core.canciller;

import com.codecinis.core.canciller.Acuerdo.*;
import java.io.*;
import java.util.*;

/**
 * Lo que el portador lleva escrito: sus tratos, el respaldo de cada aldea y lo que ya quedo dicho. Sin Minecraft. Se guarda entero,
 * de una vez y junto con su inventario, asi un pago y su marca no se separan nunca.
 */
public final class Cuentas {
    public static final int CERRADOS = 12, HECHOS = 64, INSISTE = Terminos.numero("insiste"), CORROBORA = Terminos.numero("corrobora"), REPARA = Terminos.numero("sin_firma");
    private static final int VERSION = 3, PARTES = 16;
    /** Que contesta la otra parte, y que falta. */
    public enum Dice { SI, POCO, CHOCA, CORROBORA, REPARA, LLENO, YA, SIN_PAGO, NO_HACE_FALTA, NO_HAY, OCUPADA }
    /** Algo que ya se resolvio y sirve para la proxima: que fue, como termino y con quien. */
    public record Precedente(int dia, String aldea, String nombre, String que, String como) { }

    public final List<Acuerdo> acuerdos = new ArrayList<>();
    public final List<Precedente> precedentes = new ArrayList<>();
    public final Map<String, Integer> respaldo = new LinkedHashMap<>();
    private final LinkedHashSet<String> hechos = new LinkedHashSet<>();
    /** Lo que vivio en cada aldea, del mas viejo al mas nuevo. */ private final LinkedHashMap<String, Parte> partes = new LinkedHashMap<>();
    /** De cuando el episodio iba con el jugador: espera a que el mundo lo adopte. */ public Puente viejo;
    public int siguiente = 1, visto = -1;
    /** Como lleva la clase. */ public Manera manera = new Manera();
    private boolean sucio;

    /** Quien vive de acuerdos sostiene uno mas. */
    public int caben(int rango) { return (rango >= 3 ? 3 : 1) + (es(Manera.Cual.ACUERDO) ? 1 : 0); }
    public boolean es(Manera.Cual c) { return manera.es == c; }
    public int corren() { int n = 0; for (Acuerdo a : acuerdos) if (a.corre()) n++; return n; }
    public Acuerdo de(int id) { for (Acuerdo a : acuerdos) if (a.id == id) return a; return null; }
    /** El que esta vivo con esa persona: el que corre o el que se esta conversando. */
    public Acuerdo con(UUID u) { Acuerdo r = null; for (Acuerdo a : acuerdos) if (!a.pueblo() && a.con.equals(u) && (a.corre() || a.abierto() || a.estado == Estado.RECHAZADO)) { if (a.corre()) return a; r = a; } return r; }
    /** El trato con esa aldea entera, el que corre o el que se conversa. Es con la aldea: sigue aunque cambie quien decide. */
    public Acuerdo pueblo(String aldea) { Acuerdo r = null; for (Acuerdo a : acuerdos) if (a.pueblo() && a.aldea.equals(aldea) && (a.corre() || a.abierto() || a.estado == Estado.RECHAZADO)) { if (a.corre()) return a; r = a; } return r; }
    /** Lo que falta reparar en esa aldea. A quien vive de acuerdos la falta lo sigue: se sabe en todas las que lo respaldan, y se repara en cualquiera. */
    public Acuerdo debe(String aldea) { Acuerdo r = null; for (Acuerdo a : acuerdos) if (a.estado == Estado.INCUMPLIDO) { if (a.aldea.equals(aldea)) return a; if (es(Manera.Cual.ACUERDO) && respaldo(aldea) > 0) r = a; } return r; }
    public boolean debe() { for (Acuerdo a : acuerdos) if (a.estado == Estado.INCUMPLIDO) return true; return false; }

    // ------------------------------------------------------------------ respaldo

    public int respaldo(String aldea) { return respaldo.getOrDefault(aldea, 0); }
    /** De 0 a 4: lo que se dice en vez del numero. */
    public static int grado(int respaldo) { return respaldo <= 0 ? 0 : respaldo < 15 ? 1 : respaldo < 40 ? 2 : respaldo < 75 ? 3 : 4; }
    /** Un mismo hecho mueve el respaldo una sola vez, aunque se repita. */
    public boolean suma(String aldea, String hecho, int cuanto) {
        if (!hechos.add(aldea + "#" + hecho)) return false; /* quien vive de enganar sube a la mitad */ if (cuanto > 0 && es(Manera.Cual.SENUELO)) cuanto = (cuanto + 1) / 2; while (hechos.size() > HECHOS) { Iterator<String> i = hechos.iterator(); i.next(); i.remove(); }
        respaldo.put(aldea, Math.max(0, Math.min(100, respaldo(aldea) + cuanto))); while (respaldo.size() > 24) { Iterator<String> i = respaldo.keySet().iterator(); i.next(); i.remove(); } sucio = true; return true;
    }
    /** El mejor respaldo que tiene en otra parte. */ public int fuera(String aldea) { int m = 0; for (var e : respaldo.entrySet()) if (!e.getKey().equals(aldea)) m = Math.max(m, e.getValue()); return m; }
    /** Con cuanto llega a pedir. Por quien vive de acuerdos responde la gente de otra aldea: la mitad de lo que alla se gano. */
    public int pesa(String aldea) { return es(Manera.Cual.ACUERDO) ? Math.max(respaldo(aldea), fuera(aldea) / 2) : respaldo(aldea); }
    public boolean gasta(String aldea, int cuanto) { if (respaldo(aldea) < cuanto) return false; respaldo.put(aldea, respaldo(aldea) - cuanto); sucio = true; return true; }

    // ------------------------------------------------------------------ conversar

    /**
     * Lo que contesta alguien. Con cero respaldo siempre hay una oferta que sirve.
     * @param recelo de 0 a 100, cuanto desconfia esa persona @param alguien si otra persona de la aldea responde por el portador
     */
    public Dice valora(String p, String d, String aldea, int recelo, int confianza, boolean alguien, boolean insiste, int rango) {
        if (corren() >= caben(rango)) return Dice.LLENO; if (recelo >= REPARA || debe(aldea) != null) return Dice.REPARA; if (recelo >= CORROBORA && !alguien && !(es(Manera.Cual.ACUERDO) && fuera(aldea) > 0)) return Dice.CORROBORA;
        // Pedir que vigile el mismo puesto que uno promete cubrir deja a los dos en un solo lugar.
        if (Terminos.pide(p).choca(d)) return Dice.CHOCA;
        int v = Terminos.da(d).vale() + grado(pesa(aldea)) / 2 + Math.max(0, confianza) / 30 + (insiste ? 1 : 0); return v >= Terminos.pide(p).pesa() ? Dice.SI : Dice.POCO;
    }
    /**
     * Lo que contesta quien decide por la aldea entera. Con cero respaldo siempre hay algo que sirve: ocuparse de lo que falta.
     * @param nivel de 0 a 3, como esta cada cosa @param falta la que mas falta, o -1 @param aprecio de -100 a 100 @param ocupada ya se comprometio con otro
     */
    public Dice valoraPueblo(String p, String d, String aldea, int[] nivel, int falta, int aprecio, boolean ocupada, boolean insiste, int rango) {
        if (corren() >= caben(rango)) return Dice.LLENO; if (debe(aldea) != null || aprecio <= -50) return Dice.REPARA; Terminos.Pide q = Terminos.pide(p); Terminos.Da x = Terminos.da(d); if (ocupada && q.cosa() >= 0) return Dice.OCUPADA;
        int pesa = q.pesa(); if (q.cosa() >= 0) { if (nivel[q.cosa()] >= 3) return Dice.NO_HACE_FALTA; /* lo que nadie echa de menos cuesta explicarlo */ if (nivel[q.cosa()] == 2 && q.cosa() != falta) pesa += 2; } if (q.hace().equals("provee") && nivel[1] < 2) return Dice.NO_HAY;
        int v = x.vale() + (x.hace().equals("vela") && nivel[3] <= 1 ? 1 : 0) + grado(pesa(aldea)) / 2 + Math.max(0, aprecio) / 30 + (insiste ? 1 : 0); return v >= pesa ? Dice.SI : Dice.POCO;
    }
    /** Un borrador nuevo con esa persona, o el que ya estaba. Nunca toca uno que ya rige. */
    public Acuerdo propone(String parte, UUID con, String nombre, String aldea, long lugar, String p, String d, int hoy, int plazo) {
        Acuerdo a = parte.equals("pueblo") ? pueblo(aldea) : con(con); if (a != null && a.corre()) return null; if (a == null) { a = new Acuerdo(siguiente++); acuerdos.add(a); } a.parte = parte; a.con = con; a.nombre = nombre; a.aldea = aldea; a.lugar = lugar; a.dia = hoy; a.edita(p, d, plazo); a.cosa = a.trae = -1; a.lleva = a.meta = a.garantia = 0; a.ofrece(); sucio = true; return a;
    }

    // ------------------------------------------------------------------ el tiempo

    /** Volvio al mundo. Lo que duro su ausencia no cuenta contra ningun plazo. */
    public void vuelve(int hoy) { int fuera = visto < 0 ? 0 : Math.max(0, hoy - visto); if (fuera > 0) { for (Acuerdo a : acuerdos) if (a.corre() || a.abierto()) a.vence += fuera; } mira(hoy); }
    /** Esta jugando ese dia. */
    public void mira(int hoy) { if (visto == hoy) return; visto = hoy; for (Acuerdo a : acuerdos) a.expira(hoy); ordena(); sucio = true; }
    /** Lo terminado pasa a precedente y deja su lugar. */
    public void ordena() {
        for (Iterator<Acuerdo> i = acuerdos.iterator(); i.hasNext();) { Acuerdo a = i.next(); /* un termino que ya no existe */ if (a.corre() && (Terminos.pide(a.pide) == null || Terminos.da(a.da) == null)) { a.estado = Estado.RESCINDIDO; a.causa = "termino"; } if (a.corre() || a.abierto() || a.estado == Estado.CUMPLIDO || (a.estado == Estado.RESCINDIDO || a.estado == Estado.CERRADO) && a.debeVolver()) continue; /* el del puente ya queda escrito como episodio */ if (!a.episodio() && (a.estado == Estado.CERRADO || a.estado == Estado.RESCINDIDO)) anota(new Precedente(a.dia, a.aldea, a.nombre, a.pide, (a.marcas & Acuerdo.REPARO) != 0 ? "reparado" : a.estado == Estado.CERRADO ? "cumplido" : a.causa.isEmpty() ? "avisado" : "imposible")); i.remove(); sucio = true; }
    }
    public void anota(Precedente p) { precedentes.add(0, p); while (precedentes.size() > CERRADOS) precedentes.remove(precedentes.size() - 1); sucio = true; }

    // ------------------------------------------------------------------ el puente y la posta

    /** Su parte en esa aldea, o nulo si nunca supo nada. */
    public Parte parteSi(String aldea) { return partes.get(aldea); }
    /** La misma, y si no habia empieza. Las mas viejas ya cerradas dejan su lugar. */
    public Parte parte(String aldea) { Parte q = partes.get(aldea); if (q != null) return q; q = new Parte(aldea); partes.put(aldea, q); for (var i = partes.values().iterator(); partes.size() > PARTES && i.hasNext();) { Parte x = i.next(); if (x != q && x.fase == Puente.Fase.CERRADO) i.remove(); } sucio = true; return q; }
    public Collection<Parte> partes() { return Collections.unmodifiableCollection(partes.values()); }
    /** La que se cuenta: la de esta aldea, o la ultima que siga abierta, o la ultima. */
    public Parte cuenta(String aqui) { Parte q = partes.get(aqui); if (q != null) return q; Parte u = null; for (Parte x : partes.values()) if (u == null || x.fase != Puente.Fase.CERRADO || u.fase == Puente.Fase.CERRADO) u = x; return u; }
    /** Volvieron los remedios: lo ya resuelto lo dice. */
    public boolean corrige(String aldea) { for (int i = 0; i < precedentes.size(); i++) { Precedente p = precedentes.get(i); if (p.aldea.equals(aldea) && p.que.startsWith("puente_") && p.como.startsWith("perdida_")) { precedentes.set(i, new Precedente(p.dia, p.aldea, p.nombre, p.que, "recuperada_" + p.como.substring(8))); sucio = true; return true; } } return false; }

    public void cambio() { sucio = true; }
    public boolean toma() { boolean s = sucio; sucio = false; return s; }

    // ------------------------------------------------------------------ guardar

    public byte[] escribe() {
        try { var b = new ByteArrayOutputStream(); var o = new DataOutputStream(b); o.writeByte(VERSION); o.writeShort(siguiente); o.writeInt(visto); o.writeByte(acuerdos.size()); for (Acuerdo a : acuerdos) a.escribe(o);
            o.writeByte(precedentes.size()); for (Precedente p : precedentes) { o.writeInt(p.dia); o.writeUTF(p.aldea); o.writeUTF(p.nombre); o.writeUTF(p.que); o.writeUTF(p.como); } o.writeByte(respaldo.size()); for (var e : respaldo.entrySet()) { o.writeUTF(e.getKey()); o.writeByte(e.getValue()); } o.writeByte(hechos.size()); for (String h : hechos) o.writeUTF(h);
            o.writeByte(partes.size()); for (Parte q : partes.values()) q.escribe(o); manera.escribe(o); return b.toByteArray(); } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    /** Vacio o roto: cuentas nuevas. Una version mas nueva devuelve nulo: no se toca. */
    public static Cuentas lee(byte[] b) {
        Cuentas c = new Cuentas(); if (b.length == 0) return c;
        try { var i = new DataInputStream(new ByteArrayInputStream(b)); int version = i.readByte(); if (version > VERSION) return null; c.siguiente = i.readUnsignedShort(); c.visto = i.readInt(); for (int n = i.readUnsignedByte(); n > 0; n--) c.acuerdos.add(Acuerdo.lee(i, version));
            for (int n = i.readUnsignedByte(); n > 0; n--) c.precedentes.add(new Precedente(i.readInt(), i.readUTF(), i.readUTF(), i.readUTF(), i.readUTF())); for (int n = i.readUnsignedByte(); n > 0; n--) c.respaldo.put(i.readUTF(), (int) i.readByte()); for (int n = i.readUnsignedByte(); n > 0; n--) c.hechos.add(i.readUTF()); if (version > 1) { for (int n = i.readUnsignedByte(); n > 0; n--) { Parte q = Parte.lee(i); c.partes.put(q.aldea, q); } if (version > 2) c.manera = Manera.lee(i); } else if (i.readBoolean()) { Parte q = new Parte(""); Puente z = Puente.leeViejo(i, q); Parte w = c.parte(z.aldea); w.sabe = q.sabe; w.marcas = q.marcas; w.acuerdo = q.acuerdo; w.ve(z); c.viejo = z; } return c; } catch (IOException | RuntimeException e) { return c; }
    }
}
