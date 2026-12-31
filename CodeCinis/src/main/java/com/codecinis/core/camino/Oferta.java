package com.codecinis.core.camino;

import java.util.*;

/** Los tres caminos que el libro ofrece: el que más se te parece, uno vecino y uno que te lleva la contra. */
public final class Oferta {
    /** Días que espera el libro antes de volver a ofrecer, y los que deja descansar un camino rechazado. */
    public static final int ENTRE_OFERTAS = 2, OLVIDA_EL_NO = 6, PRIMER_DIA = 3;

    private Oferta() { }

    /**
     * @param noHasta por clase, hasta qué día no se vuelve a proponer
     * @param azar fijo por jugador y día: la misma mañana siempre da lo mismo
     * @return de cero a tres caminos; el primero es el que más se parece. Vacía si todavía no hay ninguno claro
     */
    public static List<Camino> elige(Collection<Camino> todos, Habitos h, int[] ejes, Map<Integer, Integer> noHasta, int actual, int dia, long azar) {
        List<Camino> hay = new ArrayList<>();
        for (Camino c : todos) if (c.seOfrece() && c.clase != actual && noHasta.getOrDefault(c.clase, 0) <= dia) hay.add(c);
        Comparator<Camino> mas = Comparator.<Camino>comparingInt(c -> c.puntaje(h, ejes)).reversed().thenComparingInt(c -> c.clase);
        hay.sort(mas);
        Camino uno = hay.stream().filter(c -> c.puntaje(h, ejes) >= c.pide()).findFirst().orElse(null);
        if (dia < PRIMER_DIA || uno == null) return List.of();
        List<Camino> r = new ArrayList<>(List.of(uno));
        hay.stream().filter(c -> c != uno && c.seParece(uno)).findFirst().ifPresent(r::add);
        // La contra sale entre las cinco más cercanas de las que no se parecen en nada: distinta, pero posible.
        List<Camino> contra = hay.stream().filter(c -> !r.contains(c) && !c.seParece(uno)).limit(5).toList();
        if (!contra.isEmpty()) r.add(contra.get(new Random(azar).nextInt(contra.size())));
        return r;
    }
}
