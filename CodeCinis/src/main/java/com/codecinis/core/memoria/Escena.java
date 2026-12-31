package com.codecinis.core.memoria;

import java.util.*;

/**
 * La puerta, el puesto vacio y la viajera. Tres vecinos de una aldea que ya existian. Aqui solo se decide; quien camina y quien pega
 * esta en el mundo. La verdad son dos hechos: dejo el puesto, y a quien protegio. Cada uno vio uno.
 */
public final class Escena {
    /** Que hace si vuelve a haber peligro. */ public static final int SIN_ORDEN = 0, PUERTA = 1, GENTE = 2;
    /** Lo que alguien ya sabe. */ public static final int VACIO = 1, RESCATE = 2, TODO = 3;
    public static final int CABEN = 8;
    public final String lugar, mundo; public final long puerta; public final UUID aprendiz, guardia, viajera, maestro;
    public int dia, orden, ultimo = -1; public long ensena, deja, salva; /** El guardia o la viajera ya no estan: el aprendiz cuenta lo que falte. */ public boolean falta; /** El aprendiz murio despues de aquello: se puede saber lo que paso, y ensenarle a otro. */ public boolean sinAprendiz; /** Desde donde estaba, el guardia alcanzaba a verla: entonces no se dice lo contrario. */ public boolean alaVista;
    public Escena(String lugar, String mundo, long puerta, UUID aprendiz, UUID guardia, UUID viajera, UUID maestro, int dia) { this.lugar = lugar; this.mundo = mundo; this.puerta = puerta; this.aprendiz = aprendiz; this.guardia = guardia; this.viajera = viajera; this.maestro = maestro; this.dia = dia; }
    public boolean ocurrio() { return deja != 0; }
    public String rol(UUID u) { return u.equals(aprendiz) ? "aprendiz" : u.equals(guardia) ? "guardia" : u.equals(viajera) ? "viajera" : ""; }
    /** Hay peligro cerca de ella. Al dia siguiente de ensenarle, sale; despues, segun lo ultimo que le pidieron. Una vez al dia. */
    public boolean sale(int hoy) { return hoy > dia && hoy != ultimo && orden != PUERTA && (!ocurrio() || orden == GENTE); }
    /** Se le pidio la puerta primero, y ella estuvo en peligro igual. */
    public boolean aguanta(int hoy) { return hoy > dia && hoy != ultimo && orden == PUERTA; }
    public int sabe(Cronica c, UUID quien) { return !ocurrio() ? 0 : (c.sabe(quien, deja) != null ? VACIO : 0) | (c.sabe(quien, salva) != null ? RESCATE : 0); }
    public String asunto() { return "puerta|" + ensena; }

    // ------------------------------------------------------------------ lo que pasa

    /** Le ensena a cubrir la puerta. Es una promesa abierta: no se borra mientras siga en pie. */
    public static Escena ensena(Cronica c, Escena e, int hoy) {
        e.ensena = c.confirma(hoy, "ensena_puerta", e.maestro, List.of(e.aprendiz), e.lugar, "", 0, Hecho.PENDIENTE | Hecho.HITO, List.of(e.aprendiz, e.guardia)); if (e.ensena == 0) return null;
        c.nota(e.maestro, e.asunto(), e.lugar, new Pagina.Nota(hoy, N + "ensena", List.of(), null), e.ensena); c.escenas.add(e); while (c.escenas.size() > CABEN) c.escenas.remove(0); c.cambio(); return e;
    }
    static final String N = "codecinis.cronica.n.";
    /** Ya dejo el puesto y llego hasta ella. {@code venGuardia}: si el guardia tenia el puesto a la vista. Los demas testigos vieron el rescate. */
    public void rescata(Cronica c, int hoy, boolean veGuardia, Collection<UUID> testigos) {
        boolean primera = !ocurrio(); ultimo = hoy; List<UUID> puesto = new ArrayList<>(List.of(aprendiz)); if (veGuardia) puesto.add(guardia); for (UUID u : testigos) if (!u.equals(guardia)) puesto.add(u); List<UUID> alla = new ArrayList<>(List.of(aprendiz, viajera)); for (UUID u : testigos) if (!alla.contains(u) && !u.equals(guardia)) alla.add(u);
        if (primera) {
            deja = c.confirma(hoy, "deja_puesto", aprendiz, List.of(), lugar, "", ensena, Hecho.HITO, puesto); salva = c.confirma(hoy, "salva_viajera", aprendiz, List.of(viajera), lugar, "", deja, Hecho.HITO, alla); c.siente(viajera, maestro, Lazo.CONFIANZA, 12, salva, hoy); if (veGuardia) c.siente(guardia, maestro, Lazo.RESPETO, -6, deja, hoy);
            // Quien lo vio recibe la comparacion de una vez: a el no hay que contarle nada.
            for (UUID u : testigos) if (c.paginas(u) != null && sabe(c, u) == TODO) { c.nota(u, asunto(), lugar, new Pagina.Nota(hoy, N + (alaVista ? "viste.v" : "viste"), List.of(), null), deja, salva); cierra(c, u, hoy); }
        } else { long n = c.confirma(hoy, "avisa_y_sale", aprendiz, List.of(viajera), lugar, "", salva, 0, mas(alla, guardia)); c.siente(viajera, maestro, Lazo.CONFIANZA, 8, n, hoy); c.siente(guardia, maestro, Lazo.RESPETO, 6, n, hoy); cuentaAlMaestro(c, "aviso", n, hoy); }
        c.cambio();
    }
    /** Se quedo, como le pidieron. La viajera tuvo que arreglarselas. */
    public void queda(Cronica c, int hoy) { ultimo = hoy; long n = c.confirma(hoy, "se_queda", aprendiz, List.of(viajera), lugar, "", salva, 0, List.of(aprendiz, guardia, viajera)); c.siente(guardia, maestro, Lazo.RESPETO, 8, n, hoy); c.siente(viajera, maestro, Lazo.CONFIANZA, -6, n, hoy); cuentaAlMaestro(c, "quedo", n, hoy); c.cambio(); }
    private static List<UUID> mas(List<UUID> l, UUID u) { if (!l.contains(u)) l.add(u); return l; }
    private void cuentaAlMaestro(Cronica c, String que, long n, int hoy) { c.cuenta(aprendiz, maestro, n, hoy); c.nota(maestro, asunto(), lugar, new Pagina.Nota(hoy, N + que, List.of(), aprendiz), n); }

    // ------------------------------------------------------------------ preguntar

    /** Lo que ese vecino le puede contar a quien pregunta: el hecho suyo, o cero si no sabe nada o ya se lo conto. */
    public long cuenta(Cronica c, UUID vecino, UUID quien) {
        if (!ocurrio() || calla(c, vecino, quien)) return 0; Saber v = c.sabe(vecino, deja), r = c.sabe(vecino, salva); long suyo = vecino.equals(viajera) ? salva : vecino.equals(guardia) ? deja : r != null && c.sabe(quien, salva) == null ? salva : v != null ? deja : r != null ? salva : 0; if (suyo == 0 || c.sabe(vecino, suyo) == null) return 0; Saber ya = c.sabe(quien, suyo); return ya == null ? suyo : 0;
    }
    /** El aprendiz prefiere que hablen los otros dos, mientras puedan. */ public boolean calla(Cronica c, UUID vecino, UUID quien) { return vecino.equals(aprendiz) && ocurrio() && !falta && c.sabe(guardia, deja) != null && sabe(c, quien) != TODO; }
    /** Le cuentan un hecho. Devuelve lo que el libro anota. El orden en que pregunte cambia estas notas, no lo que queda al final. */
    public String oye(Cronica c, UUID vecino, UUID quien, long hecho, int hoy) {
        int antes = sabe(c, quien); if (!c.cuenta(vecino, quien, hecho, hoy)) return ""; int ahora = sabe(c, quien); if (ahora == antes) return "";
        String k = N + (vecino.equals(aprendiz) ? "propio." : vecino.equals(guardia) || vecino.equals(viajera) ? "" : "otro.") + (hecho == deja ? "vacio" : "rescate") + (antes != 0 && (vecino.equals(guardia) || vecino.equals(viajera)) ? alaVista ? ".despues.v" : ".despues" : ""); Pagina p = c.nota(quien, asunto(), lugar, new Pagina.Nota(hoy, k, List.of(), vecino), hecho); if (ahora == TODO) cierra(c, quien, hoy); else p.abierta = true; return k;
    }
    /** La verdad, la misma venga por donde venga. Desde aqui se puede pedir otra cosa. */
    private void cierra(Cronica c, UUID quien, int hoy) { if (!c.efecto("puerta.fin", salva, quien)) return; Pagina p = c.nota(quien, asunto(), lugar, new Pagina.Nota(hoy, N + "fin", List.of(), null), deja, salva); p.abierta = false; }
    public boolean puedePedir(Cronica c, UUID quien) { return quien.equals(maestro) && sabe(c, quien) == TODO; }
    /** La proxima vez, que es primero. Se puede cambiar otro dia. */
    public boolean pide(Cronica c, UUID quien, int que, int hoy) {
        if (!puedePedir(c, quien) || que != PUERTA && que != GENTE || que == orden) return false; Hecho antes = c.hecho(ensena); if (antes != null) antes.marcas &= ~Hecho.PENDIENTE;
        orden = que; dia = hoy; long n = c.confirma(hoy, "ordena_" + (que == PUERTA ? "puerta" : "gente"), quien, List.of(aprendiz), lugar, "", salva, Hecho.HITO, List.of(aprendiz)); c.siente(aprendiz, maestro, Lazo.AUTONOMIA, que == GENTE ? 10 : -5, n, hoy); c.nota(quien, asunto(), lugar, new Pagina.Nota(hoy, N + (que == PUERTA ? "orden.puerta" : "orden.gente"), List.of(), null), n); c.cambio(); return true;
    }
}
