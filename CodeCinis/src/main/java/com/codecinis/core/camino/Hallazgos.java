package com.codecinis.core.camino;

import java.util.*;
import java.util.function.*;

/** Los caminos que no se ofrecen. Su primer paso se cuenta callado; el que se completa queda hallado y no se pierde. Sin Minecraft. */
public final class Hallazgos {
    private final Map<Integer, Recorrido> van = new TreeMap<>();
    private final Set<Integer> hallados = new TreeSet<>();

    /** @param cuales con quién fue: si se pide que sean distintos, se prueba cada uno hasta que uno sirva  @return los que se completaron recién */
    public List<Camino> pasa(Collection<Camino> todos, Predicate<Camino> puede, String hecho, Set<String> marcas, int dia, String... cuales) {
        List<Camino> l = new ArrayList<>(0);
        for (Camino c : todos) {
            if (!c.vivencia.vale(hecho, marcas) || hallados.contains(c.clase) || !puede.test(c)) continue;
            Recorrido r = van.computeIfAbsent(c.clase, n -> new Recorrido(c)); Recorrido.Pasa q = Recorrido.Pasa.NADA; int antes = r.veces();
            if (cuales.length == 0) q = r.pasa(hecho, marcas, null, dia); else for (String x : cuales) { q = r.pasa(hecho, marcas, x, dia); if (q == Recorrido.Pasa.VIVENCIA_LISTA || r.veces() > antes) break; }
            if (r.veces() == 0 && q != Recorrido.Pasa.VIVENCIA_LISTA) van.remove(c.clase);
            if (q == Recorrido.Pasa.VIVENCIA_LISTA) { van.remove(c.clase); hallados.add(c.clase); l.add(c); }
        }
        return l;
    }

    public Set<Integer> hallados() { return Collections.unmodifiableSet(hallados); }
    public boolean cambio(int antes) { return antes != sello(); }
    /** Para saber si hay algo nuevo que guardar. */
    public int sello() { int h = hallados.hashCode(); for (Recorrido r : van.values()) h = h * 31 + Arrays.hashCode(r.guarda()); return h; }

    /** El camino hallado, en el gesto: lo primero ya se vivió. */
    public static Recorrido desdeElGesto(Camino c) { return Recorrido.lee(new int[] {c.clase, Recorrido.Paso.GESTO.ordinal(), 0, 0, -1, 0, 0}, n -> c); }

    /** Todo en una fila: cuántos hallados, cuáles, y cada recorrido con su largo delante. */
    public int[] guarda() {
        List<Integer> l = new ArrayList<>(); l.add(hallados.size()); l.addAll(hallados);
        for (Recorrido r : van.values()) { int[] g = r.guarda(); l.add(g.length); for (int x : g) l.add(x); }
        return l.stream().mapToInt(x -> x).toArray();
    }
    public static Hallazgos lee(int[] g, IntFunction<Camino> caminos) {
        Hallazgos h = new Hallazgos(); if (g.length == 0) return h; int i = 1, n = Math.max(0, Math.min(g[0], g.length - 1));
        for (; i <= n; i++) if (caminos.apply(g[i]) != null) h.hallados.add(g[i]);
        while (i < g.length) { int k = g[i++]; if (k < 7 || i + k > g.length) break; Recorrido r = Recorrido.lee(Arrays.copyOfRange(g, i, i + k), caminos); if (r != null && r.paso() == Recorrido.Paso.VIVENCIA && !h.hallados.contains(r.camino.clase)) h.van.put(r.camino.clase, r); i += k; }
        return h;
    }
}
