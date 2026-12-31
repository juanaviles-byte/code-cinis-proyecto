package com.codecinis.core.canciller;

import java.io.*;
import java.util.UUID;

/**
 * Un trato con condicion, contraprestacion, plazo y salida. Sin Minecraft. Cada paso vale solo desde donde corresponde: pedir uno
 * que no toca no hace nada. Lo que se da o se quita lleva su marca, y cada marca se toma una sola vez.
 */
public final class Acuerdo {
    /** El orden se guarda: lo nuevo va al final. */
    public enum Estado { BORRADOR, OFRECIDO, ACEPTADO, ACTIVO, CUMPLIDO, CERRADO, RECHAZADO, EXPIRADO, RESCINDIDO, EN_REVISION, INCUMPLIDO }
    /** Lo que se aplica una sola vez, aunque se cierre el juego en medio. */
    public static final int COBRO = 1, DEVOLVIO = 2, RESPALDO = 4, RECELO = 8, REPARO = 16, PREMIO = 32, PRECIO = 64, GARANTIA = 128, VOLVIO = 256, AVISO = 512;
    /** Quien firmo. */
    public static final int YO = 1, OTRO = 2;

    public final int id;
    /** {@code causa}: por que quedo asi. {@code nota}: lo que el otro alcanzo a ver. */
    public String aldea = "", nombre = "", causa = "", nota = "";
    public UUID con = new UUID(0, 0);
    /** Con que clase de parte es, y los terminos: nombres de {@link Terminos}. */
    public String parte = "vecino", pide = "", da = "";
    public Estado estado = Estado.BORRADOR;
    /** Donde se cumple. */
    public long lugar;
    /** {@code rev} sube con cada cambio; una firma vale para la revision en que se hizo. */
    public int rev, firmas, firmaRev = -1, dia, vence, reserva, marcas, visto, lejos;
    public boolean sellado;
    /** Con una aldea entera: {@code cosa} es de que se ocupa a cambio (el orden de {@code aldeas.Cosa}, o -1); {@code lleva} de {@code meta}, lo que el portador ya puso. */
    public int cosa = -1, trae = -1, lleva, meta;
    /** Lo que dejo en prenda. Vuelve si cumple, si avisa o si no se pudo; se pierde solo si lo deja sin avisar. */
    public int garantia;

    public Acuerdo(int id) { this.id = id; }

    /** Le falta recibir de vuelta el pago o la prenda. */
    public boolean debeVolver() { return estado == Estado.RESCINDIDO && reserva > 0 && (marcas & (COBRO | DEVOLVIO)) == COBRO && !causa.isEmpty() || garantia > 0 && (marcas & (GARANTIA | VOLVIO | REPARO)) == GARANTIA; }
    public boolean pueblo() { return parte.equals("pueblo"); }
    /** Suma a lo suyo. Devuelve cuanto cupo. */
    public int pone(int n) { if (estado != Estado.ACTIVO) return 0; int k = Math.max(0, Math.min(n, meta - lleva)); lleva += k; return k; }
    public boolean hecho() { return lleva >= meta; }
    public String pideHace() { return Terminos.pide(pide) == null ? "" : Terminos.pide(pide).hace(); }
    public String daHace() { return Terminos.da(da) == null ? "" : Terminos.da(da).hace(); }
    /** Lo cierra una escena, no el paso de los dias. */
    public boolean episodio() { return pideHace().equals("episodio"); }
    public boolean abierto() { return estado == Estado.BORRADOR || estado == Estado.OFRECIDO || estado == Estado.ACEPTADO; }
    /** Ocupa lugar: rige, espera revision o tiene algo que reparar. */
    public boolean corre() { return estado == Estado.ACTIVO || estado == Estado.EN_REVISION || estado == Estado.INCUMPLIDO; }

    /** Cambiar una sola palabra borra las firmas de los dos. */
    public boolean edita(String p, String d, int plazo) {
        if (!abierto() && estado != Estado.RECHAZADO) return false;
        pide = p; da = d; vence = plazo; rev++; firmas = 0; firmaRev = -1; estado = Estado.BORRADOR; return true;
    }
    public boolean ofrece() { if (estado != Estado.BORRADOR) return false; estado = Estado.OFRECIDO; return true; }
    public boolean responde(boolean si, String motivo) {
        if (estado != Estado.OFRECIDO) return false; causa = motivo;
        if (si) { estado = Estado.ACEPTADO; firmas = OTRO; firmaRev = rev; } else estado = Estado.RECHAZADO; return true;
    }
    /** @param deEsta la revision que el portador leyo: si ya es otra, no firma nada */
    public boolean firma(int deEsta, boolean conSello, int pago) {
        if (estado != Estado.ACEPTADO || deEsta != rev || firmaRev != rev || (firmas & OTRO) == 0) return false;
        firmas |= YO; sellado = conSello; reserva = pago; estado = Estado.ACTIVO; causa = ""; return true;
    }
    public boolean cumple() { if (estado != Estado.ACTIVO) return false; estado = Estado.CUMPLIDO; return true; }
    /** Nadie tiene la culpa: queda en pausa hasta que se decida. */
    public boolean imposible(String por) { if (estado != Estado.ACTIVO) return false; estado = Estado.EN_REVISION; causa = por; return true; }
    /** Sigue, con otro plazo. Si cambia lo pactado hay que firmar de nuevo; correr el plazo por algo ajeno, no. */
    public boolean reanuda(int plazo) { if (estado != Estado.EN_REVISION) return false; estado = Estado.ACTIVO; causa = ""; vence = Math.max(vence, plazo); lejos = 0; return true; }
    /** Avisar antes es una salida limpia. Desde la revision tambien. */
    public boolean rescinde() { if (estado != Estado.ACTIVO && estado != Estado.EN_REVISION) return false; estado = Estado.RESCINDIDO; return true; }
    /** Lo dejo el portador, a sabiendas y sin avisar. */
    public boolean rompe(String por) { if (estado != Estado.ACTIVO) return false; estado = Estado.INCUMPLIDO; causa = por; return true; }
    public boolean repara() { if (estado != Estado.INCUMPLIDO || !toma(REPARO)) return false; estado = Estado.CERRADO; return true; }
    public boolean cierra() { if (estado != Estado.CUMPLIDO) return false; estado = Estado.CERRADO; return true; }
    public boolean expira(int hoy) { if (!abierto() || hoy <= vence) return false; estado = Estado.EXPIRADO; return true; }

    /** Verdadero una vez por marca. Se guarda junto con lo que se da. */
    public boolean toma(int marca) { if ((marcas & marca) != 0) return false; marcas |= marca; return true; }
    /** Lo que hay que devolver de la reserva si el trato no se hizo; cero si no toca o si ya volvio. */
    public int devuelve() { if (reserva <= 0 || (marcas & COBRO) == 0 || estado != Estado.RESCINDIDO || causa.isEmpty() || !toma(DEVOLVIO)) return 0; int n = reserva; reserva = 0; return n; }

    /** La prenda que hay que devolver ahora, una sola vez. */
    public int vuelve() { if (garantia <= 0 || (marcas & GARANTIA) == 0 || estado != Estado.CUMPLIDO && estado != Estado.CERRADO && estado != Estado.RESCINDIDO || (marcas & REPARO) != 0 || !toma(VOLVIO)) return 0; int n = garantia; garantia = 0; return n; }

    void escribe(DataOutputStream o) throws IOException {
        o.writeShort(id); o.writeUTF(aldea); o.writeUTF(nombre); o.writeUTF(causa); o.writeUTF(nota); o.writeLong(con.getMostSignificantBits()); o.writeLong(con.getLeastSignificantBits());
        o.writeUTF(parte); o.writeUTF(pide); o.writeUTF(da); o.writeByte(estado.ordinal()); o.writeLong(lugar); o.writeShort(rev); o.writeByte(firmas); o.writeShort(firmaRev); o.writeInt(dia); o.writeInt(vence); o.writeByte(reserva); o.writeShort(marcas); o.writeShort(visto); o.writeShort(lejos); o.writeBoolean(sellado); o.writeByte(cosa); o.writeByte(trae); o.writeShort(lleva); o.writeShort(meta); o.writeByte(garantia);
    }
    static Acuerdo lee(DataInputStream i, int version) throws IOException {
        Acuerdo a = new Acuerdo(i.readUnsignedShort()); a.aldea = i.readUTF(); a.nombre = i.readUTF(); a.causa = i.readUTF(); a.nota = i.readUTF(); a.con = new UUID(i.readLong(), i.readLong());
        a.parte = i.readUTF(); a.pide = i.readUTF(); a.da = i.readUTF(); a.estado = Estado.values()[i.readByte()]; a.lugar = i.readLong(); a.rev = i.readShort(); a.firmas = i.readByte(); a.firmaRev = i.readShort(); a.dia = i.readInt(); a.vence = i.readInt(); a.reserva = i.readByte(); a.marcas = version > 2 ? i.readUnsignedShort() : i.readUnsignedByte(); a.visto = i.readShort(); a.lejos = i.readShort(); a.sellado = i.readBoolean(); if (version > 2) { a.cosa = i.readByte(); a.trae = i.readByte(); a.lleva = i.readShort(); a.meta = i.readShort(); a.garantia = i.readByte(); } return a;
    }
}
