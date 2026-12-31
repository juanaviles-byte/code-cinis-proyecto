package nexo.pruebas;

import java.io.File;
import java.nio.file.Files;
import java.util.*;
import nexo.ficha.Ficha;

/** Lo que comparten las dos vistas está escrito una sola vez: cada libro tiene su ficha y nadie la repite. */
public final class PruebaFichas {
    static int mal, bien; static void es(String que, boolean si) { if (si) bien++; else { mal++; System.out.println("FALTA " + que); } }
    static String lee(String f) throws Exception { return new String(Files.readAllBytes(new File(f).toPath()), "UTF-8"); }
    static Set<String> nombres(String carpeta) { Set<String> q = new TreeSet<>(); String[] l = new File(carpeta).list(); if (l != null) for (String s : l) if (s.endsWith(".txt")) q.add(s.substring(0, s.length() - 4)); return q; }
    static void codigo(File d, List<File> q) { File[] l = d.listFiles(); if (l != null) for (File f : l) if (f.isDirectory()) codigo(f, q); else if (f.getName().endsWith(".java")) q.add(f); }
    public static void main(String[] a) throws Exception {
        String F = "comun/recursos/fichas/", L = "motor/recursos/aspectos/", B = "bloques/recursos/clases/"; List<String> lista = Ficha.lista(lee(L + "lista.txt")); if (new File(L + "lista-autor.txt").exists()) lista.addAll(Ficha.lista(lee(L + "lista-autor.txt"))); es("la lista repite un libro", new HashSet<>(lista).size() == lista.size()); es("fichas y lista no calzan", nombres(F).equals(new TreeSet<>(lista))); es("dibujos de Bloques y lista no calzan", nombres(B).equals(new TreeSet<>(lista)));
        es("hay otra materia en motor", !new File("motor/recursos/materia").exists()); es("hay otra materia en bloques", !new File("bloques/recursos/materia").exists()); List<File> fuentes = new ArrayList<>(); for (String d : new String[] {"motor/src", "bloques/src", "bloques/app/src", "simulador/src", "app/src"}) codigo(new File(d), fuentes); es("no encontré el código", fuentes.size() > 80); Map<File, String> textos = new LinkedHashMap<>(); for (File f : fuentes) textos.put(f, lee(f.getPath()));
        for (String id : lista) { Ficha f = Ficha.leer(lee(F + id + ".txt")); es(id + ": la ficha dice " + f.id, f.id.equals(id)); boolean dicha = !f.frase.equals(f.nombre); /* sin frase aprobada, la ficha repite el nombre */ es(id + ": falta el artefacto", id.equals("inicial") == f.artefacto.isEmpty());
            for (String p : new String[] {L, B}) for (String r : lee(p + id + ".txt").split("\r?\n")) { es(p + id + " repite la ficha: " + r, !r.matches("(id|nombre|saludo|pilares|frase|portada|artefacto) .*") && !r.startsWith("textura brasa_viva ") && !r.startsWith("textura brasa_apagada ") && !r.startsWith("textura brasa_mala ") && !(dicha && r.contains(f.frase))); if (r.startsWith("brasa ")) es(p + id + " vuelve a dar color a la brasa", !r.matches(".* (borde|lava|vivo|grieta)=.*")); }
            for (Map.Entry<File, String> e : textos.entrySet()) { es(e.getKey() + " escribe el nombre " + f.nombre, !e.getValue().contains("\"" + f.nombre + "\"")); es(e.getKey() + " escribe la frase de " + id, !(dicha && e.getValue().contains(f.frase))); if (!f.artefacto.isEmpty()) es(e.getKey() + " escribe el artefacto " + f.artefacto, !e.getValue().contains("\"" + f.artefacto + "\"")); } }
        System.out.println("fichas: " + bien + " bien, " + mal + " mal"); System.exit(mal > 0 ? 1 : 0);
    }
}
