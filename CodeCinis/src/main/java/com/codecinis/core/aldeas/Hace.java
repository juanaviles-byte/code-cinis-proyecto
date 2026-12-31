package com.codecinis.core.aldeas;

/** Lo que alguien hace a cierta hora, y en que clase de lugar. */
public enum Hace {
    DUERME("casa"), CASA("casa"), AGUA("agua"), DESAYUNA("comida"), TRABAJA("taller"), MESA("comida"), PLAZA("plaza"), ESTAR("estar"), VISITA("persona"), JUEGA("plaza"), TABERNA("taberna"), RONDA("guardia"), SOLO("estar"), TECHO("casa"), FIESTA("plaza");
    public final String donde; Hace(String donde) { this.donde = donde; }

    /** Donde trabaja cada rol. */
    public static String taller(Rol r) { return switch (r) { case ALCALDE -> "alcaldia"; case AGUADOR -> "agua"; case COCINA -> "comida"; case SIEMBRA -> "huerto"; case CRIA -> "corral"; case PESCA -> "agua"; case TALLER, CONSTRUYE -> "taller"; case GUARDIA -> "guardia"; case CURA -> "curar"; case ESCRIBE -> "copias"; case TABERNA -> "taberna"; case VIAJA -> "bodega"; case MUSICA, ABUELO, NINO -> "plaza"; }; }

    /**
     * El dia de esa persona. La hora es la del juego: 0 es el amanecer, 6000 el mediodia y 12000 el atardecer. Todos parten del mismo dia,
     * corrido por su manera de ser, por su animo y por como esta la aldea; por eso no caminan todos juntos.
     */
    public static Hace a(Alguien a, Comunidad c, int hora, boolean llueve, int dia) {
        int h = Math.floorMod(hora, 24000), corre = -(a.uno.madruga + a.otro.madruga) / 2 + a.suyo(11, 400) - 200, k = h + (h > 18000 ? -24000 : 0) - corre; boolean miedo = c.nivel[3] == 0, triste = a.animo < -35, alegre = a.animo > 25; int hoy = Math.floorMod(a.suyo(13, 97) + dia * 31, 100);
        // La guardia vive al reves: ronda de noche, duerme en la manana.
        if (a.rol == Rol.GUARDIA && !a.chico()) return h >= 1500 && h < 7000 ? DUERME : h < 9500 ? CASA : h < 11500 ? PLAZA : h >= 11500 || h < 700 ? RONDA : DESAYUNA;
        int acuesta = (a.chico() ? 11800 : a.mayor() ? 12300 : a.rol == Rol.TABERNA ? 14600 : 13400) - (miedo ? 1100 : 0); if (a.enferma > 0) return k > 4000 && k < 6500 && !llueve ? ESTAR : k < 0 || k > 11000 ? DUERME : CASA; if (k < 0 || k >= acuesta) return k >= acuesta && k < acuesta + 700 && triste ? CASA : DUERME;
        if (llueve && a.rol != Rol.AGUADOR && a.rol != Rol.PESCA && !Tipo.de(c.tipo).hondo() && k < 11000) return a.rol == Rol.COCINA || a.rol == Rol.TABERNA || a.rol == Rol.ESCRIBE || a.rol == Rol.TALLER || a.rol == Rol.CURA ? TRABAJA : a.es(Rasgo.SONADORA) && hoy < 40 ? ESTAR : TECHO;
        if (a.chico()) return k < 700 ? DESAYUNA : k < 1500 ? AGUA : k < 5600 ? JUEGA : k < 6900 ? MESA : k < 8200 ? hoy % 2 == 0 ? VISITA : ESTAR : k < 11000 ? JUEGA : CASA;
        // Poca agua: la fila en el pozo parte temprano y dura mas.
        int fila = c.nivel[0] == 0 ? 2100 : c.nivel[0] == 1 ? 1500 : 800; if (k < 500) return a.rol == Rol.COCINA ? TRABAJA : DESAYUNA; if (k < 500 + fila && (c.nivel[0] < 2 ? a.suyo(17, 5) < 3 : a.suyo(17, 5) == dia % 5) || a.rol == Rol.AGUADOR && k < 5500) return a.rol == Rol.AGUADOR ? TRABAJA : AGUA;
        if (k < 5600) return a.rol == Rol.ABUELO && k > 2500 ? hoy < 50 ? PLAZA : ESTAR : TRABAJA; if (k < 7000) return a.rol == Rol.COCINA ? TRABAJA : triste || a.es(Rasgo.CALLADA) && hoy < 35 ? SOLO : MESA; if (k < 8000) return a.es(Rasgo.AUSTERA) || a.es(Rasgo.ORDENADA) ? TRABAJA : hoy < 30 ? CASA : hoy < 65 ? ESTAR : VISITA;
        if (k < 10800) return a.rol == Rol.ABUELO || a.rol == Rol.MUSICA && k > 9800 ? PLAZA : triste && hoy < 50 ? SOLO : TRABAJA; if (k < 11800) return c.fiesta(dia) ? FIESTA : triste ? SOLO : hoy < 25 ? VISITA : PLAZA;
        return a.rol == Rol.TABERNA ? TRABAJA : miedo || a.es(Rasgo.AUSTERA) && hoy < 70 || a.mayor() ? CASA : triste && !alegre ? hoy < 60 ? CASA : SOLO : a.es(Rasgo.CALLADA) && hoy < 60 ? CASA : c.fiesta(dia) ? FIESTA : TABERNA;
    }
    /** La hora a la que se acuesta y la que se levanta, para el reloj del juego. */
    public static int[] cama(Alguien a, Comunidad c) { if (a.rol == Rol.GUARDIA && !a.chico()) return new int[] {1500, 7000}; int corre = -(a.uno.madruga + a.otro.madruga) / 2 + a.suyo(11, 400) - 200, ac = (a.chico() ? 11800 : a.mayor() ? 12300 : a.rol == Rol.TABERNA ? 14600 : 13400) - (c.nivel[3] == 0 ? 1100 : 0); return new int[] {Math.max(11500, ac + corre), Math.floorMod(corre, 24000)}; }
}
