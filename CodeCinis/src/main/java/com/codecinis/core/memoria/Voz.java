package com.codecinis.core.memoria;

import java.util.*;

/**
 * Como lo dice la gente. El libro narra; un vecino no: habla de lo que vio o le contaron, a su manera, y si algo parecido le toco vivir, sale.
 * Aqui solo se eligen las frases, por clave. Los textos estan en {@code codecinis.voz}.
 */
public final class Voz {
    /** Una frase y lo que lleva adentro. */
    public record Frase(String clave, List<String> con) { Frase(String c, String... con) { this("codecinis.voz." + c, List.of(con)); } }
    /** Quien habla: su oficio, sus dos rasgos y lo que le paso, lo mas pesado primero. Sin rasgos, habla como cualquiera. */
    public record Boca(String rol, List<String> como, List<String> pasado) {
        /** De las doce maneras de ser, cuatro maneras de hablar. */
        public String habla() { return switch (como.isEmpty() ? "" : como.get(0)) { case "austera", "callada", "orgullosa", "terca" -> "seca"; case "bromista", "curiosa", "coleccionista" -> "viva"; case "miedosa", "ordenada" -> "cauta"; default -> "calida"; }; }
        String abre() { return rol.equals("abuelo") ? "mayor" : habla(); }
    }
    /** Lo que alguien puede contar, y como le cae. Lo que no esta aqui se cuenta como lo tiene el libro. */
    private static final Map<String, Boolean> CAE = Map.ofEntries(Map.entry("aldeano_golpeado", false), Map.entry("aldeano_muerto", false), Map.entry("aldeano_ayudado", true), Map.entry("aldeano_curado", true), Map.entry("encargo_hecho", true), Map.entry("pueblo_conocido", true), Map.entry("acuerdo_cumplido", true), Map.entry("acuerdo_roto", false), Map.entry("acuerdo_reparado", true), Map.entry("posta_llego", true), Map.entry("posta_tarde", false), Map.entry("posta_perdida", false), Map.entry("posta_recuperada", true), Map.entry("paso_tenido", true), Map.entry("paso_abierto", false), Map.entry("pacto_cumplido", true), Map.entry("pacto_roto", false), Map.entry("duelo_entre", true), Map.entry("duelo_ganado.con", true), Map.entry("duelo_perdido.con", true), Map.entry("duelo_empatado", true), Map.entry("mundo_razon", true), Map.entry("mundo_trato", true), Map.entry("batalla_ganada", true), Map.entry("batalla_perdida", false));
    /** Los que tienen otra manera de decirse si le paso a quien habla. */ private static final Set<String> MIO = Set.of("aldeano_golpeado", "aldeano_ayudado", "aldeano_curado", "acuerdo_cumplido", "acuerdo_roto", "acuerdo_reparado");
    /** Que parte de su vida le toca cada cosa. */
    private static final Map<String, List<String>> TOCA = Map.ofEntries(Map.entry("aldeano_golpeado", List.of("golpe_jugador", "sobrevivio_ataque")), Map.entry("aldeano_muerto", List.of("perdio_hijo", "perdio", "sobrevivio_ataque")), Map.entry("aldeano_ayudado", List.of("sobrevivio_ataque", "lo_ayudo_jugador", "fue_guardia")), Map.entry("aldeano_curado", List.of("estuvo_enfermo", "perdio")), Map.entry("encargo_hecho", List.of("lo_ayudo_jugador")), Map.entry("pueblo_conocido", List.of("fue_viajera", "vino_de")), Map.entry("acuerdo_roto", List.of("espera_a_alguien")), Map.entry("posta_tarde", List.of("paso_hambre", "estuvo_enfermo")), Map.entry("posta_perdida", List.of("paso_hambre", "fue_viajera")), Map.entry("posta_llego", List.of("estuvo_enfermo")), Map.entry("posta_recuperada", List.of("estuvo_enfermo", "paso_hambre")), Map.entry("paso_tenido", List.of("fue_guardia", "sobrevivio_ataque")), Map.entry("paso_abierto", List.of("sobrevivio_ataque")), Map.entry("pacto_roto", List.of("espera_a_alguien")), Map.entry("mundo_razon", List.of("pelea_familia")), Map.entry("mundo_trato", List.of("pelea_familia")), Map.entry("batalla_ganada", List.of("fue_guardia", "sobrevivio_ataque")), Map.entry("batalla_perdida", List.of("sobrevivio_ataque")));
    private Voz() { }
    public static Set<String> sabe() { return CAE.keySet(); }

    /**
     * Lo que alguien cuenta de un hecho. {@code que}: el tipo, con «.con» si fue entre dos. {@code mio}: le paso a quien habla; {@code tuyo}, a
     * quien escucha. {@code fuente}: quien se lo conto, o vacio. {@code con}: el dato, con quien y quien lo hizo. Vacio: no hay manera propia.
     */
    public static List<Frase> cuenta(Boca b, String que, boolean visto, boolean mio, boolean tuyo, String fuente, List<String> con, int azar) {
        Boolean bien = CAE.get(que); if (bien == null) return List.of(); List<Frase> l = new ArrayList<>(); boolean suyo = mio && MIO.contains(que);
        if (!suyo) l.add(visto ? new Frase("vi." + b.abre()) : fuente.isEmpty() ? new Frase("oi." + b.abre() + ".nadie") : new Frase("oi." + b.abre(), fuente));
        l.add(new Frase("codecinis.voz.h." + que + (suyo ? ".mi" : tuyo && que.equals("duelo_entre") ? ".tu" : ""), con)); String t = toca(b, que); if (!t.isEmpty()) l.add(new Frase("vida." + t)); else if (!b.como.isEmpty()) l.add(queda(b, bien, azar)); return List.copyOf(l);
    }
    private static Frase queda(Boca b, boolean bien, int azar) { return new Frase("queda." + (bien ? "bien." : "mal.") + b.como.get(Math.floorMod(azar, b.como.size()))); }
    /** Lo que vivio y se parece a eso, o nada. */
    static String toca(Boca b, String que) { for (String k : TOCA.getOrDefault(que, List.of())) for (String p : b.pasado) { String s = p.contains(":") ? p.substring(0, p.indexOf(':')) : p; if (s.equals(k) || k.equals("perdio") && Set.of("perdio_pareja", "perdio_padres", "perdio_hermano", "perdio_amigo").contains(s)) return k; } return ""; }
    /** Lo que siente por quien le habla. {@code faceta}: «confianza», o vacio si todavia no se conocen. */
    public static Frase siente(Boca b, String faceta, boolean mas) { return new Frase("siente." + (faceta.isEmpty() ? "nada" : faceta + (mas ? ".mas" : ".menos")) + "." + b.habla()); }
    /** Lo de la puerta. {@code clave}: la que anota el libro, «codecinis.cronica.n.rescate.despues». */
    public static Frase puerta(String clave, String rol) { String k = clave.substring(clave.indexOf(".n.") + 3); for (String q : List.of("propio.", "otro.")) if (k.startsWith(q)) k = k.substring(q.length()); return new Frase("n." + (rol.isEmpty() ? "otro" : rol) + "." + k); }
}
