package com.codecinis.core.hogar;

import com.codecinis.core.hogar.Casa.*;
import java.util.*;
import java.util.function.Predicate;

/**
 * Arma una casa por dentro. Primero mira quien vive ahi y decide que le hace falta; despues busca donde cabe cada conjunto, probando
 * paredes, rincones y ventanas, y no deja nada que corte el paso: tras cada mueble vuelve a caminar la casa entera desde la puerta.
 */
public final class Amoblador {
    private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
    private final Casa c; private final Quien q; private final Libro l; private final Tipo t; private final Estilo e; private final Map<String, Integer> vistos; private final Random r; private final Plan plan = new Plan();
    /** 0 libre, 1 choca, 2 se puede pisar. */ private final byte[] ocupa; private final boolean[] guarda, sabido; private final int[] marca; private int vuelta; private final int[] cola; private final Map<String, Integer> puestos = new HashMap<>(); private final Set<Integer> tomadas = new HashSet<>();
    /** Delante de puertas, huecos y escaleras, y cuanto lugar para dos habia al empezar, por cuarto. */ private boolean[] guarda0; private Map<Cuarto, Integer> anchos0; /** Para comparar en las pruebas. */ public static boolean deADos = true;
    private final List<int[]> entradas = new ArrayList<>(), debe = new ArrayList<>(); private int marcos;
    private static final int MARCOS = 4;

    private Amoblador(Casa c, Quien q, Tipo t, Libro l, Predicate<String> existe, Map<String, Integer> vistos) {
        this.c = c; this.q = q; this.t = t; this.l = l; this.vistos = vistos; r = new Random(q.semilla() * 0x9E3779B97F4A7C15L ^ 0x5DEECE66DL); for (int i = 0; i < 3; i++) r.nextInt(); e = new Estilo(l, t, q, existe, vistos, r); int n = c.celdas(); ocupa = new byte[n]; guarda = new boolean[n]; sabido = new boolean[n]; marca = new int[n]; cola = new int[n]; plan.madera = e.madera; plan.colores = e.color + " " + e.otro;
    }

    // ------------------------------------------------------------------ lo que se le puede pedir

    /** Una casa entera, desde cero. */
    public static Plan casa(Casa c, Quien q, Tipo t, Libro l, Predicate<String> existe, Map<String, Integer> vistos, int camas) { Amoblador a = new Amoblador(c, q, t, l, existe, vistos); a.prepara(); a.vive(camas); return a.termina(); }
    /** Un edificio de todos. {@code q} es quien trabaja ahi. */
    public static Plan lugar(Casa c, String lugar, Quien q, Tipo t, Libro l, Predicate<String> existe, Map<String, Integer> vistos) { Amoblador a = new Amoblador(c, q, t, l, existe, vistos); a.prepara(); a.sirve(l.lugares.get(lugar)); return a.termina(); }
    /** Un edificio donde ademas vive alguien: abajo se atiende, y en los cuartos de dormir manda quien duerme ahi. */
    public static Plan edificio(Casa c, String lugar, Quien q, Tipo t, Libro l, Predicate<String> existe, Map<String, Integer> vistos, int camas) {
        Amoblador a = new Amoblador(c, q, t, l, existe, vistos); a.prepara(); List<Cuarto> todos = List.copyOf(c.cuartos), suyos = todos.stream().filter(k -> k.uso().equals("dormir")).toList(), de = todos.stream().filter(k -> !k.uso().equals("dormir")).toList(); if (de.isEmpty()) { de = todos; suyos = List.of(); }
        boolean aparte = !suyos.isEmpty();
        List<Cama> cs = List.copyOf(c.camas); c.cuartos.clear(); c.cuartos.addAll(suyos); c.camas.removeIf(k -> c.cuarto(k.x(), k.y(), k.z()) == null); if (!suyos.isEmpty()) { a.duerme(camas - (cs.size() - c.camas.size())); a.cuenta(); for (String g : q.rasgos()) a.pon("rasgo_" + g, "", .45); a.detalle("guarda"); a.pon("ropa", "", .45); a.pon("ventana", "", .42); a.pon("pared", "", 1); a.pon("pared", "", 1); a.pon("alfombra", "", 1); a.detalle("quiere"); }
        c.cuartos.clear(); c.cuartos.addAll(de); c.camas.clear(); for (Cama k : cs) if (c.cuarto(k.x(), k.y(), k.z()) != null) c.camas.add(k); String cama = lugar.equals("curar") ? "camillas" : lugar.equals("guardia") ? "catre" : "cama"; for (Cama k : c.camas) { if (!a.elige(l.grupo(cama), "", .8, k)) a.elige(l.grupo("cama_sola"), "", .9, k); a.plan.camas.add(new int[]{k.x(), k.y(), k.z()}); }
        if (!aparte && camas > cs.size() && !lugar.equals("curar")) a.pon(lugar.equals("guardia") ? "catre" : "cama", "", .5); a.sirve(l.lugares.get(lugar)); c.cuartos.clear(); c.cuartos.addAll(todos); return a.termina();
    }
    /** Con mesura: pocas cosas de quien vive ahi, sobre una casa que ya tenia lo suyo. */
    public static Plan completa(Casa c, Quien q, Tipo t, Libro l, Predicate<String> existe, Map<String, Integer> vistos) {
        Amoblador a = new Amoblador(c, q, t, l, existe, vistos); a.prepara(); a.cuenta(); int n = 0; for (String g : q.rasgos()) if (a.pon("rasgo_" + g, "", .4)) n++; if (a.pon("ventana", "", .4)) n++; if (n < 2) a.pon("pared", "", .4); if (n < 2) a.pon("oficio_chico", "", .4); return a.termina();
    }
    /** Solo camas, para que cada cual tenga donde dormir antes de saber quien es. */
    public static Plan camas(Casa c, Quien q, Tipo t, Libro l, Predicate<String> existe, Map<String, Integer> vistos, int camas) { Amoblador a = new Amoblador(c, q, t, l, existe, vistos); a.prepara(); a.duerme(camas); return a.plan; }
    /** Un solo grupo mas, para cuando la vida de alguien cambia. */
    public static Plan suma(Casa c, Quien q, Tipo t, Libro l, Predicate<String> existe, Map<String, Integer> vistos, String grupo) { Amoblador a = new Amoblador(c, q, t, l, existe, vistos); a.prepara(); a.pon(grupo, "", .7); a.plan.accesos.addAll(a.debe); return a.plan; }

    // ------------------------------------------------------------------ caminar

    private boolean paso(int x, int y, int z) { byte b = c.que(x, y, z); return b == Casa.PASO || b == Casa.PUERTA; }
    private boolean libre(int x, int y, int z) { byte b = c.que(x, y, z); return (b == Casa.AIRE || b == Casa.SUAVE || b == Casa.PUERTA || b == Casa.PASO) && c.dentro(x, y, z) && ocupa[c.i(x, y, z)] != 1; }
    /** Alguien puede estar parado ahi. */
    private boolean pisa(int x, int y, int z) {
        if (!libre(x, y, z)) return false; if (c.que(x, y, z) == Casa.PASO) return true; if (y + 1 < c.Y && !libre(x, y + 1, z)) return false; byte b = c.que(x, y - 1, z);
        if (b == Casa.PASO) return true; return (b == Casa.LLENO || b == Casa.ESTORBO) && (y == 0 || ocupa[c.i(x, y - 1, z)] == 0);
    }
    /** Camina desde las entradas y deja marcado donde se puede llegar. Devuelve cuantos lugares son. */
    private int camina() {
        vuelta++; int n = 0, k = 0; for (int[] p : entradas) { int i = c.i(p[0], p[1], p[2]); if (marca[i] != vuelta && pisa(p[0], p[1], p[2])) { marca[i] = vuelta; cola[n++] = i; } }
        while (k < n) { int i = cola[k++], x = i % c.X, z = i / c.X % c.Z, y = i / (c.X * c.Z); boolean p = c.que(x, y, z) == Casa.PASO;
            for (int d = 0; d < 4; d++) for (int s = -1; s <= 1; s++) { int a = x + DX[d], b = z + DZ[d], h = y + s; if (!c.dentro(a, h, b)) continue; int j = c.i(a, h, b); if (marca[j] == vuelta || !pisa(a, h, b)) continue; if (s != 0 && !p && c.que(a, h, b) != Casa.PASO && c.que(x, y - 1, z) != Casa.PASO && c.que(a, h - 1, b) != Casa.PASO) continue; marca[j] = vuelta; cola[n++] = j; }
            for (int s = -1; s <= 1; s += 2) if (c.dentro(x, y + s, z)) { int j = c.i(x, y + s, z); if (marca[j] != vuelta && (p || c.que(x, y + s, z) == Casa.PASO) && libre(x, y + s, z)) { marca[j] = vuelta; cola[n++] = j; } } }
        return n;
    }
    /** Cuanto queda por donde caben dos: cuadrados de dos por dos a los que se llega, tambien de a dos, desde una puerta o una escalera. Uno por cuarto. */
    private Map<Cuarto, Integer> anchos() {
        Map<Cuarto, Integer> n = new HashMap<>(); boolean[] ya = new boolean[c.celdas()]; int[] q = new int[c.celdas()]; int k = 0, m = 0; for (int i = 0; i < c.celdas(); i++) { int x = i % c.X, z = i / c.X % c.Z, y = i / (c.X * c.Z); if (par(x, y, z) && (guarda0[i] || guarda0[c.i(x + 1, y, z)] || guarda0[c.i(x, y, z + 1)] || guarda0[c.i(x + 1, y, z + 1)])) { ya[i] = true; q[m++] = i; } }
        while (k < m) { int i = q[k++], x = i % c.X, z = i / c.X % c.Z, y = i / (c.X * c.Z); for (Cuarto u : c.cuartos) if (y == u.y1() && x >= u.x1() && x < u.x2() && z >= u.z1() && z < u.z2()) n.merge(u, 1, Integer::sum); for (int d = 0; d < 4; d++) { int a = x + DX[d], b = z + DZ[d]; if (!par(a, y, b) || ya[c.i(a, y, b)]) continue; ya[c.i(a, y, b)] = true; q[m++] = c.i(a, y, b); } } return n;
    }
    private boolean par(int x, int y, int z) { return c.dentro(x, y, z) && c.dentro(x + 1, y, z + 1) && pisa(x, y, z) && pisa(x + 1, y, z) && pisa(x, y, z + 1) && pisa(x + 1, y, z + 1); }
    /** Si en cada cuarto sigue quedando un lugar donde caben dos y por donde llegar de a dos. Donde nunca lo hubo, no se pide. */
    private boolean holgado() { if (anchos0 == null || !deADos) return true; Map<Cuarto, Integer> n = anchos(); for (Cuarto u : c.cuartos) if (n.getOrDefault(u, 0) < Math.min(anchos0.getOrDefault(u, 0), 2)) return false; return true; }
    private boolean llega(int[] p) { return marca[c.i(p[0], p[1], p[2])] == vuelta; }

    private void prepara() {
        // Se entra por las puertas. Si no hay ninguna (una seta abierta, una cueva), por el rincon mas grande.
        for (int y = 0; y < c.Y; y++) for (int z = 0; z < c.Z; z++) for (int x = 0; x < c.X; x++) { byte b = c.que(x, y, z); if (b != Casa.PUERTA && b != Casa.PASO) continue; if (b == Casa.PUERTA && c.que(x, y - 1, z) != Casa.PUERTA) entradas.add(new int[]{x, y, z});
            // Delante de una puerta y junto a una escalera no va nada.
            for (int d = 0; d < 4; d++) for (int s = 0; s < 2; s++) { int a = x + DX[d], f = z + DZ[d]; if (c.dentro(a, y + s, f) && c.que(a, y + s, f) == Casa.AIRE && c.cuarto(a, y + s, f) != null) guarda[c.i(a, y + s, f)] = true; } if (b == Casa.PASO) for (int s = 1; s < 3; s++) if (c.dentro(x, y + s, z)) guarda[c.i(x, y + s, z)] = true;
            // Detras de una puerta, dos pasos libres: uno entra mientras otro sale.
            if (b == Casa.PUERTA) for (int d = 0; d < 4; d++) for (int s = 0; s < 2; s++) { int a = x + DX[d] * 2, f = z + DZ[d] * 2; if (c.dentro(a, y + s, f) && c.que(a, y + s, f) == Casa.AIRE && c.cuarto(a, y + s, f) != null && c.que(x + DX[d], y + s, z + DZ[d]) == Casa.AIRE) guarda[c.i(a, y + s, f)] = true; } }
        // Un hueco en un muro de adentro es un paso: delante no va nada.
        for (Cuarto k : c.cuartos) for (int z = k.z1() - 1; z <= k.z2() + 1; z++) for (int x = k.x1() - 1; x <= k.x2() + 1; x++) { int y = k.y1(); if (!c.dentro(x, y, z) || c.que(x, y, z) != Casa.AIRE || c.cuarto(x, y, z) != null || !pisa(x, y, z)) continue; for (int d = 0; d < 4; d++) for (int s = 0; s < 2; s++) { int a = x + DX[d], f = z + DZ[d]; if (c.dentro(a, y + s, f) && c.que(a, y + s, f) == Casa.AIRE && c.cuarto(a, y + s, f) != null) guarda[c.i(a, y + s, f)] = true; } }
        if (entradas.isEmpty()) { int mejor = 0; int[] de = null; for (Cuarto k : c.cuartos) for (int z = k.z1(); z <= k.z2(); z++) for (int x = k.x1(); x <= k.x2(); x++) if (pisa(x, k.y1(), z) && marca[c.i(x, k.y1(), z)] == 0) { entradas.clear(); entradas.add(new int[]{x, k.y1(), z}); int n = camina(); if (n > mejor) { mejor = n; de = entradas.get(0); } } entradas.clear(); if (de != null) entradas.add(de); }
        guarda0 = guarda.clone(); anchos0 = anchos();
        camina(); for (int[] p : c.puntos) if (c.dentro(p[0], p[1], p[2]) && llega(p)) { debe.add(p); guarda[c.i(p[0], p[1], p[2])] = true; } for (int[] p : List.copyOf(entradas)) if (llega(p)) debe.add(p);
        for (int i = 0; i < c.celdas(); i++) { sabido[i] = marca[i] == vuelta; int x = i % c.X, z = i / c.X % c.Z, y = i / (c.X * c.Z); if (sabido[i] && c.que(x, y, z) == Casa.PASO) debe.add(new int[]{x, y, z}); }
        for (Cuarto k : c.cuartos) for (int z = k.z1(); z <= k.z2(); z++) for (int x = k.x1(); x <= k.x2(); x++) if (pisa(x, k.y1(), z)) plan.suelo++;
    }

    // ------------------------------------------------------------------ que hace falta

    private void vive(int camas) {
        // Primero lo que dice quien es: donde duerme, lo que le paso y lo que hace. Lo demas se acomoda en lo que quede.
        duerme(camas); boolean goloso = q.es("golosa"); cuenta(); if (!pon("oficio_" + q.oficio(), "trabajar", .5)) pon("oficio_chico", "trabajar", .5); pon("fogon", "cocinar", .55); pon(q.duermen() == 1 ? "comer_solo" : q.duermen() == 2 ? "comer_dos" : "comer_varios", "comer", .55);
        pon("despensa", "guardar", .5); if (goloso) pon("despensa", "guardar", .5); for (String g : q.rasgos()) pon("rasgo_" + g, "", .5); detalle("guarda"); pon("tipo_" + t.id, "", .5); if (!q.es("austera")) pon("ventana", "", .5); detalle("quiere"); for (String o : q.tambien()) pon("oficio_" + o, "trabajar", .45); detalle("sabe"); if (q.ninos() > 0) pon("ninos", "dormir", .5); if (q.abuelos() > 0) pon("abuelos", "estar", .5);
        double tope = q.es("austera") ? .3 : q.es("coleccionista") ? .5 : q.es("ordenada") ? .36 : .42; if (!q.es("austera")) pon("estar", "estar", tope); pon("ropa", "dormir", tope);
        int paredes = q.es("austera") ? 1 : Math.min(5, 1 + plan.suelo / 14); for (int i = 0; i < paredes; i++) pon("pared", "", 1); pon("techo", "", 1); if (!q.es("austera") || r.nextInt(3) == 0) pon("alfombra", q.duermen() > 1 ? "estar" : "", 1); if (plan.suelo > 45) pon("alfombra", "dormir", 1);
        llena("chico", tope * .8, plan.suelo / 7 + 1);
    }
    /** Algo chico de como es: lo que guarda, lo que quisiera, lo que sabe hacer. Solo si lo tiene. */
    private void detalle(String que) { for (String p : q.pasado()) if (p.startsWith(que + ":")) { List<Conjunto> s = new ArrayList<>(); for (Conjunto x : l.grupo(que)) if (x.pasados().contains(p)) s.add(x); elige(s, "", .5, null); return; } }
    /** Lo que le paso, lo mas pesado primero. Una sola cosa por casa: si hubiera cinco, ninguna diria nada. */
    private void cuenta() {
        for (String p : q.pasado()) { String k = p.split(":")[0]; List<Conjunto> s = new ArrayList<>(); for (Conjunto x : l.grupo("cuenta")) if (x.pasados().contains(p) || x.pasados().contains(k)) s.add(x); if (elige(s, "", .55, null)) { plan.cuenta = p; return; } }
        List<Conjunto> s = new ArrayList<>(); for (Conjunto x : l.grupo("cuenta")) if (x.pasados().isEmpty()) s.add(x); if (elige(s, "", .55, null)) plan.cuenta = "asi_es";
    }
    private void duerme(int camas) {
        for (Cama k : c.camas) if (tomadas.add(c.i(k.x(), k.y(), k.z()))) { if (!elige(l.grupo(chica(tomadas.size() - 1) ? "cama_nino" : "cama"), "dormir", .7, k)) elige(l.grupo("cama_sola"), "dormir", .9, k); plan.camas.add(new int[]{k.x(), k.y(), k.z()}); }
        int faltan = camas - c.camas.size(), van = c.camas.size(); if (faltan >= 2 && q.adultos() >= 2 && van == 0 && pon("cama_doble", "dormir", .7)) { faltan -= 2; van += 2; } while (faltan-- > 0) { if (!pon(chica(van) ? "cama_nino" : "cama", "dormir", .7) && !pon("cama_sola", "dormir", .9)) break; van++; }
    }
    private boolean chica(int n) { return n >= q.duermen() - q.ninos() && q.ninos() > 0; }
    private void sirve(Libro.Lugar x) {
        for (String n : x.necesita()) { String[] p = n.split("\\*"); if (p[0].equals("cuenta")) { if (plan.cuenta.isEmpty()) cuenta(); continue; } int v = p.length > 1 ? Integer.parseInt(p[1]) : 1; for (int i = 0; i < v; i++) if (!pon(p[0].replace("{t}", t.id).replace("{o}", q.oficio()), "", x.tope())) break; }
        llena(x.chico(), x.llena(), plan.suelo / 4 + 1);
    }
    private void llena(String g, double hasta, int veces) { for (int i = 0; i < veces && plan.ocupado < plan.suelo * hasta; i++) if (!pon(g, "", hasta) && (g.equals("chico") || !pon("chico", "", hasta))) return; }

    // ------------------------------------------------------------------ elegir y poner

    private static final Map<String, List<String>> SI_NO = Map.of("dormir", List.of("dormir", "estar"), "comer", List.of("estar", "cocinar"), "cocinar", List.of("cocinar", "estar"), "trabajar", List.of("trabajar", "estar", "dormir"), "guardar", List.of("guardar", "cocinar", "estar"), "estar", List.of("estar", "dormir"));
    private boolean pon(String grupo, String uso, double tope) { return elige(l.grupo(grupo), uso, tope, null); }
    /** Sortea entre los que calzan, y lo que ya se vio en la aldea pesa menos. Prueba hasta que uno quepa. */
    private boolean elige(List<Conjunto> de, String uso, double tope, Cama ancla) {
        List<Conjunto> s = new ArrayList<>(de); double[] w = new double[s.size()]; double suma = 0; for (int i = 0; i < w.length; i++) { Conjunto x = s.get(i); w[i] = puestos.getOrDefault(x.id, 0) >= x.uno || ancla != null && !x.cama ? 0 : x.calza(t.id, q) / (1 + 2.5 * vistos.getOrDefault(x.id, 0)); suma += w[i]; }
        for (int v = 0; v < 14 && suma > 1e-6; v++) { double a = r.nextDouble() * suma; int i = 0; while (i < w.length - 1 && (a -= w[i]) > 0) i++; while (i > 0 && w[i] == 0) i--; if (w[i] == 0) return false; if (cabe(s.get(i), uso, tope, ancla)) return true; suma -= w[i]; w[i] = 0; } return false;
    }
    private record Va(Cuarto k, int x, int y, int z, int g, boolean esp, double vale) { }

    private boolean cabe(Conjunto s, String uso, double tope, Cama ancla) {
        String[][][] b = new String[s.alto][s.fondo][s.ancho]; int suyos = 0; for (int y = 0; y < s.alto; y++) for (int f = 0; f < s.fondo; f++) for (int a = 0; a < s.ancho; a++) { String x = s.en(y, f, a); if (x == null) continue; if (x == Conjunto.PARA || x == Conjunto.VACIO) { b[y][f][a] = x; continue; } x = e.resuelve(x); if (x == null) return false; if (x.startsWith(Bloque.MARCO)) suyos++; b[y][f][a] = x.equals("air") ? null : x; } if (marcos + suyos > MARCOS) return false;
        List<Cuarto> ks = new ArrayList<>(); if (uso.isEmpty()) { ks.addAll(c.cuartos); Collections.shuffle(ks, r); } else { for (String u : SI_NO.getOrDefault(uso, List.of(uso))) { List<Cuarto> m = new ArrayList<>(); for (Cuarto k : c.cuartos) if (k.uso().equals(u)) m.add(k); Collections.shuffle(m, r); ks.addAll(m); } for (Cuarto k : c.cuartos) if (!ks.contains(k)) ks.add(k); }
        if (ancla != null) { ks.clear(); Cuarto k = c.cuarto(ancla.x(), ancla.y(), ancla.z()); if (k == null) k = new Cuarto(0, ancla.y(), 0, c.X - 1, Math.min(c.Y - 1, ancla.y() + 3), c.Z - 1, "dormir"); ks.add(k); }
        for (Cuarto k : ks) { if (s.donde != Conjunto.Donde.PARED && s.donde != Conjunto.Donde.TECHO && s.donde != Conjunto.Donde.SUELO && lleno(k) > tope) continue; List<Va> va = new ArrayList<>();
            for (int g = 0; g < 4; g++) for (int m = 0; m < 2; m++) { int an = g % 2 == 0 ? s.ancho : s.fondo, fo = g % 2 == 0 ? s.fondo : s.ancho; for (int z = k.z1(); z + fo - 1 <= k.z2(); z++) for (int x = k.x1(); x + an - 1 <= k.x2(); x++) { int y = k.y1(); if (s.donde == Conjunto.Donde.TECHO) { y = techo(k, x + an / 2, z + fo / 2); if (y - s.alto + 1 < k.y1()) continue; } double p = prueba(s, b, k, x, y, z, g, m == 1, ancla); if (p > -1e8) va.add(new Va(k, x, y, z, g, m == 1, p + r.nextDouble() * 1.6)); } }
            va.sort((i, j) -> Double.compare(j.vale, i.vale)); for (int i = 0; i < Math.min(12, va.size()); i++) if (asienta(s, b, va.get(i), ancla != null)) return true; }
        return false;
    }
    private double lleno(Cuarto k) { int n = 0, v = 0; for (int z = k.z1(); z <= k.z2(); z++) for (int x = k.x1(); x <= k.x2(); x++) { if (c.que(x, k.y1(), z) != Casa.LLENO) n++; if (c.dentro(x, k.y1(), z) && (ocupa[c.i(x, k.y1(), z)] == 1 || c.que(x, k.y1(), z) == Casa.ESTORBO)) v++; } return n == 0 ? 1 : v / (double) n; }
    /** El aire mas alto de esa columna, con algo firme encima. */
    private int techo(Cuarto k, int x, int z) { for (int y = Math.min(k.y2(), c.Y - 1); y >= k.y1(); y--) if (c.que(x, y, z) == Casa.AIRE && (y + 1 >= c.Y || c.que(x, y + 1, z) != Casa.AIRE)) return y; return -1; }

    private static int gx(Conjunto s, int f, int a, int g, boolean m) { if (m) a = s.ancho - 1 - a; return switch (g) { case 0 -> a; case 1 -> s.fondo - 1 - f; case 2 -> s.ancho - 1 - a; default -> f; }; }
    private static int gz(Conjunto s, int f, int a, int g, boolean m) { if (m) a = s.ancho - 1 - a; return switch (g) { case 0 -> f; case 1 -> a; case 2 -> s.fondo - 1 - f; default -> s.ancho - 1 - a; }; }
    private static int cara(String b) { int i = b.indexOf("facing="); if (i < 0) return -1; for (int d = 0; d < 4; d++) if (b.startsWith(Estilo.CARA[d], i + 7)) return d; return -1; }

    /** Cuanto gusta ese lugar, o muy poco si no se puede. */
    private double prueba(Conjunto s, String[][][] b, Cuarto k, int ox, int oy, int oz, int g, boolean m, Cama ancla) {
        final double NO = -1e9; double p = 0; boolean ventana = false, techo = s.donde == Conjunto.Donde.TECHO, suelo = s.donde == Conjunto.Donde.SUELO; int van = 0, si = 0, toca = 0, cuantas = 0, sueltas = 0, fila = 0;
        for (int y = 0; y < s.alto; y++) for (int f = 0; f < s.fondo; f++) for (int a = 0; a < s.ancho; a++) {
            String v = b[y][f][a]; if (v == null) continue; int x = ox + gx(s, f, a, g, m), z = oz + gz(s, f, a, g, m), h = techo ? oy - y : oy + y; if (!c.dentro(x, h, z)) return NO; int i = c.i(x, h, z); byte hay = c.que(x, h, z); boolean cm = v.contains("part=");
            if (cm && ancla != null) { boolean cab = v.contains("part=head"); int ax = cab ? ancla.x() : ancla.x() - DX[ancla.mira()], az = cab ? ancla.z() : ancla.z() - DZ[ancla.mira()]; if (g != ancla.mira() || x != ax || z != az || h != ancla.y()) return NO; continue; }
            if (suelo) { van++; if (hay == Casa.AIRE && ocupa[i] == 0 && k.tiene(x, h, z) && c.que(x, h - 1, z) == Casa.LLENO) si++; continue; }
            if (f == 0 && y == 0 && !techo && c.que(x + DX[g], oy + 1, z + DZ[g]) == Casa.VENTANA) ventana = true;
            if (v == Conjunto.PARA) { if (!pisa(x, h, z)) return NO; continue; } if (v == Conjunto.VACIO) { if (hay != Casa.AIRE || ocupa[i] != 0) return NO; continue; }
            if (hay != Casa.AIRE || ocupa[i] != 0 || !k.tiene(x, h, z)) return NO; String w = Estilo.gira(v, g, m); boolean suave = Bloque.suave(w); if (!suave && guarda[i]) return NO;
            if (y == 0 && !techo && !Bloque.colgado(w)) { byte q0 = c.que(x, h - 1, z); if (q0 != Casa.LLENO || h > 0 && ocupa[c.i(x, h - 1, z)] != 0) return NO; }
            if (Bloque.colgado(w)) { int d = cara(w); if (d < 0) return NO; int bx = x - DX[d], bz = z - DZ[d]; if (c.que(bx, h, bz) != Casa.LLENO && !esMio(s, b, y, bx - ox, bz - oz, g, m)) return NO; }
            if (techo && y == 0 && Bloque.deTecho(w) && c.que(x, h + 1, z) != Casa.LLENO) return NO; if (techo && !suave && h < k.y1() + 2 && ocupa[c.i(x, k.y1(), z)] == 0) return NO;
            if (!techo) { int bx = x + DX[g], bz = z + DZ[g]; if (f == 0 && s.donde != Conjunto.Donde.CENTRO) { byte q0 = c.que(bx, h, bz); if (y == 0 && ancla == null && s.donde != Conjunto.Donde.PARED) { fila++; if (q0 != Casa.LLENO && q0 != Casa.VENTANA) sueltas++; } if (s.donde == Conjunto.Donde.PARED && q0 != Casa.LLENO) return NO; if (y >= 1 && q0 == Casa.VENTANA && !suave) p -= s.donde == Conjunto.Donde.VENTANA ? .3 : 4; } }
            if (y == 0 && !suave && !techo) { cuantas++; for (int d = 0; d < 4; d++) { int nx = x + DX[d], nz = z + DZ[d]; if (c.que(nx, h, nz) != Casa.AIRE || c.dentro(nx, h, nz) && ocupa[c.i(nx, h, nz)] == 1) toca++; } }
        }
        // En una casa redonda no todo el mueble toca la pared: basta con la mitad.
        if (sueltas * 2 > fila) return NO; p -= sueltas * 1.4; if (suelo) return si < van * .84 || si < 2 ? NO : si; if (s.donde == Conjunto.Donde.VENTANA && !ventana) return NO;
        if (s.donde == Conjunto.Donde.RINCON) { int x = ox + gx(s, 0, 0, g, m), z = oz + gz(s, 0, 0, g, m), d = m ? 1 : 3; d = (d + g) % 4; byte q0 = c.que(x + DX[d], oy, z + DZ[d]); if (q0 != Casa.LLENO && q0 != Casa.VENTANA) return ancla == null ? NO : p - 1; p += 1.5; }
        if (cuantas > 0) p += (s.donde == Conjunto.Donde.CENTRO ? -.5 : 1.2) * toca / cuantas; int mx = ox + (g % 2 == 0 ? s.ancho : s.fondo) / 2, mz = oz + (g % 2 == 0 ? s.fondo : s.ancho) / 2;
        // Lo que cuenta algo se ve desde la entrada; lo demas, da igual.
        if (s.grupo.equals("cuenta") && !entradas.isEmpty()) { int[] d = entradas.get(0); if (Math.abs(d[1] - oy) <= 1 && ve(d[0], d[2], mx, mz, oy)) p += 3; p -= .08 * (Math.abs(d[0] - mx) + Math.abs(d[2] - mz)); }
        if (techo || s.donde == Conjunto.Donde.CENTRO) { double cx = (k.x1() + k.x2()) / 2., cz = (k.z1() + k.z2()) / 2.; p -= .35 * (Math.abs(cx - mx) + Math.abs(cz - mz)); }
        return p;
    }
    /** Si detras de algo colgado va otra pieza firme del mismo conjunto. */
    private static boolean esMio(Conjunto s, String[][][] b, int y, int x, int z, int g, boolean m) { for (int f = 0; f < s.fondo; f++) for (int a = 0; a < s.ancho; a++) if (gx(s, f, a, g, m) == x && gz(s, f, a, g, m) == z) { String v = b[y][f][a]; return v != null && v != Conjunto.PARA && v != Conjunto.VACIO && !Bloque.suave(v); } return false; }
    private boolean ve(int x0, int z0, int x1, int z1, int y) { int n = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0)); for (int i = 1; i < n; i++) { int x = Math.round(x0 + (x1 - x0) * i / (float) n), z = Math.round(z0 + (z1 - z0) * i / (float) n); if (!libre(x, y + 1, z)) return false; } return true; }

    /** Lo pone de verdad, camina la casa y si algo quedo encerrado lo saca. */
    private boolean asienta(Conjunto s, String[][][] b, Va v, boolean ancla) {
        boolean techo = s.donde == Conjunto.Donde.TECHO, suelo = s.donde == Conjunto.Donde.SUELO; List<Integer> toco = new ArrayList<>(); List<Plan.Puesto> ps = new ArrayList<>(); List<int[]> ac = new ArrayList<>(); int choca = 0, n = plan.conjuntos.size(); List<int[]> cabezas = new ArrayList<>();
        for (int y = 0; y < s.alto; y++) for (int f = 0; f < s.fondo; f++) for (int a = 0; a < s.ancho; a++) { String w = b[y][f][a]; if (w == null || w == Conjunto.VACIO) continue; int x = v.x + gx(s, f, a, v.g, v.esp), z = v.z + gz(s, f, a, v.g, v.esp), h = techo ? v.y - y : v.y + y, i = c.i(x, h, z);
            if (w == Conjunto.PARA) { ac.add(new int[]{x, h, z}); continue; } if (suelo && (c.que(x, h, z) != Casa.AIRE || ocupa[i] != 0 || !v.k.tiene(x, h, z) || c.que(x, h - 1, z) != Casa.LLENO)) continue; w = Estilo.gira(w, v.g, v.esp); String ex = null; int p = w.indexOf('|'); if (p >= 0) { ex = w.substring(p + 1); w = w.substring(0, p); } if (w.contains("part=head")) cabezas.add(new int[]{x, h, z});
            boolean su = Bloque.suave(w); ocupa[i] = (byte) (su ? 2 : 1); toco.add(i); if (!su && h == v.k.y1() && !(ancla && w.contains("part="))) choca++; ps.add(new Plan.Puesto(x, h, z, w, ex, n)); }
        if (!suelo) { camina(); boolean mal = false; for (int[] p : debe) if (!llega(p)) { mal = true; break; } for (int[] p : ac) if (sabido[c.i(p[0], p[1], p[2])] && !llega(p)) { mal = true; break; }
            // Tampoco se encierra un pedazo de casa detras de un mueble.
            int perdidas = 0; if (!mal) for (int z = v.k.z1(); z <= v.k.z2(); z++) for (int x = v.k.x1(); x <= v.k.x2(); x++) if (sabido[c.i(x, v.k.y1(), z)] && pisa(x, v.k.y1(), z) && marca[c.i(x, v.k.y1(), z)] != vuelta) perdidas++; if (!mal && choca > 0 && !holgado()) mal = true; if (mal || perdidas > 1) { for (int i : toco) ocupa[i] = 0; return false; } }
        for (int[] p : ac) { /* a donde ya no se llegaba, no se le pide */ if (sabido[c.i(p[0], p[1], p[2])]) debe.add(p); guarda[c.i(p[0], p[1], p[2])] = true; if (p[1] + 1 < c.Y) guarda[c.i(p[0], p[1] + 1, p[2])] = true; }
        for (Plan.Puesto p : ps) { plan.puestos.add(p); if (p.bloque().startsWith(Bloque.MARCO)) marcos++; int f = Bloque.luz(p.bloque()); if (f > 0) c.luces.add(new int[]{p.x(), p.y(), p.z(), f}); } plan.conjuntos.add(s.id); puestos.merge(s.id, 1, Integer::sum); plan.ocupado += choca; if (s.cama && !ancla) plan.camas.addAll(cabezas); return true;
    }

    // ------------------------------------------------------------------ luz y cierre

    /** Camina la luz desde cada lampara y devuelve el lugar mas oscuro donde alguien puede pararse, o nada si en todos se ve. */
    private int[] oscuro() {
        byte[] luz = new byte[c.celdas()]; ArrayDeque<int[]> f = new ArrayDeque<>(); for (int[] p : c.luces) if (c.dentro(p[0], p[1], p[2])) { luz[c.i(p[0], p[1], p[2])] = (byte) p[3]; f.add(p); }
        while (!f.isEmpty()) { int[] p = f.poll(); int v = luz[c.i(p[0], p[1], p[2])]; if (v < p[3] || v <= 1) continue; for (int d = 0; d < 6; d++) { int x = p[0] + (d < 4 ? DX[d] : 0), z = p[2] + (d < 4 ? DZ[d] : 0), y = p[1] + (d == 4 ? 1 : d == 5 ? -1 : 0); if (!c.dentro(x, y, z) || c.que(x, y, z) == Casa.LLENO || luz[c.i(x, y, z)] >= v - 1) continue; luz[c.i(x, y, z)] = (byte) (v - 1); f.add(new int[]{x, y, z, v - 1}); } }
        int m = 5, n = 0; int[] cual = null; for (Cuarto k : c.cuartos) for (int z = k.z1(); z <= k.z2(); z++) for (int x = k.x1(); x <= k.x2(); x++) if (pisa(x, k.y1(), z)) { int v = luz[c.i(x, k.y1(), z)]; if (v < 1) n++; if (v < m) { m = v; cual = new int[]{x, k.y1(), z}; } } plan.oscuras = n; return cual;
    }
    private Plan termina() {
        for (int i = 0; i < 5; i++) { int[] o = oscuro(); if (o == null) break; Cuarto k = c.cuarto(o[0], o[1], o[2]); List<Cuarto> todos = new ArrayList<>(c.cuartos); c.cuartos.clear(); c.cuartos.add(k); boolean si = elige(l.grupo("luz"), "", 1, null) || elige(l.grupo("luz_baja"), "", 1, null); c.cuartos.clear(); c.cuartos.addAll(todos); if (!si) break; } oscuro();
        camina(); for (int[] p : debe) if (sabido[c.i(p[0], p[1], p[2])] && !llega(p)) plan.seLlega = false; plan.accesos.addAll(debe); return plan;
    }
}
