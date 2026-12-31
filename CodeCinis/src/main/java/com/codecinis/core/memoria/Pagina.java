package com.codecinis.core.memoria;

import java.util.*;

/** Lo que el libro de alguien cree. La primera nota no se borra: cada correccion va debajo, con su fecha y quien la conto. */
public final class Pagina {
    /** {@code clave} es un texto; los datos que empiezan con @ son otros textos. {@code de}: quien lo conto, nulo si lo vio. */
    public record Nota(int dia, String clave, List<String> con, UUID de) { boolean igual(Nota o) { return clave.equals(o.clave) && con.equals(o.con) && Objects.equals(de, o.de); } }
    static final int NOTAS = 8;
    public final int n; public final String asunto, zona; public final List<Nota> notas = new ArrayList<>(); public final TreeSet<Long> hechos = new TreeSet<>(); public boolean fijada, nueva = true;
    /** Una pregunta sin responder: es lo primero que el libro recuerda al volver. */ public boolean abierta;
    Pagina(int n, String asunto, String zona) { this.n = n; this.asunto = asunto; this.zona = zona; }
    public int dia() { return notas.isEmpty() ? 0 : notas.get(notas.size() - 1).dia; }
    void suma(Nota x) { if (notas.size() >= NOTAS) notas.remove(1); notas.add(x); }
}
