package com.codecinis.core.aldeas;

import java.util.*;

/**
 * Le arma a alguien una historia corta que calza con su edad, su oficio, su familia y su lugar. No escribe frases: deja claves, y los
 * textos las juntan. Quien vive junto al mar no suena con verlo, y nadie perdio un hijo a los veinte.
 */
final class Pasado {
    private Pasado() { }
    private static final String[] GUARDA = {"piedras", "cartas", "semillas", "flores", "botones", "plumas", "conchas", "llaves"}, SABE = {"pescar", "tejer", "tallar", "cantar", "leer", "remedios", "injertar", "nadar", "cocinar", "contar"}, TEME = {"agua", "oscuridad", "fuego", "altura", "truenos", "lobos", "aranas", "encierro"}, QUIERE = {"viajar", "un_perro", "una_ventana", "aprender_a_leer", "ver_el_mar", "tener_nieve", "un_huerto", "tocar_musica", "un_arbol", "una_casa_grande", "dormir_bien", "un_amigo"};

    static void arma(Alguien a, Tipo t, int dia, boolean llega) {
        Random r = new Random(a.semilla ^ 0x51_7C_C1_B7L); if (!a.pasado.isEmpty()) return; int antes = dia - 40 - r.nextInt(200); boolean familia = !a.familia.isEmpty(), pareja = a.pareja != null;
        // De donde vino. Los chicos nacieron aqui o llegaron con los suyos; quien viaja casi siempre es de otra parte.
        int fuera = a.rol == Rol.VIAJA ? 85 : a.rol == Rol.ALCALDE || a.rol == Rol.ABUELO ? 25 : a.chico() ? 8 : 38; String de = t.vienen.get(r.nextInt(t.vienen.size())); if (r.nextInt(100) < fuera || llega && !a.chico()) a.vive("vino_de", de, antes, 6); else a.vive("nacio_aqui", "", antes - 100, 3);
        // A quien perdio. Sin pareja y con anos es mas facil que haya habido alguien.
        if (a.edad >= 34 && r.nextInt(100) < (a.mayor() ? 13 : 5)) a.vive("perdio_hijo", "", antes + 10, 10); else if (a.edad >= 28 && !pareja && r.nextInt(100) < (a.mayor() ? 70 : 22)) a.vive("perdio_pareja", "", antes + 12, 9); else if (a.edad >= 18 && r.nextInt(100) < 16) a.vive(r.nextBoolean() ? "perdio_hermano" : "perdio_padres", "", antes + 8, 7);
        // Lo que este lugar le hizo pasar, solo si ya vivia aqui.
        String susto = ""; if (a.edad >= 14 && a.tiene("nacio_aqui") && r.nextInt(100) < 34) a.vive(susto = t.peligro, "", antes + 20, 8); else if (a.edad >= 20 && r.nextInt(100) < 8) a.vive(susto = "sobrevivio_incendio", "", antes + 5, 8);
        String teme = switch (susto) { case "sobrevivio_incendio" -> "fuego"; case "sobrevivio_crecida" -> "agua"; case "sobrevivio_tormenta" -> "truenos"; case "sobrevivio_derrumbe" -> "encierro"; case "sobrevivio_ataque" -> t == Tipo.TAIGA ? "lobos" : t == Tipo.COPAS ? "aranas" : "oscuridad"; default -> ""; };
        if (teme.isEmpty() && (a.es(Rasgo.MIEDOSA) || a.chico() || r.nextInt(100) < 30)) do teme = TEME[r.nextInt(TEME.length)]; while (!cabe(teme, t, a)); if (!teme.isEmpty()) a.vive("teme", teme, antes + 21, 4);
        if (!a.chico() || r.nextInt(4) == 0) { String s; do s = SABE[r.nextInt(SABE.length)]; while (suyo(s, a.rol) || s.equals("nadar") && (teme.equals("agua") || !t.delAgua())); a.vive("sabe", s, antes + 30, a.mayor() ? 4 : 2); }
        String q; do q = QUIERE[r.nextInt(QUIERE.length)]; while (q.equals("ver_el_mar") && (t == Tipo.CALETA || t == Tipo.ISLAS) || q.equals("tener_nieve") && t == Tipo.NIEVE || q.equals("viajar") && a.rol == Rol.VIAJA || q.equals("aprender_a_leer") && (a.rol == Rol.ESCRIBE || a.dato("sabe").equals("leer")) || q.equals("tocar_musica") && a.rol == Rol.MUSICA || q.equals("un_huerto") && a.rol == Rol.SIEMBRA || q.equals("una_ventana") && !t.hondo() || q.equals("un_amigo") && familia && r.nextInt(3) > 0 || q.equals("ver_el_mar") && teme.equals("agua")); a.vive("quiere", q, antes + 32, 3);
        if (a.es(Rasgo.COLECCIONISTA) || a.es(Rasgo.SONADORA) || r.nextInt(5) == 0) { String g; do g = GUARDA[r.nextInt(GUARDA.length)]; while (g.equals("conchas") && !(t.delAgua() && t != Tipo.NIEVE)); a.vive("guarda", g, antes + 33, 3); }
        // Una cosa mas, que solo cabe en algunas vidas. Una casa la puede mostrar sin que nadie la explique.
        if (!a.chico() && r.nextInt(100) < 45) { Rol q2 = Rol.values()[1 + r.nextInt(13)]; String m = switch (r.nextInt(9)) { case 0 -> a.edad > 40 && a.rol != Rol.GUARDIA && !a.es(Rasgo.MIEDOSA) ? "fue_guardia" : ""; case 1 -> a.edad > 40 && a.rol != Rol.VIAJA ? "fue_viajera" : ""; case 2 -> q2 != a.rol ? "quiso_ser" : ""; case 3 -> "perdio_animal"; case 4 -> "estuvo_enfermo"; case 5 -> !pareja && a.edad > 20 ? "amor_no_dicho" : ""; case 6 -> !pareja || a.edad > 35 ? "espera_a_alguien" : ""; case 7 -> a.es(Rasgo.CURIOSA) || a.es(Rasgo.COLECCIONISTA) || a.rol == Rol.VIAJA ? "hallo_algo" : ""; default -> a.es(Rasgo.TERCA) || a.es(Rasgo.ORGULLOSA) ? "pelea_familia" : ""; }; if (m.equals("quiso_ser")) a.vive(q2 == Rol.MUSICA ? "quiso_ser_musico" : "quiso_ser_" + q2.clave, "", antes + 6, 4); else if (!m.isEmpty()) a.vive(m, "", antes + 7, m.equals("estuvo_enfermo") ? 4 : 5); }
        // Quien perdio a alguien parte con la pena que le queda, no con toda.
        a.pena = a.tiene("perdio_hijo") ? 24 : a.tiene("perdio_pareja") ? 16 : a.tiene("perdio_hermano") || a.tiene("perdio_padres") ? 8 : 0; a.animo = a.base() - a.pena;
    }
    private static boolean cabe(String teme, Tipo t, Alguien a) { return !(teme.equals("agua") && a.rol == Rol.PESCA || teme.equals("agua") && a.rol == Rol.AGUADOR || teme.equals("altura") && t == Tipo.COPAS && a.rol == Rol.TALLER || teme.equals("lobos") && (t.hondo() || t == Tipo.ISLAS || t == Tipo.DESIERTO) || teme.equals("fuego") && (a.rol == Rol.COCINA || t == Tipo.HERREROS && a.rol == Rol.TALLER) || teme.equals("oscuridad") && a.rol == Rol.GUARDIA || teme.equals("encierro") && t.hondo() && a.rol == Rol.TALLER || teme.equals("truenos") && t.hondo()); }
    private static boolean suyo(String sabe, Rol r) { return switch (sabe) { case "pescar" -> r == Rol.PESCA; case "cantar" -> r == Rol.MUSICA; case "leer" -> r == Rol.ESCRIBE; case "remedios" -> r == Rol.CURA; case "injertar" -> r == Rol.SIEMBRA; case "cocinar" -> r == Rol.COCINA; case "contar" -> r == Rol.ALCALDE; case "tallar" -> r == Rol.TALLER; default -> false; }; }
}
