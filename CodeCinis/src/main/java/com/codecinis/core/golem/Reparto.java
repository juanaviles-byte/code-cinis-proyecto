package com.codecinis.core.golem;

import com.codecinis.core.vestuario.Vestuario;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Qué gólem le toca a cada aldea. No conoce Minecraft. El mundo se mira en cuadros, los mismos en que el juego reparte las
 * aldeas, y cada cuadro tiene uno de ocho puestos: dos son del gólem propio del lugar y seis de los que también calzan. Dos
 * cuadros que se tocan nunca comparten puesto, ni siquiera en diagonal: por eso dos aldeas vecinas del mismo lugar nunca
 * tienen el mismo.
 */
public final class Reparto {
    /** Trozos de mundo por lado de cada cuadro: igual que {@code structure_set/villages.json}. */
    public static final int CUADRO = 34;

    public record Lugar(String nombre, String estructura, String propio, List<String> otros, List<String> biomas) { }
    /** Un bloque, o una etiqueta si parte con «#», y a favor de quién pesa. */
    public record Bloque(String id, String golem, int peso) { }

    public final Map<String, Lugar> lugares = new LinkedHashMap<>();
    public final Map<String, String> oscuros = new LinkedHashMap<>();
    public final List<Bloque> bloques = new ArrayList<>();

    public static Reparto lee() {
        Reparto r = new Reparto();
        try (InputStream en = Vestuario.class.getResourceAsStream("/assets/codecinis/vestuario/golems_lugares.txt")) {
            for (String l : new String(Objects.requireNonNull(en, "golems_lugares.txt").readAllBytes(), StandardCharsets.UTF_8).split("\r?\n")) {
                if (l.isBlank() || l.startsWith("#")) continue; String[] p = l.trim().split("\\s+");
                switch (p[0]) {
                    case "lugar" -> r.lugares.put(p[1], new Lugar(p[1], p[2], p[3], List.of(p[4].split(",")), p.length > 5 ? List.of(p[5].split(",")) : List.of()));
                    case "oscuro" -> r.oscuros.put(p[1], p[2]);
                    case "bloque" -> { for (String b : p[3].split(",")) { String[] q = b.split("\\*"); r.bloques.add(new Bloque(q[0], p[1], Integer.parseInt(p[2]) * (q.length > 1 ? Integer.parseInt(q[1]) : 1))); } }
                    default -> throw new IllegalArgumentException("golems_lugares.txt: no entiendo " + l);
                }
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
        return r;
    }

    public Lugar deEstructura(String id) { for (Lugar l : lugares.values()) if (l.estructura.equals(id)) return l; return null; }

    /** El de la aldea de ese cuadro. {@code oscuro}: el del bioma oscuro en que cae, o nulo. */
    public String toca(long semilla, Lugar l, int cuadroX, int cuadroZ, String oscuro) {
        Traje.Azar a = new Traje.Azar(semilla * 31 + l.nombre.hashCode()); List<String> otros = new ArrayList<>(l.otros);
        for (int i = otros.size() - 1; i > 0; i--) Collections.swap(otros, i, a.de(i + 1)); // cada mundo los ordena distinto
        int impar = 1 + 2 * a.de(4), par = a.de(2) == 0 ? 2 : 6, desde = a.de(8); boolean cruza = a.de(2) == 0;
        int k = Math.floorMod((cruza ? par : impar) * cuadroX + (cruza ? impar : par) * cuadroZ + desde, 8);
        if (k == 0) return l.propio; if (k == 4) return oscuro == null ? l.propio : oscuro;
        return otros.get((k < 4 ? k - 1 : k - 2) % otros.size());
    }

    /** La semilla de un gólem: el mundo, su aldea y el lugar exacto donde apareció. */
    public static long semilla(long mundo, int aldeaX, int aldeaZ, int x, int y, int z) { return ((((mundo * 31 + aldeaX) * 0x9E3779B97F4A7C15L + aldeaZ) * 0xBF58476D1CE4E5B9L + x) * 0x94D049BB133111EBL + z) * 31 + y; }

    /** Todo lo que falta o sobra, en frases. */
    public List<String> revisa(Vestuario v) {
        List<String> mal = new ArrayList<>(); Set<String> salen = new HashSet<>(oscuros.values());
        for (Lugar l : lugares.values()) { salen.add(l.propio); salen.addAll(l.otros); if (l.otros.size() != 6) mal.add(l.nombre + ": deben ser seis"); if (new HashSet<>(l.otros).size() != l.otros.size() || l.otros.contains(l.propio)) mal.add(l.nombre + ": repite"); }
        for (Bloque b : bloques) if (!v.identidades.containsKey(b.golem)) mal.add("no existe " + b.golem);
        for (String s : salen) if (!v.identidades.containsKey(s)) mal.add("no existe " + s); for (Vestuario.Identidad i : v.identidades.values()) if (i.ser().equals("golem") && !salen.contains(i.nombre())) mal.add("no sale nunca: " + i.nombre());
        return mal;
    }
}
