package com.codecinis.core.canciller;

import java.io.*;
import java.util.*;

/**
 * El puente y la posta: una carga que tiene que salir, un paso que no puede quedar solo y un aviso que puede ser viejo. Sin
 * Minecraft. Es de la aldea y pasa una sola vez: aqui esta lo que ocurre, que pide la jefa para aceptar, quien prometio y como termina
 * cada cosa por separado. Lo que cada uno alcanzo a saber y lo que ya recibio va en su {@link Parte}.
 */
public final class Puente {
    /** El orden se guarda. */
    public enum Fase { ESPERA, CAMINO, RESUELTO, CERRADO, AJENO }
    public enum Salida { NINGUNA, ESCOLTA, RELEVA, RETIRA }
    public enum Entrega { PENDIENTE, LLEGO, TARDE, PERDIDA, RECUPERADA }
    public enum Paso { PENDIENTE, TENIDO, PASARON, NADIE }
    public enum Promesa { NINGUNA, CUMPLIDA, AVISADA, ROTA }
    /** Lo que la jefa responde a cada idea. */
    public enum Falta { NADA, RESERVA, YA }
    /** Indicios. Los dos primeros nacen del mismo aviso: valen por uno. */
    public static final int MENSAJERO = 1, ECO = 2, GUARDIA = 4, HUELLA_PUENTE = 8, HUELLA_SENDERO = 16, VISTOS = 32;
    /** Lo que ya ocurrio en la escena, una sola vez: nacieron los que vienen, y la carga ya iba de salida. */
    public static final int BULTO = 16, VUELTA = 32;
    /** {@code JUNTA}: hasta cuando otro puede sumarse. */
    public static final int DURA = 240, JUNTA = 60;
    /** Lo que alguien prometio, y cuanto lleva lejos de eso. Lo de uno no toca lo de otro. */
    public static final class Mano { public Promesa promesa = Promesa.NINGUNA; public int lejos; }

    public String aldea = "", mundo = "";
    /** Por donde vienen de verdad. No se le manda a nadie hasta que se vea. */
    public boolean porPuente, agua, reserva;
    /** Alguien alcanzo a preguntar o a mirar. */ public boolean supieron;
    public Fase fase = Fase.ESPERA; public Salida salida = Salida.NINGUNA; public Entrega entrega = Entrega.PENDIENTE; public Paso paso = Paso.PENDIENTE;
    public final Map<UUID, Mano> manos = new LinkedHashMap<>();
    public UUID jefa = NADIE, guardia = NADIE, viajera = NADIE, mensajero = NADIE, reten = NADIE, mula = NADIE;
    public long campana, puente, sendero, posta, bulto;
    /** {@code vueltas}: en cuantos dias distintos alguien volvio a mirar; {@code ultimo}, el ultimo de ellos. */
    public int dia, marcas, seg, toca, vueltas, ultimo;
    private static final UUID NADIE = new UUID(0, 0);

    // ------------------------------------------------------------------ lo que se sabe

    /** Lo que ese indicio dice: verdadero, por el puente. El aviso apunta siempre al puente, este viejo o no; lo visto en el suelo dice la verdad de hoy. */
    public boolean apunta(int indicio) { return switch (indicio) { case MENSAJERO, ECO -> true; default -> porPuente; }; }
    /** Cuantas fuentes que no se copian apuntan a cada lado: {puente, sendero}. */
    public int[] fuentes(int sabe) {
        int[] n = new int[2]; if ((sabe & (MENSAJERO | ECO)) != 0) n[0]++; for (int i : new int[] {GUARDIA, HUELLA_PUENTE, HUELLA_SENDERO, VISTOS}) if ((sabe & i) != 0) n[apunta(i) ? 0 : 1]++; return n;
    }
    /** Que tan claro esta, sin decir cual es la verdad: 0 nada, 1 un solo aviso, 2 se contradicen, 3 dos que calzan. */
    public int claro(int sabe) { int[] n = fuentes(sabe); int a = Math.max(n[0], n[1]), b = Math.min(n[0], n[1]); return a == 0 ? 0 : b > 0 && a - b < 2 ? 2 : a >= 2 ? 3 : 1; }

    // ------------------------------------------------------------------ decidir

    /** La jefa no acepta dejar solo ninguno de los dos lados: escoltar pide a alguien que mire el otro, o dos fuentes que digan que nadie viene por ahi. Se le cree a quien habla por lo que esa persona averiguo. */
    public Falta pide(Salida s, int sabe) {
        if (fase != Fase.ESPERA || salida != Salida.NINGUNA) return Falta.YA; if (s == Salida.ESCOLTA && !reserva && !(claro(sabe) == 3 && fuentes(sabe)[0] > fuentes(sabe)[1])) return Falta.RESERVA; return Falta.NADA;
    }
    /** Quien firma primero decide por donde sigue. */
    public boolean parte(Salida s, UUID quien, int sabe) { if (s == Salida.NINGUNA || pide(s, sabe) != Falta.NADA) return false; salida = s; fase = Fase.CAMINO; seg = 0; manos.put(quien, new Mano()); return true; }
    /** Otro puede prometer lo mismo mientras todavia sirva de algo. */
    public boolean cabeOtro(UUID quien) { return fase == Fase.CAMINO && salida != Salida.RETIRA && salida != Salida.NINGUNA && seg < JUNTA && paso == Paso.PENDIENTE && !manos.containsKey(quien); }
    public boolean suma(UUID quien) { if (!cabeOtro(quien)) return false; manos.put(quien, new Mano()); return true; }
    public Promesa promesa(UUID quien) { Mano m = manos.get(quien); return m == null ? Promesa.NINGUNA : m.promesa; }
    /** Alguien sigue ahi, o cumplio. Quien se fue sin decir nada no cuenta como aviso: la guardia no lo sabe. */
    public boolean confian() { for (Mano m : manos.values()) if (m.promesa != Promesa.AVISADA) return true; return false; }
    public boolean cumplio() { for (Mano m : manos.values()) if (m.promesa == Promesa.CUMPLIDA) return true; return false; }

    // ------------------------------------------------------------------ mientras pasa

    public boolean llega() { if (fase != Fase.CAMINO || salida == Salida.RETIRA || entrega != Entrega.PENDIENTE) return false; entrega = Entrega.LLEGO; return true; }
    /** Los que vienen se quedaron tres segundos encima de la carga. */
    public boolean alcanzan() { if (fase != Fase.CAMINO || entrega != Entrega.PENDIENTE || ++toca < 3) return false; entrega = Entrega.PERDIDA; return true; }
    public boolean entran() { if (fase != Fase.CAMINO || paso != Paso.PENDIENTE) return false; paso = Paso.PASARON; return true; }
    public boolean frenan() { if (fase != Fase.CAMINO || paso != Paso.PENDIENTE) return false; paso = Paso.TENIDO; return true; }
    /** Lejos de lo que dijo que cuidaria. Un aviso a los diez segundos; a los treinta, lo dejo. Devuelve 1 al avisar y 2 al romper. */
    public int seAleja(UUID quien, boolean lejosAhora) { Mano m = manos.get(quien); if (m == null || fase != Fase.CAMINO || m.promesa != Promesa.NINGUNA || salida == Salida.RETIRA) return 0; if (!lejosAhora) { m.lejos = Math.max(0, m.lejos - 1); return 0; } m.lejos++; if (m.lejos == 10) return 1; if (m.lejos < 30) return 0; m.promesa = Promesa.ROTA; return 2; }
    public boolean avisa(UUID quien) { Mano m = manos.get(quien); if (m == null || fase != Fase.CAMINO || m.promesa != Promesa.NINGUNA || salida == Salida.RETIRA) return false; m.promesa = Promesa.AVISADA; return true; }
    /** Sin tiempo infinito: a los cuatro minutos lo que falte se resuelve como este. */
    public boolean termina() {
        if (fase != Fase.CAMINO) return false; boolean fin = seg >= DURA; if (!fin && (paso == Paso.PENDIENTE || entrega == Entrega.PENDIENTE && salida != Salida.RETIRA)) return false;
        if (paso == Paso.PENDIENTE) paso = Paso.NADIE; if (entrega == Entrega.PENDIENTE) entrega = Entrega.TARDE; if (salida != Salida.RETIRA) for (Mano m : manos.values()) if (m.promesa == Promesa.NINGUNA) m.promesa = Promesa.CUMPLIDA; fase = Fase.RESUELTO; return true;
    }
    /** Nadie acepto nada: la aldea decide sola y guarda la carga. */
    public boolean pasoElDia(int hoy) { if (fase != Fase.ESPERA || hoy <= dia) return false; fase = Fase.AJENO; entrega = Entrega.TARDE; dia = hoy; return true; }
    public boolean recupera() { if (fase != Fase.RESUELTO || entrega != Entrega.PERDIDA) return false; entrega = Entrega.RECUPERADA; return true; }
    /** Alguien volvio a mirar ese dia. */
    public void miraron(int hoy) { if (fase == Fase.RESUELTO && hoy > dia && hoy != ultimo) { ultimo = hoy; vueltas++; } }
    /** Lo que quedo se ve tres dias de los que alguien vuelve, no tres dias cualquiera. Lo que nadie tomo, uno. */
    public boolean cierra(int hoy) { if (fase == Fase.AJENO ? hoy <= dia + 1 : fase != Fase.RESUELTO || hoy <= dia || vueltas < 4 && hoy <= dia + 20) return false; fase = Fase.CERRADO; return true; }
    /** Pasa una vez por aldea. Solo si nadie llego a enterarse vuelve a pasar, y no enseguida. */
    public boolean puedeRepetir(int hoy) { return fase == Fase.CERRADO && salida == Salida.NINGUNA && !supieron && hoy >= dia + 5; }
    public boolean toma(int m) { if ((marcas & m) != 0) return false; marcas |= m; return true; }

    /** Lo que se ve al volver, sin decir por que. */
    public List<String> seVe() {
        List<String> l = new ArrayList<>(); if (fase != Fase.RESUELTO && fase != Fase.AJENO) return l;
        l.add(switch (entrega) { case LLEGO, RECUPERADA -> "remedios"; case PERDIDA -> "sin_carga"; default -> "carga_guardada"; });
        l.add(paso == Paso.PASARON ? "paso_solo" : salida == Salida.RELEVA && cumplio() ? "dos_en_el_paso" : "uno_en_el_paso"); return l;
    }

    void escribe(DataOutputStream o) throws IOException {
        o.writeUTF(aldea); o.writeUTF(mundo); o.writeBoolean(porPuente); o.writeBoolean(agua); o.writeBoolean(reserva); o.writeBoolean(supieron); for (Enum<?> e : new Enum<?>[] {fase, salida, entrega, paso}) o.writeByte(e.ordinal()); for (UUID u : new UUID[] {jefa, guardia, viajera, mensajero, reten, mula}) pon(o, u);
        for (long v : new long[] {campana, puente, sendero, posta, bulto}) o.writeLong(v); for (int v : new int[] {dia, marcas, seg, toca, vueltas, ultimo}) o.writeInt(v); o.writeShort(manos.size()); for (var e : manos.entrySet()) { pon(o, e.getKey()); o.writeByte(e.getValue().promesa.ordinal()); o.writeShort(e.getValue().lejos); }
    }
    static Puente lee(DataInputStream i) throws IOException {
        Puente p = new Puente(); p.aldea = i.readUTF(); p.mundo = i.readUTF(); p.porPuente = i.readBoolean(); p.agua = i.readBoolean(); p.reserva = i.readBoolean(); p.supieron = i.readBoolean(); p.fase = Fase.values()[i.readByte()]; p.salida = Salida.values()[i.readByte()]; p.entrega = Entrega.values()[i.readByte()]; p.paso = Paso.values()[i.readByte()]; p.gente(i); p.lugares(i);
        p.dia = i.readInt(); p.marcas = i.readInt(); p.seg = i.readInt(); p.toca = i.readInt(); p.vueltas = i.readInt(); p.ultimo = i.readInt(); for (int n = i.readUnsignedShort(); n > 0; n--) { UUID u = saca(i); Mano m = new Mano(); m.promesa = Promesa.values()[i.readByte()]; m.lejos = i.readShort(); p.manos.put(u, m); } return p;
    }
    /** Como se guardaba cuando era de un solo jugador: iba dentro de sus cuentas. Deja en {@code q} lo que era suyo; su promesa queda bajo {@link #NADIE} hasta saber quien es. */
    static Puente leeViejo(DataInputStream i, Parte q) throws IOException {
        Puente p = new Puente(); p.aldea = i.readUTF(); p.mundo = i.readUTF(); p.porPuente = i.readBoolean(); p.agua = i.readBoolean(); p.reserva = i.readBoolean(); p.fase = Fase.values()[i.readByte()]; p.salida = Salida.values()[i.readByte()]; p.entrega = Entrega.values()[i.readByte()]; p.paso = Paso.values()[i.readByte()]; Mano m = new Mano(); m.promesa = Promesa.values()[i.readByte()]; p.gente(i); p.lugares(i);
        p.dia = i.readInt(); q.sabe = i.readInt(); int marcas = i.readInt(); p.marcas = marcas & (BULTO | VUELTA); q.marcas = marcas & (Parte.RESPALDO | Parte.REGALO | Parte.HECHO); p.seg = i.readInt(); m.lejos = i.readInt(); p.toca = i.readInt(); q.acuerdo = i.readInt(); p.supieron = q.sabe != 0; if (p.salida != Salida.NINGUNA) p.manos.put(NADIE, m); return p;
    }
    /** Lo que venia de las cuentas de alguien ya tiene dueno. */
    public void esDe(UUID quien) { Mano m = manos.remove(NADIE); if (m != null) manos.put(quien, m); }
    private void gente(DataInputStream i) throws IOException { jefa = saca(i); guardia = saca(i); viajera = saca(i); mensajero = saca(i); reten = saca(i); mula = saca(i); }
    private void lugares(DataInputStream i) throws IOException { campana = i.readLong(); puente = i.readLong(); sendero = i.readLong(); posta = i.readLong(); bulto = i.readLong(); }
    private static void pon(DataOutputStream o, UUID u) throws IOException { o.writeLong(u.getMostSignificantBits()); o.writeLong(u.getLeastSignificantBits()); }
    private static UUID saca(DataInputStream i) throws IOException { return new UUID(i.readLong(), i.readLong()); }
}
