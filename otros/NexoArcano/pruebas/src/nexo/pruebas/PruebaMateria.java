package nexo.pruebas;

import nexo.materia.*;

/** Comprueba las reglas de la materia sin dibujar nada, y mide cuánto tarda cada paso. */
public final class PruebaMateria {
    static int bien, mal;
    static void es(String que, boolean si) { if (si) bien++; else { mal++; System.out.println("MAL  " + que); } }
    static final String T = "material arena polvo color=ffffff densidad=8 resbala=.6\nmaterial agua liquido color=0000ff densidad=3 reparte=40\nmaterial aceite liquido color=ffff00 densidad=2 reparte=40\nmaterial tinte liquido color=ff0000 densidad=3 reparte=40\nmaterial lila liquido color=ff00ff densidad=3 reparte=40\nmaterial humo gas color=888888 vida=30\nmaterial fuego fuego color=ff8800 vida=20 muere=humo:1\nmaterial lena solido color=553311 arde=.6 deja=ceniza:.4\nmaterial ceniza polvo color=999999 densidad=6\nreaccion agua tinte -> lila lila .3";
    static Materia nueva(int w, int h) { return new Materia(w, h, new Materiales(T)); }
    static void pasos(Materia m, int n) { for (int i = 0; i < n; i++) m.paso(); }
    static Cuerpo frasco() { Cuerpo c = new Cuerpo(20, 30); for (int y = 0; y < 30; y++) for (int x = 0; x < 20; x++) { boolean cuello = y < 10; int a = cuello ? 5 : 0, b = 19 - a; if (x < a || x > b) continue; boolean pared = x < a + 2 || x > b - 2 || y > 27 || !cuello && y < 12 && (x < 7 || x > 12); c.forma[y * 20 + x] = pared ? Cuerpo.PARED : Cuerpo.DENTRO; } return c; }

    public static void main(String[] a) throws java.io.IOException {
        Materia m = nueva(60, 60); byte arena = m.tabla.de("arena"), agua = m.tabla.de("agua"), aceite = m.tabla.de("aceite"), tinte = m.tabla.de("tinte"), lila = m.tabla.de("lila"), humo = m.tabla.de("humo"), fuego = m.tabla.de("fuego"), lena = m.tabla.de("lena"), ceniza = m.tabla.de("ceniza");
        m.llenar(28, 5, 31, 34, arena); pasos(m, 300); es("el polvo no se pierde", m.contar(arena) == 120); int cima = 0; while (m.contar(arena, 0, cima, 59, cima) == 0) cima++; es("el polvo se apila en un montón (alto " + (60 - cima) + ")", cima < 56 && cima > 40); es("el polvo quieto no gasta", m.despiertas() == 0);
        m = nueva(60, 60); m.llenar(5, 5, 14, 24, agua); pasos(m, 600); es("el líquido no se pierde", m.contar(agua) == 200); es("el líquido se reparte parejo (" + m.contar(agua, 0, 0, 59, 55) + " de más)", m.contar(agua, 0, 0, 59, 55) == 0); es("el líquido quieto no gasta", m.despiertas() == 0);
        m = nueva(30, 40); m.llenar(0, 30, 29, 39, agua); m.llenar(0, 20, 29, 24, arena); pasos(m, 900); es("la arena se hunde en el agua", m.contar(arena, 0, 33, 29, 39) == 150); es("y el agua sube encima", m.contar(agua) == 300);
        m = nueva(30, 40); m.llenar(0, 30, 29, 34, agua); m.llenar(0, 35, 29, 39, aceite); pasos(m, 2500); es("lo liviano flota (" + m.contar(aceite, 0, 30, 29, 34) + " de 150)", m.contar(aceite, 0, 30, 29, 34) >= 145); es("al separarse, se aquietan", m.despiertas() == 0);
        m = nueva(40, 40); m.llenar(0, 30, 19, 39, agua); m.llenar(20, 30, 39, 39, tinte); pasos(m, 60); int l1 = m.contar(lila); es("se mezclan donde se tocan (" + l1 + ")", l1 > 10 && m.contar(agua) > 60 && m.contar(tinte) > 60); es("al mezclarse no se pierde nada", m.contar(agua) + m.contar(tinte) + l1 == 400);
        m = nueva(30, 40); m.llenar(10, 35, 14, 37, humo); pasos(m, 12); es("el gas sube", m.contar(humo, 0, 0, 29, 33) > 0); pasos(m, 300); es("el gas se deshace", m.contar(humo) == 0 && m.despiertas() == 0);
        m = nueva(30, 40); m.llenar(5, 36, 24, 39, lena); m.llenar(5, 35, 24, 35, fuego); pasos(m, 1500); es("el fuego consume la leña (quedan " + m.contar(lena) + ")", m.contar(lena) < 60); es("y deja ceniza (" + m.contar(ceniza) + ")", m.contar(ceniza) > 5); es("después se apaga", m.contar(fuego) == 0 || m.contar(lena) > 0);
        m = nueva(80, 80); Cuerpo f = frasco(); m.mover(f, 40, 30, 0); m.llenar(f, agua, 180); es("el frasco se llena", m.dentroDe(f, agua) == 180); pasos(m, 50); es("y no gotea (" + m.dentroDe(f, agua) + ")", m.dentroDe(f, agua) == 180);
        for (int g = 0; g <= 60; g += 2) { m.mover(f, 40 + g / 10f, 30, g); m.paso(); } es("al inclinarlo no se pierde nada (" + m.contar(agua) + ")", m.contar(agua) == 180); for (int g = 60; g <= 150; g += 2) { m.mover(f, 46, 30, g); m.paso(); } for (int g = 150; g <= 180; g += 2) { m.mover(f, 46, 30, g); m.paso(); } pasos(m, 400); es("boca abajo se vacía solo (quedan " + m.dentroDe(f, agua) + ")", m.dentroDe(f, agua) < 12); es("todo cayó afuera", m.contar(agua) == 180);
        for (int y = 30; y < 66; y++) { m.mover(f, 46, y, 150); m.paso(); } es("al empujar el charco tampoco se pierde (" + m.contar(agua) + ")", m.contar(agua) == 180);
        m = nueva(48, 60); for (int i = 0; i < 260; i++) { if (i < 200) { m.echar(2, 2, agua); m.echar(3, 2, agua); } m.paso(); } int lo = 99, hi = 0; for (int x = 0; x < 48; x++) { int h = 0; while (h < 60 && m.que(x, 59 - h) != 0) h++; lo = Math.min(lo, h); hi = Math.max(hi, h); } es("un chorro se nivela en un segundo (" + lo + " a " + hi + ")", hi - lo <= 2);
        m = nueva(40, 40); m.llenar(0, 30, 39, 34, agua); m.llenar(0, 35, 39, 39, lila); for (int i = 0; i < 60; i++) m.revolver(20, 35, 6, 30); es("revolver no crea ni borra", m.contar(agua) == 200 && m.contar(lila) == 200); int c = m.cambiar(agua, lila, .5f, 0, 0, 39, 39); es("cambiar una parte (" + c + ")", c > 60 && c < 140 && m.contar(agua) + m.contar(lila) == 400);
        m = nueva(60, 60); m.llenar(10, 20, 12, 50, (byte) 1); m.llenar(47, 20, 49, 50, (byte) 1); m.llenar(10, 48, 49, 50, (byte) 1); m.llenar(13, 34, 46, 47, agua); Cuerpo pala = new Cuerpo(9, 9); java.util.Arrays.fill(pala.forma, Cuerpo.PARED); for (int i = 0; i < 400; i++) { m.mover(pala, 30 + Math.round(11 * Math.cos(i * .2)), 40 + Math.round(3 * Math.sin(i * .2)), 0); m.paso(); } es("al remover, nada atraviesa el caldero (" + m.contar(agua, 13, 0, 46, 47) + ")", m.contar(agua, 13, 0, 46, 47) == 34 * 14);
        if (a.length > 0) archivos(java.nio.file.Paths.get(a[0]));
        System.out.println("materia: " + bien + " de " + (bien + mal) + " bien"); medir(); if (mal > 0) System.exit(1);
    }
    /** Cada archivo de clase debe leerse junto al común y traer los granos de su barrido. */
    static void archivos(java.nio.file.Path d) throws java.io.IOException {
        String comun = new String(java.nio.file.Files.readAllBytes(d.resolve("comun.txt")), "UTF-8"); java.util.List<String> sueltos = java.util.Arrays.asList("comun.txt", "papel.txt", "altar.txt", "jardin.txt", "linea.txt", "lugares.txt");
        try (java.util.stream.Stream<java.nio.file.Path> l = java.nio.file.Files.list(d)) { for (java.nio.file.Path f : (Iterable<java.nio.file.Path>) l.sorted()::iterator) { String n = f.getFileName().toString(); if (n.equals("comun.txt")) continue; try { Materiales t = new Materiales(comun, new String(java.nio.file.Files.readAllBytes(f), "UTF-8")); es(n + " trae su barrido", sueltos.contains(n) || t.hay("barrido_vivo") && t.hay("barrido_resto")); } catch (RuntimeException e) { es(n + ": " + e.getMessage(), false); } } }
    }
    static void medir() {
        for (int vuelta = 0; vuelta < 2; vuelta++) { Materia m = nueva(176, 150); byte agua = m.tabla.de("agua"), tinte = m.tabla.de("tinte"), humo = m.tabla.de("humo"); long suma = 0, mir = 0; int n = 900; long[] cada = new long[n]; int[] px = new int[176 * 150]; long pinta = 0;
            for (int i = 0; i < n; i++) { if (i < 300) { for (int k = 0; k < 4; k++) { m.echar(40 + k, 2, agua); m.echar(120 + k, 2, tinte); } } m.echar(88, 148, humo); long t = System.nanoTime(); m.paso(); t = System.nanoTime() - t; suma += t; mir += m.miradas; cada[i] = t; t = System.nanoTime(); m.pintar(px); pinta += System.nanoTime() - t; }
            java.util.Arrays.sort(cada); if (vuelta == 1) System.out.printf("176 × 150 celdas, 2.400 en movimiento: paso %.3f ms, 99 de cada 100 en menos de %.3f, el peor %.3f; pintar %.3f ms; mira %d celdas por paso%n", suma / 1e6 / n, cada[n * 99 / 100] / 1e6, cada[n - 1] / 1e6, pinta / 1e6 / n, mir / n); }
    }
}
