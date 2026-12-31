package com.codecinis.core.canciller;

import com.codecinis.core.canciller.Puente.*;
import java.io.*;
import java.util.UUID;

/**
 * Lo que alguien vivio del puente y la posta de una aldea: que averiguo, que firmo, que recibio y como lo vio por ultima vez. Sin
 * Minecraft. Se guarda con esa persona, junto a su inventario.
 */
public final class Parte {
    /** Lo que se da una sola vez. {@code TRAJO}: devolvio los remedios. {@code CONTADO}: ya quedo en lo resuelto. */
    public static final int RESPALDO = 1, REGALO = 2, HECHO = 8, TRAJO = 64, CONTADO = 128;
    public final String aldea;
    public int sabe, marcas, acuerdo;
    /** Lo ultimo que vio. Si no esta ahi, su libro no se entera de lo que pasa. */
    public Fase fase = Fase.ESPERA; public Salida salida = Salida.NINGUNA; public Entrega entrega = Entrega.PENDIENTE; public Paso paso = Paso.PENDIENTE; public boolean reserva;

    public Parte(String aldea) { this.aldea = aldea; }
    public boolean anota(int indicio) { if ((sabe & indicio) != 0) return false; sabe |= indicio; return true; }
    public boolean toma(int m) { if ((marcas & m) != 0) return false; marcas |= m; return true; }
    /** Mira como esta ahora. Verdadero si algo cambio. */
    public boolean ve(Puente z) { boolean n = fase != z.fase || salida != z.salida || entrega != z.entrega || paso != z.paso || reserva != z.reserva; fase = z.fase; salida = z.salida; entrega = z.entrega; paso = z.paso; reserva = z.reserva; return n; }

    /** De que manera lo termino esta persona: {@code escolta}, {@code releva}, {@code retira}, {@code avisa} si dijo a tiempo que no seguia, {@code deja} si se fue sin decirlo. */
    public static String manera(Puente z, UUID quien) { return switch (z.promesa(quien)) { case AVISADA -> "avisa"; case ROTA -> "deja"; default -> z.salida.name().toLowerCase(java.util.Locale.ROOT); }; }

    void escribe(DataOutputStream o) throws IOException { o.writeUTF(aldea); o.writeInt(sabe); o.writeInt(marcas); o.writeInt(acuerdo); for (Enum<?> e : new Enum<?>[] {fase, salida, entrega, paso}) o.writeByte(e.ordinal()); o.writeBoolean(reserva); }
    static Parte lee(DataInputStream i) throws IOException { Parte q = new Parte(i.readUTF()); q.sabe = i.readInt(); q.marcas = i.readInt(); q.acuerdo = i.readInt(); q.fase = Fase.values()[i.readByte()]; q.salida = Salida.values()[i.readByte()]; q.entrega = Entrega.values()[i.readByte()]; q.paso = Paso.values()[i.readByte()]; q.reserva = i.readBoolean(); return q; }
}
